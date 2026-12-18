/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/1685
 *
 * See the included NOTICE file for GPLv3 §7(b) and §7(c) terms that apply to this code.
 */

package app.morphe.extension.youtube.patches.voiceovertranslation;

import android.media.AudioAttributes;
import android.media.MediaDataSource;
import android.media.MediaPlayer;
import android.media.PlaybackParams;
import android.media.audiofx.LoudnessEnhancer;
import android.util.Base64;

import androidx.annotation.GuardedBy;
import androidx.annotation.Nullable;

import java.io.ByteArrayOutputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;

import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.shared.VideoInformation;

/**
 * Synthesizes speech via the Microsoft Edge TTS WebSocket API and plays the result
 * through Android's MediaPlayer on the NAVIGATION_GUIDANCE audio channel (independent
 * volume from YouTube's media stream).
 *
 * <p>One instance is shared for the lifetime of the patch; only one synthesis + playback
 * runs at a time (callers gate on {@link #isSpeaking()}).
 *
 * <p>The underlying WebSocket connection is kept alive across calls and only torn down
 * on an explicit error or when the server closes it.
 *
 * <p>State management is performed on the main thread to avoid complex synchronization.
 */
final class TtsEngine {

    public static final TtsEngine INSTANCE = new TtsEngine();
    // Only used for a renderer demand blocked by a distant in-flight request.
    // Each engine serializes its own synthesis turns and opens TLS lazily.
    static final TtsEngine SEEK = new TtsEngine();

    private static final int    WS_PORT            = 443;
    private static final String AUDIO_FORMAT       = "audio-24khz-48kbitrate-mono-mp3";

    private static final int CONNECT_TIMEOUT_MS = 5_000;
    private static final int READ_TIMEOUT_MS    = 8_000;
    private static final long TURN_NANOS = (CONNECT_TIMEOUT_MS + READ_TIMEOUT_MS) * 1_000_000L;
    // Close the persistent socket if it has been idle longer than this to avoid
    // "Connection reset" when the server drops an idle WebSocket connection.
    private static final long SOCKET_MAX_IDLE_MS = 20_000;

    /** Rough natural speech rate (~15 chars/sec) used to estimate audio duration from text length. */
    public static final long ESTIMATED_MS_PER_CHAR = 65;

    // All fields below (except synthesisLock related) must be accessed ONLY on the main thread.
    private boolean stopped;
    private boolean speaking;
    private MediaPlayer currentPlayer;
    private float currentPlaybackRate = 1.0f;
    private boolean currentPlaybackFollowsVideo;
    private boolean currentPlaybackCompleted;
    private boolean awaitingSeek;
    /**
     * Boosts TTS playback gain above MediaPlayer's 1.0 ceiling so Edge MP3 (normalized to ~-16 LUFS)
     * matches YouTube media loudness (~-14 LUFS or louder). Null when no playback is active or when
     * the device does not support {@link LoudnessEnhancer}.
     */
    private LoudnessEnhancer currentEnhancer;
    /** Gain applied to TTS playback in millibels. +6 dB approximately doubles perceived loudness. */
    private static final int TTS_GAIN_MILLIBELS = 600;
    private CountDownLatch playLatch;
    /** Tracks the active synthesis/playback session to prevent overlapping segments. */
    private long playbackId;

    // Ensures only one synthesis turn happens on the WebSocket at a time.
    private final Object synthesisLock = new Object();
    @GuardedBy("synthesisLock")
    private long lastActivityMs;
    @GuardedBy("synthesisLock")
    private SSLSocket persistentSocket;
    @GuardedBy("synthesisLock")
    private InputStream persistentIn;
    @GuardedBy("synthesisLock")
    private OutputStream persistentOut;
    @GuardedBy("synthesisLock")
    private boolean configSent;

    private TtsEngine() {}

    boolean isSpeaking() {
        Utils.verifyOnMainThread();
        return speaking;
    }

