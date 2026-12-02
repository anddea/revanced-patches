package app.morphe.extension.shared.settings.preference;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import app.reseam.runtime.Export;

/**
 * Opens a web page, for the settings rows that link to one.
 */
public final class UrlLink {

    @Export
    public static void open(Context context, String url) {
        context.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
    }
}
