/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Modification author(s):
 * - anddea (https://github.com/anddea)
 *
 * Originally ported from:
 * https://github.com/ReVanced/revanced-patches
 *
 * Licensed under the GNU General Public License v3.0.
 *
 * ------------------------------------------------------------------------
 * GPLv3 Section 7 – Additional Terms & Attribution Requirements
 * ------------------------------------------------------------------------
 *
 * This file contains substantial original work by the author(s) listed above.
 *
 * In accordance with Section 7 of the GNU General Public License v3.0,
 * the following additional terms apply to this file:
 *
 * 1. Source Credit Preservation (Section 7(b)): This specific copyright notice
 *    and the list of original authors above must be preserved in any copy
 *    or derivative work. You may add your own copyright notice below it,
 *    but you may not remove the original one.
 *
 * 2. Origin & Modification Marking (Section 7(c)): Modified versions must be
 *    clearly marked as such (e.g., by adding a "Modified by" line or a new
 *    copyright notice) and must not be misrepresented as the original work.
 *
 * 3. Version Control Attribution (Section 7(b)): Any ports or substantial
 *    modifications must retain historical authorship credit in version control
 *    systems (e.g., Git), listing original author(s) appropriately and
 *    modifiers as committers or co-authors.
 *
 * 4. User Interface Attribution (Section 7(b)): Any works containing or
 *    derived from this material must maintain a visible credit or
 *    acknowledgment to the original author(s) within the application's
 *    user interface (e.g., in an "About" or "Credits" section).
 */

package app.morphe.extension.shared.ui;

import java.util.function.IntConsumer;

import android.app.Dialog;
import android.content.Context;
import android.util.Pair;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import app.morphe.extension.shared.utils.BaseThemeUtils;
import app.morphe.extension.shared.settings.RvxSettingsAccent;
import app.morphe.extension.shared.utils.ResourceUtils;

/**
 * A styled single choice dialog with a custom checkmark indicator.
 */
public final class CustomListDialog {

    public static final int ID_REVANCED_CHECK_ICON =
            ResourceUtils.getIdIdentifier("revanced_check_icon");
    public static final int ID_REVANCED_CHECK_ICON_PLACEHOLDER =
            ResourceUtils.getIdIdentifier("revanced_check_icon_placeholder");
    public static final int ID_REVANCED_ITEM_TEXT =
            ResourceUtils.getIdIdentifier("revanced_item_text");
    public static final int LAYOUT_REVANCED_CUSTOM_LIST_ITEM_CHECKED =
            ResourceUtils.getLayoutIdentifier("revanced_custom_list_item_checked");

    public static final int ID_MORPHE_CHECK_ICON = ID_REVANCED_CHECK_ICON;
    public static final int ID_MORPHE_CHECK_ICON_PLACEHOLDER = ID_REVANCED_CHECK_ICON_PLACEHOLDER;
    public static final int ID_MORPHE_ITEM_TEXT = ID_REVANCED_ITEM_TEXT;
    public static final int LAYOUT_MORPHE_CUSTOM_LIST_ITEM_CHECKED = LAYOUT_REVANCED_CUSTOM_LIST_ITEM_CHECKED;

    public static final int DRAWABLE_CHECKMARK =
            ResourceUtils.getDrawableIdentifier("yt_outline_check_black_24");
    public static final int DRAWABLE_CHECKMARK_BOLD =
            ResourceUtils.getDrawableIdentifier("yt_outline_experimental_check_vd_theme_24");

    /**
     * Custom ArrayAdapter to handle checkmark visibility.
     */
    public static class CheckedListAdapter extends ArrayAdapter<CharSequence> {
        private static class SubViewDataContainer {
            ImageView checkIcon;
            View placeholder;
            TextView itemText;
        }

        final int layoutResourceId;
        final CharSequence[] entryValues;
        String selectedValue;

        public CheckedListAdapter(Context context, int resource,
                                          CharSequence[] entries,
                                          CharSequence[] entryValues,
                                          String selectedValue) {
            super(context, resource, entries);
            this.layoutResourceId = resource;
            this.entryValues = entryValues;
            this.selectedValue = selectedValue;
        }

        @NonNull
        @Override
        public View getView(int position, View convertView, @NonNull ViewGroup parent) {
            View view = convertView;
            SubViewDataContainer holder;

            if (view == null) {
                LayoutInflater inflater = LayoutInflater.from(getContext());
                view = inflater.inflate(layoutResourceId, parent, false);
                holder = new SubViewDataContainer();
                holder.checkIcon = view.findViewById(ID_REVANCED_CHECK_ICON);
                holder.placeholder = view.findViewById(ID_REVANCED_CHECK_ICON_PLACEHOLDER);
                holder.itemText = view.findViewById(ID_REVANCED_ITEM_TEXT);
                view.setTag(holder);
            } else {
                holder = (SubViewDataContainer) view.getTag();
            }

            CharSequence itemText = getItem(position);
            holder.itemText.setText(itemText);
            holder.itemText.setTextColor(RvxSettingsAccent.dialogColor(getContext(), "foreground", BaseThemeUtils.getAppForegroundColor()));

            // Show or hide checkmark and placeholder.
            String currentValue = entryValues[position].toString();
            boolean isSelected = currentValue.equals(selectedValue);
            holder.checkIcon.setVisibility(isSelected ? View.VISIBLE : View.GONE);
            holder.checkIcon.setColorFilter(RvxSettingsAccent.dialogColor(getContext(), "primary", BaseThemeUtils.getAppForegroundColor()));
            holder.placeholder.setVisibility(isSelected ? View.GONE : View.VISIBLE);

            return view;
        }

        public void setSelectedValue(String value) {
            this.selectedValue = value;
        }
    }

    /**
     * Creates the styled single choice dialog without showing it, for any preference.
     * Picking an entry passes its index to {@code onSelected} and dismisses the dialog.
     */
    public static Dialog createListDialog(Context context, String title,
                                          CharSequence[] entries, CharSequence[] entryValues,
                                          @Nullable String selectedValue, IntConsumer onSelected) {
        return createListDialog(context, title, entries, entryValues, selectedValue, onSelected,
                null, null);
    }

    /**
     * @param neutralText  The text of an extra button, or null for none.
     * @param neutralClick What the extra button does.
     */
    public static Dialog createListDialog(Context context, String title,
                                          CharSequence[] entries, CharSequence[] entryValues,
                                          @Nullable String selectedValue, IntConsumer onSelected,
                                          @Nullable CharSequence neutralText,
                                          @Nullable Runnable neutralClick) {
        // Create ListView.
        ListView listView = new ListView(context);
        listView.setId(android.R.id.list);
        listView.setChoiceMode(ListView.CHOICE_MODE_SINGLE);
        listView.setDividerHeight(0);

        // Create custom adapter for the ListView.
        CheckedListAdapter adapter = new CheckedListAdapter(
                context,
                LAYOUT_REVANCED_CUSTOM_LIST_ITEM_CHECKED,
                entries,
                entryValues,
                selectedValue
        );
        listView.setAdapter(adapter);

        // Set checked item.
        if (selectedValue != null) {
            for (int i = 0, length = entryValues.length; i < length; i++) {
                if (selectedValue.equals(entryValues[i].toString())) {
                    listView.setItemChecked(i, true);
                    listView.setSelection(i);
                    break;
                }
            }
        }

        // Create the custom dialog without OK button.
        Pair<Dialog, LinearLayout> dialogPair = CustomDialog.create(
                context,
                title,
                null,
                null,
                null,
                null,
                () -> {}, // Cancel button action.
                neutralText == null ? null : neutralText.toString(),
                neutralClick,
                true
        );

        Dialog dialog = dialogPair.first;

        // Add the ListView to the main layout.
        LinearLayout mainLayout = dialogPair.second;
        LinearLayout.LayoutParams listViewParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1.0f
        );
        mainLayout.addView(listView, mainLayout.getChildCount() - 1, listViewParams);

        // Handle item click to select value and dismiss dialog.
        listView.setOnItemClickListener((parent, view, position, id) -> {
            onSelected.accept(position);
            dialog.dismiss();
        });

        return dialog;
    }
}
