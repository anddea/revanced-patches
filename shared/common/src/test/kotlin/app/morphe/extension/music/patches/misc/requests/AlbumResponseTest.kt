package app.morphe.extension.music.patches.misc.requests

import app.morphe.extension.music.patches.misc.AlbumSongMatcher
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AlbumResponseTest {
    private fun fixture() = JSONObject(javaClass.getResourceAsStream("/album/stan.json")!!
        .bufferedReader().use { it.readText() })

    @Test
    fun explicitAlbumAssociationResolvesStanDespiteLongVideoIntro() {
        val data = fixture()
        val song = PlaylistRequest.parseResponse(data.getJSONObject("album"), data.getJSONObject("source"), "gOMhN-hfMtY")!!
        assertEquals("v10IaEA5NeA", song.videoId)
        assertEquals("Stan", song.title)
        assertEquals(405, song.durationSeconds)
        // Metadata alone deliberately rejects this 84-second duration difference.
        assertNull(AlbumSongMatcher.match("gOMhN-hfMtY", data.getJSONObject("source"), arrayOf(song)))
    }

    @Test
    fun explicitAssociationCannotComeFromAnotherAlbumOrVideo() {
        val data = fixture()
        val source = data.getJSONObject("source")
        source.getJSONObject("navigationEndpoint").getJSONObject("watchEndpoint").put("playlistId", "OLAK_other")
        assertNull(PlaylistRequest.parseResponse(data.getJSONObject("album"), source, "gOMhN-hfMtY"))
        source.put("videoId", "otherVideo0")
        assertNull(PlaylistRequest.parseResponse(data.getJSONObject("album"), source, "gOMhN-hfMtY"))
    }

    @Test
    fun malformedParamsDoNotRedirectOrThrow() {
        val data = fixture()
        data.getJSONObject("source").getJSONObject("navigationEndpoint")
            .getJSONObject("watchEndpoint").put("params", "invalid!")
        assertNull(PlaylistRequest.parseResponse(data.getJSONObject("album"), data.getJSONObject("source"), "gOMhN-hfMtY"))
        assertEquals("", AlbumSongMatcher.songVideoIdOfParams("invalid!"))
    }
}