    /**
     * High-level entry point for Edge TTS speech at natural speed. Synthesizes in the
     * background and plays through MediaPlayer at the current video playback speed.
     */
    void speak(String text, String voiceId, String lang, float volume, Runnable onDone) {
        Utils.verifyOnMainThread();
        final long id = markBusy();

        Utils.runOnBackgroundThread(() -> {
            try {
                byte[] cached = TtsCache.getPreview(voiceId, lang, text);
                byte[] data = cached != null ? cached : prefetch(text, voiceId, lang);
                if (cached == null && data.length > 0) TtsCache.putPreview(voiceId, lang, text, data);
                Utils.runOnMainThread(() -> {
                    if (data.length > 0 && !stopped && id == playbackId) {
                        play(data, volume, VideoInformation.getPlaybackSpeed(), 0, id, false, onDone);
                    } else if (id == playbackId) {
                        speaking = false;
                        if (onDone != null) onDone.run();
                    }
                });
            } catch (Exception ex) {
                GoogleVoiceOverTranslationPatch.logError(() -> "Edge TTS speak failed", ex);
                Utils.runOnMainThread(() -> {
                    if (id == playbackId) {
                        speaking = false;
                        if (onDone != null) onDone.run();
                    }
                });
            }
        });
    }

    /**
     * Marks the engine as busy before synthesis or playback begins.
     * @return the unique ID for this playback session.
     */
    long markBusy() {
        Utils.verifyOnMainThread();
        // Stop any prior playback before starting a new session, otherwise the
        // old MediaPlayer keeps playing alongside the new one and leaks.
        if (playLatch != null) {
            playLatch.countDown();
            playLatch = null;
        }
        if (currentPlayer != null) {
            try {
                currentPlayer.setVolume(0, 0);
                currentPlayer.stop();
            } catch (Exception ex) {
                GoogleVoiceOverTranslationPatch.logError(() -> "MediaPlayer stop failed in markBusy", ex);
            }
            releaseEnhancerInternal();
            try {
                currentPlayer.release();
            } catch (Exception ex) {
                GoogleVoiceOverTranslationPatch.logError(() -> "MediaPlayer release failed in markBusy", ex);
            }
            currentPlayer = null;
        }
        stopped = false;
        playbackId++;
        speaking = true;
        return playbackId;
    }

    /** Clears the busy flag for a specific playback ID if it's still current. */
    void clearBusy(long id) {
        Utils.verifyOnMainThread();
        if (id == playbackId) {
            Logger.printDebug((() -> "clearing busy flag"));
            speaking = false;
        }
    }

    /** Returns the current active playback session ID. */
    long getPlaybackId() {
        Utils.verifyOnMainThread();
        return playbackId;
    }

    /** Synthesizes {@code text} via Edge TTS at natural speed. Must be called off the main thread. */
    byte[] prefetch(String text, String voice, String lang) throws Exception {
        return synthesizeEdge(text, voice, lang);
    }

    /**
     * Pre-establishes the WebSocket so the first real synthesis does not pay TLS handshake
     * and HTTP upgrade cost on top of the synthesis itself. Must be called off the main thread.
     */
    void warmConnection() throws Exception {
        Utils.verifyOffMainThread();
        long started = System.nanoTime();
        synchronized (synthesisLock) {
            ensureConnected(started);
        }
    }

    /**
     * Returns the duration in milliseconds of an MP3 produced by this engine.
     * Valid only for {@link #AUDIO_FORMAT} (48 kbps CBR = 6000 bytes/second).
     */
    static long mp3DurationMs(int byteCount) {
        return byteCount * 1000L / 6000L;
    }

    /**
     * Plays the MP3 result through Android's MediaPlayer at natural speed (rate=1.0).
     */
    void play(byte[] mp3, float volume, long id, @Nullable Runnable onDone) {
        play(mp3, volume, 1.0f, 0, id, false, onDone);
    }

    /**
     * Plays the MP3 result through Android's MediaPlayer starting at {@code startTimeMs}.
     */
    void play(byte[] mp3, float volume, float rate, long startTimeMs, long id, @Nullable Runnable onDone) {
        play(mp3, volume, rate, startTimeMs, id, true, onDone);
    }

    private void play(byte[] mp3, float volume, float rate, long startTimeMs, long id,
                      boolean followVideo, @Nullable Runnable onDone) {
        Utils.verifyOnMainThread();

        // Reject audio that completed synthesis after stop() was called (e.g. post-seek).
        if (stopped || id != playbackId) {
            if (id == playbackId) {
                speaking = false;
                if (onDone != null) onDone.run();
            }
            return;
        }

        Utils.runOnBackgroundThread(() -> {
            try {
                // playMp3 blocks until completion or error.
                playMp3(mp3, volume, rate, startTimeMs, id, followVideo);
            } catch (Exception ex) {
                Utils.runOnMainThread(() -> {
                    if (!stopped && id == playbackId) {
                        GoogleVoiceOverTranslationPatch.logError(() -> "Playback failed", ex);
                    }
                });
            } finally {
                Utils.runOnMainThread(() -> {
                    if (id == playbackId) {
                        speaking = false;
                        if (onDone != null) onDone.run();
                    }
                });
            }
        });
    }

