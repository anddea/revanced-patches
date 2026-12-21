/*
 * Copyright (C) 2026 lavinhoque33
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Licensed under the GNU General Public License v3.0.
 * Modified by lavinhoque33, 2026-11-10.
 * Modified by lavinhoque33, 2026-11-30.
 * Written by lavinhoque33, 2026-10-20.
 */

package app.morphe.extension.youtube.patches.general.offline;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.graphics.drawable.InsetDrawable;
import android.widget.CompoundButton;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Switch;

import androidx.annotation.Nullable;

import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.IntConsumer;

import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.settings.*;

/**
 * Icons and dialogs shared by the offline library and player, drawn like the rest of the RVX screens.
 */
final class OfflineUi {
    static Drawable styledDrawable(String name) {
        int id = Utils.getResourceIdentifier(name, "drawable");
        return id == 0 ? null : Utils.getContext().getDrawable(id);
    }

    /** Where the content of an option panel starts: the title text, and the icon of an option row. */
    private static final int CONTENT_START_DP = 16;

    /** The icon of an option row, and the gap between the icon and the title next to it. */
    private static final int OPTION_ICON_DP = 24;

    /**
     * How far the mark of a stock check box or radio button sits inside its drawable. The drawable is drawn at the
     * very start of the view, whatever the view padding is, so the mark is this far from the panel edge.
     */
    private static final int BUTTON_MARK_INSET_DP = 5;

    private OfflineUi() {
    }

    /**
     * Moves the mark of a check box or radio button to the start of the panel content, where the title text starts,
     * instead of next to the panel edge. The text moves with it, and the row keeps its size and its tap target.
     * <p>
     * Call it before the button tint is set.
     */
    static void alignButtonToContentStart(CompoundButton button) {
        Drawable drawable = button.getButtonDrawable();
        if (drawable == null) return;

        int inset = Utils.dipToPixels(CONTENT_START_DP - BUTTON_MARK_INSET_DP);
        boolean rtl = button.getResources().getConfiguration().getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
        button.setButtonDrawable(rtl
                ? new InsetDrawable(drawable, 0, 0, inset, 0)
                : new InsetDrawable(drawable, inset, 0, 0, 0));
    }

    /**
     * The start padding that puts the text of a check box on the title of an option row, which is after the icon
     * when icons are on. Call it after {@link #alignButtonToContentStart}.
     */
    static int textStartPadding(CompoundButton button, boolean showIcons) {
        if (!showIcons) return Utils.dipToPixels(CONTENT_START_DP);

        int titleStart = Utils.dipToPixels(CONTENT_START_DP + OPTION_ICON_DP + CONTENT_START_DP);
        Drawable drawable = button.getButtonDrawable();
        int buttonWidth = drawable == null ? 0 : drawable.getIntrinsicWidth();
        return Math.max(0, titleStart - buttonWidth);
    }

    /**
     * Icons YouTube ships itself, so they match the rest of the app. The first one this version of the
     * app has is used, otherwise the drawable of the same name that the patch ships.
     */
    private static final Map<String, String[]> STOCK_ICONS = Map.of(
            "closed_captions", new String[]{
                    "yt_outline_experimental_closed_captions_vd_theme_24",
                    "yt_outline_closed_caption_vd_theme_24"});

    /**
     * @param name Name of a drawable shipped by the patch, without the {@code revanced_offline_} prefix.
     * @return The drawable tinted with {@code color}.
     */
    static Drawable icon(Context context, String name, int color) {
        Drawable drawable = stockIcon(context, name);
        if (drawable == null) {
            drawable = context.getDrawable(
                    Utils.getResourceIdentifierOrThrow(context, "revanced_offline_" + name, "drawable"));
        }
        if (drawable != null) {
            drawable = drawable.mutate();
            drawable.setTint(color);
        }
        return drawable;
    }

    @Nullable
    private static Drawable stockIcon(Context context, String name) {
        String[] candidates = STOCK_ICONS.get(name);
        if (candidates == null) return null;

        for (String candidate : candidates) {
            int id = Utils.getResourceIdentifier(context, candidate, "drawable");
            if (id == 0) continue;

            try {
                Drawable drawable = context.getDrawable(id);
                if (drawable != null) return drawable;
            } catch (RuntimeException ex) {
                // The app's own themed icon could not be inflated here: use the bundled one.
                Logger.printInfo(() -> "Could not load the stock icon " + candidate, ex);
            }
        }
        return null;
    }

