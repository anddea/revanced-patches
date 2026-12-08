/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/4002
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.music.settings.preference;

import app.morphe.extension.music.settings.MusicSettingsStrings;

import android.app.Dialog;
import android.content.Context;
import android.text.InputType;
import android.util.Pair;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import app.morphe.extension.shared.utils.BaseThemeUtils;
import app.morphe.extension.shared.ui.CustomDialog;
import app.morphe.extension.shared.ui.Dim;

/** A dialog that edits several lyrics settings together, with save and reset buttons. */
final class LyricsFieldsDialog {

    private final Context context;
    private final LinearLayout content;

    LyricsFieldsDialog(Context context) {
        this.context = context;
        content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
    }

    void addLabel(String text) {
        TextView label = new TextView(context);
        label.setText(text);
        label.setTextColor(BaseThemeUtils.getAppForegroundColor());
        label.setTextSize(14);
        label.setPadding(0, Dim.dp12, 0, Dim.dp8);
        content.addView(label);
    }

    /** A field label, such as the format hint, in the dimmed note style the dictionaries use. */
    void addNoteLabel(String text) {
        TextView label = new TextView(context);
        label.setText(text);
        label.setTextColor(withAlpha(BaseThemeUtils.getAppForegroundColor(), 0x99));
        label.setTextSize(14);
        label.setPadding(0, Dim.dp12, 0, Dim.dp8);
        content.addView(label);
    }

    private static int withAlpha(int color, int alpha) {
        return (alpha << 24) | (color & 0x00FFFFFF);
    }

    EditText addInput(String label, String value, int inputType) {
        addLabel(label);
        EditText input = ThemedInput.create(context);
        input.setInputType(inputType);
        input.setText(value);
        content.addView(input);
        return input;
    }

    EditText addNumberInput(String label, Number value, boolean decimal) {
        return addInput(label, value.toString(), InputType.TYPE_CLASS_NUMBER
                | (decimal ? InputType.TYPE_NUMBER_FLAG_DECIMAL : 0));
    }

    void show(String title, Runnable onSave, Runnable onReset) {
        Pair<Dialog, LinearLayout> pair = CustomDialog.create(context,
                title, null, null,
                MusicSettingsStrings.INSTANCE.getRevancedSettingsSave(), onSave,
                () -> {},
                MusicSettingsStrings.INSTANCE.getRevancedSettingsReset(), onReset,
                true);
        ScrollView scroll = new ScrollView(context);
        scroll.addView(content);
        // Sizing to content would push the buttons off a short screen.
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.0f);
        scrollParams.bottomMargin = Dim.dp12;
        pair.second.addView(scroll, Math.max(0, pair.second.getChildCount() - 1), scrollParams);
        pair.first.show();
    }

    static String text(EditText input) {
        return input.getText().toString().trim();
    }
}