    /**
     * Pauses the active MediaPlayer without releasing it so playback can resume from the
     * same MP3 position. Audio focus and engine state are intentionally left untouched
     * so resume() avoids the audio-ducking ramp delay that would clip the first frames.
     */
    void pause() {
        Utils.verifyOnMainThread();
        if (currentPlayer == null) return;
        try {
            if (currentPlayer.isPlaying()) currentPlayer.pause();
        } catch (Exception ex) {
            GoogleVoiceOverTranslationPatch.logError(() -> "MediaPlayer pause failed", ex);
        }
    }

    /** Resumes a previously paused MediaPlayer. No-op if there is no active player. */
    void resume() {
        Utils.verifyOnMainThread();
        if (currentPlayer == null) return;
        try {
            startPlayer();
        } catch (Exception ex) {
            GoogleVoiceOverTranslationPatch.logError(() -> "MediaPlayer resume failed", ex);
        }
    }

    private void startPlayer() {
        if (currentPlaybackCompleted || awaitingSeek) return;
        if (currentPlaybackFollowsVideo && (VideoInformation.isAtEndOfVideo() || !VideoInformation.isPlayerPlaying())) {
            if (currentPlayer.isPlaying()) currentPlayer.pause();
            return;
        }
        if (currentPlayer.isPlaying()) return;
        currentPlayer.setPlaybackParams(new PlaybackParams().setSpeed(currentPlaybackRate));
        currentPlayer.start();
    }

    /** Updates the active playback volume. No-op if there is no active player. */
    void setVolume(float volume) {
        Utils.verifyOnMainThread();
        if (currentPlayer == null) return;
        try {
            currentPlayer.setVolume(volume, volume);
        } catch (Exception ex) {
            GoogleVoiceOverTranslationPatch.logError(() -> "MediaPlayer setVolume failed", ex);
        }
    }

    /** Updates the active MediaPlayer's rate in place. No-op if there is no active player. */
    void setPlaybackRate(float rate) {
        Utils.verifyOnMainThread();
        currentPlaybackRate = rate;
        if (currentPlayer == null || currentPlaybackCompleted) return;
        try {
            if (!currentPlayer.isPlaying()) return;
            if (currentPlaybackFollowsVideo && (VideoInformation.isAtEndOfVideo() || !VideoInformation.isPlayerPlaying())) {
                pause();
                return;
            }
            currentPlayer.setPlaybackParams(new PlaybackParams().setSpeed(rate));
        } catch (Exception ex) {
            GoogleVoiceOverTranslationPatch.logError(() -> "MediaPlayer setPlaybackRate failed", ex);
        }
    }

    /** Stops any in-progress synthesis or playback immediately. */
    void stop() {
        Utils.verifyOnMainThread();
        if (!stopped) {
            Logger.printDebug(() -> "Stopping TTS");
        }
        stopped = true;
        speaking = false;

        // Unblock latch.await() in playMp3() so the thread exits quickly.
        if (playLatch != null) {
            playLatch.countDown();
            playLatch = null;
        }

        if (currentPlayer != null) {
            try {
                currentPlayer.setVolume(0, 0);
                currentPlayer.stop();
            } catch (Exception ex) {
                GoogleVoiceOverTranslationPatch.logError(() -> "MediaPlayer stop failed", ex);
            }
            releaseEnhancerInternal();
            try {
                currentPlayer.release();
            } catch (Exception ex) {
                GoogleVoiceOverTranslationPatch.logError(() -> "MediaPlayer release failed", ex);
            }
            currentPlayer = null;
        }
    }

    /**
     * Releases the active {@link LoudnessEnhancer}. Must be called before releasing the MediaPlayer
     * it was attached to, since the effect is bound to the player's audio session.
     */
    private void releaseEnhancerInternal() {
        if (currentEnhancer == null) return;
        try {
            currentEnhancer.release();
        } catch (Exception ex) {
            Logger.printDebug(() -> "LoudnessEnhancer release failed", ex);
        }
        currentEnhancer = null;
    }

