/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.extension.youtube.patches.video;

import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;
import app.reseam.runtime.ToggleValue;
import app.reseam.runtime.ChoiceValue;
import app.morphe.extension.shared.settings.SettingValues;
import app.morphe.extension.youtube.settings.VideoQualitySettings;
import static app.morphe.extension.youtube.shared.RootView.isShortsActive;

import androidx.annotation.Nullable;

import com.google.protobuf.MessageLite;
import java.util.Map;
import app.morphe.extension.youtube.shared.VideoInformation;
import app.morphe.extension.youtube.innertube.ClientAbrStateOuterClass.ClientAbrState;

import com.google.android.libraries.youtube.innertube.model.media.FormatStreamModel;
import com.google.android.libraries.youtube.innertube.model.media.VideoQuality;

import org.apache.commons.lang3.StringUtils;

import java.util.Arrays;
import java.util.List;

import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.patches.utils.PatchStatus;
import app.morphe.extension.youtube.utils.VideoUtils;
import j$.util.Optional;
import app.reseam.runtime.Export;

@SuppressWarnings({"rawtypes", "unused", "UnnecessaryBoxing"})
public class VideoQualityPatch {

    /**
     * Interface implemented by YouTube's obfuscated video-quality model.
     *
     * The model class is renamed in YouTube 21.04, so extension methods must use this stable
     * interface instead of the pre-21.04 concrete class descriptor.
     */
    public interface VideoQualityInterface {
        String patch_getQualityName();
        int patch_getResolution();
    }

    /**
     * Interface to use obfuscated methods.
     */
    public interface VideoQualityMenuInterface {
        void patch_setQuality(VideoQualityInterface quality);
    }

    /**
     * Video resolution of the automatic quality option.
     */
    public static final int AUTOMATIC_VIDEO_QUALITY_VALUE = -2;

    private static final ChoiceValue shortsQualityMobile = VideoQualitySettings.defaultVideoQualityMobileShorts;
    private static final ChoiceValue shortsQualityWifi = VideoQualitySettings.defaultVideoQualityWifiShorts;
    private static final ChoiceValue videoQualityMobile = VideoQualitySettings.defaultVideoQualityMobile;
    private static final ChoiceValue videoQualityWifi = VideoQualitySettings.defaultVideoQualityWifi;

    /**
     * 'Advanced' video quality setting, used when the user selects a quality from the quality menu.
     */
    private static final int VIDEO_QUALITY_SETTING_ADVANCED_MENU = 3;

    /**
     * ID of the video whose quality was selected by the user, and the resolution selected.
     * The video ID is used, because a player reload starts the same video again.
     */
    private static volatile String userSelectedQualityVideoId = "";
    private static volatile int userSelectedQualityResolution = AUTOMATIC_VIDEO_QUALITY_VALUE;

    /**
     * ID of the video whose buffered video is cleared once the player sets the quality
     * selected by the user, or an empty string.
     */
    private static volatile String clearVideoBufferVideoId = "";

    private static void setUserSelectedQuality(int resolution) {
        userSelectedQualityResolution = resolution;
        userSelectedQualityVideoId = VideoInformation.getVideoId();
        clearVideoBufferVideoId = userSelectedQualityVideoId;
    }

    /**
     * @return If the user selected the quality of the current video.
     */
    private static boolean isQualitySelectedByUser() {
        String videoId = VideoInformation.getVideoId();
        return !videoId.isEmpty() && videoId.equals(userSelectedQualityVideoId);
    }

    /**
     * The available qualities of the current video.
     */
    @Nullable
    private static volatile VideoQualityInterface[] currentQualities;

    /**
     * The current quality of the video playing.
     * This is always the actual quality even if Automatic quality is active.
     */
    @Nullable
    private static VideoQualityInterface currentQuality;

    /**
     * The current VideoQualityMenuInterface, set during setVideoQuality.
     */
    @Nullable
    private static VideoQualityMenuInterface currentMenuInterface;

    @Nullable
    public static VideoQualityInterface[] getCurrentQualities() {
        return currentQualities;
    }

