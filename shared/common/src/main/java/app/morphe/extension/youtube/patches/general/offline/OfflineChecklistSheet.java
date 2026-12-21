/*
 * Copyright (C) 2026 lavinhoque33
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Licensed under the GNU General Public License v3.0.
 * Written by lavinhoque33, 2026-12-08.
 */

package app.morphe.extension.youtube.patches.general.offline;

import android.app.Activity;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.LinearLayout;

import androidx.annotation.Nullable;

import app.morphe.extension.shared.ui.SheetBottomDialog;

/**
 * Compact multi-select bottom sheet of the built-in downloader, on the {@link OfflineSheetFrame}: the same surface
 * as {@link OfflineChoiceSheet}, with a check box on every row.
 * <p>
 * Each tap goes to the {@link Listener} at once, so the caller's selection is always the checked rows, and Back, a
 * drag down and the OK action all close the sheet with what is checked. A tap that the listener refuses leaves the
 * row as it was.
 */
final class OfflineChecklistSheet {
    interface Listener {
        /** @return False to refuse the change; the row then goes back to its previous state. */
        boolean onToggle(int index, boolean checked);
    }

    private final Activity activity;
    private final SheetBottomDialog.SlideDialog dialog;

    /**
     * @param hint    Optional line under the title.
     * @param labels  One row for each; the index of a row is what the listener gets.
     * @param checked The rows that start checked, one flag for each label.
     */
    static OfflineChecklistSheet show(Activity activity, String title, @Nullable String hint, String[] labels,
                                      boolean[] checked, int foreground, Listener listener) {
        OfflineChecklistSheet sheet = new OfflineChecklistSheet(activity, title, hint, labels, checked, foreground,
                listener);
        if (!activity.isFinishing() && !activity.isDestroyed()) sheet.dialog.show();
        return sheet;
    }

    private OfflineChecklistSheet(Activity activity, String title, @Nullable String hint, String[] labels,
                                  boolean[] checked, int foreground, Listener listener) {
        this.activity = activity;

        LinearLayout rows = new LinearLayout(activity);
        rows.setOrientation(LinearLayout.VERTICAL);
        for (int index = 0; index < labels.length; index++) {
            rows.addView(createRow(labels[index], checked[index], index, foreground, listener),
                    new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        dialog = OfflineSheetFrame.create(activity, title, hint, foreground,
                OfflineSheetFrame.scrollOf(activity, rows), this::close);
    }

    SheetBottomDialog.SlideDialog dialog() {
        return dialog;
    }

    private CheckBox createRow(String label, boolean checked, int index, int foreground, Listener listener) {
        CheckBox row = new CheckBox(activity);
        row.setText(label);
        row.setChecked(checked);
        OfflineSheetFrame.styleRow(row, foreground);

        row.setOnClickListener(view -> {
            boolean nowChecked = row.isChecked();
            if (!listener.onToggle(index, nowChecked)) row.setChecked(!nowChecked);
        });
        return row;
    }

    private void close() {
        dialog.dismiss();
    }
}
