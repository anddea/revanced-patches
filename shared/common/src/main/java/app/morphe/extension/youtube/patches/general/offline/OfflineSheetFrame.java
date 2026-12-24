/*
 * Copyright (C) 2026 lavinhoque33
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Licensed under the GNU General Public License v3.0.
 */

package app.morphe.extension.youtube.patches.general.offline;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.Nullable;

import app.morphe.extension.shared.ui.Dim;
import app.morphe.extension.shared.ui.SheetBottomDialog;
import app.morphe.extension.shared.ui.ViewAnimations;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.shared.PipDismissHelper;
import app.morphe.extension.youtube.utils.ThemeUtils;

/**
 * The surface that the compact sheets of the built-in downloader share: the downloader's themed panel with a handle,
 * a fixed title and hint, rows that scroll and, when asked, a fixed text OK action at the end of the footer.
 * <p>
 * The panel is a {@link SheetBottomDialog} dialog, so the Glass menus setting decides if it is glass, and the
 * downloader's own colors fill it when Glass menus are off. The rows are the only part that scrolls: they take the
 * height left by the title and the OK action inside the bounds of the dialog window, so the last row can always be
 * scrolled into view, in landscape and with large fonts too.
 */
final class OfflineSheetFrame {
    private static final int ANIMATION_DURATION_MS = 180;

    private OfflineSheetFrame() {
    }

    /**
     * @param rows      The scrolling rows, from {@link #scrollOf}.
     * @param onConfirm What the fixed OK action does, or null to have no OK action.
     */
    static SheetBottomDialog.SlideDialog create(Activity activity, String title, @Nullable String hint,
                                                int foreground, ScrollView rows, @Nullable Runnable onConfirm) {
        LinearLayout root = SheetBottomDialog.createMainLayout(activity, ThemeUtils.getDialogBackgroundColor());
        root.setPadding(0, 0, 0, Dim.dp8);
        root.addView(createHeader(activity, title, hint, foreground));

        // Takes the height that is left after the title and the OK action, and no more than the rows need.
        root.addView(rows, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        if (onConfirm != null) {
            Button ok = createConfirmButton(activity, foreground);
            ok.setOnClickListener(view -> onConfirm.run());
            root.addView(ok, confirmButtonParams());
        }

        SheetBottomDialog.SlideDialog dialog = SheetBottomDialog.createSlideDialog(activity, root,
                ANIMATION_DURATION_MS);
        Window window = dialog.getWindow();
        if (window != null) window.setTitle(title);
        PipDismissHelper.dismissOnPip(dialog);
        return dialog;
    }

    static ScrollView scrollOf(Activity activity, View rows) {
        ScrollView scroll = new ScrollView(activity);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(rows);
        return scroll;
    }

    /**
     * A 48 dp row in the sheet foreground, with the mark at the start of the title text and a ripple that reads
     * on light, dark and Glass surfaces.
     */
    static void styleRow(CompoundButton row, int foreground) {
        row.setTextSize(16);
        row.setTextColor(foreground);
        OfflineUi.alignButtonToContentStart(row);
        row.setButtonTintList(ColorStateList.valueOf(foreground));
        row.setMinHeight(Dim.dp48);
        row.setMinimumHeight(Dim.dp48);
        row.setPadding(Dim.dp16, 0, Dim.dp16, 0);

        GradientDrawable mask = new GradientDrawable();
        mask.setColor(Color.WHITE);
        row.setBackground(new RippleDrawable(ColorStateList.valueOf(withAlpha(foreground, 0x33)), null, mask));
    }

    private static LinearLayout createHeader(Activity activity, String title, @Nullable String hint,
                                             int foreground) {
        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(Dim.dp16, 0, Dim.dp16, Dim.dp8);

        TextView heading = text(activity, 18, foreground);
        heading.setTypeface(Typeface.DEFAULT_BOLD);
        heading.setText(title);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) heading.setAccessibilityHeading(true);
        header.addView(heading);

        if (hint != null) {
            TextView subtitle = text(activity, 13, withAlpha(foreground, 0xAA));
            subtitle.setText(hint);
            header.addView(subtitle);
        }
        return header;
    }

    /**
     * The OK of a sheet: borderless text in the dialog button typography and the sheet foreground, so it reads on
     * light, dark and Glass surfaces. It keeps a 48 dp touch target.
     */
    private static Button createConfirmButton(Activity activity, int foreground) {
        Button ok = new Button(Utils.getDialogBuilder(activity).getContext(), null,
                android.R.attr.buttonBarButtonStyle);
        ok.setText(activity.getString(android.R.string.ok));
        ok.setTextColor(foreground);
        ok.setMinHeight(Dim.dp48);
        ok.setMinimumHeight(Dim.dp48);
        ok.setMinWidth(Dim.dp(64));
        ok.setMinimumWidth(Dim.dp(64));
        ok.setPadding(Dim.dp12, 0, Dim.dp12, 0);

        GradientDrawable mask = new GradientDrawable();
        mask.setColor(Color.WHITE);
        mask.setCornerRadius(Dim.dp20);
        ok.setBackground(new RippleDrawable(ColorStateList.valueOf(withAlpha(foreground, 0x33)), null, mask));
        ViewAnimations.applyPressEffect(ok);
        return ok;
    }

    private static LinearLayout.LayoutParams confirmButtonParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.gravity = Gravity.END;
        params.setMarginEnd(Dim.dp4);
        return params;
    }

    private static TextView text(Activity activity, float sizeSp, int color) {
        TextView view = new TextView(activity);
        view.setTextSize(sizeSp);
        view.setTextColor(color);
        return view;
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }
}
