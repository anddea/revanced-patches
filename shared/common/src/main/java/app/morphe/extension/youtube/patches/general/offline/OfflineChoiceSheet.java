/*
 * Copyright (C) 2026 lavinhoque33
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Licensed under the GNU General Public License v3.0.
 * Modified by lavinhoque33, 2026-12-08.
 * Written by lavinhoque33, 2026-12-05.
 */

package app.morphe.extension.youtube.patches.general.offline;

import android.app.Activity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;

import androidx.annotation.Nullable;

import java.util.function.IntConsumer;

import app.morphe.extension.shared.ui.SheetBottomDialog;

/**
 * Compact single-choice bottom sheet of the built-in downloader, on the {@link OfflineSheetFrame}: the downloader's
 * themed surface, optional Glass menus, a fixed title, rows that scroll and, when the choice has to be confirmed, a
 * fixed text OK action at the end of the footer.
 */
final class OfflineChoiceSheet {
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
     * @param confirm  True to apply the checked row with the OK action, false to apply the row as soon as it is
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

        ScrollView scroll = createRows(labels, selected, foreground, confirm);
        dialog = OfflineSheetFrame.create(activity, title, hint, foreground, scroll,
                confirm ? () -> finish(checkedIndex()) : null);
    }

    SheetBottomDialog.SlideDialog dialog() {
        return dialog;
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

        return OfflineSheetFrame.scrollOf(activity, group);
    }

    private RadioButton createRow(String label, int index, int foreground, boolean confirm) {
        RadioButton row = new RadioButton(activity);
        row.setText(label);
        OfflineSheetFrame.styleRow(row, foreground);

        // The group only moves the check; the choice is the row, so equal labels stay different choices.
        if (!confirm) row.setOnClickListener(view -> finish(index));
        return row;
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
}
