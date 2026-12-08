/*
 * Copyright (C) 2026 lavinhoque33
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Licensed under the GNU General Public License v3.0.
 * Modified by lavinhoque33, 2026-11-24.
 * Modified by lavinhoque33, 2026-11-05.
 * Written by lavinhoque33, 2026-10-10.
 * Modified by lavinhoque33, 2026-10-24.
 */

package app.morphe.extension.youtube.patches.general.offline;

import static app.morphe.extension.youtube.patches.general.offline.OfflineStrings.str;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Surface;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.patches.video.PlaybackSpeedValues;
import app.morphe.extension.youtube.settings.*;
import app.morphe.extension.youtube.sponsorblock.objects.SegmentCategory;
import app.morphe.extension.youtube.shared.PlayerType;
import app.morphe.extension.youtube.shared.VideoInformation;
import app.morphe.extension.youtube.whitelist.Whitelist;

/**
 * Process-wide offline player. It outlives the player screen, which only attaches and detaches
 * its surface, so audio keeps playing in the background and with the screen off.
 * <p>
 * All methods must be called on the main thread.
 */
@SuppressLint("NewApi")
public final class OfflinePlayer {
    private static final long SEEK_STEP_MS = 10_000;
    private static final long POSITION_SAVE_INTERVAL_MS = 5_000;
    /** Resume positions this close to the end restart the video instead. */
    private static final long RESUME_END_MARGIN_MS = 5_000;
    private static final float DUCK_VOLUME = 0.2f;

    /** Notified of every state change, on the main thread. */
    interface Listener {
        void onPlayerStateChanged();

        void onPlaybackEnded();
    }

    private static final Handler handler = new Handler(Looper.getMainLooper());
    private static final CopyOnWriteArrayList<Listener> listeners = new CopyOnWriteArrayList<>();

    @Nullable
    private static OfflinePlaybackEngine player;
    @Nullable
    private static MediaSession session;
    @Nullable
    private static OfflineVideo current;
    @Nullable
    private static Bitmap artwork;
    @Nullable
    private static Surface surface;
    private static final List<String> queue = new ArrayList<>();

    private static boolean prepared;
    private static long playerGeneration;
    private static boolean playWhenPrepared;
    private static boolean resumeOnFocusGain;
    private static boolean noisyReceiverRegistered;
    private static float speed = 1.0f;
    @Nullable
    private static OfflinePlaybackOptions.Completion completion;
    private static int videoWidth;
    private static int videoHeight;
    @Nullable
    private static AudioFocusRequest focusRequest;
    private static final Set<OfflineSponsorSegments.Segment> skippedOnce = new HashSet<>();
    private static OfflineSponsorSegments.Segment manualSegment;
    private static long lastSponsorSkip;
    private static final java.util.function.Function<String, String> sponsorBehavior = OfflineSponsorBlock::behavior;

    private static final Runnable sponsorTicker = new Runnable() {
        @Override
        public void run() {
            if (!isPlaying()) return;
            OfflineVideo video = current;
            if (video == null || video.sponsorSegments.isEmpty()) return;
            long position = getPosition();
            boolean valid = SbSettings.sbEnabled.getValue()
                    && OfflineSponsorSegments.durationMatches(video.sponsorDurationMs, getDuration());
            OfflineSponsorSegments.Segment automatic = valid ? OfflineSponsorSegments.at(video.sponsorSegments,
                    video.sponsorCategories, position, true, skippedOnce, sponsorBehavior) : null;
            if (automatic != null && OfflineSponsorSegments.skipTarget(automatic, position,
                    video.sponsorDurationMs, getDuration()) >= 0
                    && OfflineSponsorSegments.canRepeat(SystemClock.elapsedRealtime(), lastSponsorSkip)) {
                skipSponsor(automatic);
            }
            OfflineSponsorSegments.Segment manual = valid ? OfflineSponsorSegments.at(video.sponsorSegments,
                    video.sponsorCategories, getPosition(), false, skippedOnce, sponsorBehavior) : null;
            if (manual != manualSegment) {
                manualSegment = manual;
                notifyListeners();
            }
            handler.removeCallbacks(this);
            handler.postDelayed(this, OfflineSponsorSegments.nextDelay(video.sponsorSegments, getPosition(), speed));
        }
    };

