/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 * - COOLak (https://github.com/COOLak)
 * - Jav1x (https://github.com/Jav1x)
 * - sashade8-ship-it (https://github.com/sashade8-ship-it)
 * - kondratjev (https://github.com/kondratjev)
 *
 * Licensed under the GNU General Public License v3.0.
 *
 * ------------------------------------------------------------------------
 * GPLv3 Section 7 – Additional Terms & Attribution Requirements
 * ------------------------------------------------------------------------
 *
 * This file contains substantial original work by the author(s) listed above.
 *
 * In accordance with Section 7 of the GNU General Public License v3.0,
 * the following additional terms apply to this file:
 *
 * 1. Source Credit Preservation (Section 7(b)): This specific copyright notice
 *    and the list of original authors above must be preserved in any copy
 *    or derivative work. You may add your own copyright notice below it,
 *    but you may not remove the original one.
 *
 * 2. Origin & Modification Marking (Section 7(c)): Modified versions must be
 *    clearly marked as such (e.g., by adding a "Modified by" line or a new
 *    copyright notice) and must not be misrepresented as the original work.
 *
 * 3. Version Control Attribution (Section 7(b)): Any ports or substantial
 *    modifications must retain historical authorship credit in version control
 *    systems (e.g., Git), listing original author(s) appropriately and
 *    modifiers as committers or co-authors.
 *
 * 4. User Interface Attribution (Section 7(b)): Any works containing or
 *    derived from this material must maintain a visible credit or
 *    acknowledgment to the original author(s) within the application's
 *    user interface (e.g., in an "About" or "Credits" section).
 */

package app.morphe.extension.youtube.patches.voiceovertranslation;

import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;
import app.reseam.runtime.Export;

import app.morphe.extension.youtube.settings.VoiceOverTranslationYandexSettings;
import app.morphe.extension.shared.requests.Requester;
import app.morphe.extension.shared.settings.SettingValues;
import static app.morphe.extension.shared.utils.Utils.showToastShort;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaDataSource;
import android.media.MediaPlayer;
import android.media.PlaybackParams;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.shared.RootView;
import app.morphe.extension.youtube.shared.VideoInformation;
import app.morphe.extension.youtube.shared.VideoState;

@SuppressWarnings("unused")
public class VoiceOverTranslationPatch {

    private static final String TAG = "VOT";

    private static final long PAUSE_DETECTION_TIMEOUT_MS = 1500;
    private static final long PROXY_PREPARE_TIMEOUT_MS = 15000;
    private static final String PROXY_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/145.0.0.0 Safari/537.36";
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());

    private static final AtomicReference<MediaPlayer> mediaPlayer = new AtomicReference<>(null);
    private static final AtomicBoolean isTranslating = new AtomicBoolean(false);
    private static final AtomicLong translationRequestGeneration = new AtomicLong();
    private static final AtomicReference<String> currentTranslatedVideoId = new AtomicReference<>("");
    /** Request generation of the sole automatic recovery attempt for this translation session. */
    private static long playbackRecoveryRequestId = -1L;
    /** Player whose delayed seek is allowed to start speech, guarded by request generation. */
    private static MediaPlayer pendingSeekStartPlayer;
    private static long pendingVideoMs, pendingSampleMs;
    private static volatile long translationWaitStartedAtMs = 0L;
    private static volatile long translationWaitDurationMs = 0L;
    private static volatile boolean isPaused = false;
    private static volatile boolean shortsPlaybackPaused = false;
    private static float lastAppliedPlaybackSpeed = 1.0f;
    private static volatile long lastVideoTimeMs = -1;
    private static long lastAudioTimeMs = -1;
    private static int syncGeneration;
    private static long lastCorrectionMs = -1;
    // Position reads are asynchronous. Do not chase individual decoder frames or UI jitter.
    private static final long SYNC_SAMPLE_JITTER_MS = 100;
    private static final long SYNC_RETRY_INTERVAL_MS = 3000;
    private static final long USER_SEEK_JUMP_MS = 3000;

    private static final Runnable pauseCheckRunnable = () -> {
        if (RootView.isShortsActive()) {
            shortsPlaybackPaused = true;
        }
        if (!isPaused) {
            pauseAudio();
        }
    };

    private static Runnable proxyPrepareTimeoutRunnable = () -> {};
    private static Runnable onTranslationStateChangeCallback;

    public static void setOnTranslationStateChangeCallback(Runnable r) {
        onTranslationStateChangeCallback = r;
    }

    private static void notifyTranslationStateChanged() {
        if (onTranslationStateChangeCallback != null) {
            mainHandler.post(onTranslationStateChangeCallback);
        }
    }

    private static volatile String tempProxyFile = null;
    private static VotCbrAudio directSource;

    private static volatile String pendingVideoId = "";
    private static volatile String pendingVideoTitle = "";
    private static volatile long pendingVideoLength = 0L;
    private static volatile boolean pendingIsLive = false;
    private static final AtomicBoolean listenersInitialized = new AtomicBoolean();

    @Export
    public static void initialize() {
        if (!listenersInitialized.compareAndSet(false, true)) return;
        VideoState.addOnPlayingListener(() -> mainHandler.post(() -> {
            TranslationPlaybackController.enforcePause();
            if (RootView.isShortsActive()) return;
            if (!shouldPlayTranslationAudio()) return;
            resumeAudio(-1);
        }));
        VideoState.addOnNotPlayingListener(() -> mainHandler.post(() -> {
            if (RootView.isShortsActive()) return;
            mainHandler.removeCallbacks(pauseCheckRunnable);
            pauseAudio();
        }));
        VideoInformation.addOnPlaybackSpeedChangeListener(() -> mainHandler.post(() -> {
            if (!shouldPlayTranslationAudio()) return;
            MediaPlayer p = mediaPlayer.get();
            if (p != null && p.isPlaying()) applyPlaybackSpeedToPlayer(p);
        }));
    }

    @Export
    public static void newVideoStarted(
            String channelId, String channelName,
            String videoId, String videoTitle,
            long videoLength, boolean isLive
    ) {
        String newId = videoId != null ? videoId : "";
        // The translated ID stays empty during audio preparation. Repeated metadata for
        // the same video must keep that source alive so its callback can release the pause.
        if (!newId.equals(pendingVideoId)) {
            invalidateTranslationRequest(false);
        }
        if (!VoiceOverTranslationYandexSettings.votEnabled.getValue()) {
            TranslationPlaybackController.metadataLoaded(newId);
            return;
        }
        if (RootView.isShortsActive() && !newId.equals(pendingVideoId)) {
            shortsPlaybackPaused = false;
        }
        pendingVideoId = newId;
        pendingVideoTitle = videoTitle != null ? videoTitle : "";
        pendingVideoLength = videoLength;
        pendingIsLive = isLive;
        TranslationPlaybackController.metadataLoaded(newId);
    }

    static boolean startAutomaticTranslation(String videoId) {
        // The visible ID hook can precede the metadata needed to build a Yandex request.
        if (!videoId.equals(pendingVideoId)) return false;
        if (VoiceOverTranslationYandexSettings.votEnabled.getValue() && !isTranslationActive() && !isTranslationRequestInProgress()) {
            startTranslation();
        }
        return true;
    }

    static void suspendTranslation() {
        invalidateTranslationRequest(false);
    }

    /**
     * @return true only while the stream is actually ongoing. Finished livestreams keep the
     * live flag but report their VOD length, so they remain translatable.
     */
    private static boolean isOngoingLive() {
        return pendingIsLive && pendingVideoLength <= 0;
    }

    public static void toggleTranslation() {
        if (!VoiceOverTranslationYandexSettings.votEnabled.getValue()) return;
        if (isTranslationRequested()) {
            invalidateTranslationRequest(true);
            showToastShort(YouTubeSettingsStrings.INSTANCE.getRevancedVotStopped());
            return;
        }

        startTranslation();
    }

    public static boolean isTranslationRequested() {
        return isTranslationActive() || isTranslationRequestInProgress()
                || TranslationPlaybackController.isWaiting(TranslationPlaybackState.YANDEX, pendingVideoId);
    }

    private static void startTranslation() {
        if (isOngoingLive()) {
            TranslationPlaybackController.cancelAndResume(TranslationPlaybackState.YANDEX, pendingVideoId);
            showToastShort(YouTubeSettingsStrings.INSTANCE.getRevancedVotUnavailableLive());
            return;
        }
        if (pendingVideoLength > 4 * 60 * 60 * 1000L) {
            TranslationPlaybackController.cancelAndResume(TranslationPlaybackState.YANDEX, pendingVideoId);
            showToastShort(YouTubeSettingsStrings.INSTANCE.getRevancedVotUnavailableTooLong());
            return;
        }
        String sourceLang = VoiceOverTranslationYandexSettings.votSourceLanguage.getValue();
        String targetLang = VoiceOverTranslationYandexSettings.votTargetLanguage.getValue();
        if (!sourceLang.isEmpty() && !"auto".equalsIgnoreCase(sourceLang) && sourceLang.equals(targetLang)) {
            TranslationPlaybackController.cancelAndResume(TranslationPlaybackState.YANDEX, pendingVideoId);
            showToastShort(YouTubeSettingsStrings.INSTANCE.getRevancedVotUnavailableSameLanguage());
            return;
        }
        if (pendingVideoId == null || pendingVideoId.isEmpty()) return;

        final String videoId = pendingVideoId;
        final String videoTitle = pendingVideoTitle;
        final double durationSeconds = pendingVideoLength / 1000.0;
        playbackRecoveryRequestId = -1L;
        if (!startTranslationRequest(videoId, videoTitle, sourceLang, targetLang, durationSeconds, true)) return;
        showToastShort(YouTubeSettingsStrings.INSTANCE.getRevancedVotStarted());
    }

    @Export
    public static void onShortsPlaybackStarted() {
        mainHandler.post(() -> {
            if (!RootView.isShortsActive()) return;
            TranslationPlaybackController.enforcePause();
            shortsPlaybackPaused = false;
            mainHandler.removeCallbacks(pauseCheckRunnable);
            resumeAudio(-1);
        });
    }

    @Export
    public static void onShortsPlaybackPaused() {
        mainHandler.post(() -> {
            if (!RootView.isShortsActive()) return;
            shortsPlaybackPaused = true;
            mainHandler.removeCallbacks(pauseCheckRunnable);
            pauseAudio();
        });
    }

    private static volatile YandexSpeech speech;

    static boolean mixingSpeech() {
        return TranslationMixer.active(speech);
    }

    private static void updateMix() {
        TranslationMixer.volume(speech,
                SettingValues.intValue(VoiceOverTranslationYandexSettings.votOriginalAudioVolume) / 100f,
                SettingValues.intValue(VoiceOverTranslationYandexSettings.votTranslationVolume) / 100f);
    }

    private static void startMix(long requestId, String videoId, YandexSpeech audio, Runnable fallback) {
        speech = audio.until(VideoInformation::getVideoLength);
        currentTranslatedVideoId.set(videoId);
        TranslationMixer.start(audio, videoId,
                SettingValues.intValue(VoiceOverTranslationYandexSettings.votOriginalAudioVolume) / 100f,
                SettingValues.intValue(VoiceOverTranslationYandexSettings.votTranslationVolume) / 100f,
                () -> {
                    if (speech != audio || !isCurrentTranslationRequest(requestId, videoId)) return;
                    speech = null;
                    fallback.run();
                });
        refreshOriginalAudioVolume();
        notifyTranslationStateChanged();
        resumeVideoAfterTranslationReady(videoId, requestId);
    }

    public static boolean isTranslationActive() {
        if (mixingSpeech()) return true;
        MediaPlayer mp = mediaPlayer.get();
        if (mp == null) return false;
        return currentTranslatedVideoId.get() != null && !currentTranslatedVideoId.get().isEmpty();
    }

    public static boolean isTranslationRequestInProgress() {
        return isTranslating.get();
    }

    public static String getTranslationRequestStatusText() {
        if (!isTranslationRequestInProgress()) return "";
        int remainingSeconds = getTranslationRequestRemainingSeconds();
        return remainingSeconds > 0
                ? formatRemainingSeconds(remainingSeconds)
                : YouTubeSettingsStrings.INSTANCE.getRevancedVotStreamWaitingStatus();
    }

    /**
     * Returns the exact whole-second countdown from the first positive server estimate.
     * A negative value means that no estimate is available or that it has expired.
     */
    public static int getTranslationRequestRemainingSeconds() {
        long remainingMs = getTranslationRequestRemainingMs();
        return remainingMs > 0L ? (int) ((remainingMs + 999L) / 1000L) : -1;
    }

    /**
     * Returns the fraction of the original server estimate that is still remaining.
     * A negative value means that no estimate is available or that it has expired, so the UI
     * should use an indeterminate indicator while the request continues to be polled.
     */
    public static float getTranslationRequestProgressFraction() {
        long waitDuration = translationWaitDurationMs;
        long remainingMs = getTranslationRequestRemainingMs();
        if (waitDuration <= 0L || remainingMs <= 0L) return -1.0f;
        return Math.max(0.0f, Math.min(1.0f, remainingMs / (float) waitDuration));
    }

    /**
     * Uses one monotonic deadline for both the seconds label and the circular progress.
     * The API's remainingTime field is expressed in seconds; it is never treated as minutes.
     */
    private static long getTranslationRequestRemainingMs() {
        if (!isTranslationRequestInProgress()) return -1L;
        long waitStartedAt = translationWaitStartedAtMs;
        long waitDuration = translationWaitDurationMs;
        if (waitStartedAt <= 0L || waitDuration <= 0L) return -1L;

        long remainingMs = waitDuration - (SystemClock.elapsedRealtime() - waitStartedAt);
        if (remainingMs <= 0L) return -1L;
        return remainingMs;
    }

    private static synchronized void setTranslationRequestWaiting(
            long requestId, String videoId, int seconds
    ) {
        if (!isCurrentTranslationRequestGeneration(requestId, videoId)
                || seconds <= 0 || translationWaitDurationMs > 0L) return;

        long durationMs = seconds * 1000L;
        translationWaitStartedAtMs = SystemClock.elapsedRealtime();
        translationWaitDurationMs = durationMs;
    }

    private static synchronized void clearTranslationRequestProgress() {
        translationWaitDurationMs = 0L;
        translationWaitStartedAtMs = 0L;
    }

    private static void clearPausedVideoState() {
        TranslationPlaybackController.failed(TranslationPlaybackState.YANDEX, pendingVideoId);
    }

    private static void invalidateTranslationRequest(boolean resume) {
        translationRequestGeneration.incrementAndGet();
        isTranslating.set(false);
        clearTranslationRequestProgress();
        stopAudioPlayback();
        if (resume) TranslationPlaybackController.cancelAndResume(TranslationPlaybackState.YANDEX, pendingVideoId);
        else clearPausedVideoState();
    }

    private static boolean isCurrentTranslationRequest(long requestId, String videoId) {
        return isCurrentTranslationRequestGeneration(requestId, videoId)
                && videoId.equals(VideoInformation.getVideoId());
    }

    /**
     * Checks request ownership without depending on the player hook's transient video-ID state.
     * Translation responses are already gated by this generation before their UI state is read.
     */
    private static boolean isCurrentTranslationRequestGeneration(long requestId, String videoId) {
        return requestId != 0L
                && requestId == translationRequestGeneration.get()
                && videoId != null
                && !videoId.isEmpty()
                && videoId.equals(pendingVideoId);
    }

    private static void pauseVideoForTranslation(String videoId, long requestId) {
        if (isCurrentTranslationRequest(requestId, videoId)) {
            TranslationPlaybackController.select(TranslationPlaybackState.YANDEX, videoId);
        }
    }

    private static boolean resumeVideoAfterTranslationReady(String videoId, long requestId) {
        return isCurrentTranslationRequest(requestId, videoId)
                && TranslationPlaybackController.ready(TranslationPlaybackState.YANDEX, videoId);
    }

    @SuppressWarnings("SameParameterValue")
    private static boolean startTranslationRequest(
            String videoId, String videoTitle,
            String sourceLang, String targetLang,
            double durationSeconds, boolean pauseVideo
    ) {
        if (!isTranslating.compareAndSet(false, true)) return false;
        long requestId = translationRequestGeneration.incrementAndGet();
        clearTranslationRequestProgress();
        notifyTranslationStateChanged();
        if (pauseVideo) pauseVideoForTranslation(videoId, requestId);
        Utils.runOnBackgroundThread(() -> requestTranslation(
                videoId, videoTitle,
                sourceLang, targetLang,
                durationSeconds, requestId, new VotAudioUploadState()
        ));
        return true;
    }

    /**
     * Re-applies the current player volume so VOT original-audio multiplier takes effect immediately
     * without reloading the video.
     */
    public static void refreshOriginalAudioVolumeIfActive() {
        if (mixingSpeech()) updateMix();
        if (!VoiceOverTranslationYandexSettings.votEnabled.getValue()) return;
        if (!isTranslationActive()) return;
        refreshOriginalAudioVolume();
    }

    /**
     * Forces the player to re-apply volume so AudioTrack.setVolume hook runs immediately.
     */
    public static void refreshOriginalAudioVolume() {
        if (VotOriginalVolumePatch.applyCurrentMultiplierNow()) return;

        // Fallback path if no AudioTrack has been captured yet.
        float currentVolume = VideoInformation.getPlayerVolume();
        if (Float.isNaN(currentVolume)) currentVolume = 1.0f;
        if (currentVolume < 0f) currentVolume = 0f;
        if (currentVolume > 1f) currentVolume = 1f;
        float nudgedVolume = currentVolume >= 0.99f
                ? Math.max(0f, currentVolume - 0.01f)
                : Math.min(1f, currentVolume + 0.01f);
        VideoInformation.setPlayerVolume(nudgedVolume);
        VideoInformation.setPlayerVolume(currentVolume);
    }

    /**
     * Stops current translation and restarts it (e.g. when audio proxy setting changes).
     * No-op if translation is not active.
     */
    public static void restartTranslationIfActive() {
        if (!VoiceOverTranslationYandexSettings.votEnabled.getValue()) return;
        if (!isTranslationActive()) return;
        String videoId = currentTranslatedVideoId.get();
        if (videoId == null || videoId.isEmpty()) return;
        if (isOngoingLive()) return;
        if (pendingVideoLength > 4 * 60 * 60 * 1000L) return;
        String sourceLang = VoiceOverTranslationYandexSettings.votSourceLanguage.getValue();
        String targetLang = VoiceOverTranslationYandexSettings.votTargetLanguage.getValue();
        if (!sourceLang.isEmpty() && !"auto".equalsIgnoreCase(sourceLang) && sourceLang.equals(targetLang)) return;

        invalidateTranslationRequest(false);
        playbackRecoveryRequestId = -1L;
        double durationSeconds = pendingVideoLength / 1000.0;
        startTranslationRequest(videoId, pendingVideoTitle, sourceLang, targetLang, durationSeconds, true);
    }

    @Export
    public static void setVideoTime(long videoTimeMillis) {
        // This hook is installed for both providers, including Google-only sessions.
        TranslationMixer.onProgress(videoTimeMillis);
        if (!VoiceOverTranslationYandexSettings.votEnabled.getValue()) return;
        MediaPlayer mp = mediaPlayer.get();
        if (mp == null) return;
        final int generation = syncGeneration;
        final long sampledAt = SystemClock.elapsedRealtime();
        if (mp == pendingSeekStartPlayer && videoTimeMillis >= 0) {
            pendingVideoMs = videoTimeMillis;
            pendingSampleMs = sampledAt;
        }
        if (isPaused && mp != pendingSeekStartPlayer) {
            // The fallback waits for the backend to settle. Its sample is
            // already that much older when the network seek begins.
            mainHandler.postDelayed(() -> {
                if (generation != syncGeneration || mediaPlayer.get() != mp) return;
                long age = SystemClock.elapsedRealtime() - sampledAt;
                if (age >= PAUSE_DETECTION_TIMEOUT_MS) return;
                float speed = VideoInformation.getPlaybackSpeed();
                resumeAudio(videoTimeMillis < 0 ? -1
                        : videoTimeMillis + Math.round(age * (speed > 0 ? speed : 1)));
            }, 80);
        }
        mainHandler.removeCallbacks(pauseCheckRunnable);
        mainHandler.postDelayed(pauseCheckRunnable, PAUSE_DETECTION_TIMEOUT_MS);
        if (!mp.isPlaying()) return;
        final long time = videoTimeMillis;
        mainHandler.post(() -> {
            MediaPlayer p = mediaPlayer.get();
            if (p != mp || generation != syncGeneration) return;
            if (!shouldPlayTranslationAudio()) {
                pauseAudio();
                return;
            }
            if (!p.isPlaying()) return;
            applyPlaybackSpeedToPlayer(p);
            try {
                long now = SystemClock.elapsedRealtime();
                if (time < 0 || now - sampledAt > SYNC_SAMPLE_JITTER_MS) return;
                long audio = p.getCurrentPosition();
                long prevVideo = lastVideoTimeMs;
                long prevAudio = lastAudioTimeMs;
                lastVideoTimeMs = time;
                lastAudioTimeMs = audio;
                boolean jumped = prevVideo >= 0
                        && (time < prevVideo - 500 || time > prevVideo + USER_SEEK_JUMP_MS);
                if (!jumped) {
                    // A seek can complete seconds before the first decoded audio reaches the
                    // renderer. Re-seeking a frozen stream only restarts buffering. Confirm
                    // the same signed error on two samples and wait for both clocks to move.
                    if (prevAudio < 0 || audio <= prevAudio || time <= prevVideo) return;
                    long drift = time - audio;
                    long previousDrift = prevVideo - prevAudio;
                    boolean late = drift > SYNC_SAMPLE_JITTER_MS && previousDrift > SYNC_SAMPLE_JITTER_MS;
                    boolean early = drift < -SYNC_SAMPLE_JITTER_MS && previousDrift < -SYNC_SAMPLE_JITTER_MS;
                    if (!late && !early) return;
                    if (lastCorrectionMs >= 0 && now - lastCorrectionMs < SYNC_RETRY_INTERVAL_MS) return;
                }
                int duration = p.getDuration();
                if (duration > 0 && time >= duration) return;
                // A correction may queue behind an in-flight read even
                // when its target is already in the previous window.
                if (directSource != null && (jumped || directSource.isLoading())) {
                    p.pause();
                    startPlaybackAfterSeek(p, time, translationRequestGeneration.get(), currentTranslatedVideoId.get());
                    return;
                }
                lastAudioTimeMs = -1;
                lastCorrectionMs = now;
                p.seekTo((int) time);
            } catch (IllegalStateException ignored) { }
        });
    }

    /**
     * Formats an API ETA without converting seconds to minutes, so a received value of 120 is
     * shown as 120 sec and matches the countdown shown beside the progress ring.
     */
    static String formatRemainingSeconds(int seconds) {
        return YouTubeSettingsStrings.INSTANCE.revancedVotTimeSec(Math.max(1, seconds));
    }

    private static void translationFailed(long requestId, String videoId, String message) {
        // A queued failure must not cancel a later retry of the same video.
        if (!isCurrentTranslationRequestGeneration(requestId, videoId)) return;
        invalidateTranslationRequest(true);
        showToastShort(message);
    }

    /**
     * Recreates a failed audio session once through the same request path as a manual restart.
     * Native playback is intentionally left alone and the existing request spinner remains visible.
     */
    private static void handleAudioPlaybackError(long requestId, String videoId, String fallbackUrl) {
        if (!isCurrentTranslationRequest(requestId, videoId)) return;
        stopAudioPlayback();
        if (fallbackUrl != null && !fallbackUrl.isEmpty()) {
            startAudioPlayback(requestId, videoId, fallbackUrl, null);
            return;
        }
        if (playbackRecoveryRequestId == requestId) {
            translationFailed(requestId, videoId, YouTubeSettingsStrings.INSTANCE.getRevancedVotPlaybackError());
            return;
        }

        String sourceLang = VoiceOverTranslationYandexSettings.votSourceLanguage.getValue();
        String targetLang = VoiceOverTranslationYandexSettings.votTargetLanguage.getValue();
        double durationSeconds = pendingVideoLength / 1000.0;
        VotApiClient.invalidateTranslationCacheEntry("https://youtu.be/" + videoId, sourceLang, targetLang);
        if (startTranslationRequest(
                videoId, pendingVideoTitle, sourceLang, targetLang, durationSeconds, false)) {
            playbackRecoveryRequestId = translationRequestGeneration.get();
            Logger.printDebug(() -> "VOT audio playback failed; retrying once");
        } else {
            translationFailed(requestId, videoId, YouTubeSettingsStrings.INSTANCE.getRevancedVotPlaybackError());
        }
    }

    private static void requestTranslation(
            String videoId, String videoTitle,
            String sourceLang, String targetLang,
            double durationSeconds, long requestId, VotAudioUploadState audioUploadState
    ) {
        try {
            if (!isCurrentTranslationRequest(requestId, videoId)) return;
            String youtubeUrl = "https://youtu.be/" + videoId;
            VotApiClient.TranslationResult result = VotApiClient.requestTranslation(
                    youtubeUrl, durationSeconds, sourceLang, targetLang, videoTitle);
            if (!isCurrentTranslationRequest(requestId, videoId)) return;
            if (result == null) {
                Utils.runOnMainThread(() -> translationFailed(requestId, videoId, YouTubeSettingsStrings.INSTANCE.getRevancedVotPlaybackError()));
                return;
            }
            switch (result.status()) {
                case VotApiClient.STATUS_FINISHED:
                case VotApiClient.STATUS_PART_CONTENT:
                    if (result.audioUrl() != null && !result.audioUrl().isEmpty()) {
                        String directUrl = result.audioUrl();
                        String url = directUrl;
                        String fallback = null;
                        if (VoiceOverTranslationYandexSettings.votAudioProxyEnabled.getValue()) {
                            url = VotApiClient.toProxyAudioUrl(directUrl);
                            fallback = directUrl;
                        }
                        final String urlFinal = url;
                        final String fallbackFinal = fallback;
                        Utils.runOnMainThread(() -> startAudioPlayback(requestId, videoId, urlFinal, fallbackFinal));
                    } else {
                        Utils.runOnMainThread(() -> translationFailed(requestId, videoId, YouTubeSettingsStrings.INSTANCE.getRevancedVotPlaybackError()));
                    }
                    break;
                case VotApiClient.STATUS_WAITING:
                case VotApiClient.STATUS_LONG_WAITING:
                    int waitTime = result.remainingTime();
                    setTranslationRequestWaiting(requestId, videoId, waitTime);
                    if (waitTime > 0) {
                        Utils.runOnMainThread(() -> showToastShort(YouTubeSettingsStrings.INSTANCE.revancedVotStreamWaiting(formatRemainingSeconds(waitTime))));
                    } else {
                        Utils.runOnMainThread(() -> showToastShort(YouTubeSettingsStrings.INSTANCE.getRevancedVotStreamWaitingStatus()));
                    }
                    pollTranslation(requestId, videoId, videoTitle, youtubeUrl, durationSeconds,
                            sourceLang, targetLang, waitTime > 0 ? waitTime : 5, audioUploadState);
                    break;
                case VotApiClient.STATUS_AUDIO_REQUESTED:
                    int audioWaitTime = result.remainingTime();
                    setTranslationRequestWaiting(requestId, videoId, audioWaitTime);
                    if (audioWaitTime > 0) {
                        Utils.runOnMainThread(() -> showToastShort(YouTubeSettingsStrings.INSTANCE.revancedVotStreamWaiting(formatRemainingSeconds(audioWaitTime))));
                    } else {
                        Utils.runOnMainThread(() -> showToastShort(YouTubeSettingsStrings.INSTANCE.getRevancedVotStreamWaitingStatus()));
                    }
                    handleAudioRequested(requestId, videoId, youtubeUrl, result.translationId(),
                            durationSeconds, sourceLang, targetLang, videoTitle,
                            audioWaitTime > 0 ? audioWaitTime : 10, audioUploadState);
                    break;
                case VotApiClient.STATUS_SESSION_REQUIRED:
                    Utils.runOnMainThread(() -> translationFailed(requestId, videoId, YouTubeSettingsStrings.INSTANCE.getRevancedVotAuthRequired()));
                    break;
                case VotApiClient.STATUS_FAILED:
                default:
                    if (VoiceOverTranslationYandexSettings.votUseLiveVoices.getValue() && VotApiClient.isLivelyVoiceUnavailableError(result.message())) {
                        VoiceOverTranslationYandexSettings.votUseLiveVoices.setValue(false);
                        Utils.runOnMainThread(() -> showToastShort(YouTubeSettingsStrings.INSTANCE.getRevancedVotLiveVoicesUnavailable()));
                        requestTranslation(videoId, videoTitle, sourceLang, targetLang, durationSeconds, requestId, audioUploadState);
                        return;
                    }
                    Utils.runOnMainThread(() -> translationFailed(requestId, videoId, YouTubeSettingsStrings.INSTANCE.getRevancedVotPlaybackError()));
                    break;
            }
        } catch (Exception e) {
            Logger.printException(() -> "requestTranslation failed", e);
            Utils.runOnMainThread(() -> translationFailed(requestId, videoId, YouTubeSettingsStrings.INSTANCE.getRevancedVotPlaybackError()));
        } finally {
            if (requestId == translationRequestGeneration.get()) {
                clearTranslationRequestProgress();
                isTranslating.set(false);
            }
        }
    }

    private static void pollTranslation(
            long requestId, String videoId, String videoTitle,
            String url, double duration,
            String sourceLang, String targetLang,
            int waitSeconds, VotAudioUploadState audioUploadState
    ) {
        VotApiClient.TranslationResult result = VotApiClient.pollUntilReady(
                url, duration, sourceLang, targetLang, videoTitle,
                waitSeconds,
                false,
                new VotApiClient.PollHandler() {
                    @Override
                    public boolean isCancelled() {
                        return !isCurrentTranslationRequest(requestId, videoId);
                    }

                    @Override
                    public void onAudioReady(VotApiClient.TranslationResult res) {
                        String directUrl = res.audioUrl();
                        String audioUrl = directUrl;
                        String fallback = null;
                        if (VoiceOverTranslationYandexSettings.votAudioProxyEnabled.getValue()) {
                            audioUrl = VotApiClient.toProxyAudioUrl(directUrl);
                            fallback = directUrl;
                        }
                        final String audioUrlFinal = audioUrl;
                        final String fallbackFinal = fallback;
                        Utils.runOnMainThread(() -> startAudioPlayback(requestId, videoId, audioUrlFinal, fallbackFinal));
                    }

                    @Override
                    public void onAudioRequested(String videoUrl, String translationId) {
                        if (isCurrentTranslationRequest(requestId, videoId)) {
                            sendAudioRequestedAudio(audioUploadState, videoId, videoUrl, translationId);
                        }
                    }

                    @Override
                    public boolean onFailed(VotApiClient.TranslationResult failedResult) {
                        if (!isCurrentTranslationRequest(requestId, videoId)) return false;
                        if (VoiceOverTranslationYandexSettings.votUseLiveVoices.getValue()
                                && VotApiClient.isLivelyVoiceUnavailableError(failedResult.message())) {
                            VoiceOverTranslationYandexSettings.votUseLiveVoices.setValue(false);
                            Utils.runOnMainThread(() -> showToastShort(YouTubeSettingsStrings.INSTANCE.getRevancedVotLiveVoicesUnavailable()));
                            return true;
                        }
                        Utils.runOnMainThread(() -> translationFailed(requestId, videoId, YouTubeSettingsStrings.INSTANCE.getRevancedVotPlaybackError()));
                        return false;
                    }

                    @Override
                    public void onSessionRequired() {
                        if (isCurrentTranslationRequest(requestId, videoId)) {
                            Utils.runOnMainThread(() -> translationFailed(requestId, videoId, YouTubeSettingsStrings.INSTANCE.getRevancedVotAuthRequired()));
                        }
                    }

                    @Override
                    public void onWaiting(int wait, boolean isFirstWait) {
                        // This only fills in an estimate when the initial response did not
                        // provide one. A later estimate can never refill or shorten the
                        // original countdown.
                        setTranslationRequestWaiting(requestId, videoId, wait);
                        // The server's later remainingTime values control polling cadence only.
                        // Keeping the first estimate prevents the visible progress from jumping
                        // from the original ETA to a shorter countdown on the first poll.
                    }
                }
        );
        if (result == null && isCurrentTranslationRequest(requestId, videoId)) {
            Utils.runOnMainThread(() -> translationFailed(requestId, videoId, YouTubeSettingsStrings.INSTANCE.getRevancedVotStreamNotReady()));
        }
    }

    private static void handleAudioRequested(
            long requestId, String videoId, String url, String translationId,
            double duration, String sourceLang, String targetLang,
            String videoTitle, int waitSeconds, VotAudioUploadState audioUploadState
    ) {
        try {
            if (!isCurrentTranslationRequest(requestId, videoId)) return;
            sendAudioRequestedAudio(audioUploadState, videoId, url, translationId);
            if (isCurrentTranslationRequest(requestId, videoId)) {
                pollTranslation(requestId, videoId, videoTitle, url, duration, sourceLang, targetLang, waitSeconds, audioUploadState);
            }
        } catch (Exception e) {
            Logger.printException(() -> "handleAudioRequested failed", e);
            if (isCurrentTranslationRequest(requestId, videoId)) {
                Utils.runOnMainThread(() -> translationFailed(requestId, videoId, YouTubeSettingsStrings.INSTANCE.getRevancedVotPlaybackError()));
            }
        }
    }

    private static void sendAudioRequestedAudio(
            VotAudioUploadState state, String videoId, String url, String translationId
    ) {
        state.handle(url, translationId,
                () -> VotAudioDownloader.downloadAndSend(videoId, url, translationId),
                () -> VotApiClient.sendFailedAudio(url),
                () -> VotApiClient.sendEmptyAudio(url, translationId,
                        VoiceOverTranslationYandexSettings.votUseLiveVoices.getValue() ? VoiceOverTranslationYandexSettings.votOauthToken.getValue() : null));
    }

    /** Injection point: retain source audio from this exact video's native player response. */
    @Export
    public static void cacheAudioSources(Object streamingData, Object videoDetails) {
        if (!VoiceOverTranslationYandexSettings.votEnabled.getValue()) return;
        try {
            if (streamingData instanceof com.google.protobuf.MessageLite stream
                    && videoDetails instanceof com.google.protobuf.MessageLite details) {
                VotAudioSourceCache.put(stream.toByteArray(), details.toByteArray());
                var data = app.morphe.extension.shared.innertube.utils.PlayerResponseOuterClass.StreamingData.parseFrom(stream.toByteArray());
                var id = app.morphe.extension.shared.innertube.utils.PlayerResponseOuterClass.VideoDetails.parseFrom(details.toByteArray()).getVideoId();
                Logger.printDebug(() -> "VOT native source: video=" + id + ", formats=" + data.getAdaptiveFormatsCount()
                        + ", cached=" + VotAudioSourceCache.get(id).size() + ", sabr=" + !data.getServerAbrStreamingUrl().isEmpty());
            } else {
                Logger.printDebug(() -> "VOT native source: unavailable protobuf objects");
            }
        } catch (Exception e) {
            Logger.printDebug(() -> "VOT could not cache native audio formats", e);
        }
    }

    @SuppressWarnings("ResultOfMethodCallIgnored")
    private static void startAudioPlayback(long requestId, String videoId, String audioUrl, String fallbackUrl) {
        if (!isCurrentTranslationRequest(requestId, videoId)) return;
        stopAudioPlayback();
        mainHandler.removeCallbacks(proxyPrepareTimeoutRunnable);
        if (audioUrl.contains("/audio-proxy/")) {
            Context ctx = RootView.getContext();
            if (ctx == null) {
                if (fallbackUrl != null && !fallbackUrl.isEmpty()) {
                    startAudioPlayback(requestId, videoId, fallbackUrl, null);
                } else {
                    translationFailed(requestId, videoId, YouTubeSettingsStrings.INSTANCE.getRevancedVotPlaybackError());
                }
                return;
            }
            final Context ctxFinal = ctx;
            Utils.runOnBackgroundThread(() -> {
                String localPath = fetchProxyAudioToTemp(audioUrl, ctxFinal);
                VotCbrAudio.Layout layout = localPath == null ? VotCbrAudio.Layout.UNKNOWN : proxyAudioLayout(localPath);
                Utils.runOnMainThread(() -> {
                    if (!isCurrentTranslationRequest(requestId, videoId)) {
                        if (localPath != null) new File(localPath).delete();
                        return;
                    }
                    if (localPath != null) {
                        startAudioPlaybackFromFile(requestId, videoId, localPath, layout);
                    } else if (fallbackUrl != null && !fallbackUrl.isEmpty()) {
                        startAudioPlayback(requestId, videoId, fallbackUrl, null);
                    } else {
                        translationFailed(requestId, videoId, YouTubeSettingsStrings.INSTANCE.getRevancedVotPlaybackError());
                    }
                });
            });
            return;
        }
        // Probe the same resource we will play. Keep the first range for prepareAsync.
        VotCbrAudio source = new VotCbrAudio(() -> Requester.openHttpConnection(audioUrl));
        directSource = source;
        Utils.runOnBackgroundThread(() -> {
            boolean supported;
            try {
                supported = source.prepare();
            } catch (IOException | RuntimeException ignored) {
                supported = false;
            }
            final boolean useSource = supported;
            Utils.runOnMainThread(() -> {
                if (directSource != source || !isCurrentTranslationRequest(requestId, videoId)) {
                    source.close();
                    if (directSource == source) directSource = null;
                    return;
                }
                if (!useSource) {
                    source.close();
                    directSource = null;
                }
                if (useSource) {
                    startMix(requestId, videoId, new YandexSpeech(source::readFrames, source.size(), source.layout()),
                            () -> startAudioPlaybackDirect(requestId, videoId, audioUrl, fallbackUrl, source));
                } else {
                    startAudioPlaybackDirect(requestId, videoId, audioUrl, fallbackUrl, directSource);
                }
            });
        });
    }

    private static VotCbrAudio.Layout proxyAudioLayout(String path) {
        try {
            return VotCbrAudio.parse(new File(path));
        } catch (IOException ignored) {
            return VotCbrAudio.Layout.UNKNOWN;
        }
    }

    private static String fetchProxyAudioToTemp(String proxyUrl, Context ctx) {
        String urlToFetch = proxyUrl;
        int maxRedirects = 5;
        for (int redirect = 0; redirect < maxRedirects; redirect++) {
            HttpURLConnection conn = null;
            FileOutputStream fos = null;
            try {
                URL url = URI.create(urlToFetch).toURL();
                conn = Requester.openHttpConnection(url);
                conn.setRequestMethod("GET");
                conn.setRequestProperty("Range", "bytes=0-");
                conn.setRequestProperty("User-Agent", PROXY_USER_AGENT);
                conn.setRequestProperty("Accept", "*/*");
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(60000);
                conn.setInstanceFollowRedirects(false);
                conn.connect();
                int code = conn.getResponseCode();
                if (code == 301 || code == 302 || code == 307 || code == 308) {
                    String location = conn.getHeaderField("Location");
                    conn.disconnect();
                    if (location != null && !location.isEmpty()) {
                        urlToFetch = location.startsWith("http") ? location : url.getProtocol() + "://" + url.getHost() + location;
                        continue;
                    }
                    return null;
                }
                if (code != 200 && code != 206) return null;
                File cacheDir = ctx.getCacheDir();
                File tempFile = File.createTempFile("vot_proxy_", ".mp3", cacheDir);
                long totalBytes = 0;
                try (InputStream is = conn.getInputStream()) {
                    fos = new FileOutputStream(tempFile);
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = is.read(buf)) > 0) {
                        fos.write(buf, 0, n);
                        totalBytes += n;
                    }
                }
                try {
                    fos.close();
                } catch (IOException ignored) {}
                final long bytes = totalBytes;
                if (bytes < 1000) {
                    boolean deleted = tempFile.delete();
                    if (!deleted) {
                        Logger.printDebug(() -> "VOT temp proxy file could not be deleted: " + tempFile.getAbsolutePath());
                    }
                    return null;
                }
                return tempFile.getAbsolutePath();
            } catch (Exception e) {
                Logger.printException(() -> "VOT proxy fetch failed", e);
                return null;
            } finally {
                if (fos != null) {
                    try { fos.close(); } catch (IOException ignored) { }
                }
                if (conn != null) conn.disconnect();
            }
        }
        return null;
    }

    private static void startAudioPlaybackFromFile(long requestId, String videoId, String filePath,
                                                    VotCbrAudio.Layout layout) {
        int offset = layout.offset;
        if (!isCurrentTranslationRequest(requestId, videoId)) return;
        stopAudioPlayback();
        tempProxyFile = filePath;
        if (offset > 0) {
            YandexSpeech audio = new YandexSpeech((position, bytes, start, count) -> {
                try (java.io.RandomAccessFile file = new java.io.RandomAccessFile(filePath, "r")) {
                    file.seek(offset + position);
                    return file.read(bytes, start, count);
                }
            }, new File(filePath).length() - offset, layout);
            startMix(requestId, videoId, audio, () -> playProxyFile(requestId, videoId, filePath, offset));
            return;
        }
        playProxyFile(requestId, videoId, filePath, offset);
    }

    private static void playProxyFile(long requestId, String videoId, String filePath, int offset) {
        MediaPlayer mp = new MediaPlayer();
        try {
            mp.setAudioAttributes(
                    new AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .build());
            if (offset == 0) {
                mp.setDataSource(filePath);
            } else {
                try (FileInputStream file = new FileInputStream(filePath)) {
                    mp.setDataSource(file.getFD(), offset, file.getChannel().size() - offset);
                }
            }
            mp.setOnPreparedListener(player -> Utils.runOnMainThread(() -> {
                if (!isCurrentTranslationRequest(requestId, videoId) || mediaPlayer.get() != mp) {
                    if (mediaPlayer.get() == mp) stopAudioPlayback();
                    return;
                }
                float vol = SettingValues.intValue(VoiceOverTranslationYandexSettings.votTranslationVolume) / 100.0f;
                player.setVolume(vol, vol);
                long videoTime = VideoInformation.getVideoTime();
                resumeVideoAfterTranslationReady(videoId, requestId);
                if (shouldPlayTranslationAudio()) {
                    if (videoTime > 0) {
                        startPlaybackAfterSeek(player, videoTime, requestId, videoId);
                    } else {
                        applyPlaybackSpeedToPlayer(player);
                        player.start();
                        isPaused = false;
                    }
                } else {
                    if (videoTime > 0) player.seekTo((int) videoTime);
                    isPaused = true;
                }
            }));
            mp.setOnErrorListener((p, what, extra) -> {
                Logger.printDebug(() -> "VOT MediaPlayer error: what=" + what + " extra=" + extra);
                Utils.runOnMainThread(() -> {
                    if (mediaPlayer.get() != p) return;
                    handleAudioPlaybackError(requestId, videoId, null);
                });
                return true;
            });
            mp.setOnCompletionListener(VoiceOverTranslationPatch::onAudioCompleted);
            mediaPlayer.set(mp);
            currentTranslatedVideoId.set(videoId != null ? videoId : "");
            refreshOriginalAudioVolume();
            notifyTranslationStateChanged();
            mp.prepareAsync();
        } catch (IOException | RuntimeException e) {
            if (mediaPlayer.get() == mp) stopAudioPlayback();
            else mp.release();
            Logger.printException(() -> "startAudioPlaybackFromFile failed", e);
            deleteTempProxyFile();
            if (isCurrentTranslationRequest(requestId, videoId)) {
                translationFailed(requestId, videoId, YouTubeSettingsStrings.INSTANCE.getRevancedVotPlaybackError());
            }
        }
    }

    private static void deleteTempProxyFile() {
        String path = tempProxyFile;
        tempProxyFile = null;
        if (path != null) {
            try {
                File file = new File(path);
                boolean deleted = file.delete();
                if (!deleted) {
                    Logger.printDebug(() -> "VOT temp proxy file could not be deleted: " + file.getAbsolutePath());
                }
            } catch (Exception ignored) { }
        }
    }

    private static void onAudioCompleted(MediaPlayer player) {
        if (mediaPlayer.get() != player) return;
        // A speed update racing with completion can implicitly restart MediaPlayer.
        pauseAudio();
        isPaused = true;
        deleteTempProxyFile();
    }

    private static void startAudioPlaybackDirect(long requestId, String videoId, String audioUrl,
                                                 String fallbackUrl, VotCbrAudio source) {
        if (!isCurrentTranslationRequest(requestId, videoId)) return;
        MediaPlayer mp = new MediaPlayer();
        try {
            mp.setAudioAttributes(
                    new AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .build());
            if (source == null) {
                mp.setDataSource(audioUrl);
            } else {
                mp.setDataSource(new MediaDataSource() {
                    @Override
                    public int readAt(long position, byte[] buffer, int offset, int size) throws IOException {
                        return source.readAt(position, buffer, offset, size);
                    }

                    @Override
                    public long getSize() {
                        return source.size();
                    }

                    @Override
                    public void close() {
                        source.close();
                    }
                });
            }
            mp.setOnCompletionListener(VoiceOverTranslationPatch::onAudioCompleted);
            final String fallback = fallbackUrl;
            mp.setOnPreparedListener(player -> Utils.runOnMainThread(() -> {
                if (!isCurrentTranslationRequest(requestId, videoId) || mediaPlayer.get() != mp) {
                    if (mediaPlayer.get() == mp) stopAudioPlayback();
                    return;
                }
                mainHandler.removeCallbacks(proxyPrepareTimeoutRunnable);
                float vol = SettingValues.intValue(VoiceOverTranslationYandexSettings.votTranslationVolume) / 100.0f;
                player.setVolume(vol, vol);
                long videoTime = VideoInformation.getVideoTime();
                resumeVideoAfterTranslationReady(videoId, requestId);
                if (shouldPlayTranslationAudio()) {
                    if (videoTime > 0) {
                        startPlaybackAfterSeek(player, videoTime, requestId, videoId);
                    } else {
                        applyPlaybackSpeedToPlayer(player);
                        player.start();
                        isPaused = false;
                    }
                } else {
                    if (videoTime > 0) player.seekTo((int) videoTime);
                    isPaused = true;
                }
            }));
            mp.setOnErrorListener((p, what, extra) -> {
                Logger.printDebug(() -> "VOT MediaPlayer error: what=" + what + " extra=" + extra);
                Utils.runOnMainThread(() -> {
                    if (mediaPlayer.get() != p) return;
                    handleAudioPlaybackError(requestId, videoId, fallback);
                });
                return true;
            });
            mediaPlayer.set(mp);
            currentTranslatedVideoId.set(videoId != null ? videoId : "");
            refreshOriginalAudioVolume();
            notifyTranslationStateChanged();
            if (fallback != null && !fallback.isEmpty()) {
                proxyPrepareTimeoutRunnable = () -> {
                    MediaPlayer p = mediaPlayer.get();
                    if (isCurrentTranslationRequest(requestId, videoId)
                            && p != null && p == mp && !p.isPlaying()) {
                        Logger.printDebug(() -> "VOT proxy prepare timeout, retrying direct");
                        Utils.runOnMainThread(() -> {
                            if (!isCurrentTranslationRequest(requestId, videoId) || mediaPlayer.get() != mp) return;
                            stopAudioPlayback();
                            startAudioPlayback(requestId, videoId, fallback, null);
                        });
                    }
                };
                mainHandler.postDelayed(proxyPrepareTimeoutRunnable, PROXY_PREPARE_TIMEOUT_MS);
            }
            mp.prepareAsync();
        } catch (IOException | RuntimeException e) {
            if (mediaPlayer.get() == mp) stopAudioPlayback();
            else mp.release();
            Logger.printException(() -> "startAudioPlayback failed for videoId: " + videoId, e);
            Utils.runOnMainThread(() -> {
                if (!isCurrentTranslationRequest(requestId, videoId)) return;
                if (fallbackUrl != null && !fallbackUrl.isEmpty()) {
                    startAudioPlayback(requestId, videoId, fallbackUrl, null);
                } else {
                    translationFailed(requestId, videoId, YouTubeSettingsStrings.INSTANCE.getRevancedVotPlaybackError());
                }
            });
        }
    }

    /** Starts speech only after the requested seek has completed on this same player. */
    private static void startPlaybackAfterSeek(
            MediaPlayer mp, long position, long requestId, String videoId) {
        if (mp == null || pendingSeekStartPlayer == mp) return;
        resetAudioSync(position);
        pendingSeekStartPlayer = mp;
        isPaused = true;
        seekBeforeStart(mp, position, requestId, videoId, directSource);
    }

    private static void seekBeforeStart(MediaPlayer mp, long position, long requestId,
                                        String videoId, VotCbrAudio source) {
        final int generation = syncGeneration;
        final int loads = source == null ? 0 : source.rangeLoads();
        pendingVideoMs = position;
        pendingSampleMs = SystemClock.elapsedRealtime();
        // Seek completion runs on the main thread, as do pause and replacement.
        mp.setOnSeekCompleteListener(player -> {
            if (generation != syncGeneration || pendingSeekStartPlayer != player || mediaPlayer.get() != player) return;
            pendingSeekStartPlayer = null;
            if (!isCurrentTranslationRequest(requestId, videoId) || !shouldPlayTranslationAudio()) return;

            // A cold range can take most of a second. Never start its stale first
            // frame and wait for the periodic drift detector to notice. Re-anchor
            // once inside the newly cached data, before speed changes can start audio.
            if (source != null && source.rangeLoads() != loads) {
                float speed = VideoInformation.getPlaybackSpeed();
                if (!(speed > 0)) speed = 1;
                long elapsed = SystemClock.elapsedRealtime() - pendingSampleMs;
                long target = pendingVideoMs + Math.round(elapsed * speed);
                int duration = player.getDuration();
                if (duration > 0 && target >= duration) return;
                if (target != position) {
                    resetAudioSync(target);
                    pendingSeekStartPlayer = player;
                    seekBeforeStart(player, target, requestId, videoId, null);
                    return;
                }
            }
            applyPlaybackSpeedToPlayer(player);
            player.start();
            isPaused = false;
        });
        try {
            mp.seekTo((int) position);
        } catch (Exception ignored) {
            if (pendingSeekStartPlayer == mp) pendingSeekStartPlayer = null;
        }
    }

    private static void resetAudioSync(long position) {
        syncGeneration++;
        lastVideoTimeMs = position;
        lastAudioTimeMs = -1;
        lastCorrectionMs = -1;
    }

    private static void cancelPendingSeekStart() {
        resetAudioSync(-1);
        pendingSeekStartPlayer = null;
    }

    public static void stopAudioPlayback() {
        cancelPendingSeekStart();
        VotCbrAudio source = directSource;
        directSource = null;
        if (source != null) source.close();
        mainHandler.removeCallbacks(pauseCheckRunnable);
        mainHandler.removeCallbacks(proxyPrepareTimeoutRunnable);
        boolean wasActive = isTranslationActive();
        TranslationMixer.stop(speech);
        speech = null;
        deleteTempProxyFile();
        MediaPlayer mp = mediaPlayer.getAndSet(null);
        if (mp != null) {
            try {
                if (mp.isPlaying()) mp.stop();
                mp.release();
            } catch (Exception ignored) { }
        }
        currentTranslatedVideoId.set("");
        notifyTranslationStateChanged();
        isPaused = false;
        lastAppliedPlaybackSpeed = 1.0f;
        if (wasActive) refreshOriginalAudioVolume();
    }

    public static void pauseAudio() {
        cancelPendingSeekStart();
        MediaPlayer mp = mediaPlayer.get();
        if (mp != null) {
            try {
                if (mp.isPlaying()) {
                    mp.pause();
                    isPaused = true;
                }
            } catch (Exception ignored) { }
        }
    }

    public static void resumeAudio(long videoTimeMillis) {
        if (!shouldPlayTranslationAudio()) return;
        MediaPlayer mp = mediaPlayer.get();
        if (mp == null || !isPaused) return;
        try {
            long position = videoTimeMillis >= 0 ? videoTimeMillis : VideoInformation.getVideoTime();
            if (position < 0 || position >= mp.getDuration()) return;
            long requestId = translationRequestGeneration.get();
            String videoId = currentTranslatedVideoId.get();
            startPlaybackAfterSeek(mp, position, requestId, videoId);
        } catch (Exception ignored) { }
    }

    private static boolean shouldPlayTranslationAudio() {
        if (RootView.isShortsActive()) {
            return !shortsPlaybackPaused;
        }
        return !VideoInformation.isAtEndOfVideo() && VideoInformation.isPlayerPlaying();
    }

    /**
     * Applies the current VOT_TRANSLATION_VOLUME setting to the MediaPlayer if translation is playing.
     * Call this when the user changes the volume in the bottom sheet.
     */
    public static void applyVolumeToCurrentPlayer() {
        if (mixingSpeech()) updateMix();
        MediaPlayer mp = mediaPlayer.get();
        if (mp == null) return;
        float vol = SettingValues.intValue(VoiceOverTranslationYandexSettings.votTranslationVolume) / 100.0f;
        try {
            mp.setVolume(vol, vol);
        } catch (Exception ignored) { }
    }

    private static void applyPlaybackSpeedToPlayer(MediaPlayer mp) {
        if (mp == null) return;
        float speed = VideoInformation.getPlaybackSpeedFromPlayer();
        if (speed > 0f) {
            VideoInformation.setPlaybackSpeed(speed);
        } else {
            speed = VideoInformation.getPlaybackSpeed();
        }
        if (speed <= 0f) speed = 1.0f;
        if (speed < 0.25f) speed = 0.25f;
        if (speed > 2.5f) speed = 2.5f;
        // Nonzero playback parameters also start a completed MediaPlayer from zero.
        if (speed == lastAppliedPlaybackSpeed) return;
        try {
            PlaybackParams params = new PlaybackParams();
            params.setSpeed(speed);
            mp.setPlaybackParams(params);
            lastAppliedPlaybackSpeed = speed;
        } catch (Exception ignored) { }
    }
}