    @Nullable
    public static VideoQualityInterface getCurrentQuality() {
        return currentQuality;
    }

    @Nullable
    public static VideoQualityMenuInterface getCurrentMenuInterface() {
        return currentMenuInterface;
    }

    public static void setCurrentQuality(VideoQualityInterface updatedCurrentQuality) {
        try {
            if (updatedCurrentQuality.patch_getResolution() != AUTOMATIC_VIDEO_QUALITY_VALUE
                    && (currentQuality == null || currentQuality != updatedCurrentQuality)) {
                currentQuality = updatedCurrentQuality;
                updateQualityString(updatedCurrentQuality.patch_getQualityName());
                Logger.printDebug(() -> "Current quality changed to: " + updatedCurrentQuality);
            }
        } catch (Exception ex) {
            Logger.printException(() -> "setCurrentQuality failed", ex);
        }
    }

    public static boolean shouldRememberVideoQuality() {
        if (!PatchStatus.VideoPlayback()) {
            return false;
        }
        ToggleValue preference = isShortsActive()
                ? VideoQualitySettings.rememberVideoQualityShortsLastSelected
                : VideoQualitySettings.rememberVideoQualityLastSelected;
        return preference.getValue();
    }

    public static int getDefaultQualityResolution() {
        if (!PatchStatus.VideoPlayback()) {
            return AUTOMATIC_VIDEO_QUALITY_VALUE;
        }
        final boolean isShorts = isShortsActive();
        ChoiceValue preference = Utils.getNetworkType() == Utils.NetworkType.MOBILE
                ? (isShorts ? shortsQualityMobile : videoQualityMobile)
                : (isShorts ? shortsQualityWifi : videoQualityWifi);
        return SettingValues.intValue(preference);
    }

    public static void saveDefaultQuality(int qualityResolution) {
        final boolean shortPlayerOpen = isShortsActive();
        String networkTypeMessage;
        ChoiceValue qualitySetting;
        if (Utils.getNetworkType() == Utils.NetworkType.MOBILE) {
            networkTypeMessage = YouTubeSettingsStrings.INSTANCE.getRevancedRememberVideoQualityMobile();
            qualitySetting = shortPlayerOpen ? shortsQualityMobile : videoQualityMobile;
        } else {
            networkTypeMessage = YouTubeSettingsStrings.INSTANCE.getRevancedRememberVideoQualityWifi();
            qualitySetting = shortPlayerOpen ? shortsQualityWifi : videoQualityWifi;
        }

        if (SettingValues.intValue(qualitySetting) == qualityResolution) {
            // User clicked the same video quality as the current video,
            // or changed between 1080p Premium and non-Premium.
            return;
        }
        SettingValues.save(qualitySetting, qualityResolution);

        if (VideoQualitySettings.rememberVideoQualityLastSelectedToast.getValue()) {
            String qualityLabel = qualityResolution + "p";
            Utils.showToastShort(shortPlayerOpen
                    ? YouTubeSettingsStrings.INSTANCE.revancedRememberVideoQualityToastShorts(networkTypeMessage, qualityLabel)
                    : YouTubeSettingsStrings.INSTANCE.revancedRememberVideoQualityToast(networkTypeMessage, qualityLabel));
        }
    }

    /**
     * Injection point.
     * <p>
     * Called when a video is opened, before it starts.
     *
     * @return If the video must not be opened, always false.
     */
    @Export
    public static boolean onVideoIntentLoaded(Map<Object, Object> playbackStartDescriptorMap, String videoId) {
        // Quality selection can run between the intent and newVideoStarted.
        // Never limit the next video to the previous feed preview's formats.
        if (!VideoInformation.getVideoId().equals(videoId)) currentQualities = null;
        if (!userSelectedQualityVideoId.equals(videoId)) {
            // Another video is opened. The video ID of the player is updated only once
            // the video starts, so the quality selected for the current video
            // would otherwise be used when the other video starts.
            userSelectedQualityVideoId = "";
        }
        return false;
    }