    static String manualSponsorText() {
        if (manualSegment == null || getPosition() < manualSegment.startMs()
                || getPosition() >= manualSegment.endMs()) return "";
        SegmentCategory category = SegmentCategory.byCategoryKey(manualSegment.category());
        return category == null ? "" : category.skipButtonTextMiddle.toString();
    }

    static void skipManualSponsor() {
        if (!manualSponsorText().isEmpty()) skipSponsor(manualSegment);
    }

    private static void skipSponsor(OfflineSponsorSegments.Segment segment) {
        long position = getPosition();
        OfflineVideo video = current;
        if (video == null) return;
        long target = OfflineSponsorSegments.skipTarget(segment, position, video.sponsorDurationMs, getDuration());
        if (target < 0) return;
        skippedOnce.add(segment);
        lastSponsorSkip = SystemClock.elapsedRealtime();
        manualSegment = null;
        seekTo(target);
        SegmentCategory category = SegmentCategory.byCategoryKey(segment.category());
        if (category != null && SbSettings.sbToastOnSkip.getValue()) {
            long duration = getDuration();
            Utils.showToastShort((position < duration / 4 ? category.skippedToastBeginning
                    : position > duration * 3 / 4 ? category.skippedToastEnd : category.skippedToastMiddle).toString());
        }
    }

    private OfflinePlayer() {
    }

    // region public state

    static void addListener(Listener listener) {
        listeners.addIfAbsent(listener);
    }

    static void removeListener(Listener listener) {
        listeners.remove(listener);
    }

    private static void notifyListeners() {
        for (Listener listener : listeners) listener.onPlayerStateChanged();
    }

    static boolean isSessionActive() {
        return current != null && player != null;
    }

    static boolean isPlaying() {
        try {
            return player != null && prepared && player.isPlaying();
        } catch (IllegalStateException ex) {
            return false;
        }
    }

    static boolean isPrepared() {
        return prepared;
    }

    static boolean hasPlaybackEnded() {
        return current != null && completion == OfflinePlaybackOptions.Completion.NEXT_OR_STOP;
    }

    @Nullable
    static OfflineVideo getCurrent() {
        return current;
    }

    /** The thumbnail of the current entry, which the player screen shows for audio. */
    @Nullable
    static Bitmap getArtwork() {
        return artwork;
    }

    static long getPosition() {
        try {
            return player != null && prepared ? player.getPosition() : 0;
        } catch (IllegalStateException ex) {
            return 0;
        }
    }

    static long getDuration() {
        try {
            if (player != null && prepared) {
                long duration = player.getDuration();
                if (duration >= 0) return duration;
            }
        } catch (IllegalStateException ignored) {
        }
        return current != null ? current.lengthMs : 0;
    }

    static float getSpeed() {
        return speed;
    }

    static int getVideoWidth() {
        return videoWidth;
    }

    static int getVideoHeight() {
        return videoHeight;
    }

    static boolean hasPrevious() {
        return current != null && queue.indexOf(current.key()) > 0;
    }

    static boolean hasNext() {
        if (current == null) return false;
        int index = queue.indexOf(current.key());
        return index >= 0 && index < queue.size() - 1;
    }

    // endregion

    // region playback control

    /**
     * Starts playing a video, or keeps playing it if it is already the current one.
     *
     * @param order The entry keys of the library in display order, for previous and next.
     */
    static void play(OfflineVideo video, List<String> order) {
        queue.clear();
        queue.addAll(order);
        if (!queue.contains(video.key())) queue.add(video.key());

        if (current != null && current.key().equals(video.key()) && player != null) {
            if (!isPlayRequested()) resume();
            return;
        }
        open(video, true);
    }