    private byte[] synthesizeEdge(String text, String voice, String lang) throws Exception {
        Utils.verifyOffMainThread();
        long started = System.nanoTime();
        synchronized (synthesisLock) {
            try {
                String timestamp = edgeTimestamp();
                String requestId = uuidHex();
                String ssml = buildSsml(text, voice, lang);

                // Ensure we have a valid connection.
                ensureConnected(started);

                final boolean needsConfig = !configSent;
                if (needsConfig) configSent = true;

                // speech.config only needs to be sent once per connection.
                if (needsConfig) {
                    sendText(persistentOut, "Path: speech.config\r\n"
                            + "Content-Type: application/json; charset=utf-8\r\n"
                            + "X-Timestamp: " + timestamp + "\r\n\r\n"
                            + "{\"context\":{\"synthesis\":{\"audio\":{"
                            + "\"metadataoptions\":{\"sentenceBoundaryEnabled\":\"false\","
                            + "\"wordBoundaryEnabled\":\"false\"},"
                            + "\"outputFormat\":\"" + AUDIO_FORMAT + "\"}}}}");
                }

                sendText(persistentOut, "Path: ssml\r\n"
                        + "X-RequestId: " + requestId + "\r\n"
                        + "X-Timestamp: " + timestamp + "\r\n"
                        + "Content-Type: application/ssml+xml\r\n\r\n" + ssml);

                // Collect audio frames until the server signals turn.end.
                ByteArrayOutputStream audioOut = new ByteArrayOutputStream();
                collectAudio(timedInput(persistentSocket, persistentIn, started), audioOut);
                if (audioOut.size() == 0) throw new IOException("Edge TTS returned no audio");

                byte[] data = audioOut.toByteArray();
                // A partial response poisons every replay of the cached line.
                if (!completeEdgeClip(data)) throw new IOException("Incomplete Edge audio");
                lastActivityMs = System.currentTimeMillis();
                return data;
            } catch (IOException ex) {
                // A reset can arrive after the service accepted the text.
                // Do not submit the same turn again on a fresh connection.
                closeSocket();
                throw ex;
            }
        }
    }

    // A per-read timeout alone can restart at each WebSocket fragment.
    // Keep time for decoding before the renderer gives up its shared clock.
    static int timeoutMs(long elapsedNanos, int limitMs) throws SocketTimeoutException {
        long left = TURN_NANOS - elapsedNanos;
        if (left <= 0) throw new SocketTimeoutException("Edge synthesis deadline");
        return (int) Math.min(limitMs, (left + 999_999) / 1_000_000);
    }

    private static InputStream timedInput(SSLSocket socket, InputStream input, long started) {
        return new FilterInputStream(input) {
            private int previous;

            private void beforeRead() throws IOException {
                int timeout = timeoutMs(System.nanoTime() - started, READ_TIMEOUT_MS);
                if (previous != timeout) {
                    socket.setSoTimeout(timeout);
                    previous = timeout;
                }
            }

            @Override public int read() throws IOException {
                beforeRead();
                return in.read();
            }

            @Override public int read(byte[] buffer, int offset, int length) throws IOException {
                beforeRead();
                return in.read(buffer, offset, length);
            }
        };
    }

    static boolean completeEdgeClip(byte[] data) {
        if (data.length == 0 || data.length % 144 != 0) return false;
        for (int i = 0; i < data.length; i += 144) {
            if ((data[i] & 255) != 255 || (data[i + 1] & 254) != 242
                    || (data[i + 2] & 254) != 100) return false;
        }
        return true;
    }

    private String buildSsml(String text, String voice, String lang) {
        String speakLang = lang != null && !lang.isEmpty() ? lang : localePart(voice);
        return "<speak version='1.0' xmlns='http://www.w3.org/2001/10/synthesis'"
                + " xml:lang='" + speakLang + "'>"
                + "<voice name='" + voice + "'>" + escapeXml(text) + "</voice></speak>";
    }

