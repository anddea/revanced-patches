/*
 * Copyright (C) 2024-2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 * - inotia00 (https://github.com/inotia00)
 *
 * Licensed under the GNU General Public License v3.0.
 * Modified by lavinhoque33, 2026-10-13.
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

package app.morphe.extension.youtube.patches.video;

import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;
import app.reseam.runtime.ToggleValue;
import app.reseam.runtime.TextValue;
import app.morphe.extension.shared.settings.SettingValues;
import app.reseam.runtime.Export;

import app.morphe.extension.youtube.settings.VideoQualitySettings;
import app.morphe.extension.youtube.settings.VideoPlaybackSpeedSettings;
import app.morphe.extension.youtube.shared.PlayerType;
import static app.morphe.extension.youtube.shared.RootView.isShortsActive;

import androidx.annotation.GuardedBy;
import androidx.annotation.NonNull;

import org.apache.commons.lang3.BooleanUtils;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import app.morphe.extension.shared.innertube.utils.AuthUtils;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.patches.utils.PatchStatus;
import app.morphe.extension.youtube.patches.video.requests.MusicRequest;
import app.morphe.extension.youtube.shared.VideoInformation;
import app.morphe.extension.youtube.whitelist.Whitelist;

@SuppressWarnings("unused")
public class PlaybackSpeedPatch {
    private static final TextValue DEFAULT_PLAYBACK_SPEED =
            VideoPlaybackSpeedSettings.defaultPlaybackSpeed;
    private static final TextValue DEFAULT_PLAYBACK_SPEED_SHORTS =
            VideoPlaybackSpeedSettings.defaultPlaybackSpeedShorts;
    private static final TextValue DEFAULT_PLAYBACK_AUDIO_PITCH =
            VideoPlaybackSpeedSettings.defaultPlaybackAudioPitch;

    private static final boolean DISABLE_DEFAULT_PLAYBACK_SPEED_MUSIC =
            VideoQualitySettings.disableDefaultPlaybackSpeedMusic.getValue();
    private static final boolean DISABLE_DEFAULT_PLAYBACK_SPEED_MUSIC_TYPE =
            DISABLE_DEFAULT_PLAYBACK_SPEED_MUSIC && VideoQualitySettings.disableDefaultPlaybackSpeedMusicType.getValue();
    private static final long TOAST_DELAY_MILLISECONDS = 750;
    private static long lastTimeSpeedChanged;
    private static long lastTimePitchChanged;
    private static volatile boolean newAudioStarted = true;
    private static volatile boolean newVideoStarted;

    /**
     * The last used playback speed.
     * This value is used when the default playback speed is 'Auto'.
     */
    private static float lastSelectedPlaybackSpeed = 1.0f;
    private static float lastSelectedShortsPlaybackSpeed = 1.0f;

    /**
     * The last regular video id.
     */
    private static String videoId = "";

    /**
     * Prevents a delayed music result from overriding a speed selected by the user.
     */
    private static boolean userChangedSpeedForCurrentVideo = false;

    @GuardedBy("itself")
    private static final Map<String, Float> ignoredPlaybackSpeedVideoIds = new LinkedHashMap<>() {
        private static final int NUMBER_OF_LAST_VIDEO_IDS_TO_TRACK = 3;

        @Override
        protected boolean removeEldestEntry(Map.Entry eldest) {
            return size() > NUMBER_OF_LAST_VIDEO_IDS_TO_TRACK;
        }
    };

    /**
     * Applies default playback speed to the active video.
     */
    private static void applyDefaultPlaybackSpeed() {
        if (isShortsActive() || userChangedSpeedForCurrentVideo) {
            return;
        }

        float defaultPlaybackSpeed = SettingValues.floatValue(DEFAULT_PLAYBACK_SPEED);
        if (defaultPlaybackSpeed < 0) {
            defaultPlaybackSpeed = lastSelectedPlaybackSpeed;
        }

        String currentChannelId = VideoInformation.getChannelId();
        boolean isWhitelisted = !currentChannelId.isEmpty() && Whitelist.isChannelWhitelistedPlaybackSpeed(currentChannelId);
        boolean isIgnored;
        synchronized (ignoredPlaybackSpeedVideoIds) {
            isIgnored = ignoredPlaybackSpeedVideoIds.containsKey(videoId);
        }
        boolean isMusic = isMusic(videoId);

        if (isWhitelisted || isIgnored || isMusic) {
            defaultPlaybackSpeed = 1.0f;
        } else if (defaultPlaybackSpeed > 0 && defaultPlaybackSpeed != 1.0f
                && DISABLE_DEFAULT_PLAYBACK_SPEED_MUSIC && !videoId.isEmpty()
                && !VideoInformation.lastPlayerResponseIsShort()
                && MusicRequest.getRequestForVideoId(videoId) == null) {
            // A downloaded video plays without a player request, so it was not prefetched.
            // MusicRequest applies a successful result through musicRequestCompleted.
            MusicRequest.fetchRequestIfNeeded(
                    videoId, DISABLE_DEFAULT_PLAYBACK_SPEED_MUSIC_TYPE, Collections.emptyMap());
        }

        if (defaultPlaybackSpeed > 0) {
            final float speedToApply = defaultPlaybackSpeed;
            Logger.printDebug(() -> "applyDefaultPlaybackSpeed: applying default speed: " + speedToApply);
            VideoInformation.setPlaybackSpeed(speedToApply);
            VideoInformation.overridePlaybackSpeed(speedToApply);
        }
    }

    /**
     * Injection point.
     * Overrides the video speed. Called when playback speed values are initialized on video load.
     */
    @Export
    public static void setDefaultPlaybackSpeed(VideoInformation.PlaybackSpeedMenuInterface menu) {
        VideoInformation.setPlaybackSpeedMenu(menu);

        if (newVideoStarted) {
            newVideoStarted = false;
            applyDefaultPlaybackSpeed();
        }
    }

    /**
     * Injection point called when a new player controller is created.
     * Re-arms speed initialization for a player reopening the same video.
     */
    @Export
    public static void newPlayerStarted() {
        // Auto may reuse a manual speed within a video, but must not carry it to the next
        // player or video when remembering speed changes is disabled.
        if (!VideoPlaybackSpeedSettings.rememberPlaybackSpeedLastSelected.getValue()) {
            lastSelectedPlaybackSpeed = 1.0f;
        }
        userChangedSpeedForCurrentVideo = false;
        newAudioStarted = true;
        newVideoStarted = true;
    }

    /**
     * Injection point.
     * This method is used to reset the playback speed to 1.0 when a general video is started, whether it is a live stream, music, or whitelist.
     */
    @Export
    public static void newVideoStarted(@NonNull String newlyLoadedChannelId, @NonNull String newlyLoadedChannelName,
                                       @NonNull String newlyLoadedVideoId, @NonNull String newlyLoadedVideoTitle,
                                       final long newlyLoadedVideoLength, boolean newlyLoadedLiveStreamValue) {
        if (isShortsActive()) {
            return;
        }
        if (newlyLoadedVideoId.isEmpty() || newlyLoadedVideoId.equals(videoId)) {
            return;
        }
        videoId = newlyLoadedVideoId;
        newPlayerStarted();

        boolean isMusic = isMusic(newlyLoadedVideoId);
        boolean isWhitelisted = !newlyLoadedChannelId.isEmpty() && Whitelist.isChannelWhitelistedPlaybackSpeed(newlyLoadedChannelId);

        if (newlyLoadedLiveStreamValue || isMusic) {
            synchronized (ignoredPlaybackSpeedVideoIds) {
                if (!ignoredPlaybackSpeedVideoIds.containsKey(newlyLoadedVideoId)) {
                    ignoredPlaybackSpeedVideoIds.put(newlyLoadedVideoId, 1.0f);

                    VideoInformation.setPlaybackSpeed(1.0f);
                    VideoInformation.overridePlaybackSpeed(1.0f);

                    Logger.printDebug(() -> "changing playback speed to: 1.0, isLiveStream: " + newlyLoadedLiveStreamValue +
                            ", isMusic: " + isMusic);
                }
            }
        } else if (isWhitelisted) {
            VideoInformation.setPlaybackSpeed(1.0f);
            VideoInformation.overridePlaybackSpeed(1.0f);
            Logger.printDebug(() -> "changing playback speed to: 1.0, isWhitelisted: true");
        }
    }

    /**
     * Injection point.
     */
    @Export
    public static void fetchRequest(@NonNull String videoId, boolean isShortAndOpeningOrPlaying) {
        if (DISABLE_DEFAULT_PLAYBACK_SPEED_MUSIC) {
            try {
                final boolean videoIdIsShort = VideoInformation.lastPlayerResponseIsShort();
                // Shorts shelf in home and subscription feed causes player response hook to be called,
                // and the 'is opening/playing' parameter will be false.
                // This hook will be called again when the Short is actually opened.
                if (videoIdIsShort && !isShortAndOpeningOrPlaying) {
                    return;
                }

                MusicRequest.fetchRequestIfNeeded(
                        videoId,
                        DISABLE_DEFAULT_PLAYBACK_SPEED_MUSIC_TYPE,
                        AuthUtils.getRequestHeader()
                );
            } catch (Exception ex) {
                Logger.printException(() -> "fetchRequest failure", ex);
            }
        }
    }

    /**
     * Injection point for the 21.04+ media player's load parameters. Shorts must receive their
     * initial rate here because opening them directly does not initialize the regular speed menu.
     * Use the opening player response rather than view attachment: on a cold start the Shorts
     * view may not be attached yet. Shelf prefetches do not change lastVideoIdIsShort().
     * The regular player retains the rate supplied by YouTube and its speed hooks, including
     * when it opens a Short while the Shorts player is still open behind it.
     */
    @Export
    public static float getShortsPlaybackSpeed(float playbackSpeed) {
        if (PlayerType.getCurrent().isMaximizedOrFullscreen()) {
            return playbackSpeed;
        }
        // On 21.39 the player response of a played Short can arrive after this call or be marked
        // as not opening, so also check the Shorts player state.
        final boolean isShortsActive = isShortsActive();
        if (!VideoInformation.lastVideoIdIsShort() && !isShortsActive) {
            return playbackSpeed;
        }
        float speed = SettingValues.floatValue(DEFAULT_PLAYBACK_SPEED_SHORTS);
        if (speed < 0) {
            speed = lastSelectedShortsPlaybackSpeed;
        } else if (isShortsActive) {
            shortsDefaultSpeedPending = true;
            if (shortsPlayerResponseReceived) {
                applyShortsDefaultSpeed();
            }
        }
        VideoInformation.setPlaybackSpeed(speed);
        return speed;
    }

    // The 21.04+ player takes the active rate from its playback rate settings store, which replaces
    // the load parameter rate above. Write the default through the Shorts speed setter (the same
    // path as the speed menu) once per loaded Short.
    private static volatile boolean shortsDefaultSpeedPending;
    private static volatile boolean shortsPlayerResponseReceived;

    /**
     * Injection point (21.04+).
     * Called when the Shorts player receives a player response, after it is the speed setter target.
     */
    @Export
    public static void onShortsPlayerResponse() {
        shortsPlayerResponseReceived = true;
        if (shortsDefaultSpeedPending) {
            applyShortsDefaultSpeed();
        }
    }

    private static void applyShortsDefaultSpeed() {
        // Posted, so the Shorts player that delivered the event is already the speed setter target.
        Utils.runOnMainThread(() -> {
            if (!shortsDefaultSpeedPending || !isShortsActive()) {
                return;
            }
            final float speed = SettingValues.floatValue(DEFAULT_PLAYBACK_SPEED_SHORTS);
            if (speed <= 0) {
                return;
            }
            shortsDefaultSpeedPending = false;
            Logger.printDebug(() -> "Applying Shorts default speed: " + speed);
            VideoInformation.overridePlaybackSpeed(speed);
        });
    }

    /**
     * Injection point.
     * This method is called every second for regular videos and Shorts.
     */
    @Export
    public static float getPlaybackSpeed(float playbackSpeed) {
        boolean isShorts = isShortsActive();

        if (!isShorts && !userChangedSpeedForCurrentVideo) {
            String currentChannelId = VideoInformation.getChannelId();
            boolean isWhitelisted = !currentChannelId.isEmpty() && Whitelist.isChannelWhitelistedPlaybackSpeed(currentChannelId);
            boolean isIgnored;
            synchronized (ignoredPlaybackSpeedVideoIds) {
                isIgnored = ignoredPlaybackSpeedVideoIds.containsKey(videoId);
            }
            if (isWhitelisted || isIgnored) {
                VideoInformation.setPlaybackSpeed(1.0f);
                VideoInformation.overridePlaybackSpeed(1.0f);
                Logger.printDebug(() -> "Whitelisted or ignored video, forcing playback speed to: 1.0");
                return 1.0f;
            }
        }

        float defaultPlaybackSpeed = isShorts ? SettingValues.floatValue(DEFAULT_PLAYBACK_SPEED_SHORTS) : SettingValues.floatValue(DEFAULT_PLAYBACK_SPEED);

        if (defaultPlaybackSpeed < 0) { // If the default playback speed is 'Auto', it will be overridden to the last used playback speed.
            float finalPlaybackSpeed = isShorts ? lastSelectedShortsPlaybackSpeed : lastSelectedPlaybackSpeed;
            if (isShorts) {
                VideoInformation.setPlaybackSpeed(lastSelectedShortsPlaybackSpeed);
            } else {
                VideoInformation.overridePlaybackSpeed(lastSelectedPlaybackSpeed);
            }
            Logger.printDebug(() -> "changing playback speed to: " + finalPlaybackSpeed);
            return finalPlaybackSpeed;
        } else { // Otherwise the default playback speed is used.
            // Sometimes VideoInformation.overridePlaybackSpeed() method is not used, so manually save the playback speed in VideoInformation.
            VideoInformation.setPlaybackSpeed(defaultPlaybackSpeed);
            Logger.printDebug(() -> "changing playback speed to: " + defaultPlaybackSpeed);
            return defaultPlaybackSpeed;
        }
    }

    /**
     * Injection point.
     * Called when user selects a playback speed.
     *
     * @param playbackSpeed The playback speed the user selected
     */
    @Export
    public static void userSelectedPlaybackSpeed(float playbackSpeed) {
        try {
            boolean isShorts = isShortsActive();

            // Saves the user-selected playback speed in the method.
            if (isShorts) {
                lastSelectedShortsPlaybackSpeed = playbackSpeed;
            } else {
                lastSelectedPlaybackSpeed = playbackSpeed;
                userChangedSpeedForCurrentVideo = true;
                VideoInformation.setPlaybackSpeed(playbackSpeed);
                // If the user has manually changed the playback speed, the whitelist has already been applied.
                // If there is a videoId on the map, it will be removed.
                synchronized (ignoredPlaybackSpeedVideoIds) {
                    ignoredPlaybackSpeedVideoIds.remove(videoId);
                }
            }

            if (PatchStatus.VideoPlayback()) {
                ToggleValue rememberPlaybackSpeedLastSelectedSetting = isShorts
                        ? VideoPlaybackSpeedSettings.rememberPlaybackSpeedShortsLastSelected
                        : VideoPlaybackSpeedSettings.rememberPlaybackSpeedLastSelected;
                TextValue playbackSpeedSetting = isShorts
                        ? DEFAULT_PLAYBACK_SPEED_SHORTS
                        : DEFAULT_PLAYBACK_SPEED;
                ToggleValue showToastSetting = isShorts
                        ? VideoPlaybackSpeedSettings.rememberPlaybackSpeedShortsLastSelectedToast
                        : VideoPlaybackSpeedSettings.rememberPlaybackSpeedLastSelectedToast;

                if (rememberPlaybackSpeedLastSelectedSetting.getValue()) {
                    // With the 0.05x menu, if the speed is set by a patch to higher than 2.0x
                    // then the menu will allow increasing without bounds but the max speed is
                    // still capped to 8.0x.
                    playbackSpeed = Math.min(playbackSpeed, CustomPlaybackSpeedPatch.PLAYBACK_SPEED_MAXIMUM);

                    // Prevent toast spamming if using the 0.05x adjustments.
                    // Show exactly one toast after the user stops interacting with the speed menu.
                    final long now = System.currentTimeMillis();
                    lastTimeSpeedChanged = now;

                    final float finalPlaybackSpeed = playbackSpeed;
                    Utils.runOnMainThreadDelayed(() -> {
                        if (lastTimeSpeedChanged != now) {
                            // The user made additional speed adjustments and this call is outdated.
                            return;
                        }
                        if (SettingValues.floatValue(playbackSpeedSetting) == finalPlaybackSpeed) {
                            // User changed to a different speed and immediately changed back.
                            // Or the user is going past 8.0x in the glitched out 0.05x menu.
                            return;
                        }
                        SettingValues.save(playbackSpeedSetting, finalPlaybackSpeed);

                        if (showToastSetting.getValue()) {
                            Utils.showToastShort(isShorts
                                    ? YouTubeSettingsStrings.INSTANCE.revancedRememberPlaybackSpeedToastShorts(finalPlaybackSpeed + "x")
                                    : YouTubeSettingsStrings.INSTANCE.revancedRememberPlaybackSpeedToast(finalPlaybackSpeed + "x"));
                        }
                    }, TOAST_DELAY_MILLISECONDS);
                }
            }
        } catch (Exception ex) {
            Logger.printException(() -> "userSelectedPlaybackSpeed failure", ex);
        }
    }

    /**
     * Called when user sets audio pitch.
     *
     * @param playbackAudioPitch The playback audio pitch the user selected
     */
    public static void userSelectedPlaybackAudioPitch(float playbackAudioPitch) {
        try {
            if (!VideoPlaybackSpeedSettings.rememberPlaybackSpeedLastSelected.getValue()) {
                return;
            }
            playbackAudioPitch = Math.min(playbackAudioPitch, CustomPlaybackSpeedPatch.PLAYBACK_SPEED_MAXIMUM);

            final long now = System.currentTimeMillis();
            lastTimePitchChanged = now;

            final float finalPlaybackAudioPitch = playbackAudioPitch;
            Utils.runOnMainThreadDelayed(() -> {
                if (lastTimePitchChanged != now) {
                    return;
                }
                if (SettingValues.floatValue(DEFAULT_PLAYBACK_AUDIO_PITCH) == finalPlaybackAudioPitch) {
                    return;
                }
                SettingValues.save(DEFAULT_PLAYBACK_AUDIO_PITCH, finalPlaybackAudioPitch);

                if (VideoPlaybackSpeedSettings.rememberPlaybackSpeedLastSelectedToast.getValue()) {
                    Utils.showToastShort(YouTubeSettingsStrings.INSTANCE.revancedRememberPlaybackAudioPitchToast(String.format(java.util.Locale.US, "%.2fx", finalPlaybackAudioPitch)));
                }
            }, TOAST_DELAY_MILLISECONDS);
        } catch (Exception ex) {
            Logger.printException(() -> "userSelectedPlaybackAudioPitch failure", ex);
        }
    }

    /**
     * Audio pitch override called on new video.
     */
    public static float getPlaybackAudioPitchOverride() {
        if (newAudioStarted) {
            newAudioStarted = false;

            final float defaultAudioPitch = SettingValues.floatValue(DEFAULT_PLAYBACK_AUDIO_PITCH);
            if (DISABLE_DEFAULT_PLAYBACK_SPEED_MUSIC && defaultAudioPitch != 1.0f) {
                if (isMusic(videoId)) {
                    Logger.printDebug(() -> "Overriding music audio pitch to 1.0x: " + videoId);
                    return 1.0f;
                }
            }

            if (defaultAudioPitch > 0) {
                return defaultAudioPitch;
            }
        }

        return -2.0f;
    }

    /**
     * Applies a completed music request on the main thread.
     * Results for stale videos and videos whose speed was changed by the user are ignored.
     */
    public static void musicRequestCompleted(String videoId) {
        Utils.runOnMainThread(() -> {
            if (!videoId.equals(PlaybackSpeedPatch.videoId) || userChangedSpeedForCurrentVideo) {
                return;
            }

            synchronized (ignoredPlaybackSpeedVideoIds) {
                if (!ignoredPlaybackSpeedVideoIds.containsKey(videoId)) {
                    lastSelectedPlaybackSpeed = 1.0f;
                    ignoredPlaybackSpeedVideoIds.put(videoId, lastSelectedPlaybackSpeed);

                    VideoInformation.setPlaybackSpeed(lastSelectedPlaybackSpeed);
                    VideoInformation.overridePlaybackSpeed(lastSelectedPlaybackSpeed);

                    Logger.printDebug(() -> "Asynchronously changed playback speed to: 1.0, isMusic: true");
                }
            }
        });
    }

    private static boolean isMusic(String videoId) {
        if (DISABLE_DEFAULT_PLAYBACK_SPEED_MUSIC && !videoId.isEmpty()) {
            try {
                MusicRequest request = MusicRequest.getRequestForVideoId(videoId);
                final boolean isMusic = request != null && BooleanUtils.toBoolean(request.getStream());
                Logger.printDebug(() -> "videoId: " + videoId + ", isMusic: " + isMusic);

                return isMusic;
            } catch (Exception ex) {
                Logger.printException(() -> "getMusicRequest failure", ex);
            }
        }

        return false;
    }
}