    private static void open(OfflineVideo video, boolean autoPlay) {
        savePosition();
        releasePlayer();
        Context context = Utils.getContext();
        current = video;
        speed = 1f;
        completion = null;
        final float defaultSpeed = OfflinePlaybackOptions.defaultSpeed(app.morphe.extension.shared.settings.SettingValues.floatValue(VideoPlaybackSpeedSettings.defaultPlaybackSpeed),
                !video.channelId.isEmpty() && Whitelist.isChannelWhitelistedPlaybackSpeed(video.channelId));
        skippedOnce.clear();
        manualSegment = null;
        lastSponsorSkip = 0;
        if (!video.audioOnly && OfflineFormats.CODEC_AV1.equals(video.codec)) {
            java.util.regex.Matcher quality = java.util.regex.Pattern.compile("^(\\d+)p(\\d+)?").matcher(video.qualityLabel);
            if (quality.find() && !OfflineFormats.canDecodeAv1(0, Integer.parseInt(quality.group(1)),
                    quality.group(2) != null ? Integer.parseInt(quality.group(2)) : 30, "video/mp4; codecs=\"av01.0.08m.08\"")) {
                Utils.showToastLong(app.morphe.extension.youtube.patches.general.offline.OfflineStrings.str("revanced_offline_av1_unplayable_toast"));
            }
        }
        artwork = video.thumbnailPath.isEmpty() ? null : BitmapFactory.decodeFile(video.thumbnailPath);
        prepared = false;
        playWhenPrepared = autoPlay;
        videoWidth = 0;
        videoHeight = 0;

        final long generation = playerGeneration;
        OfflinePlaybackEngine.Listener listener = new OfflinePlaybackEngine.Listener() {
            @Override
            public void onReady() {
                OfflinePlaybackEngine pcmPlayer = player;
                if (generation != playerGeneration || pcmPlayer == null) return;

                prepared = true;
                long resumePosition = video.lastPositionMs;
                if (resumePosition > 0 && resumePosition < getDuration() - RESUME_END_MARGIN_MS) {
                    pcmPlayer.seekTo(resumePosition);
                }
                if (playWhenPrepared) resume();
                else onStateChanged();
            }

            @Override
            public void onPlayingChanged() {
                if (generation == playerGeneration) onStateChanged();
            }

            @Override
            public void onVideoSizeChanged(int width, int height) {
                if (generation != playerGeneration) return;

                videoWidth = width;
                videoHeight = height;
                notifyListeners();
            }

            @Override
            public void onEnded() {
                if (generation == playerGeneration) onCompletion(video);
            }

            @Override
            public void onError(Exception error) {
                if (generation != playerGeneration) return;

                Logger.printException(() -> "Playback error for " + video.key(), error);
                Utils.showToastShort(str("revanced_offline_playback_error"));
                close();
            }
        };

        try {
            player = createPlaybackEngine(context, video.audioOnly, listener);
            if (defaultSpeed != 1f) applySpeed(player, defaultSpeed);
            player.prepare(Uri.parse(video.contentUri), surface != null && surface.isValid() ? surface : null);
        } catch (Exception ex) {
            Logger.printException(() -> "Could not open " + video.contentUri, ex);
            Utils.showToastShort(app.morphe.extension.youtube.patches.general.offline.OfflineStrings.str("revanced_offline_playback_error"));
            close();
            return;
        }
        ensureSession().setActive(true);
        updateMetadata();
        onStateChanged();
    }

    /** The Downloads patch replaces this body with its concrete engine factory. */
    private static OfflinePlaybackEngine createPlaybackEngine(
            Context context, boolean audioOnly, OfflinePlaybackEngine.Listener listener) {
        return OfflinePcmPlayer.create(context, audioOnly, listener);
    }

    private static void onCompletion(OfflineVideo video) {
        OfflinePlaybackOptions.Completion decision = OfflinePlaybackOptions.completion(
                PlayerButtonsSettings.alwaysRepeat.getValue(), PlayerButtonsSettings.alwaysRepeatPause.getValue());
        completion = decision;
        persistPosition(video, 0);

        Logger.printDebug(() -> "Repeat completion: decision=" + decision + " video=" + video.key());
        switch (decision) {
            case REPLAY -> {
                seekTo(0, false);
                resume();
            }
            case PAUSE_AT_START -> {
                if (player != null) player.pause();
                unregisterNoisyReceiver();
                abandonFocus();
                seekTo(0, false);
            }
            case NEXT_OR_STOP -> {
                if (moveToAdjacent(1)) return;
                if (player != null) player.pause();

                unregisterNoisyReceiver();
                abandonFocus();
                onStateChanged();
                for (Listener listener : listeners) listener.onPlaybackEnded();
            }
        }
    }

