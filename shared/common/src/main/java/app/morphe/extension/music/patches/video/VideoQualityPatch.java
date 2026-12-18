package app.morphe.extension.music.patches.video;

import app.morphe.extension.music.settings.MusicSettingsStrings;
import app.reseam.runtime.TextValue;
import app.morphe.extension.shared.settings.SettingValues;
import app.morphe.extension.music.settings.VideoSettings;

import androidx.annotation.Nullable;

import java.util.Arrays;

import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import j$.util.Optional;
import app.reseam.runtime.Export;

@SuppressWarnings({"rawtypes", "unused", "UnnecessaryBoxing"})
public class VideoQualityPatch {
    /**
     * Video resolution of the automatic quality option..
     */
    private static final int AUTOMATIC_VIDEO_QUALITY_VALUE = -2;
    private static final TextValue mobileQualitySetting = VideoSettings.defaultVideoQualityMobile;
    private static final TextValue wifiQualitySetting = VideoSettings.defaultVideoQualityWifi;

    /**
     * The available qualities of the current video in human readable form: [1080, 720, 480]
     */
    @Nullable
    private static Object[] videoQualities;

    /**
     * Injection point.
     * <p>
     * Overrides the initial video quality to not follow the 'Video quality preferences' in YouTube settings.
     * (e.g. 'Auto (recommended)' - 360p/480p, 'Higher picture quality' - 720p/1080p...)
     * If the maximum video quality available is 1080p and the default video quality is 2160p,
     * 1080p is used as a initial video quality.
     * <p>
     * Called before {@link #newVideoStarted()}.
     */
    @Export
    public static Optional getInitialVideoQuality(Optional optional) {
        final int preferredQuality = Utils.getNetworkType() == Utils.NetworkType.MOBILE
                ? SettingValues.intValue(mobileQualitySetting)
                : SettingValues.intValue(wifiQualitySetting);
        if (preferredQuality != AUTOMATIC_VIDEO_QUALITY_VALUE) {
            Logger.printDebug(() -> "initialVideoQuality: " + preferredQuality);
            // In IDE, 'Integer.valueOf()' is marked with unnecessary boxing, but unpatched YouTube uses this method.
            return Optional.of(Integer.valueOf(preferredQuality));
        }
        return optional;
    }

    /**
     * Injection point.
     *
     * @param qualities Video qualities available, ordered from largest to smallest, with index 0 being the 'automatic' value of -2
     */
    @Export
    public static void setVideoQualities(Object[] qualities) {
        if (qualities != null && (videoQualities == null || !Arrays.equals(qualities, videoQualities))) {
            videoQualities = qualities;
            Logger.printDebug(() -> "videoQualities: " + Arrays.toString(qualities));
        }
    }

    /**
     * Injection point.
     */
    @Export
    public static void userSelectedVideoQuality(int userSelectedQualityIndex) {
        if (VideoSettings.rememberVideoQualityLastSelected.getValue() && videoQualities != null) {
            try {
                Object streamQuality = videoQualities[userSelectedQualityIndex];
                if (streamQuality == null) {
                    return;
                }
                int quality = VideoQualityFields.videoQualityResolution(streamQuality);
                final Utils.NetworkType networkType = Utils.getNetworkType();

                switch (networkType) {
                    case NONE -> {
                        Utils.showToastShort(MusicSettingsStrings.INSTANCE.getRevancedRememberVideoQualityNone());
                        return;
                    }
                    case MOBILE -> SettingValues.save(mobileQualitySetting, quality);
                    default -> SettingValues.save(wifiQualitySetting, quality);
                }

                if (VideoSettings.rememberVideoQualityLastSelectedToast.getValue()) {
                    boolean mobile = networkType == Utils.NetworkType.MOBILE;
                    Utils.showToastShort(quality == AUTOMATIC_VIDEO_QUALITY_VALUE
                            ? mobile ? MusicSettingsStrings.INSTANCE.getRevancedRememberVideoQualityAutoMobile()
                            : MusicSettingsStrings.INSTANCE.getRevancedRememberVideoQualityAutoWifi()
                            : mobile ? MusicSettingsStrings.INSTANCE.revancedRememberVideoQualityMobile(quality + "p")
                            : MusicSettingsStrings.INSTANCE.revancedRememberVideoQualityWifi(quality + "p"));
                }
            } catch (Exception ex) {
                Logger.printException(() -> "userSelectedVideoQuality failed", ex);
            }
        }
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
    public static int fixVideoQualityResolution(int quality, String label) {
        if (quality > 0 && label != null && !label.startsWith(String.valueOf(quality))) {
            try {
                int suffixIndex = label.indexOf("p");
                if (suffixIndex > -1) {
                    int fixedQuality = Integer.parseInt(label.substring(0, suffixIndex));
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
     */
    @Export
    public static void newVideoStarted() {
        Logger.printDebug(() -> "newVideoStarted");
        videoQualities = null;
    }
}