    /**
     * Injection point.
     * <p>
     * Overrides the initial video quality to not follow the 'Video quality preferences' in YouTube settings.
     * (e.g. 'Auto (recommended)' - 360p/480p, 'Higher picture quality' - 720p/1080p...)
     * If the maximum video quality available is 1080p and the default video quality is 2160p,
     * 1080p is used as an initial video quality.
     * <p>
     * Called before {@link #newVideoStarted()}.
     */
    @Export
    public static Optional getInitialVideoQuality(Optional optional) {
        // YouTube can reload the video after the user selects a quality, such as when
        // the selected quality needs another codec. The reload has no initial quality,
        // or a copy of the default quality used when the video started.
        // The video ID of the player is updated only once the video starts, so the selected
        // quality is not used once the player response of another video is received,
        // such as the next video of the autoplay.
        if (isQualitySelectedByUser() && VideoInformation.getPlayerResponseVideoId()
                .equals(VideoInformation.getVideoId())) {
            final int selectedResolution = userSelectedQualityResolution;
            Logger.printDebug(() -> "initialVideoQuality selected by the user: " + selectedResolution);
            // With 'Auto' selected, YouTube chooses the quality.
            return selectedResolution > 0
                    ? Optional.of(selectedResolution)
                    : Optional.empty();
        }

        if (PatchStatus.VideoPlayback()) {
            final int preferredQuality = getDefaultQualityResolution();
            if (preferredQuality != AUTOMATIC_VIDEO_QUALITY_VALUE) {
                Logger.printDebug(() -> "initialVideoQuality: " + preferredQuality);
                // In IDE, 'Integer.valueOf()' is marked with unnecessary boxing, but unpatched YouTube uses this method.
                return Optional.of(Integer.valueOf(preferredQuality));
            }
        }
        return optional;
    }

    /**
     * Injection point.
     * <p>
     * The initial video quality is only used when the video starts. While the video plays,
     * the player and the SABR requests use the quality last selected in the quality menu,
     * and without one the quality is chosen automatically (such as 720p for the size of the player).
     * The default quality is used as the quality last selected, until the user selects a quality.
     * With some accounts the quality last selected is used only for the video it was selected for,
     * so the default quality is then used as if it was selected for the current video.
     *
     * @return The resolution to use as the quality last selected,
     *         or -1 to use the quality last selected in the quality menu.
     */
    @Export
    public static int getLastSelectedVideoQuality() {
        try {
            if (isQualitySelectedByUser()) {
                return -1;
            }

            final int preferredQuality = getDefaultQualityResolution();
            return preferredQuality == AUTOMATIC_VIDEO_QUALITY_VALUE
                    ? -1
                    : getAvailableQualityResolution(preferredQuality);
        } catch (Exception ex) {
            Logger.printException(() -> "getLastSelectedVideoQuality failure", ex);
            return -1;
        }
    }

    /**
     * Injection point.
     *
     * @return If the resolution of {@link #getLastSelectedVideoQuality()} replaces the quality last selected.
     */
    @Export
    public static boolean isLastSelectedVideoQuality(int resolution) {
        return resolution >= 0;
    }

    /**
     * @return The resolution the SABR requests must keep: the quality selected by the user
     *         for the current video, otherwise the default quality.
     *         -1 to send the requests unchanged, with 'Auto' selected or no default quality.
     */
    private static int getStickyVideoQuality() {
        if (isQualitySelectedByUser()) {
            final int selectedResolution = userSelectedQualityResolution;
            return selectedResolution > 0 ? selectedResolution : -1;
        }

        return getLastSelectedVideoQuality();
    }