    static void resume() {
        OfflinePlaybackEngine pcmPlayer = player;
        if (pcmPlayer == null) return;
        if (!prepared) {
            playWhenPrepared = true;
            return;
        }
        resumeOnFocusGain = false;
        if (!requestFocus()) {
            Logger.printInfo(() -> "Audio focus denied, not resuming");
            return;
        }
        pauseMainPlayer();
        try {
            if (hasPlaybackEnded()) pcmPlayer.seekTo(0);
            pcmPlayer.play();
            completion = null;
        } catch (IllegalStateException ex) {
            Logger.printException(() -> "Could not start playback", ex);
            return;
        }
        registerNoisyReceiver();
        OfflineServiceHooks.startPlaybackForeground();
        // YouTube's own player pauses shortly after losing audio focus, and may take the
        // notification of a shared service instance with it.
        handler.postDelayed(OfflineServiceHooks::ensurePlaybackNotification, 1_000);
        onStateChanged();
    }

    static void pause() {
        resumeOnFocusGain = false;
        pausePlayback(true);
    }

    /**
     * Pauses without giving up the audio focus, so the matching gain resumes playback.
     */
    private static void pauseOnFocusLoss() {
        // A second transient loss must not forget the resume that the first one waits for.
        boolean wasPlaying = isPlayRequested() || resumeOnFocusGain;

        pausePlayback(false);
        resumeOnFocusGain = wasPlaying;
    }

    /**
     * @param abandonFocus whether to give up the focus, letting other apps play.
     *                     Only the transient focus loss keeps it, to resume on the matching gain.
     */
    private static void pausePlayback(boolean abandonFocus) {
        playWhenPrepared = false;
        OfflinePlaybackEngine pcmPlayer = player;
        if (pcmPlayer != null && prepared) {
            try {
                pcmPlayer.pause();
            } catch (IllegalStateException ignored) {
            }
        }
        unregisterNoisyReceiver();
        savePosition();
        if (abandonFocus) abandonFocus();
        onStateChanged();
    }

    static void togglePlayPause() {
        if (isPlayRequested()) pause();
        else resume();
    }

    private static boolean isPlayRequested() {
        return player != null && (prepared ? player.isPlayRequested() : playWhenPrepared);
    }

    static void seekTo(long positionMs) {
        seekTo(positionMs, true);
    }

    private static void seekTo(long positionMs, boolean clearCompletion) {
        OfflinePlaybackEngine pcmPlayer = player;
        if (pcmPlayer == null || !prepared) return;

        long target = Math.max(0, Math.min(positionMs, getDuration()));
        pcmPlayer.seekTo(target);
        if (clearCompletion) completion = null;
        onStateChanged();
    }

    static void seekBy(long deltaMs) {
        seekTo(getPosition() + deltaMs);
    }

    static void seekForward() {
        seekBy(SEEK_STEP_MS);
    }

    static void seekBackward() {
        seekBy(-SEEK_STEP_MS);
    }

    /** Applies an explicit choice. The caller commits once per selection or completed gesture. */
    static boolean setSpeed(float newSpeed) {
        OfflinePlaybackEngine pcmPlayer = player;
        if (pcmPlayer == null || !prepared || newSpeed == speed) return false;
        if (!applySpeed(pcmPlayer, newSpeed)) return false;

        onStateChanged();
        return true;
    }

