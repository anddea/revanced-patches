package app.morphe.extension.youtube.patches.utils;

import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;
import app.reseam.runtime.ToggleValue;
import app.morphe.extension.shared.settings.BaseAppSettings;
import app.reseam.runtime.Export;

import static app.morphe.extension.shared.utils.Utils.runOnMainThreadDelayed;

import android.app.Activity;

import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.shared.ui.RestartDialog;

@SuppressWarnings("unused")
public class InitializationPatch {
    private static final ToggleValue SETTINGS_INITIALIZED = BaseAppSettings.settingsInitialized;

    /**
     * Some layouts do not load until YouTube fetches its global configuration.
     * <p>
     * Show the first-run restart prompt only after that update, then allow another second for
     * YouTube to persist it before the user can restart.
     */
    @Export
    public static void onGlobalConfigUpdated() {
        if (SETTINGS_INITIALIZED.getValue()) {
            return;
        }
        SETTINGS_INITIALIZED.setValue(true);

        runOnMainThreadDelayed(() -> {
            Activity activity = Utils.getActivity();
            if (activity == null || activity.isFinishing()) {
                Logger.printInfo(() -> "Activity is unavailable, skipping first-run restart dialog");
                return;
            }
            RestartDialog.show(activity, YouTubeSettingsStrings.INSTANCE.getRevancedRestartFirstRun(), 500, false);
        }, 1000);
    }
}