    /**
     * Opens a new TLS connection and performs the WebSocket upgrade handshake.
     */
    @GuardedBy("synthesisLock")
    private void ensureConnected(long started) throws Exception {
        Utils.verifyOffMainThread();
        if (persistentSocket != null && !persistentSocket.isClosed()) {
            // Proactively close the socket if it has been idle long enough for the
            // server to have dropped it; avoids a "Connection reset" on the first send.
            if (System.currentTimeMillis() - lastActivityMs <= SOCKET_MAX_IDLE_MS) {
                persistentSocket.setSoTimeout(timeoutMs(System.nanoTime() - started, READ_TIMEOUT_MS));
                return;
            }
            closeSocket();
        }

        String path = synthesisPath(System.currentTimeMillis(), uuidHex());
        SSLSocket socket = (SSLSocket) SSLSocketFactory.getDefault().createSocket();
        try {
            socket.connect(new InetSocketAddress(EdgeTtsConfig.HOST, WS_PORT),
                    timeoutMs(System.nanoTime() - started, CONNECT_TIMEOUT_MS));
            socket.setSoTimeout(timeoutMs(System.nanoTime() - started, READ_TIMEOUT_MS));
            socket.startHandshake();
            InputStream in = socket.getInputStream();
            sendHttpUpgrade(socket, path);
            readHttpUpgrade(timedInput(socket, in, started));
            lastActivityMs = System.currentTimeMillis();
            persistentSocket = socket;
            persistentOut    = socket.getOutputStream();
            persistentIn     = in;
            configSent       = false;
        } catch (Exception e) {
            try { socket.close(); } catch (IOException ignored) {}
            throw e;
        }
    }

    /**
     * Closes and nulls the persistent socket. Must be called with synthesisLock held.
     */
    @GuardedBy("synthesisLock")
    private void closeSocket() {
        Utils.verifyOffMainThread();
        if (persistentSocket != null) {
            try { persistentSocket.close(); } catch (Exception ignored) {}
            persistentSocket = null;
            persistentIn     = null;
            persistentOut    = null;
            configSent       = false;
        }
    }

    static String synthesisPath(long nowMs, String connectionId) {
        String token = EdgeTtsConfig.TRUSTED_CLIENT_TOKEN;
        return "/consumer/speech/synthesize/readaloud/edge/v1"
                + "?TrustedClientToken=" + token
                + "&ConnectionId=" + connectionId
                + "&Sec-MS-GEC=" + EdgeTtsV2Token.generate(nowMs, token)
                + "&Sec-MS-GEC-Version=" + EdgeTtsConfig.SEC_MS_GEC_VERSION;
    }

    private void sendHttpUpgrade(SSLSocket socket, String path) throws IOException {
        String key  = Base64.encodeToString(randomBytes(16), Base64.NO_WRAP);
        String req = "GET " + path + " HTTP/1.1\r\n"
                + "Host: " + EdgeTtsConfig.HOST + "\r\n"
                + "Pragma: no-cache\r\n"
                + "Cache-Control: no-cache\r\n"
                + "Upgrade: websocket\r\n"
                + "Connection: Upgrade\r\n"
                + "Sec-WebSocket-Key: " + key + "\r\n"
                + "Sec-WebSocket-Version: 13\r\n"
                + "Origin: chrome-extension://jdiccldimpdaibmpdkjnbmckianbfold\r\n"
                + "Accept-Language: en-US,en;q=0.9\r\n"
                + "User-Agent: " + EdgeTtsConfig.USER_AGENT + "\r\n"
                + "\r\n";
        OutputStream out = socket.getOutputStream();
        out.write(req.getBytes(StandardCharsets.US_ASCII));
        out.flush();
    }

    private void readHttpUpgrade(InputStream in) throws IOException {
        StringBuilder sb = new StringBuilder(1024);
        for (int b; (b = in.read()) != -1; ) {
            sb.append((char) b);
            if (sb.length() > 16_384) throw new IOException("WebSocket upgrade headers too large");
            if (sb.length() >= 4 && "\r\n\r\n".contentEquals(sb.subSequence(sb.length() - 4, sb.length()))) {
                if (!sb.toString().startsWith("HTTP/1.1 101 ")) {
                    throw new IOException("WebSocket upgrade failed: " + sb.substring(0, sb.indexOf("\r\n")));
                }
                return;
            }
        }
        throw new IOException("Connection closed during WebSocket handshake");
    }

