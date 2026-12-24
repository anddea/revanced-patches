package app.morphe.extension.shared.ui;


import android.content.Context;


/**
 * Shows the text of a settings row that explains a feature, in the form the row showed it.
 */
public final class AboutDialog {

    public static void show(Context context, String title, String message) {
        CustomDialog.create(context, title, message, null, null, () -> { }, null, null, null, true).first.show();
    }
}
