package app.morphe.extension.youtube.sponsorblock.ui;

import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;
import static app.morphe.extension.shared.utils.Utils.isSDKAbove;

import android.app.Activity;
import android.text.InputType;
import android.util.TypedValue;
import android.widget.EditText;

import app.morphe.extension.shared.ui.CustomDialog;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.sponsorblock.SponsorBlockSettings;
import app.reseam.runtime.Export;

public final class SponsorBlockImportExportDialog {

    /**
     * Warns that the export holds the private user ID, as the row's summary.
     */
    @Export
    public static String summary() {
        return (SponsorBlockSettings.userHasSBPrivateId() ? YouTubeSettingsStrings.INSTANCE.getRevancedSbSettingsIeSumWarning() : YouTubeSettingsStrings.INSTANCE.getRevancedSbSettingsIeSum());
    }

    @Export
    public static void show(Activity activity) {
        EditText editText = new EditText(activity);
        editText.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        if (isSDKAbove(26)) {
            editText.setAutofillHints((String) null);
        }
        editText.setTextSize(TypedValue.COMPLEX_UNIT_PT, 7); // Use a smaller font to reduce text wrap.
        editText.setText(SponsorBlockSettings.exportDesktopSettings());

        CustomDialog.create(
                activity,
                YouTubeSettingsStrings.INSTANCE.getRevancedPreferenceScreenImportExportTitle(), // Title.
                null,     // No message, EditText replaces it.
                editText, // Pass the EditText.
                YouTubeSettingsStrings.INSTANCE.getRevancedSettingsImport(), // OK button text.
                () -> SponsorBlockSettings.importDesktopSettings(editText.getText().toString()),
                () -> {
                }, // Cancel button action (dismiss only).
                YouTubeSettingsStrings.INSTANCE.getRevancedSettingsImportCopy(), // Neutral button text (Copy).
                () -> {
                    try {
                        Utils.setClipboard(editText.getText().toString());
                    } catch (Exception ex) {
                        Logger.printException(() -> "Copy settings failure", ex);
                    }
                },
                true // Dismiss dialog when onNeutralClick.
        ).first.show();
    }
}