    /**
     * One option row: an icon if the setting asks for icons, the title, and an optional summary line.
     *
     * @param summary Null for no summary line.
     * @return The row, ready for a control at its end; the summary view if there is one.
     */
    private static OptionRow optionRow(Context context, LinearLayout parent, String iconName, String title,
                                       @Nullable String summary, int foreground, boolean enabled) {
        int padding = Utils.dipToPixels(16);
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(padding, Utils.dipToPixels(10), padding, Utils.dipToPixels(10));
        row.setAlpha(enabled ? 1f : 0.4f);

        boolean showIcons = OfflineDownloadsSettings.offlineShowOptionIcons.getValue();
        if (showIcons) {
            ImageView image = new ImageView(context);
            image.setImageDrawable(icon(context, iconName, foreground));
            int iconSize = Utils.dipToPixels(24);
            row.addView(image, new LinearLayout.LayoutParams(iconSize, iconSize));
        }

        LinearLayout labels = new LinearLayout(context);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.setPadding(showIcons ? padding : 0, 0, padding, 0);
        TextView heading = new TextView(context);
        heading.setText(title);
        heading.setTextSize(16);
        heading.setTextColor(foreground);
        labels.addView(heading);

        TextView caption = null;
        if (summary != null) {
            caption = new TextView(context);
            caption.setText(summary);
            caption.setTextSize(13);
            caption.setTextColor(foreground);
            caption.setAlpha(0.7f);
            labels.addView(caption);
        }
        row.addView(labels, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        parent.addView(row);
        return new OptionRow(row, caption);
    }

    private record OptionRow(LinearLayout row, @Nullable TextView caption) {
    }

    /** Optional icon, wrapping title/summary and a textless switch, shared by download pickers. */
    static Switch toggleRow(Context context, LinearLayout parent, String iconName, String title,
                            String summary, int foreground, boolean enabled, boolean checked) {
        OptionRow option = optionRow(context, parent, iconName, title,
                summary.isEmpty() ? null : summary, foreground, enabled);

        Switch toggle = new Switch(context);
        toggle.setContentDescription(title);
        toggle.setEnabled(enabled);
        toggle.setChecked(enabled && checked);
        option.row().addView(toggle);
        option.row().setOnClickListener(view -> {
            if (toggle.isEnabled()) toggle.toggle();
        });
        return toggle;
    }

    /**
     * An option row that opens a choice when tapped, with the current choice as its summary line.
     *
     * @return The summary view, to show the choice once it changed.
     */
    static TextView choiceRow(Context context, LinearLayout parent, String iconName, String title,
                              String choice, int foreground, Runnable onClick) {
        OptionRow option = optionRow(context, parent, iconName, title, choice, foreground, true);
        option.row().setOnClickListener(view -> onClick.run());
        return option.caption();
    }

    /**
     * Shows the choices as a list with a check mark behind the selected one.
     *
     * @param title Optional dialog title.
     */
    static AlertDialog showChoices(Activity activity, @Nullable String title, String[] labels, int selected,
                                   int foreground, IntConsumer onChosen) {
        return showChoices(activity, title, labels, selected, foreground, onChosen, null);
    }

    static AlertDialog showChoices(Activity activity, @Nullable String title, String[] labels, int selected,
                                   int foreground, IntConsumer onChosen,
                                   @Nullable BiConsumer<TextView, Integer> decorate) {
        final int padding = Utils.dipToPixels(24);
        final int checkSize = Utils.dipToPixels(24);

        ListView list = new ListView(activity);
        list.setDivider(null);
        list.setAdapter(new BaseAdapter() {
            @Override
            public int getCount() {
                return labels.length;
            }

            @Override
            public Object getItem(int position) {
                return labels[position];
            }

            @Override
            public long getItemId(int position) {
                return position;
            }

            @Override
            public View getView(int position, @Nullable View convertView, ViewGroup parent) {
                LinearLayout row = new LinearLayout(activity);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setMinimumHeight(Utils.dipToPixels(52));
                row.setPadding(padding, 0, padding, 0);

                TextView text = new TextView(activity);
                text.setText(labels[position]);
                text.setTextColor(foreground);
                text.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
                if (decorate != null) decorate.accept(text, position);
                row.addView(text, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                ImageView check = new ImageView(activity);
                check.setImageDrawable(icon(activity, "check", foreground));
                check.setVisibility(position == selected ? View.VISIBLE : View.INVISIBLE);
                row.addView(check, new LinearLayout.LayoutParams(checkSize, checkSize));
                return row;
            }
        });

        AlertDialog.Builder builder = Utils.getDialogBuilder(activity).setView(list);
        if (title != null) builder.setTitle(title);
        AlertDialog dialog = builder.create();
        list.setOnItemClickListener((parent, view, position, id) -> {
            dialog.dismiss();
            onChosen.accept(position);
        });
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(dialogBackground(foreground));
        }
        return dialog;
    }

    private static Drawable dialogBackground(int foreground) {
        // Dark text on a light dialog and light text on a dark one.
        final boolean darkText = Color.luminance(foreground) < 0.5f;
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(Utils.dipToPixels(28));
        shape.setColor(darkText ? 0xFFF1F1F1 : 0xFF282828);
        return shape;
    }
}
