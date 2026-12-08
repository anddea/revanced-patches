/*
 * Album identity matching adapted from lavinhoque33's 2026 implementation.
 * https://github.com/MorpheApp/morphe-patches/pull/4595
 * See NOTICE for GPLv3 Section 7 terms. Modified for the Reseam runtime, 2026.
 */
package app.morphe.extension.music.patches.misc.requests

import app.morphe.extension.music.patches.misc.AlbumMusicVideoPatch
import app.morphe.extension.music.patches.misc.AlbumSongMatcher
import androidx.annotation.GuardedBy
import app.morphe.extension.shared.innertube.client.YouTubeClient
import app.morphe.extension.shared.innertube.requests.InnerTubeRequestBody.createApplicationRequestBody
import app.morphe.extension.shared.innertube.requests.InnerTubeRequestBody.getInnerTubeResponseConnectionFromRoute
import app.morphe.extension.shared.innertube.requests.InnerTubeRoutes.GET_PLAYLIST_PAGE
import app.morphe.extension.shared.requests.Requester
import app.morphe.extension.shared.settings.AppLanguage
import app.morphe.extension.shared.utils.Logger
import app.morphe.extension.shared.utils.Utils
import app.morphe.extension.shared.utils.Utils.isSDKAbove
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.Objects
import java.util.concurrent.ExecutionException
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

