/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.extension.shared.settings.preference;

import app.morphe.extension.shared.settings.SharedSettingsStrings;

import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.util.Pair;
import android.util.TypedValue;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import app.morphe.extension.shared.ui.CustomDialog;
import app.morphe.extension.shared.ui.Dim;

/**
 * A dialog with a slider for each of several settings, below a preview that follows the sliders.
 * The settings are saved together when the dialog is confirmed.
 */
public abstract class SeekBarsPreviewDialog {

    /**
     * @return The settings of the sliders, in the order they are shown.
     */
    protected abstract SeekBarSize[] getSizes();

    /**
     * @return The titles of the sliders, in the same order as the settings.
     */
    protected abstract String[] getTitles();

    /**
     * @param values The values of the sliders, in the same order as the settings,
     *               changed in place as the sliders move.
     * @return The preview shown above the sliders, with the width of the dialog.
     */
    protected abstract View createPreview(Context context, int[] values);

    /**
     * Called when the dialog opens and when a slider moves.
     */
    protected void updatePreview(View preview, int[] values) {
        preview.invalidate();
    }

    public void show(Context context, String title) {
        TypedValue accent = new TypedValue();
        context.getTheme().resolveAttribute(android.R.attr.colorAccent, accent, true);
        final int accentColor = accent.data;

        final SeekBarSize[] sizes = getSizes();
        final String[] titles = getTitles();
        final int[] pending = new int[sizes.length];
        for (int i = 0; i < sizes.length; i++) {
            pending[i] = sizes[i].value();
        }

        View preview = createPreview(context, pending);
        Runnable update = () -> updatePreview(preview, pending);

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, Dim.dp8, 0, Dim.dp8);
        content.addView(preview, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);

        SeekBar[] seekBars = new SeekBar[sizes.length];
        for (int i = 0; i < sizes.length; i++) {
            final int index = i;
            final SeekBarSize size = sizes[i];

            TextView titleView = new TextView(context);
            titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            TextView value = new TextView(context);
            value.setTextColor(accentColor);
            value.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            titleView.setText(titles[i]);
            value.setText(size.label(pending[i]));

            LinearLayout titleRow = new LinearLayout(context);
            titleRow.setOrientation(LinearLayout.HORIZONTAL);
            titleRow.addView(titleView, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            titleRow.addView(value, LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);

            SeekBar seekBar = new SeekBar(context);
            seekBar.setMax(size.steps());
            seekBar.setProgress(size.progress(pending[i]));
            seekBar.setProgressTintList(ColorStateList.valueOf(accentColor));
            seekBar.setThumbTintList(ColorStateList.valueOf(accentColor));
            seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                    pending[index] = size.valueAt(progress);
                    value.setText(size.label(pending[index]));
                    update.run();
                }

                @Override public void onStartTrackingTouch(SeekBar bar) {}
                @Override public void onStopTrackingTouch(SeekBar bar) {}
            });
            seekBars[i] = seekBar;

            LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            titleParams.topMargin = Dim.dp8;
            content.addView(titleRow, titleParams);
            content.addView(seekBar, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        }
        update.run();

        Pair<Dialog, LinearLayout> dialogPair = CustomDialog.create(
                context,
                title,
                null,
                null,
                null,
                () -> {
                    for (int i = 0; i < sizes.length; i++) {
                        sizes[i].save(pending[i]);
                    }
                },
                () -> {},
                SharedSettingsStrings.INSTANCE.getRevancedSettingsReset(),
                () -> {
                    for (int i = 0; i < sizes.length; i++) {
                        seekBars[i].setProgress(sizes[i].progress(sizes[i].defaultValue()));
                    }
                },
                false
        );

        // Insert the content between the title (index 0) and the buttons (index 1).
        dialogPair.second.addView(content, 1);
        dialogPair.first.show();
    }
}
