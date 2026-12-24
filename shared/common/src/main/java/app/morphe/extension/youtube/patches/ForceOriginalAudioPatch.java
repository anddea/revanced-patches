package app.morphe.extension.youtube.patches;

import app.morphe.extension.youtube.settings.LiveChatTranslationSettings;
import app.morphe.extension.shared.settings.SettingValues;
import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public class ForceOriginalAudioPatch {

    /**
     * Injection point.
     */
    @Export
    public static void setEnabled() {
        app.morphe.extension.shared.patches.ForceOriginalAudioPatch.setEnabled(
                SettingValues.enumValue(LiveChatTranslationSettings.spoofVideoStreamsClientType, app.morphe.extension.shared.spoof.ClientType.class)
        );
    }
}
