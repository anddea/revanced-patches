package app.morphe.extension.shared.ui;

import app.morphe.extension.shared.settings.SharedSettingsStrings;

import android.app.Activity;

import app.reseam.runtime.ChoiceValue;
import app.reseam.runtime.ToggleValue;

/**
 * Asks the user to confirm a setting changed away from its default, and puts back the value from
 * before the change when they cancel. The default is the one in effect, which a patch may have
 * changed from the declared one.
 */
public final class ConfirmChangeDialog {

    public static void toggle(Activity activity, ToggleValue setting, String previous, String message) {
        if (setting.getValue() == setting.getDefault()) return;
        show(activity, message, () -> setting.setValue(Boolean.parseBoolean(previous)));
    }

    public static void choice(Activity activity, ChoiceValue setting, String previous, String message) {
        if (setting.getValue().equals(setting.getDefault())) return;
        show(activity, message, () -> setting.setValue(previous));
    }

    private static void show(Activity activity, String message, Runnable restore) {
        CustomDialog.create(
                activity,
                SharedSettingsStrings.INSTANCE.getRevancedConfirmUserDialogTitle(),
                message,
                null,
                null,
                () -> {},
                restore,
                null,
                null,
                true
        ).first.show();
    }
}