    private static final Runnable rememberedSpeedToast = () -> {
        if (VideoPlaybackSpeedSettings.rememberPlaybackSpeedLastSelected.getValue()
                && VideoPlaybackSpeedSettings.rememberPlaybackSpeedLastSelectedToast.getValue()) {
            String rate = app.morphe.extension.shared.settings.SettingValues.floatValue(VideoPlaybackSpeedSettings.defaultPlaybackSpeed) + "x";
            Utils.showToastShort(str("revanced_remember_playback_speed_toast", rate));
        }
    };

    static void rememberSpeed() {
        if (!OfflinePlaybackOptions.shouldRememberSpeed(
                VideoPlaybackSpeedSettings.rememberPlaybackSpeedLastSelected.getValue(), app.morphe.extension.shared.settings.SettingValues.floatValue(VideoPlaybackSpeedSettings.defaultPlaybackSpeed), speed)) {
            return;
        }

        VideoPlaybackSpeedSettings.defaultPlaybackSpeed.setValue(String.valueOf(speed));
        if (VideoPlaybackSpeedSettings.rememberPlaybackSpeedLastSelectedToast.getValue()) {
            handler.removeCallbacks(rememberedSpeedToast);
            handler.postDelayed(rememberedSpeedToast, 500);
        }
    }

    private static boolean applySpeed(OfflinePlaybackEngine pcmPlayer, float requested) {
        try {
            if (!PlaybackSpeedValues.isPlayable(requested)) throw new IllegalArgumentException("Invalid speed");

            pcmPlayer.setSpeed(requested);
            float applied = pcmPlayer.getSpeed();
            if (applied != requested) {
                pcmPlayer.setSpeed(speed);
                throw new IllegalStateException("Playback engine reported " + applied);
            }
            speed = applied;
            return true;
        } catch (RuntimeException ex) {
            Logger.printInfo(() -> "Offline playback could not set speed to " + requested, ex);
            Utils.showToastShort(str("revanced_offline_player_speed_unsupported", requested + "x"));
            return false;
        }
    }

    /** Moves through the library order. With a direction of -1 a played-in video restarts first. */
    static void skip(int direction) {
        if (current == null) return;
        if (direction < 0 && getPosition() > 3000) {
            seekTo(0);
            return;
        }
        moveToAdjacent(direction);
    }

    private static boolean moveToAdjacent(int direction) {
        if (current == null) return false;
        int index = queue.indexOf(current.key()) + direction;
        while (index >= 0 && index < queue.size()) {
            OfflineVideo next = OfflineIndex.get(queue.get(index));
            if (next != null) {
                open(next, true);
                return true;
            }
            index += direction;
        }
        return false;
    }

    /** Ends the session: stops playback, the notification and the foreground service. */
    static void close() {
        Logger.printInfo(() -> "Closing offline playback");
        savePosition();
        releasePlayer();
        current = null;
        artwork = null;
        abandonFocus();
        if (session != null) {
            session.setActive(false);
            session.release();
            session = null;
        }
        OfflineServiceHooks.stopPlaybackForeground();
        notifyListeners();
    }

    /** Ends the session if it plays the given entry, which is about to be deleted. */
    static void closeIfPlaying(String key) {
        if (current != null && current.key().equals(key)) close();
    }

    private static void releasePlayer() {
        OfflinePlaybackEngine pcmPlayer = player;
        player = null;
        playerGeneration++;
        prepared = false;
        unregisterNoisyReceiver();
        handler.removeCallbacks(positionSaver);
        handler.removeCallbacks(sponsorTicker);
        manualSegment = null;
        if (pcmPlayer != null) pcmPlayer.release();
    }

    // endregion

    // region main player coordination

    /**
     * Injection point, called before the main player applies a play-when-ready value.
     * <p>
     * YouTube's player is built without audio focus handling, so the app never receives a focus
     * loss when a video starts and the focus listener above cannot stop the overlap. The two
     * directions are therefore explicit: this hook pauses the offline player when the main player
     * starts, and {@link #resume()} pauses the main player.
     *
     * @return the given value unchanged, the main player keeps its own state.
     */
    @app.reseam.runtime.Export
    public static boolean onMainPlayerPlayWhenReady(Object player, boolean playing) {
        // setPlayWhenReady can run off the main thread, and everything here is main thread only.
        if (playing && VideoInformation.isCurrentPlayer(player)) {
            Utils.runOnMainThreadNowOrLater(() -> pauseForMainPlayer(player));
        }
        return playing;
    }