    // WebSocket frame encoding - client-to-server frames must be masked per RFC 6455.
    private void sendText(OutputStream out, String text) throws IOException {
        byte[] payload = text.getBytes(StandardCharsets.UTF_8);
        byte[] mask    = randomBytes(4);
        int    len     = payload.length;

        // Frame header: FIN=1, opcode=0x1 (text), MASK=1.
        ByteArrayOutputStream buf = new ByteArrayOutputStream(len + 10);
        buf.write(0x81);
        if (len < 126) {
            buf.write(0x80 | len);
        } else if (len < 65536) {
            buf.write(0x80 | 126);
            buf.write((len >> 8) & 0xFF);
            buf.write(len & 0xFF);
        } else {
            buf.write(0x80 | 127);
            for (int i = 7; i >= 0; i--) buf.write((len >> (8 * i)) & 0xFF);
        }
        buf.write(mask);
        for (int i = 0; i < len; i++) buf.write(payload[i] ^ mask[i % 4]);

        out.write(buf.toByteArray());
        out.flush();
    }

    /**
     * Reads WebSocket frames until a {@code Path:turn.end} text frame or a close frame.
     * Binary frames carry MP3 chunks; the first two bytes are the header length - strip
     * them and append the rest to {@code audioOut}.
     */
    private void collectAudio(InputStream in, ByteArrayOutputStream audioOut) throws IOException {
        ByteArrayOutputStream parts = null;
        int messageType = 0;
        for (int b0, b1; (b0 = in.read()) >= 0 && (b1 = in.read()) >= 0; ) {
            int  opcode     = b0 & 0x0F;
            boolean masked  = (b1 & 0x80) != 0;
            long payloadLen = b1 & 0x7F;

            if (payloadLen == 126) {
                payloadLen = ((long)(in.read() & 0xFF) << 8) | (in.read() & 0xFF);
            } else if (payloadLen == 127) {
                payloadLen = 0;
                for (int i = 0; i < 8; i++) payloadLen = (payloadLen << 8) | (in.read() & 0xFF);
            }

            byte[] maskBytes = null;
            if (masked) {
                maskBytes = new byte[4];
                readFully(in, maskBytes);
            }

            if (payloadLen < 0 || payloadLen > 8L * 1024 * 1024) throw new IOException("WebSocket frame too large");
            byte[] payload = new byte[(int) payloadLen];
            readFully(in, payload);
            if (masked) {
                for (int i = 0; i < payload.length; i++) payload[i] ^= maskBytes[i % 4];
            }

            if (opcode == 0x8) throw new IOException("Edge TTS closed before turn.end");

            // The two-byte header belongs to the complete WebSocket message.
            // A continuation may split that header or the last word of a line.
            if (opcode == 0x9 || opcode == 0xA) continue;
            boolean last = (b0 & 0x80) != 0;
            if (opcode == 0) {
                if (parts == null) throw new IOException("Unexpected Edge continuation");
            } else {
                if (parts != null || (opcode != 1 && opcode != 2)) throw new IOException("Invalid Edge message");
                messageType = opcode;
                if (!last) parts = new ByteArrayOutputStream();
            }
            if (parts != null) {
                if (parts.size() + payload.length > 8 * 1024 * 1024) throw new IOException("Edge message too large");
                parts.write(payload);
                if (!last) continue;
                payload = parts.toByteArray();
                parts = null;
                opcode = messageType;
            }
            if (opcode == 0x1) { // text frame
                if (new String(payload, StandardCharsets.UTF_8).contains("Path:turn.end")) return;
            } else if (opcode == 0x2) {
                if (payload.length < 2) throw new IOException("Missing Edge audio header");
                // First 2 bytes encode the header length; audio data starts after the header.
                int headerLen  = ((payload[0] & 0xFF) << 8) | (payload[1] & 0xFF);
                int audioStart = 2 + headerLen;
                if (audioStart > payload.length) throw new IOException("Truncated Edge audio header");
                if (audioStart < payload.length) {
                    audioOut.write(payload, audioStart, payload.length - audioStart);
                }
            }
        }
        throw new IOException("Edge TTS socket ended before turn.end");
    }

    private void readFully(InputStream in, byte[] buf) throws IOException {
        int off = 0;
        while (off < buf.length) {
            int n = in.read(buf, off, buf.length - off);
            if (n < 0) throw new IOException("Unexpected end of stream");
            off += n;
        }
    }

