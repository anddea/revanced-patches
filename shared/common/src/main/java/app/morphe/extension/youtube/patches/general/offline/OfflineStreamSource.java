/*
 * Copyright (C) 2026 lavinhoque33
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Licensed under the GNU General Public License v3.0.
 * Modified by lavinhoque33, 2026-11-24.
 * Written by lavinhoque33, 2026-10-20.
 * Modified by lavinhoque33, 2026-10-24.
 */

package app.morphe.extension.youtube.patches.general.offline;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.res.AssetFileDescriptor;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Build;
import android.os.SystemClock;

import androidx.annotation.Nullable;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.RejectedExecutionException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import app.morphe.extension.shared.innertube.PlayerResponseOuterClass.Format;
import app.morphe.extension.shared.innertube.PlayerResponseOuterClass.PlayerResponse;
import app.morphe.extension.shared.innertube.PlayerResponseOuterClass.StreamingData;
import app.morphe.extension.shared.spoof.SpoofVideoStreamsPatch;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.settings.*;

/**
 * Plays downloaded videos in YouTube's own player, so the watch page (comments, related videos,
 * SponsorBlock, player buttons) works for them.
 * <p>
 * The progressive stream in the player response identifies the file with an authenticated loopback
 * URL. The framework player reads HTTP byte ranges. With custom speeds enabled, YouTube's stock
 * progressive Media3 adapter reads the same file directly through its local data source.
 * <p>
 * The watch page itself still needs the internet. The caller probes reachability and falls back to the
 * built-in player if the probe fails or the watch player cannot use the file.
 * <p>
 * The hooks called from the patched app ({@link #streamingData}, {@link #isServing},
 * {@link #isActive}, {@link #onVideoTime}) must stay cheap and must not touch settings or the
 * offline index until a video was opened from here: the class is also reachable from YouTube Music.
 */
public final class OfflineStreamSource {
    /** A video opened from the library that YouTube has not asked streams for within this time is forgotten. */
    private static final long ARM_TIMEOUT_MS = 30_000;
    private static final long POSITION_SAVE_INTERVAL_MS = 5_000;
    /** Playback this close to the end counts as finished, like in the built-in player. */
    private static final long END_MARGIN_MS = 5_000;
    private static final int ITAG_MP4 = 18;
    private static final int ITAG_WEBM = 43;
    private static final String LOOPBACK_HOST = "127.0.0.1";
    private static final Pattern FPS_IN_LABEL = Pattern.compile("p(\\d+)");

    /** Opened from the library, waiting for YouTube's player response. */
    @Nullable
    private static volatile String armedId;
    private static volatile long armedAt;
    /** Served to the player, until another video loads. */
    @Nullable
    private static volatile String servingId;
    private static volatile long lastPositionSave;
    @Nullable
    private static volatile WatchSource watchSource;

    private static final Map<String, StreamInfo> infos = new ConcurrentHashMap<>();

    private static final ThreadPoolExecutor CONNECTIONS = new ThreadPoolExecutor(
            0, 8, 30, TimeUnit.SECONDS, new SynchronousQueue<>(), task -> {
                Thread worker = new Thread(task, "rvx-offline-stream-connection");
                worker.setDaemon(true);
                return worker;
            });

    private static final Object SERVER_LOCK = new Object();
    @Nullable
    private static volatile ServerSocket server;
    /** Part of every url, so only the player that was given the url can read the files. */
    private static final String TOKEN = randomToken();
    private static final String TOKEN_PATH = "/" + TOKEN + "/";

    private OfflineStreamSource() {
    }

    // region opening

    static boolean canTryWatchPlayer(OfflineVideo video) {
        if (video.audioOnly || !OfflineDownloadsSettings.offlineUseYoutubePlayer.getValue()
                || !SpoofVideoStreamsPatch.isPatchIncluded()) {
            return false;
        }
        if (!Utils.isInternetReachable()) {
            Logger.printDebug(() -> "No validated internet, using the built-in player for " + video.videoId);
            return false;
        }
        return true;
    }