    private static void pauseForMainPlayer(Object player) {
        if (!VideoInformation.isCurrentPlayer(player) || !isPlayRequested() || isQuietPlayback()) return;

        Logger.printInfo(() -> "Main player started, pausing offline playback");
        pause();
    }

    /** Pauses the main player, which otherwise plays over the offline track. */
    private static void pauseMainPlayer() {
        if (!VideoInformation.isPlayerPlaying() || isQuietPlayback()) return;

        Logger.printInfo(() -> "Offline playback started, pausing the main player");
        VideoInformation.setPlayerPlaying(false);
    }

    /**
     * Feed previews have no sound, so they do not stop the offline track. Shorts do play sound and take
     * audio focus themselves, which pauses the offline track like any other video.
     */
    private static boolean isQuietPlayback() {
        return PlayerType.getCurrent() == PlayerType.INLINE_MINIMAL;
    }

    // endregion

    // region surface

    static void attachSurface(@Nullable Surface newSurface) {
        surface = newSurface;
        OfflinePlaybackEngine pcmPlayer = player;
        if (pcmPlayer == null) return;
        try {
            pcmPlayer.setSurface(newSurface);
        } catch (Exception ex) {
            Logger.printDebug(() -> "Could not attach the surface", ex);
        }
    }

    /** Detaches only if the given surface is still the attached one. */
    static void detachSurface(@Nullable Surface oldSurface) {
        if (oldSurface != null && oldSurface != surface) return;
        attachSurface(null);
    }

    // endregion

    // region position

    private static final Runnable positionSaver = new Runnable() {
        @Override
        public void run() {
            savePosition();
            OfflineServiceHooks.ensurePlaybackNotification();
            if (isPlaying()) handler.postDelayed(this, POSITION_SAVE_INTERVAL_MS);
        }
    };

    private static void savePosition() {
        OfflineVideo video = current;
        if (video == null || player == null || !prepared || completion != null) return;
        persistPosition(video, getPosition());
    }

    private static void persistPosition(OfflineVideo video, long positionMs) {
        video.lastPositionMs = positionMs;
        Utils.runOnBackgroundThread(() -> OfflineIndex.saveUpdatedPosition(video));
    }

    // endregion

    // region audio focus and noisy

