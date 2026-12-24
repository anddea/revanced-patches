package app.morphe.extension.shared.settings.preference;

import static app.morphe.extension.shared.utils.Utils.isSDKAbove;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import app.morphe.extension.shared.utils.Logger;
import app.reseam.runtime.Export;

public final class OpenDefaultAppSettings {

    @Export
    public static void open(Context context) {
        try {
            final Uri uri = Uri.parse("package:" + context.getPackageName());
            final Intent intent = isSDKAbove(31)
                    ? new Intent(android.provider.Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS, uri)
                    : new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri);
            context.startActivity(intent);
        } catch (Exception exception) {
            Logger.printException(() -> "OpenDefaultAppSettings Failed");
        }
    }
}
