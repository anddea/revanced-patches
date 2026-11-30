package app.morphe.extension.youtube.patches.spoof;

import app.morphe.extension.youtube.settings.LiveChatTranslationSettings;
import app.morphe.extension.youtube.settings.CaptionsSettings;
import app.morphe.extension.shared.settings.SettingValues;
import static app.morphe.extension.shared.spoof.SpoofVideoStreamsPatch.setClientsToUse;
import static app.morphe.extension.shared.spoof.SpoofVideoStreamsPatch.setForceAVC;

import java.util.List;

import app.morphe.extension.shared.spoof.ClientType;
import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public class SpoofVideoStreamsPatch {

    /** Default YouTube fallback order shared by playback spoofing and VOT audio downloads. */
    public static final List<ClientType> AVAILABLE_CLIENTS = List.of(
            ClientType.TV_SABR,
            // The visionOS client is removed from the automatic fallback (Morphe 1438ba62).
            ClientType.ANDROID_CREATOR
            // If not signed in to Android VR, there may be playback issues.
            // Only use it if the user has selected it.
            // ClientType.ANDROID_VR_DASH
    );

    /**
     * Injection point.
     */
    @Export
    public static void setClientOrderToUse() {
        ClientType client = SettingValues.enumValue(LiveChatTranslationSettings.spoofVideoStreamsClientType, ClientType.class);

        // Use the Android XR or visionOS client that has AV1 if user settings allow it.
        // AVC cannot be forced with these clients because they use VP9 and AV1.
        // If both settings are on, then force AVC takes priority and the non-AV1 client is used.
        if (CaptionsSettings.spoofVideoStreamsAv1.getValue() && !LiveChatTranslationSettings.forceAvcCodec.getValue() ) {
            if (client == ClientType.ANDROID_VR_DASH) {
                client = ClientType.ANDROID_XR_DASH;
            } else if (client == ClientType.ANDROID_VR_SABR) {
                client = ClientType.ANDROID_XR_SABR;
            } else if (client == ClientType.ANDROID_VR_EXPERIMENTAL) {
                client = ClientType.ANDROID_XR_EXPERIMENTAL;
            } else if (client == ClientType.VISIONOS_1_02) {
                client = ClientType.VISIONOS_1_03;
            } else if (client == ClientType.VISIONOS_1_06) {
                client = ClientType.VISIONOS_1_06_AV1;
            }
        }

        // Pass Force AVC so VP9 formats are stripped (Morphe bb3e3ff0).
        setForceAVC(LiveChatTranslationSettings.forceAvcCodec.getValue());
        setClientsToUse(AVAILABLE_CLIENTS, client);
    }
}