    /**
     * Injection point.
     * <p>
     * The server chooses the quality of SABR streams from the client ABR state sent with each request.
     * The first request of a video sends the initial video quality as the sticky resolution,
     * but the requests sent while the video plays have none, so the server can switch to another quality,
     * such as a lower one for the size of the player or in power saving mode.
     * The quality is sent as if the user just selected it, in every request.
     *
     * @return The client ABR state with the video quality, or null to keep the original.
     */
    @Nullable
    @Export
    public static byte[] overrideClientAbrState(@Nullable MessageLite clientAbrState) {
        try {
            if (clientAbrState == null) {
                return null;
            }

            final int resolution = getStickyVideoQuality();
            if (resolution < 0) {
                return null;
            }

            ClientAbrState state = ClientAbrState.parseFrom(clientAbrState.toByteArray());
            ClientAbrState.Builder builder = state.toBuilder()
                    .setStickyResolution(resolution)
                    .setVideoQualitySetting(VIDEO_QUALITY_SETTING_ADVANCED_MENU)
                    .setLastManualSelectedResolution(resolution)
                    .setPowerSaveMode(false);

            if (!state.hasLastManualSelectedResolution()) {
                // No quality was selected in the quality menu, so it was selected just now
                // and it is the quality that is playing.
                builder.setTimeSinceLastManualFormatSelectionMs(0)
                        .setLastManualDirection(0);
            }

            // The server does not choose a quality above the size of the player.
            // The resolution is the short side of the video, so it is compared with the short side of the player.
            if (state.hasClientViewportWidth() && state.hasClientViewportHeight()) {
                final int width = state.getClientViewportWidth();
                final int height = state.getClientViewportHeight();
                final int shortSide = Math.min(width, height);
                if (shortSide > 0 && shortSide < resolution) {
                    builder.setClientViewportWidth((int) Math.ceil((double) width * resolution / shortSide))
                            .setClientViewportHeight((int) Math.ceil((double) height * resolution / shortSide));
                }
            }

            return builder.build().toByteArray();
        } catch (Exception ex) {
            Logger.printException(() -> "overrideClientAbrState failure", ex);
            return null;
        }
    }

    /**
     * The quality last selected is used as the only quality allowed by the player.
     * If the video does not have it, all lower qualities are allowed and
     * the player chooses one of them automatically, such as 720p for the size of the player.
     *
     * @return The highest quality of the current video that is not above the preferred quality,
     *         or the preferred quality if the qualities of the video are not known yet
     *         or all of them are above it (the player then uses the lowest quality).
     */
    private static int getAvailableQualityResolution(int preferredQuality) {
        VideoQualityInterface[] qualities = currentQualities;
        if (qualities != null) {
            int best = 0;
            for (VideoQualityInterface quality : qualities) {
                if (quality == null) continue;
                final int resolution = quality.patch_getResolution();
                if (resolution > best && resolution <= preferredQuality) {
                    best = resolution;
                }
            }
            if (best > 0) return best;
        }

        return preferredQuality;
    }

    /**
     * Compatibility bridge for the legacy YouTube quality model.
     *
     * The 20.51 callback passes a {@code VideoQuality[]} array. Arrays are invariant, so the
     * legacy bytecode must not invoke the interface-array overload directly. The legacy model is
     * made to implement {@link VideoQualityInterface} by the patcher before this bridge runs.
     */
    @Export(name = "setLegacyVideoQuality")
    public static int setVideoQuality(VideoQuality[] qualities, VideoQualityMenuInterface menu, int originalQualityIndex) {
        VideoQualityInterface[] interfaceQualities = new VideoQualityInterface[qualities.length];
        for (int i = 0; i < qualities.length; i++) {
            interfaceQualities[i] = (VideoQualityInterface) qualities[i];
        }
        return setVideoQuality(interfaceQualities, menu, originalQualityIndex);
    }