    /** Launch the stock watch page only after the app has reached YouTube. */
    static boolean openWatchPlayer(Activity activity, OfflineVideo video) {
        try {
            if (!canTryWatchPlayer(video)) return false;
            StreamInfo info = infoFor(activity, video);
            if (info == null) return false;

            Uri.Builder uri = Uri.parse("https://www.youtube.com/watch").buildUpon()
                    .appendQueryParameter("v", video.videoId);
            long resume = video.lastPositionMs;
            if (resume > 0 && (video.lengthMs <= 0 || resume < video.lengthMs - END_MARGIN_MS)) {
                uri.appendQueryParameter("t", (resume / 1000) + "s");
            }

            armedId = video.videoId;
            armedAt = SystemClock.elapsedRealtime();
            Intent intent = new Intent(Intent.ACTION_VIEW, uri.build()).setPackage(activity.getPackageName());
            activity.startActivity(intent);
            Logger.printInfo(() -> "Opening " + video.videoId + " in the YouTube player (" + info.mimeType + ")");
            return true;
        } catch (Exception ex) {
            armedId = null;
            Logger.printException(() -> "Could not open " + video.videoId + " in the YouTube player", ex);
            return false;
        }
    }

    // endregion

    // region hooks called from the patched app

    /**
     * @return True while a download is waiting for, or being served to, YouTube's player, so the
     * player response is replaced even when stream spoofing is off.
     */
    public static boolean isActive() {
        return servingId != null || isArmed();
    }

    /** @return True if YouTube's player plays the file of this video. */
    public static boolean isServing(String videoId) {
        return videoId.equals(servingId);
    }

    public static boolean isServingAny() {
        return servingId != null;
    }

    /** Injection point for Medialib's progressive backend selection. */
    public static boolean useStockProgressiveExo(@Nullable Uri uri) {
        return progressiveLocalUri(uri) != null;
    }

    /** Captures the existing saved URI in the stock adapter, before it creates the media source. */
    @Nullable
    public static Uri stockProgressiveLocalUri(@Nullable Uri uri) {
        Uri localUri = progressiveLocalUri(uri);
        if (localUri != null) Logger.printInfo(() -> "Using stock progressive Media3 for a saved video");
        return localUri;
    }

    @Nullable
    private static Uri progressiveLocalUri(@Nullable Uri uri) {
        WatchSource source = watchSource;
        if (source == null) return null;
        Uri localUri = source.resolve(uri, servingId, TOKEN_PATH);
        return localUri != null && VideoPlaybackSpeedSettings.enableCustomPlaybackSpeed.getValue() ? localUri : null;
    }

    record WatchSource(String videoId, int port, Uri localUri) {
        @Nullable
        Uri resolve(@Nullable Uri uri, @Nullable String activeId, String tokenPath) {
            String scheme = localUri.getScheme();
            return videoId.equals(activeId) && ("content".equals(scheme) || "file".equals(scheme))
                    && matchesLoopbackSource(uri, port, tokenPath, videoId) ? localUri : null;
        }
    }

    static boolean matchesLoopbackSource(@Nullable Uri uri, int port, String tokenPath, String videoId) {
        if (uri == null || !"http".equals(uri.getScheme()) || !LOOPBACK_HOST.equals(uri.getHost())
                || uri.getUserInfo() != null || uri.getPort() != port) {
            return false;
        }

        // The app may append playback parameters. The host, port and authenticated path must still match.
        String path = uri.getEncodedPath();
        return path != null && path.length() == tokenPath.length() + videoId.length()
                && path.startsWith(tokenPath) && path.startsWith(videoId, tokenPath.length());
    }

    private static boolean isArmed() {
        return armedId != null && SystemClock.elapsedRealtime() - armedAt < ARM_TIMEOUT_MS;
    }

    /**
     * Injection point of the spoof hook, with the id of the video whose player response is built.
     *
     * @return A serialized player response that holds only the stream of the downloaded file, or
     * null to leave the response as it is.
     */
    @Nullable
    public static byte[] streamingData(String videoId) {
        try {
            if (videoId.equals(armedId) && isArmed()) {
                armedId = null;
                servingId = videoId;
                lastPositionSave = SystemClock.elapsedRealtime();
            } else if (!videoId.equals(servingId)) {
                return null;
            }

            OfflineVideo video = OfflineIndex.get(videoId);
            StreamInfo info = video == null ? null : infoFor(Utils.getContext(), video);
            if (video == null || info == null) {
                servingId = null;
                return null;
            }

            final int port = ensureServer();
            Format.Builder format = Format.newBuilder()
                    .setItag(info.itag)
                    .setMimeType(info.mimeType)
                    .setUrl("http://" + LOOPBACK_HOST + ":" + port + TOKEN_PATH + videoId)
                    .setLastModified(video.downloadedAt * 1000)
                    .setContentLength(video.sizeBytes)
                    .setApproxDurationMs(info.durationMs)
                    .setBitrate(info.bitrate)
                    .setAverageBitrate(info.bitrate)
                    .setWidth(info.width)
                    .setHeight(info.height)
                    .setFps(info.fps)
                    .setQualityLabel(video.qualityLabel);
            watchSource = new WatchSource(videoId, port, Uri.parse(video.contentUri));
            Logger.printInfo(() -> "Serving " + videoId + " to the YouTube player on port " + port);

            return PlayerResponse.newBuilder()
                    .setStreamingData(StreamingData.newBuilder().addFormats(format))
                    .build().toByteArray();
        } catch (Exception ex) {
            servingId = null;
            Logger.printException(() -> "Could not serve " + videoId, ex);
            return null;
        }
    }

