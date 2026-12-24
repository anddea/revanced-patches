/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.youtube.settings.preference;

import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;
import static app.morphe.extension.shared.ui.CustomListDialog.DRAWABLE_CHECKMARK;
import static app.morphe.extension.shared.ui.CustomListDialog.DRAWABLE_CHECKMARK_BOLD;
import static app.morphe.extension.shared.ui.CustomListDialog.ID_MORPHE_CHECK_ICON;
import static app.morphe.extension.shared.ui.CustomListDialog.ID_MORPHE_CHECK_ICON_PLACEHOLDER;
import static app.morphe.extension.shared.ui.CustomListDialog.ID_MORPHE_ITEM_TEXT;
import static app.morphe.extension.shared.ui.CustomListDialog.LAYOUT_MORPHE_CUSTOM_LIST_ITEM_CHECKED;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.shapes.RoundRectShape;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Pair;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import app.morphe.extension.shared.ui.CustomDialog;
import app.morphe.extension.shared.ui.Dim;
import app.morphe.extension.youtube.patches.voiceovertranslation.GoogleVoiceOverTranslationPatch;
import app.morphe.extension.youtube.settings.VoiceOverTranslationGoogleSettings;
import app.morphe.extension.youtube.settings.YouTubeActivityHook;
import app.morphe.extension.youtube.utils.ThemeUtils;
import app.reseam.runtime.Export;

/**
 * The OpenRouter model row: RVX's list of preset models, each with its cost, and a custom model
 * typed into the field under them.
 */
public final class VotOpenRouterModelDialog {

    private static final String CUSTOM = "custom";

    private static final List<String> PRESETS = List.of(
            "mistralai/mistral-nemo",
            "deepseek/deepseek-v4-flash",
            "google/gemma-4-26b-a4b-it"
    );

    private VotOpenRouterModelDialog() {
    }

    private static String[] entries() {
        return new String[]{
                YouTubeSettingsStrings.INSTANCE.getRevancedVotOpenrouterModelMistralNemo(),
                YouTubeSettingsStrings.INSTANCE.getRevancedVotOpenrouterModelDeepseekFlashV4(),
                YouTubeSettingsStrings.INSTANCE.getRevancedVotOpenrouterModelGemma426bA4b(),
                YouTubeSettingsStrings.INSTANCE.getRevancedIconCustom()
        };
    }

    /** The preset's name, or the model id of a custom model. */
    @Export
    public static String summary() {
        final String model = VoiceOverTranslationGoogleSettings.googleVotOpenrouterModel.getValue();
        final int preset = PRESETS.indexOf(model);
        return preset < 0 ? model : entries()[preset];
    }

