/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.youtube.settings.preference;

import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;

import app.morphe.extension.shared.settings.SettingValues;
import app.morphe.extension.shared.spoof.ClientType;
import app.morphe.extension.shared.spoof.SpoofVideoStreamsPatch;
import app.morphe.extension.youtube.settings.LiveChatTranslationSettings;
import app.reseam.runtime.Export;

/** What the chosen spoof client cannot do, under the spoof video streams settings. */
public final class SpoofVideoStreamsSideEffects {

    private SpoofVideoStreamsSideEffects() {
    }

    @Export
    public static String livestreamDvrSummary() {
        return SpoofVideoStreamsPatch.spoofingToClientWithSABROrSpoofingDisabled()
                ? YouTubeSettingsStrings.INSTANCE.getRevancedLivestreamDvrNotAvailable()
                : YouTubeSettingsStrings.INSTANCE.getRevancedLivestreamDvrSummary();
    }

    @Export
    public static String expandLivestreamDvrDurationSummary() {
        return SpoofVideoStreamsPatch.spoofingToClientWithSABROrSpoofingDisabled()
                ? YouTubeSettingsStrings.INSTANCE.getRevancedExpandLivestreamDvrDurationNotAvailable()
                : YouTubeSettingsStrings.INSTANCE.getRevancedExpandLivestreamDvrDurationSummary();
    }

    @Export
    public static String summary() {
        final ClientType client = SettingValues.enumValue(
                LiveChatTranslationSettings.spoofVideoStreamsClientType, ClientType.class);
        final String effects = switch (client) {
            case ANDROID_CREATOR -> String.join("\n", YouTubeSettingsStrings.INSTANCE.getRevancedSpoofVideoStreamsAboutNoAudioTracks(),
                    YouTubeSettingsStrings.INSTANCE.getRevancedSpoofVideoStreamsAboutNoStableVolume(),
                    YouTubeSettingsStrings.INSTANCE.getRevancedSpoofVideoStreamsAboutNoAv1(),
                    YouTubeSettingsStrings.INSTANCE.getRevancedSpoofVideoStreamsAboutNoForceOriginalAudio());
            case ANDROID_VR_DASH, ANDROID_XR_DASH -> String.join("\n", YouTubeSettingsStrings.INSTANCE.getRevancedSpoofVideoStreamsAboutNoAudioTracks(),
                    YouTubeSettingsStrings.INSTANCE.getRevancedSpoofVideoStreamsAboutNoStableVolume(),
                    YouTubeSettingsStrings.INSTANCE.getRevancedSpoofVideoStreamsAboutSignInToVrRequired());
            case ANDROID_VR_SABR, ANDROID_VR_EXPERIMENTAL, ANDROID_XR_SABR, ANDROID_XR_EXPERIMENTAL ->
                    String.join("\n", YouTubeSettingsStrings.INSTANCE.getRevancedSpoofVideoStreamsAboutNoStableVolume(),
                            YouTubeSettingsStrings.INSTANCE.getRevancedSpoofVideoStreamsAboutSignInToVrRequired());
            case VISIONOS_1_02, VISIONOS_1_03, VISIONOS_1_06, VISIONOS_1_06_AV1 ->
                    YouTubeSettingsStrings.INSTANCE.getRevancedSpoofVideoStreamsAboutEndEarly();
            case TV_SABR, TV_SABR_WII_U, TV_DASH, TV_SIMPLY, MWEB -> YouTubeSettingsStrings.INSTANCE.getRevancedSpoofVideoStreamsAboutJs();
            default -> "";
        };
        final String immersive = client.supportsVRImmersiveMode
                ? "" : YouTubeSettingsStrings.INSTANCE.getRevancedSpoofVideoStreamsAboutNoImmersiveMode();
        return effects.isEmpty() || immersive.isEmpty() ? effects + immersive : effects + '\n' + immersive;
    }
}