    /**
     * Injection point, from {@code VideoInformation.setVideoTime}, every 100 ms on the main thread.
     * Keeps the resume position of a download that YouTube's player plays.
     */
    public static void onVideoTime(String videoId, long timeMs) {
        final String serving = servingId;
        if (serving == null || !serving.equals(videoId)) return;
        final long now = SystemClock.elapsedRealtime();
        if (now - lastPositionSave < POSITION_SAVE_INTERVAL_MS) return;
        lastPositionSave = now;

        Utils.runOnBackgroundThread(() -> {
            OfflineVideo video = OfflineIndex.get(serving);
            if (video == null) return;
            long position = video.lengthMs > 0 && timeMs >= video.lengthMs - END_MARGIN_MS ? 0 : timeMs;
            video.lastPositionMs = position;
            OfflineIndex.savePosition(serving, position);
        });
    }

    /**
     * Injection point, from {@code VideoInformation.setVideoInformation}, when a video starts
     * loading in the player. Another video ends the playback of the downloaded file.
     */
    public static void onVideoLoaded(String videoId) {
        final String serving = servingId;
        // A metadata refresh can publish an empty ID while the watch player is being initialized.
        if (serving != null && !videoId.isEmpty() && !serving.equals(videoId)) {
            Logger.printDebug(() -> "Stopped serving " + serving + ", " + videoId + " loads");
            servingId = null;
        }
    }

    // endregion

    // region stream description

    private record StreamInfo(int itag, String mimeType, int width, int height, int fps, int bitrate,
                              long durationMs, long sizeBytes) {
    }