    @Export
    public static void show(Context context) {
        final String currentModel = VoiceOverTranslationGoogleSettings.googleVotOpenrouterModel.getValue();
        final boolean isCustom = !PRESETS.contains(currentModel);
        final int fg = ThemeUtils.getAppForegroundColor();
        final int secondaryFg = Color.argb(153, Color.red(fg), Color.green(fg), Color.blue(fg));
        final int checkmark = YouTubeActivityHook.USE_BOLD_ICONS ? DRAWABLE_CHECKMARK_BOLD : DRAWABLE_CHECKMARK;
        final LayoutInflater inflater = LayoutInflater.from(context);

        LinearLayout contentLayout = new LinearLayout(context);
        contentLayout.setOrientation(LinearLayout.VERTICAL);
        LinearLayout listLayout = new LinearLayout(context);
        listLayout.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams listParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        listParams.bottomMargin = Dim.dp16;
        contentLayout.addView(listLayout, listParams);

        final String[] entries = entries();
        final List<String> values = new ArrayList<>(PRESETS);
        values.add(CUSTOM);
        final String[] selection = {isCustom ? CUSTOM : currentModel};
        final List<Runnable> selectionUpdaters = new ArrayList<>();
        final Runnable refreshChecks = () -> selectionUpdaters.forEach(Runnable::run);
        final TextView[] customCost = {null};
        final EditText editText = editText(context, currentModel, isCustom);

        for (int i = 0; i < entries.length; i++) {
            final String value = values.get(i);
            View row = inflater.inflate(LAYOUT_MORPHE_CUSTOM_LIST_ITEM_CHECKED, listLayout, false);
            ImageView check = row.findViewById(ID_MORPHE_CHECK_ICON);
            check.setImageResource(checkmark);
            check.setColorFilter(fg);
            View checkPlaceholder = row.findViewById(ID_MORPHE_CHECK_ICON_PLACEHOLDER);
            Runnable showCheck = () -> {
                final boolean selected = value.equals(selection[0]);
                check.setVisibility(selected ? View.VISIBLE : View.GONE);
                checkPlaceholder.setVisibility(selected ? View.GONE : View.VISIBLE);
            };
            showCheck.run();
            selectionUpdaters.add(showCheck);

            // The cost goes under the entry's name, so the name moves into a column with it.
            TextView itemText = row.findViewById(ID_MORPHE_ITEM_TEXT);
            itemText.setText(entries[i]);
            itemText.setTextColor(fg);
            LinearLayout textContainer = new LinearLayout(context);
            textContainer.setOrientation(LinearLayout.VERTICAL);
            textContainer.setLayoutParams(itemText.getLayoutParams());
            itemText.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            LinearLayout rowLayout = (LinearLayout) row;
            final int index = rowLayout.indexOfChild(itemText);
            rowLayout.removeView(itemText);
            textContainer.addView(itemText);
            TextView costView = new TextView(context);
            costView.setTextColor(secondaryFg);
            costView.setTextSize(12);
            textContainer.addView(costView);
            rowLayout.addView(textContainer, index);

            if (value.equals(CUSTOM)) customCost[0] = costView;
            else showCost(value, costView);

            row.setOnClickListener(v -> {
                selection[0] = value;
                if (value.equals(CUSTOM)) {
                    final String saved = VoiceOverTranslationGoogleSettings.googleVotOpenrouterModel.getValue();
                    editText.setText(PRESETS.contains(saved) ? "" : saved);
                    editText.setEnabled(true);
                    editText.requestFocus();
                } else {
                    editText.setText(value);
                    editText.setEnabled(false);
                }
                editText.setSelection(editText.getText().length());
                refreshChecks.run();
            });
            listLayout.addView(row);
        }

        if (isCustom && !currentModel.isEmpty()) showCost(currentModel, customCost[0]);

        // A custom model's cost is fetched once typing pauses, not on every keystroke.
        final Handler costHandler = new Handler(Looper.getMainLooper());
        final Runnable[] pendingCost = {null};
        editText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable edit) {
                final String typed = edit.toString().trim();
                selection[0] = PRESETS.contains(typed) ? typed : CUSTOM;
                refreshChecks.run();
                if (pendingCost[0] != null) costHandler.removeCallbacks(pendingCost[0]);
                customCost[0].setText("");
                if (!PRESETS.contains(typed) && !typed.isEmpty()) {
                    pendingCost[0] = () -> showCost(typed, customCost[0]);
                    costHandler.postDelayed(pendingCost[0], 800);
                }
            }
        });
        contentLayout.addView(editText);

        Pair<Dialog, LinearLayout> dialogPair = CustomDialog.create(
                context,
                YouTubeSettingsStrings.INSTANCE.getRevancedVotOpenrouterModelTitle(),
                null, null, null,
                () -> {
                    final String newValue = editText.getText().toString().trim();
                    if (!newValue.isEmpty()) {
                        VoiceOverTranslationGoogleSettings.googleVotOpenrouterModel.setValue(newValue);
                    }
                },
                () -> {
                },
                null, null, false
        );
        LinearLayout.LayoutParams contentParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        dialogPair.second.addView(contentLayout, dialogPair.second.getChildCount() - 1, contentParams);
        dialogPair.first.show();
    }

    private static void showCost(String model, TextView view) {
        Consumer<Float> show = cost -> view.setText(cost != null
                ? GoogleVoiceOverTranslationPatch.formatOpenRouterCostPerHundredHours(cost)
                : "");
        GoogleVoiceOverTranslationPatch.fetchOpenRouterModelCost(model, show);
    }

    private static EditText editText(Context context, String initialValue, boolean isCustom) {
        EditText editText = new EditText(context);
        editText.setText(initialValue);
        editText.setSelection(initialValue.length());
        editText.setHint(YouTubeSettingsStrings.INSTANCE.getRevancedVotOpenrouterModelHint());
        editText.setSingleLine(true);
        editText.setTextSize(16);
        editText.setEnabled(isCustom);
        ShapeDrawable background = new ShapeDrawable(new RoundRectShape(Dim.roundedCorners(10), null, null));
        background.getPaint().setColor(ThemeUtils.getEditTextBackground());
        editText.setPadding(Dim.dp8, Dim.dp8, Dim.dp8, Dim.dp8);
        editText.setBackground(background);
        editText.setClipToOutline(true);
        return editText;
    }
}