class PlaylistRequest private constructor(
    private val videoId: String,
    private val playlistId: String,
) {
    /**
     * The song listed by the album for a video track.
     *
     * <p>The player metadata still describes an album song as its music video, so lyrics need
     * the album title and duration when the album-song substitution is enabled.
     */
    data class Song(
        val videoId: String,
        val title: String,
        val artist: String,
        val durationSeconds: Int,
    )

    /**
     * Time this instance and the fetch future was created.
     */
    private val timeFetched = System.currentTimeMillis()
    private val future: Future<Song?> = Utils.submitOnBackgroundThread {
        try {
            fetch(videoId, playlistId).also { song ->
                if (song != null) AlbumMusicVideoPatch.onSongResolved(videoId, song)
                else Logger.printDebug { "No album recording resolved for: $videoId" }
            }
        } catch (ex: Exception) {
            Logger.printInfo({ "Album recording lookup failed for: $videoId" }, ex)
            null
        }
    }

    fun isExpired(now: Long): Boolean {
        val timeSinceCreation = now - timeFetched
        if (timeSinceCreation > CACHE_RETENTION_TIME_MILLISECONDS) {
            return true
        }

        // Only expired if the fetch failed (API null response).
        return (fetchCompleted() && songId.isEmpty())
    }

    /**
     * @return if the fetch call has completed.
     */
    fun fetchCompleted(): Boolean {
        return future.isDone
    }

    /**
     * Waits for the album lookup and returns its song metadata.
     *
     * <p>This is used by the existing album redirect patch, which already waits for the same
     * request before opening the song version.
     */
    fun getSong(): Song? {
        return try {
            future[MAX_MILLISECONDS_TO_WAIT_FOR_FETCH, TimeUnit.MILLISECONDS]
        } catch (ex: TimeoutException) {
            Logger.printInfo(
                { "getSong timed out" },
                ex
            )
            null
        } catch (ex: InterruptedException) {
            Logger.printException(
                { "getSong interrupted" },
                ex
            )
            Thread.currentThread().interrupt()
            null
        } catch (ex: ExecutionException) {
            Logger.printException(
                { "getSong failure" },
                ex
            )
            null
        }
    }

    val songId: String
        get() {
            return getSong()?.videoId ?: ""
        }

    companion object {
        /**
         * How long to keep fetches until they are expired.
         */
        private const val CACHE_RETENTION_TIME_MILLISECONDS = 60 * 1000L // 1 Minute

        private const val MAX_MILLISECONDS_TO_WAIT_FOR_FETCH = 10 * 1000L // 10 seconds

        @GuardedBy("itself")
        private val cache: MutableMap<String, PlaylistRequest> = HashMap()

        @JvmStatic
        fun fetchRequestIfNeeded(
            videoId: String,
            playlistId: String,
        ) {
            Objects.requireNonNull(videoId)
            synchronized(cache) {
                val now = System.currentTimeMillis()
                if (isSDKAbove(24)) {
                    cache.values.removeIf { request ->
                        val expired = request.isExpired(now)
                        if (expired) Logger.printDebug { "Removing expired song id: " + request.videoId }
                        expired
                    }
                } else {
                    val itr = cache.entries.iterator()
                    while (itr.hasNext()) {
                        val request = itr.next().value
                        if (request.isExpired(now)) {
                            Logger.printDebug { "Removing expired song id: " + request.videoId }
                            itr.remove()
                        }
                    }
                }

                if (cache[videoId]?.playlistId != playlistId) {
                    cache[videoId] = PlaylistRequest(
                        videoId,
                        playlistId,
                    )
                }
            }
        }

        @JvmStatic
        fun getRequestForVideoId(videoId: String): PlaylistRequest? {
            synchronized(cache) {
                return cache[videoId]
            }
        }

        private fun handleConnectionError(toastMessage: String, ex: Exception?) {
            Logger.printInfo({ toastMessage }, ex)
        }

        private fun sendRequest(
            videoId: String,
            playlistId: String?,
        ): JSONObject? {
            Objects.requireNonNull(videoId)

            val startTime = System.currentTimeMillis()
            val clientType = YouTubeClient.ClientType.ANDROID_VR_NO_AUTH
            val clientTypeName = clientType.name
            Logger.printDebug { "Fetching playlist request for: $videoId, using client: $clientTypeName" }

            try {
                val connection = getInnerTubeResponseConnectionFromRoute(
                    GET_PLAYLIST_PAGE,
                    clientType
                )

                /**
                 * For some reason, the tracks in Top Songs have the playlistId of the album:
                 * [ReVanced_Extended#2835](https://github.com/inotia00/ReVanced_Extended/issues/2835)
                 *
                 * We can work around this issue by checking the playlist title in the response.
                 * Tracks played from an album have a playlist title that starts with 'Album',
                 * Tracks played from Top Songs have a playlist title that starts with 'Song'.
                 *
                 * By default, the playlist title follows the app language,
                 * So we can work around this by setting the language to English when sending the request.
                 */
                val requestBody =
                    createApplicationRequestBody(
                        clientType = clientType,
                        videoId = videoId,
                        playlistId = playlistId,
                        language = AppLanguage.EN.language,
                    )

                connection.setFixedLengthStreamingMode(requestBody.size)
                connection.outputStream.write(requestBody)

                val responseCode = connection.responseCode
                if (responseCode == 200) return Requester.parseJSONObject(connection)

                handleConnectionError(
                    (clientTypeName + " not available with response code: "
                            + responseCode + " message: " + connection.responseMessage),
                    null
                )
            } catch (ex: SocketTimeoutException) {
                handleConnectionError("Connection timeout", ex)
            } catch (ex: IOException) {
                handleConnectionError("Network error", ex)
            } catch (ex: Exception) {
                Logger.printException({ "sendRequest failed" }, ex)
            } finally {
                Logger.printDebug { "video: " + videoId + " took: " + (System.currentTimeMillis() - startTime) + "ms" }
            }

            return null
        }

        internal fun parseResponse(playlistJson: JSONObject, source: JSONObject?, videoId: String): Song? {
            val playlist = playlistJson.optJSONObject("contents")
                ?.optJSONObject("singleColumnWatchNextResults")
                ?.optJSONObject("playlist")?.optJSONObject("playlist") ?: return null
            if (!playlist.optString("title").startsWith("Album")) return null
            val contents = playlist.optJSONArray("contents") ?: return null
            val songs = (0 until contents.length()).mapNotNull { index ->
                val renderer = contents.optJSONObject(index)
                    ?.optJSONObject("playlistPanelVideoRenderer") ?: return@mapNotNull null
                val id = renderer.optJSONObject("navigationEndpoint")
                    ?.optJSONObject("watchEndpoint")?.optString("videoId").orEmpty()
                if (id.isEmpty()) null else Song(id, parseRuns(renderer, "title"),
                    parseRuns(renderer, "longBylineText"), parseDuration(parseRuns(renderer, "lengthText")))
            }
            val endpoint = source?.optJSONObject("navigationEndpoint")?.optJSONObject("watchEndpoint")
            if (source?.optString("videoId") == videoId &&
                endpoint?.optString("playlistId") == playlist.optString("playlistId") &&
                playlist.optString("playlistId").startsWith("OLAK")) {
                // The server explicitly names the album recording, even when the video has a long intro.
                val songId = AlbumSongMatcher.songVideoIdOfParams(endpoint.optString("params"))
                songs.firstOrNull { it.videoId == songId && it.videoId != videoId }?.let { return it }
            }
            return AlbumSongMatcher.match(videoId, source, songs.toTypedArray())
        }

        /** Ported from lavin's WEB_REMIX video-identity lookup. */
        private fun requestSource(videoId: String, playlistId: String): JSONObject? {
            val format = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.ROOT)
            format.timeZone = java.util.TimeZone.getTimeZone("UTC")
            val version = "1." + format.format(java.util.Date(System.currentTimeMillis() - 86_400_000L)) + ".01.00"
            for (clientVersion in listOf(version, "1.20260914.01.00")) {
                val country = Requester.getAppLocale().country.ifEmpty { "US" }
                val body = JSONObject().put("videoId", videoId).put("playlistId", playlistId).put("isAudioOnly", true)
                    .put("context", JSONObject().put("client", JSONObject()
                        .put("clientName", "WEB_REMIX").put("clientVersion", clientVersion)
                        .put("hl", "en").put("gl", country)))
                    .toString().toByteArray(Charsets.UTF_8)
                val connection = Requester.openConnection("https://music.youtube.com/youtubei/v1/next")
                try {
                    connection.connectTimeout = 5000
                    connection.readTimeout = 8000
                    connection.requestMethod = "POST"
                    connection.doOutput = true
                    connection.setRequestProperty("User-Agent", "Mozilla/5.0")
                    connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    connection.outputStream.use { it.write(body) }
                    if (connection.responseCode == 200) return Requester.parseJSONObject(connection)
                    if (connection.responseCode != 400) return null
                } finally {
                    connection.disconnect()
                }
            }
            return null
        }

        private fun findSource(node: Any?, videoId: String): JSONObject? {
            if (node is JSONObject) {
                val renderer = node.optJSONObject("playlistPanelVideoRenderer")
                if (renderer?.optString("videoId") == videoId) return renderer
                for (key in node.keys()) findSource(node.opt(key), videoId)?.let { return it }
            } else if (node is org.json.JSONArray) {
                for (index in 0 until node.length()) findSource(node.opt(index), videoId)?.let { return it }
            }
            return null
        }

        private fun parseRuns(renderer: JSONObject, name: String): String {
            val runs = renderer.optJSONObject(name)?.optJSONArray("runs")
            return runs?.optJSONObject(0)?.optString("text", "").orEmpty()
        }

        /** @return Seconds in an {@code m:ss} or {@code h:mm:ss} duration, or zero if invalid. */
        private fun parseDuration(lengthText: String): Int {
            var seconds = 0
            for (part in lengthText.split(":")) {
                seconds = try {
                    seconds * 60 + part.trim().toInt()
                } catch (_: NumberFormatException) {
                    return 0
                }
            }
            return seconds
        }

        private fun fetch(
            videoId: String,
            playlistId: String,
        ): Song? {
            val playlistJson = sendRequest(
                videoId,
                playlistId,
            )
            if (playlistJson != null) {
                val source = findSource(requestSource(videoId, playlistId), videoId)
                return parseResponse(playlistJson, source, videoId)
            }

            return null
        }
    }
}
