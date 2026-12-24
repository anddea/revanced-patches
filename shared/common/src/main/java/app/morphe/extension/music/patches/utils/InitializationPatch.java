package app.morphe.extension.music.patches.utils;

import app.morphe.extension.music.settings.MusicSettingsStrings;
import app.reseam.runtime.ToggleValue;
import app.morphe.extension.shared.settings.BaseAppSettings;
import app.reseam.runtime.Export;

import static app.morphe.extension.music.utils.RestartUtils.showRestartDialog;

import android.app.Activity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.lang.ref.WeakReference;

import app.morphe.extension.shared.utils.Utils;

@SuppressWarnings("unused")
public class InitializationPatch {
    private static final ToggleValue SETTINGS_INITIALIZED =
            BaseAppSettings.settingsInitialized;
    private static WeakReference<Activity> activityRef = new WeakReference<>(null);

    @Export
    public static void onCreate(@NonNull Activity mActivity) {
        if (!SETTINGS_INITIALIZED.getValue()) {
            activityRef = new WeakReference<>(mActivity);
        }
    }

    /**
     * The new layout is not loaded normally when the app is first installed.
     * (Also reproduced on unPatched YouTube Music)
     * <p>
     * To fix this, show the reboot dialog when the app is installed for the first time.
     */
    @Export
    public static void onLoggedIn(@Nullable String dataSyncId) {
        if (!SETTINGS_INITIALIZED.getValue()) {
            // User logged in.
            if (dataSyncId != null && dataSyncId.contains("||")) {
                SETTINGS_INITIALIZED.setValue(true);
                Utils.runOnMainThreadDelayed(() ->
                                showRestartDialog(activityRef.get(), MusicSettingsStrings.INSTANCE.getRevancedRestartFirstRun(), true),
                        2000
                );
            }
        }
    }
}
