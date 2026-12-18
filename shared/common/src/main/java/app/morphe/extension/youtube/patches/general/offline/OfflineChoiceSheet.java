/*
 * Copyright (C) 2026 lavinhoque33
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Licensed under the GNU General Public License v3.0.
 * Written by lavinhoque33, 2026-12-05.
 */

package app.morphe.extension.youtube.patches.general.offline;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.Nullable;

import java.util.function.IntConsumer;

import app.morphe.extension.shared.ui.Dim;
import app.morphe.extension.shared.ui.SheetBottomDialog;
import app.morphe.extension.youtube.shared.PipDismissHelper;
import app.morphe.extension.youtube.utils.ThemeUtils;

/**
 * Compact single-choice bottom sheet of the built-in downloader: the downloader's themed surface with a handle, a
 * fixed title, rows that scroll and, when the choice has to be confirmed, a fixed OK button.
 * <p>
 * The sheet is a {@link SheetBottomDialog} dialog, so the Glass menus setting decides if it is glass. The rows are
 * the only part that scrolls: they take the height left by the title and the OK button inside the bounds of the
 * dialog window, so the last row can always be scrolled into view, in landscape and with large fonts too.
 */
final class OfflineChoiceSheet {
    private static final int ANIMATION_DURATION_MS = 180;

    private final Activity activity;
    private final SheetBottomDialog.SlideDialog dialog;
    private final RadioButton[] rows;
    private final IntConsumer onChosen;
    private boolean finished;

    /**
     * @param hint     Optional line under the title.
     * @param labels   One row for each, and the index of a row is what {@code onChosen} gets, so labels that are
     *                 the same text stay different choices.
     * @param selected Index of the row that starts checked.
     * @param confirm  True to apply the checked row with the OK button, false to apply the row as soon as it is
     *                 tapped. Back and a drag down close the sheet without a choice in both cases.
     * @param onChosen Gets the index of the chosen row once, after the sheet started to close.
     */
    static OfflineChoiceSheet show(Activity activity, String title, @Nullable String hint, String[] labels,
                                   int selected, int foreground, boolean confirm, IntConsumer onChosen) {
        OfflineChoiceSheet sheet = new OfflineChoiceSheet(activity, title, hint, labels, selected, foreground,
                confirm, onChosen);
        if (!activity.isFinishing() && !activity.isDestroyed()) sheet.dialog.show();
        return sheet;
    }

    private OfflineChoiceSheet(Activity activity, String title, @Nullable String hint, String[] labels,
                               int selected, int foreground, boolean confirm, IntConsumer onChosen) {
        this.activity = activity;
        this.onChosen = onChosen;
        rows = new RadioButton[labels.length];

        LinearLayout root = SheetBottomDialog.createMainLayout(activity, ThemeUtils.getDialogBackgroundColor());
        root.setPadding(0, 0, 0, Dim.dp8);
        root.addView(createHeader(title, hint, foreground));

        // Takes the height that is left after the title and the OK button, and no more than the rows need.
        root.addView(createRows(labels, selected, foreground, confirm),
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        if (confirm) root.addView(createConfirmButton(), confirmButtonParams());

        dialog = SheetBottomDialog.createSlideDialog(activity, root, ANIMATION_DURATION_MS);
        Window window = dialog.getWindow();
        if (window != null) window.setTitle(title);
        PipDismissHelper.dismissOnPip(dialog);
    }

    SheetBottomDialog.SlideDialog dialog() {
        return dialog;
    }

    private LinearLayout createHeader(String title, @Nullable String hint, int foreground) {
        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(Dim.dp16, 0, Dim.dp16, Dim.dp8);

        TextView heading = text(18, foreground);
        heading.setTypeface(Typeface.DEFAULT_BOLD);
        heading.setText(title);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) heading.setAccessibilityHeading(true);
        header.addView(heading);

        if (hint != null) {
            TextView subtitle = text(13, withAlpha(foreground, 0xAA));
            subtitle.setText(hint);
            header.addView(subtitle);
        }
        return header;
    }

    private ScrollView createRows(String[] labels, int selected, int foreground, boolean confirm) {
        RadioGroup group = new RadioGroup(activity);
        group.setOrientation(LinearLayout.VERTICAL);
        for (int index = 0; index < labels.length; index++) {
            rows[index] = createRow(labels[index], index, foreground, confirm);
            group.addView(rows[index], new RadioGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        if (selected >= 0 && selected < rows.length) rows[selected].setChecked(true);

        ScrollView scroll = new ScrollView(activity);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(group);
        return scroll;
    }

    private RadioButton createRow(String label, int index, int foreground, boolean confirm) {
        RadioButton row = new RadioButton(activity);
        row.setText(label);
        row.setTextSize(16);
        row.setTextColor(foreground);
        row.setButtonTintList(ColorStateList.valueOf(foreground));
        row.setMinHeight(Dim.dp48);
        row.setMinimumHeight(Dim.dp48);
        row.setPadding(Dim.dp16, 0, Dim.dp16, 0);

        GradientDrawable mask = new GradientDrawable();
        mask.setColor(Color.WHITE);
        row.setBackground(new RippleDrawable(ColorStateList.valueOf(withAlpha(foreground, 0x33)), null, mask));

        // The group only moves the check; the choice is the row, so equal labels stay different choices.
        if (!confirm) row.setOnClickListener(view -> finish(index));
        return row;
    }

    private Button createConfirmButton() {
        Button ok = OfflinePlaylistPicker.actionButton(activity, activity.getString(android.R.string.ok), true);
        ok.setOnClickListener(view -> finish(checkedIndex()));
        return ok;
    }

    private static LinearLayout.LayoutParams confirmButtonParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMargins(Dim.dp16, Dim.dp8, Dim.dp16, 0);
        return params;
    }

    private int checkedIndex() {
        for (int index = 0; index < rows.length; index++) {
            if (rows[index].isChecked()) return index;
        }
        return -1;
    }

    private void finish(int index) {
        if (finished || index < 0) return; // A second tap while the sheet slides away.
        finished = true;
        dialog.dismiss();
        onChosen.accept(index);
    }

    private TextView text(float sizeSp, int color) {
        TextView view = new TextView(activity);
        view.setTextSize(sizeSp);
        view.setTextColor(color);
        return view;
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }
}