    /**
     * Injection point.
     * <p>
     * The default quality is used as the initial quality of the video, so the quality
     * chosen by YouTube is always used and this only keeps the current qualities.
     *
     * @param qualities Video qualities available, ordered from largest to smallest, with index 0 being the 'automatic' value of -2
     * @param originalQualityIndex quality index to use, as chosen by YouTube
     */
    @Export
    public static int setVideoQuality(VideoQualityInterface[] qualities, VideoQualityMenuInterface menu, int originalQualityIndex) {
        try {
            Utils.verifyOnMainThread();
            currentMenuInterface = menu;

            if (currentQualities == null || !Arrays.equals(currentQualities, qualities)) {
                currentQualities = qualities;
                Logger.printDebug(() -> "VideoQualities: " + Arrays.toString(currentQualities));
            }

            // This value may sometimes be -1 if the client is spoofed as a 'TV' or 'MWEB':
            // Exception: length=8; index=-1
            // java.lang.ArrayIndexOutOfBoundsException: length=8; index=-1
            // On extremely slow internet connections the index can initially be -1
            VideoQualityInterface updatedCurrentQuality = qualities[Math.max(0, originalQualityIndex)];
            if (updatedCurrentQuality.patch_getResolution() != AUTOMATIC_VIDEO_QUALITY_VALUE) {
                setCurrentQuality(updatedCurrentQuality);
            }
        } catch (Exception ex) {
            Logger.printException(() -> "setVideoQuality failure", ex);
        }
        return originalQualityIndex;
    }

    /**
     * Injection point.
     * The old flyout is used in Shorts videos, but is sometimes also used in regular videos:
     * The player flyout opened before JavaScript was executed.
     *
     * @param userSelectedQualityIndex Element index of {@link #currentQualities}.
     */
    @Export
    public static void userChangedQualityInOldFlyout(int userSelectedQualityIndex) {
        try {
            if (currentQualities == null) {
                Logger.printDebug(() -> "Cannot save default quality, qualities is null");
                // The resolution is not known, so a reload uses the quality saved by YouTube.
                setUserSelectedQuality(AUTOMATIC_VIDEO_QUALITY_VALUE);
                return;
            }
            final int resolution = currentQualities[userSelectedQualityIndex].patch_getResolution();
            setUserSelectedQuality(resolution);

            if (shouldRememberVideoQuality()) {
                saveDefaultQuality(resolution);
            }
        } catch (Exception ex) {
            Logger.printException(() -> "userChangedQualityInOldFlyout failure", ex);
        }
    }

    /**
     * Injection point.
     *
     * @param videoResolution Human readable resolution: 480, 720, 1080.
     */
    @Export
    public static void userChangedQualityInNewFlyout(int videoResolution) {
        setUserSelectedQuality(videoResolution);
        if (shouldRememberVideoQuality()) {
            Utils.verifyOnMainThread();
            saveDefaultQuality(videoResolution);
        }
    }

    /**
     * Injection point.
     */
    @Export
    public static void newVideoStarted() {
        Utils.verifyOnMainThread();

        Logger.printDebug(() -> "newVideoStarted");
        currentQualities = null;
        currentQuality = null;
        currentMenuInterface = null;

        // Hide the quality until playback starts and the qualities are available.
        updateQualityString(null);
    }

    /**
     * Injection point.
     */
    @Export
    public static void updateQualityString(@Nullable String qualityName) {
        VideoUtils.updateQualityString(qualityName);
    }

    /**
     * Injection point.
     * <p>
     * Sometimes, the int value and the string value for the video quality are different:
     * Label: 360p, Value: 480
     * Label: 480p, Value: 720
     * Label: 1080p, Value: 1440
     * Label: 1440p, Value: 2160
     * <p>
     * The easiest way to solve this is to parse the quality label.
     */
    @Export
    public static int fixVideoQualityResolution(String label, int quality) {
        if (quality > 0 && label != null && !label.startsWith(String.valueOf(quality))) {
            try {
                int suffixIndex = StringUtils.indexOfAny(label, "p", "s");
                if (suffixIndex > -1) {
                    int fixedQuality = Integer.parseInt(StringUtils.substring(label, 0, suffixIndex));
                    Logger.printDebug(() -> "Changing wrong quality resolution from: " +
                            quality + " (" + label + ") to: " + fixedQuality + " (" + label + ")");
                    return fixedQuality;
                }
            } catch (Exception ex) {
                Logger.printException(() -> "fixVideoQualityResolution failed", ex);
            }
        }

        return quality;
    }

