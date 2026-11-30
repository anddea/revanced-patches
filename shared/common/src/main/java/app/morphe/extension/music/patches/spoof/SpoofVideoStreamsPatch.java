package app.morphe.extension.music.patches.spoof;

import app.morphe.extension.shared.settings.SettingValues;
import app.morphe.extension.music.settings.MiscellaneousSettings;

import java.util.List;

import app.morphe.extension.shared.spoof.ClientType;
import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public class SpoofVideoStreamsPatch {

    /**
     * Injection point.
     */
    private static final List<ClientType> AVAILABLE_CLIENTS = List.of(
            ClientType.TV_SABR,
            ClientType.VISIONOS_1_02,
            ClientType.ANDROID_MUSIC_NO_SDK,
            ClientType.ANDROID_MUSIC_REEL
            // If not signed in to Android VR, there may be playback issues.
            // Only use it if the user has selected it.
            // ClientType.ANDROID_VR_DASH
    );

    /**
     * Injection point.
     */
    @Export
    public static void setClientOrderToUse() {
        app.morphe.extension.shared.spoof.SpoofVideoStreamsPatch.setClientsToUse(
                AVAILABLE_CLIENTS, SettingValues.enumValue(MiscellaneousSettings.spoofVideoStreamsClientType, ClientType.class));
    }

    /**
     * @return The clients a download may resolve its stream with, whether spoofing is on.
     */
    public static List<ClientType> getAvailableClients() {
        return AVAILABLE_CLIENTS;
    }
}
