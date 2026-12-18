package app.morphe.extension.music.patches;

import app.reseam.runtime.Export;

import app.morphe.extension.shared.settings.SettingValues;
import app.morphe.extension.music.settings.MiscellaneousSettings;

@SuppressWarnings("unused")
public class ForceOriginalAudioPatch {

    /**
     * Injection point.
     */
    @Export
    public static void setEnabled() {
        app.morphe.extension.shared.patches.ForceOriginalAudioPatch.setEnabled(
                SettingValues.enumValue(MiscellaneousSettings.spoofVideoStreamsClientType, app.morphe.extension.shared.spoof.ClientType.class)
        );
    }
}