    /**
     * Injection point.
     * <p>
     * When streaming data is spoofed as 'TV' or 'MWEB' by the 'Spoof streaming data' patch,
     * both '1080p' and '1080p60' appear in the video quality flyout menu.
     * To avoid user confusion, '1080p' is removed when both '1080p' and '1080p60' are available.
     * <p>
     *
     * @param streams Format streams available, ordered from largest to smallest.
     * @return Patched format streams.
     */
    @Export
    public static List<FormatStreamModel> removeLowFpsVideoQualities(List<FormatStreamModel> streams) {
        if (streams != null && streams.size() > 2) {
            try {
                int previousQualityFps = -1;
                int previousQualityResolution = -1;

                for (int i = streams.size() - 1; i >= 0; i--) {
                    var stream = streams.get(i);

                    // 1080, 720, 360..
                    int qualityResolution = stream.patch_getResolution();
                    // Skip 'Auto' (-2)
                    if (qualityResolution < 0) continue;

                    // 1080p, 1080p60, 1080p HDR...
                    String qualityName = stream.patch_getQualityName();
                    if (qualityName == null) continue;
                    if (qualityName.contains("Premium")) {
                        // Skip '1080p Premium'
                        continue;
                    }

                    // 1 .. 60
                    final int qualityFps = stream.patch_getFps();

                    // If the resolution of the previous index and the resolution of the current index are the same,
                    // the resolution with the lower fps is removed.
                    if (previousQualityResolution == qualityResolution) {
                        int finalPreviousQualityResolution = previousQualityResolution;
                        int finalPreviousQualityFps = previousQualityFps;
                        if (previousQualityFps > qualityFps) {
                            streams.remove(i);
                            Logger.printDebug(() -> "Higher fps video quality already exists: " + finalPreviousQualityResolution + " (" + finalPreviousQualityFps + "fps), removes lower fps video quality: " + qualityResolution + " (" + qualityFps + "fps)");
                        } else if (previousQualityFps < qualityFps) {
                            streams.remove(i + 1);
                            Logger.printDebug(() -> "Higher fps video quality already exists: " + qualityResolution + " (" + qualityFps + "fps), removes lower fps video quality: " + finalPreviousQualityResolution + " (" + finalPreviousQualityFps + "fps)");
                        }
                    } else { // Otherwise, save fps and resolution in fields.
                        previousQualityFps = qualityFps;
                        previousQualityResolution = qualityResolution;
                    }
                }
            } catch (Exception ex) {
                Logger.printException(() -> "removeLowFpsVideoQualities failure", ex);
            }
        }

        return streams;
    }

    /**
     * @return If a default quality is set, so YouTube must not choose the quality automatically.
     */
    private static boolean isDefaultQualitySet() {
        return getDefaultQualityResolution() != AUTOMATIC_VIDEO_QUALITY_VALUE;
    }

    /**
     * Injection point.
     * <p>
     * Overrides the 'Video quality preferences' in YouTube settings with the setting
     * used when the user selects a quality from the quality menu, so neither the device
     * nor the SABR server choose the quality automatically (such as with 'Data saver').
     *
     * @return If the 'Advanced' video quality setting is used.
     */
    @Export
    public static boolean useAdvancedVideoQualitySetting() {
        return isDefaultQualitySet();
    }

    /**
     * Injection point.
     * <p>
     * When the quality changes, the player keeps playing the video already buffered and
     * plays the new quality only after it. Shorts are often buffered entirely when they open,
     * so the quality selected for a Short is not played, not even when the Short loops.
     * So the buffered video is cleared the first time the player sets the video formats
     * after the user selected the quality of the current video.
     *
     * @return If the buffered video is cleared.
     */
    @Export
    public static boolean clearVideoBufferOnQualityChange(boolean original) {
        final String videoId = clearVideoBufferVideoId;
        if (videoId.isEmpty()) {
            return original;
        }

        clearVideoBufferVideoId = "";
        // Not cleared if another video started before the player set the selected quality.
        return original || videoId.equals(VideoInformation.getVideoId());
    }
}