    private void startPreparedPlayback(float rate, long startTimeMs, boolean followVideo) {
        currentPlaybackCompleted = false;
        currentPlaybackRate = rate;
        currentPlaybackFollowsVideo = followVideo;
        awaitingSeek = startTimeMs > 0;
        if (!awaitingSeek) {
            startPlayer();
            return;
        }
        currentPlayer.setOnSeekCompleteListener(player -> {
            if (currentPlayer != player || !awaitingSeek) return;
            awaitingSeek = false;
            resume();
        });
        currentPlayer.seekTo((int) startTimeMs);
    }

    private void onPlaybackCompleted(MediaPlayer player, CountDownLatch latch) {
        if (currentPlayer == player) {
            // Block resume ticks while the synthesis thread queues player release.
            currentPlaybackCompleted = true;
            pause();
        }
        latch.countDown();
    }

    private void playMp3(byte[] mp3, float volume, float rate, long startTimeMs, long id,
                         boolean followVideo) throws Exception {
        Utils.verifyOffMainThread();
        CountDownLatch latch = new CountDownLatch(1);
        MediaPlayer mp = new MediaPlayer();

        Utils.runOnMainThread(() -> {
            if (stopped || id != playbackId) {
                mp.release();
                latch.countDown(); // Prevent await block
                return;
            }
            playLatch = latch;
            currentPlayer = mp;

            try {
                mp.setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build());
                mp.setVolume(volume, volume);
                // Attach the boost as soon as the session is available so the first frames are not
                // played at native loudness. Failure is non-fatal: the device falls back to 1.0 gain.
                try {
                    LoudnessEnhancer enhancer = new LoudnessEnhancer(mp.getAudioSessionId());
                    enhancer.setTargetGain(TTS_GAIN_MILLIBELS);
                    enhancer.setEnabled(true);
                    currentEnhancer = enhancer;
                } catch (Exception ex) {
                    Logger.printDebug(() -> "LoudnessEnhancer attach failed", ex);
                }
                mp.setDataSource(new MediaDataSource() {
                    @Override
                    public int readAt(long position, byte[] buffer, int offset, int size) {
                        if (position >= mp3.length) return -1;
                        final int pos   = (int) position;
                        final int count = Math.min(size, mp3.length - pos);
                        System.arraycopy(mp3, pos, buffer, offset, count);
                        return count;
                    }

                    @Override
                    public long getSize() {
                        return mp3.length;
                    }

                    @Override
                    public void close() {}
                });
                mp.setOnCompletionListener(m -> onPlaybackCompleted(m, latch));
                mp.setOnErrorListener((m, what, extra) -> {
                    Logger.printDebug(() -> "MediaPlayer error what: " + what + " extra: " + extra);
                    latch.countDown();
                    return true;
                });

                mp.prepare();
                if (stopped || id != playbackId) {
                    latch.countDown();
                    return;
                }
                startPreparedPlayback(rate, startTimeMs, followVideo);
            } catch (Exception ex) {
                Logger.printDebug(() -> "MediaPlayer setup failed", ex);
                latch.countDown();
            }
        });

        // Block until playback finishes or is canceled. A timeout can't bound playback time
        // because the user can pause the video indefinitely.
        latch.await();

        Utils.runOnMainThread(() -> {
            if (playLatch == latch) {
                playLatch = null;
            }
            // Release only if stop() hasn't already done so.
            if (currentPlayer == mp) {
                try {
                    mp.stop();
                } catch (Exception ex) {
                    Logger.printDebug(() -> "MediaPlayer stop failed", ex);
                }
                releaseEnhancerInternal();
                try {
                    mp.release();
                } catch (Exception ex) {
                    Logger.printDebug(() -> "MediaPlayer release failed", ex);
                }
                currentPlayer = null;
            }
        });
    }

    /** Extract locale portion from a voice name, e.g. "uk-UA-OstapNeural" → "uk-UA". */
    private static String localePart(String voice) {
        final int third = voice.indexOf('-', voice.indexOf('-') + 1);
        return third > 0 ? voice.substring(0, third) : "en-US";
    }

    private static String edgeTimestamp() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US);
        sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
        return sdf.format(new Date());
    }

    private static String uuidHex() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    private static byte[] randomBytes(int n) {
        byte[] b = new byte[n];
        new SecureRandom().nextBytes(b);
        return b;
    }

    private static String escapeXml(String text) {
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("'", "&apos;")
                .replace("\"", "&quot;");
    }
}
