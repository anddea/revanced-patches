package app.morphe.extension.shared.patches;

import app.morphe.extension.shared.settings.BaseAppSettings;
import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public class DrcAudioPatch {
    private static final boolean DISABLE_DRC_AUDIO =
            BaseAppSettings.disableDrcAudio.getValue();

    @Export
    public static boolean disableDrcAudio() {
        return DISABLE_DRC_AUDIO;
    }

    @Export
    public static boolean disableDrcAudioFeatureFlag(boolean original) {
        return !DISABLE_DRC_AUDIO && original;
    }
}