    /** @return The description of the download, or null if YouTube's player cannot be given it. */
    @Nullable
    private static StreamInfo infoFor(Context context, OfflineVideo video) {
        StreamInfo cached = infos.get(video.videoId);
        if (cached != null && cached.sizeBytes == video.sizeBytes) return cached;

        final boolean webm = video.displayName.toLowerCase(Locale.ROOT).endsWith(".webm");
        final Uri uri = Uri.parse(video.contentUri);
        final ContentResolver resolver = context.getContentResolver();

        int width;
        int height;
        int fps = 0;
        long durationMs = video.lengthMs;
        try (MediaMetadataRetriever retriever = new MediaMetadataRetriever()) {
            retriever.setDataSource(context, uri);
            width = parseInt(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH));
            height = parseInt(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT));
            long retrieved = parseInt(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION));
            if (retrieved > 0) durationMs = retrieved;
            if (Build.VERSION.SDK_INT >= 28 && durationMs > 0) {
                int frames = parseInt(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_FRAME_COUNT));
                if (frames > 0) fps = (int) Math.round(frames * 1000.0 / durationMs);
            }
        } catch (Exception ex) {
            Logger.printInfo(() -> "Could not read " + video.videoId + ": " + ex);
            return null;
        }
        if (width <= 0 || height <= 0 || durationMs <= 0) return null;
        if (fps <= 0) {
            Matcher matcher = FPS_IN_LABEL.matcher(video.qualityLabel);
            fps = matcher.find() ? parseInt(matcher.group(1)) : 30;
        }

        String mimeType;
        if (webm) {
            if (!OfflineFormats.canDecodeVp9(width, height, fps)) return null;
            mimeType = "video/webm; codecs=\"vp9, opus\"";
        } else {
            String videoCodec;
            try (AssetFileDescriptor afd = resolver.openAssetFileDescriptor(uri, "r");
                 FileInputStream in = new FileInputStream(afd.getFileDescriptor())) {
                long length = afd.getLength() >= 0 ? afd.getLength() : video.sizeBytes;
                videoCodec = OfflineCodecs.mp4VideoCodec(in.getChannel(), afd.getStartOffset(), length);
            } catch (IOException | RuntimeException ex) {
                Logger.printInfo(() -> "Could not read the codec of " + video.videoId + ": " + ex);
                return null;
            }
            if (videoCodec == null) return null;
            if (videoCodec.startsWith("av01") && !OfflineFormats.canDecodeAv1(width, height, fps,
                    "video/mp4; codecs=\"" + videoCodec + "\"")) {
                return null;
            }
            mimeType = "video/mp4; codecs=\"" + videoCodec + ", mp4a.40.2\"";
        }

        int bitrate = (int) Math.min(Integer.MAX_VALUE, video.sizeBytes * 8000 / durationMs);
        StreamInfo info = new StreamInfo(webm ? ITAG_WEBM : ITAG_MP4, mimeType, width, height, fps,
                bitrate, durationMs, video.sizeBytes);
        infos.put(video.videoId, info);
        return info;
    }

    private static int parseInt(@Nullable String value) {
        if (value == null) return 0;
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    // endregion

    // region server

    private static int ensureServer() throws IOException {
        synchronized (SERVER_LOCK) {
            if (server == null || server.isClosed()) {
                // The address is spelled out: the loopback address of the JVM can be ::1, which
                // the player cannot reach through a 127.0.0.1 url.
                final ServerSocket socket = new ServerSocket(0, 16, InetAddress.getByAddress(new byte[]{127, 0, 0, 1}));
                server = socket;
                Thread acceptor = new Thread(() -> acceptLoop(socket), "rvx-offline-stream-server");
                acceptor.setDaemon(true);
                acceptor.start();
                Logger.printInfo(() -> "Offline stream server on port " + socket.getLocalPort());
            }
            return server.getLocalPort();
        }
    }

    private static void acceptLoop(ServerSocket socket) {
        while (!socket.isClosed()) {
            try {
                final Socket connection = socket.accept();
                try {
                    CONNECTIONS.execute(() -> serve(connection));
                } catch (RejectedExecutionException ex) {
                    connection.close();
                }
            } catch (IOException ex) {
                if (!socket.isClosed()) Logger.printInfo(() -> "Offline stream server stopped: " + ex);
                return;
            }
        }
    }

    private static void serve(Socket socket) {
        try (socket) {
            socket.setSoTimeout(5_000);
            BufferedReader in = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.ISO_8859_1));
            OutputStream out = socket.getOutputStream();
            // The player keeps the connection and sends one request after the other.
            while (serveRequest(in, out)) {
                out.flush();
            }
        } catch (IOException ex) {
            // The player closes connections when it seeks.
            Logger.printDebug(() -> "Offline stream connection ended: " + ex);
        } catch (RuntimeException ex) {
            Logger.printException(() -> "Offline stream connection failed", ex);
        }
    }

    /** @return True if the connection can take another request. */
    private static boolean serveRequest(BufferedReader in, OutputStream out) throws IOException {
        OfflineStreamHttp.Request request = OfflineStreamHttp.readRequest(in);
        if (request == null) return false;

        String path = request.path();
        if (path.isEmpty() || (!"GET".equals(request.method()) && !"HEAD".equals(request.method()))) {
            OfflineStreamHttp.writeStatus(out, "405 Method Not Allowed");
            return false;
        }
        String[] segments = path.split("/");
        // "", token, video id
        if (segments.length != 3 || !TOKEN.equals(segments[1])) {
            OfflineStreamHttp.writeStatus(out, "404 Not Found");
            return false;
        }
        OfflineVideo video = OfflineIndex.get(segments[2]);
        if (video == null) {
            OfflineStreamHttp.writeStatus(out, "404 Not Found");
            return false;
        }

        ContentResolver resolver = Utils.getContext().getContentResolver();
        try (AssetFileDescriptor afd = resolver.openAssetFileDescriptor(Uri.parse(video.contentUri), "r")) {
            if (afd == null) {
                OfflineStreamHttp.writeStatus(out, "404 Not Found");
                return false;
            }
            try (FileInputStream file = new FileInputStream(afd.getFileDescriptor())) {
                return OfflineStreamHttp.serve(request, out, file.getChannel(), afd.getStartOffset(),
                        afd.getDeclaredLength(), OfflineMediaStore.mimeType(video.displayName));
            }
        }
    }

    private static String randomToken() {
        byte[] bytes = new byte[12];
        new SecureRandom().nextBytes(bytes);
        StringBuilder token = new StringBuilder();
        for (byte b : bytes) token.append(String.format(Locale.ROOT, "%02x", b));
        return token.toString();
    }

    // endregion
}
