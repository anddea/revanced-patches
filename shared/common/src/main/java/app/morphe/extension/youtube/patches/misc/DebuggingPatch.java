package app.morphe.extension.youtube.patches.misc;

import app.reseam.runtime.Export;

import app.morphe.extension.youtube.settings.MiscellaneousSettings;
import app.morphe.extension.shared.settings.SettingValues;

@SuppressWarnings("unused")
public class DebuggingPatch {

    @Export
    public static boolean enableWatchNextProcessingDelay() {
        return MiscellaneousSettings.enableWatchNextProcessingDelay.getValue();
    }

    @Export
    public static int getWatchNextProcessingDelay(int original) {
        return MiscellaneousSettings.enableWatchNextProcessingDelay.getValue()
                ? SettingValues.intValue(MiscellaneousSettings.watchNextProcessingDelay)
                : original;
    }
}