    private static final AudioManager.OnAudioFocusChangeListener focusListener = change -> {
        OfflinePlaybackEngine pcmPlayer = player;
        switch (change) {
            case AudioManager.AUDIOFOCUS_LOSS -> {
                // Another player, for example YouTube's own, took over for good.
                Logger.printInfo(() -> "Audio focus lost, pausing offline playback");
                pause();
            }
            case AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> pauseOnFocusLoss();
            case AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                if (pcmPlayer != null) pcmPlayer.setVolume(DUCK_VOLUME);
            }
            case AudioManager.AUDIOFOCUS_GAIN -> {
                if (pcmPlayer != null) pcmPlayer.setVolume(1f);
                if (resumeOnFocusGain) {
                    resumeOnFocusGain = false;
                    resume();
                }
            }
            default -> {
            }
        }
    };

    private static boolean requestFocus() {
        AudioManager audio = (AudioManager) Utils.getContext().getSystemService(Context.AUDIO_SERVICE);
        if (audio == null) return true;
        if (focusRequest == null) {
            focusRequest = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                            .build())
                    .setOnAudioFocusChangeListener(focusListener, handler)
                    .setWillPauseWhenDucked(false)
                    .build();
        }
        return audio.requestAudioFocus(focusRequest) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
    }

    private static void abandonFocus() {
        // Null out the request first: a listener callback dispatched by the framework must not
        // abandon twice and re-enter itself.
        AudioFocusRequest request = focusRequest;
        focusRequest = null;
        if (request == null) return;

        AudioManager audio = (AudioManager) Utils.getContext().getSystemService(Context.AUDIO_SERVICE);
        if (audio != null) audio.abandonAudioFocusRequest(request);
    }

    private static final BroadcastReceiver noisyReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (AudioManager.ACTION_AUDIO_BECOMING_NOISY.equals(intent.getAction())) {
                Logger.printInfo(() -> "Audio becoming noisy, pausing offline playback");
                pause();
            }
        }
    };

    private static void registerNoisyReceiver() {
        if (noisyReceiverRegistered) return;
        IntentFilter filter = new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY);
        Context context = Utils.getContext();
        if (Build.VERSION.SDK_INT >= 33) {
            context.registerReceiver(noisyReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            context.registerReceiver(noisyReceiver, filter);
        }
        noisyReceiverRegistered = true;
    }

    private static void unregisterNoisyReceiver() {
        if (!noisyReceiverRegistered) return;
        noisyReceiverRegistered = false;
        try {
            Utils.getContext().unregisterReceiver(noisyReceiver);
        } catch (Exception ignored) {
        }
    }

    // endregion

    // region media session and notification

    private static MediaSession ensureSession() {
        if (session != null) return session;
        MediaSession mediaSession = new MediaSession(Utils.getContext(), "RVXOfflinePlayer");
        mediaSession.setCallback(new MediaSession.Callback() {
            @Override
            public void onPlay() {
                resume();
            }

            @Override
            public void onPause() {
                pause();
            }

            @Override
            public void onStop() {
                close();
            }

            @Override
            public void onSkipToNext() {
                skip(1);
            }

            @Override
            public void onSkipToPrevious() {
                skip(-1);
            }

            @Override
            public void onSeekTo(long position) {
                seekTo(position);
            }

            @Override
            public void onFastForward() {
                seekForward();
            }

            @Override
            public void onRewind() {
                seekBackward();
            }
        }, handler);
        session = mediaSession;
        return mediaSession;
    }

    private static void updateMetadata() {
        OfflineVideo video = current;
        if (video == null || session == null) return;
        MediaMetadata.Builder metadata = new MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, video.title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, video.author)
                .putString(MediaMetadata.METADATA_KEY_MEDIA_ID, video.videoId)
                .putLong(MediaMetadata.METADATA_KEY_DURATION, getDuration());
        if (artwork != null) metadata.putBitmap(MediaMetadata.METADATA_KEY_ART, artwork);
        session.setMetadata(metadata.build());
    }

    private static void updatePlaybackState() {
        if (session == null) return;
        final boolean playing = isPlaying();
        long actions = PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE | PlaybackState.ACTION_PLAY_PAUSE
                | PlaybackState.ACTION_SEEK_TO | PlaybackState.ACTION_STOP
                | PlaybackState.ACTION_FAST_FORWARD | PlaybackState.ACTION_REWIND
                | PlaybackState.ACTION_SKIP_TO_PREVIOUS;
        if (hasNext()) actions |= PlaybackState.ACTION_SKIP_TO_NEXT;
        int state;
        if (playing) state = PlaybackState.STATE_PLAYING;
        else if (!prepared || isPlayRequested()) state = PlaybackState.STATE_BUFFERING;
        else state = PlaybackState.STATE_PAUSED;
        session.setPlaybackState(new PlaybackState.Builder()
                .setActions(actions)
                .setState(state, getPosition(), playing ? speed : 0f)
                .build());
    }

    @Nullable
    static Notification buildNotification(Context context) {
        OfflineVideo video = current;
        if (video == null || player == null) return null;
        return OfflineNotifications.buildPlayback(context, ensureSession().getSessionToken(),
                video.title, video.author, artwork, isPlaying());
    }

    private static void onStateChanged() {
        updateMetadata();
        updatePlaybackState();
        handler.removeCallbacks(positionSaver);
        if (isPlaying()) handler.postDelayed(positionSaver, POSITION_SAVE_INTERVAL_MS);
        handler.removeCallbacks(sponsorTicker);
        if (isPlaying()) handler.post(sponsorTicker);
        OfflineServiceHooks.updatePlaybackNotification();
        notifyListeners();
    }

    // endregion
}
