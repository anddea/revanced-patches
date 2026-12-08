package app.morphe.extension.shared.ui;

import android.content.Context;

import app.morphe.extension.shared.settings.BaseAppSettings;
import app.reseam.runtime.Reseam;
import app.reseam.runtime.ui.Ui;

/**
 * The branded components of this bundle, in the settings screen's theme.
 */
public final class BrandUi {

    public static Ui of(Context context) {
        return Reseam.bundle(BaseAppSettings.debug.getBundle()).ui(context);
    }
}
