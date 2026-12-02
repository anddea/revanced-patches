package app.morphe.extension.youtube.settings.preference;

import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;
import static app.morphe.extension.shared.utils.Utils.dipToPixels;

import android.app.Dialog;
import android.content.Context;
import android.content.res.Configuration;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.DisplayMetrics;
import android.util.Pair;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;

import androidx.annotation.Nullable;

import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Predicate;

import app.morphe.extension.shared.ui.CustomDialog;
import app.morphe.extension.shared.ui.CustomListDialog;
import app.morphe.extension.shared.utils.Utils;
import app.reseam.runtime.TextValue;

/**
 * Picks the external downloader: the known apps that are preferred or installed, then a field
 * for the package name of any other app.
 */
final class ExternalDownloaderDialog {

    /**
     * A row of the list. The last row has no package and stands for any other app.
     */
    record App(String name, @Nullable String packageName) {
    }

    private static final String OTHER = "OTHER";

    private ExternalDownloaderDialog() {
    }

    /**
     * @param known        If a package is one of the downloaders RVX knows, shown or not.
     * @param warnIfMissing Shows a warning and returns true if the package is not installed.
     */
    static void show(Context context, String title, TextValue setting, List<App> apps,
                     Predicate<String> known, BiPredicate<Context, String> warnIfMissing) {
        final CharSequence[] entries = apps.stream().map(App::name).toArray(CharSequence[]::new);
        final CharSequence[] entryValues = apps.stream()
                .map(app -> app.packageName() != null ? app.packageName() : OTHER)
                .toArray(CharSequence[]::new);
        final String packageName = setting.getValue();
        final boolean usingCustomDownloader = !known.test(packageName);

        LinearLayout contentLayout = new LinearLayout(context);
        contentLayout.setOrientation(LinearLayout.VERTICAL);

        ListView listView = new ListView(context);
        listView.setId(android.R.id.list);
        listView.setChoiceMode(ListView.CHOICE_MODE_SINGLE);
        CustomListDialog.CheckedListAdapter adapter = new CustomListDialog.CheckedListAdapter(
                context,
                CustomListDialog.LAYOUT_REVANCED_CUSTOM_LIST_ITEM_CHECKED,
                entries,
                entryValues,
                usingCustomDownloader ? OTHER : packageName
        );
        listView.setAdapter(adapter);

        Consumer<String> updateListViewSelection = updatedPackageName -> {
            String entryValueName = known.test(updatedPackageName) ? updatedPackageName : OTHER;
            for (int i = 0; i < entryValues.length; i++) {
                String entryString = entryValues[i].toString();
                if (entryString.equals(entryValueName)) {
                    listView.setItemChecked(i, true);
                    listView.setSelection(i);
                    adapter.setSelectedValue(entryString);
                    adapter.notifyDataSetChanged();
                    break;
                }
            }
        };
        updateListViewSelection.accept(packageName);

        EditText editText = CustomDialog.createEditText(context);

        listView.setOnItemClickListener((parent, view, position, id) -> {
            String selectedValue = entryValues[position].toString();
            if (known.test(selectedValue)) {
                editText.setText(selectedValue);
                editText.setEnabled(false);
            } else {
                String savedPackageName = setting.getValue();
                // Clicking through the options keeps an existing other app.
                editText.setText(known.test(savedPackageName) ? "" : savedPackageName);
                editText.setEnabled(true);
                editText.requestFocus();
            }
            editText.setSelection(editText.getText().length());
            adapter.setSelectedValue(selectedValue);
            adapter.notifyDataSetChanged();
        });

        LinearLayout.LayoutParams listViewParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0);
        listViewParams.bottomMargin = dipToPixels(16);
        contentLayout.addView(listView, listViewParams);

        editText.setText(packageName);
        editText.setSelection(packageName.length());
        editText.setHint(YouTubeSettingsStrings.INSTANCE.getRevancedExternalDownloaderOtherItemHint());
        editText.setSingleLine(true);
        editText.setEnabled(usingCustomDownloader);
        editText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable edit) {
                updateListViewSelection.accept(edit.toString().trim());
            }
        });
        contentLayout.addView(editText);

        Pair<Dialog, LinearLayout> dialogPair = CustomDialog.create(
                context,
                title,
                null,
                null,
                null,
                () -> {
                    String newValue = editText.getText().toString().trim();
                    if (newValue.isEmpty()) {
                        CustomDialog.create(
                                context,
                                YouTubeSettingsStrings.INSTANCE.getRevancedShortsCustomActionsExternalDownloaderLabel(),
                                YouTubeSettingsStrings.INSTANCE.getRevancedExternalDownloaderEmptyWarning(),
                                null,
                                null,
                                () -> {
                                },
                                null,
                                null,
                                null,
                                false
                        ).first.show();
                        return;
                    }
                    if (warnIfMissing.test(context, newValue)) {
                        return;
                    }
                    setting.setValue(newValue);
                },
                () -> {
                },
                YouTubeSettingsStrings.INSTANCE.getRevancedSettingsReset(),
                () -> {
                    String defaultValue = setting.getDefault();
                    editText.setText(defaultValue);
                    editText.setSelection(defaultValue.length());
                    editText.setEnabled(false);
                    updateListViewSelection.accept(defaultValue);
                },
                false
        );

        LinearLayout dialogMainLayout = dialogPair.second;
        dialogMainLayout.addView(contentLayout, dialogMainLayout.getChildCount() - 1);

        Runnable updateListViewHeight = () -> {
            int totalHeight = 0;
            DisplayMetrics metrics = context.getResources().getDisplayMetrics();
            for (int i = 0; i < adapter.getCount(); i++) {
                View item = adapter.getView(i, null, listView);
                item.measure(
                        View.MeasureSpec.makeMeasureSpec(metrics.widthPixels, View.MeasureSpec.AT_MOST),
                        View.MeasureSpec.UNSPECIFIED
                );
                totalHeight += item.getMeasuredHeight();
            }
            totalHeight += listView.getDividerHeight() * (adapter.getCount() - 1);

            listViewParams.height = context.getResources().getConfiguration().orientation == Configuration.ORIENTATION_PORTRAIT
                    ? LinearLayout.LayoutParams.WRAP_CONTENT
                    : Math.min(totalHeight, Utils.percentageHeightToPixels(30));
            listView.setLayoutParams(listViewParams);
        };
        updateListViewHeight.run();
        dialogPair.second.getViewTreeObserver().addOnGlobalLayoutListener(updateListViewHeight::run);

        dialogPair.first.show();
    }
}
