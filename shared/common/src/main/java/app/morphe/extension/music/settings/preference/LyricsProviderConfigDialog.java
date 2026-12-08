/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.music.settings.preference;

import app.morphe.extension.music.settings.MusicSettingsStrings;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.text.InputType;
import android.util.Pair;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Supplier;

import app.morphe.extension.music.patches.lyrics.AiProviders;
import app.morphe.extension.shared.translation.DeepLClient;
import app.morphe.extension.music.patches.lyrics.OpenAIClient;
import app.morphe.extension.music.settings.LyricsSettings;
import app.morphe.extension.shared.utils.Logger;
import app.reseam.runtime.TextValue;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.shared.ui.CustomListDialog;
import app.morphe.extension.shared.utils.BaseThemeUtils;
import app.morphe.extension.shared.ui.CustomDialog;
import app.morphe.extension.shared.ui.Dim;

/**
 * The dialog behind a translation or romanization provider's name. Translation and romanization
 * share one configuration per service, so both lists open the same settings.
 */
final class LyricsProviderConfigDialog {

    private static final ExecutorService VALIDATION = Executors.newSingleThreadExecutor(
            runnable -> {
                final Thread thread = new Thread(runnable, "lyrics-provider-validate");
                thread.setDaemon(true);
                return thread;
            });

    private LyricsProviderConfigDialog() {
    }

    /**
     * @param prompt     the prompt the service is sent, or null for a service that does not read one.
     * @param rubyPrompt the prompt for the ruby, or null for a list that does not read it.
     */
    static void show(Activity context, String provider, @Nullable TextValue prompt,
                     @Nullable TextValue rubyPrompt, Runnable onSaved) {
        final Dialog dialog;
        try {
            dialog = switch (provider) {
                case AiProviders.OPENAI_COMPATIBLE -> compatibleDialog(context, prompt, rubyPrompt, onSaved, onSaved);
                case AiProviders.DEEPL -> deepLDialog(context, onSaved);
                default -> null;
            };
        } catch (WindowManager.BadTokenException ex) {
            Logger.printException(() -> "Could not show the provider settings dialog", ex);
            return;
        }
        if (dialog == null) {
            return;
        }
        try {
            dialog.show();
        } catch (WindowManager.BadTokenException ex) {
            Logger.printException(() -> "Could not show the provider settings dialog", ex);
        }
    }

    /** Calls back with whether the provider can answer with the stored settings. */
    static void validate(String provider, Consumer<Boolean> callback) {
        try {
            VALIDATION.execute(() -> {
                boolean valid = false;
                try {
                    switch (provider) {
                        case AiProviders.OPENAI_COMPATIBLE -> valid = OpenAIClient.validateConfig(
                                LyricsSettings.lyricsAiBaseUrl.getValue(),
                                LyricsSettings.lyricsAiApiToken.getValue(),
                                LyricsSettings.lyricsAiModel.getValue());
                        case AiProviders.DEEPL -> {
                            final String key = LyricsSettings.lyricsDeeplApiKey.getValue();
                            valid = !key.isEmpty() && !DeepLClient.translate(
                                    Collections.singletonList("hello"), "EN", key).isEmpty();
                        }
                        default -> {
                        }
                    }
                } catch (Exception ex) {
                    Logger.printDebug(() -> "provider validation failed: " + provider, ex);
                }
                final boolean result = valid;
                Utils.runOnMainThread(() -> callback.accept(result));
            });
        } catch (Exception ex) {
            Logger.printException(() -> "provider validation failure: " + provider, ex);
            Utils.runOnMainThread(() -> callback.accept(false));
        }
    }

    /**
     * The OpenAI-compatible endpoint, shared by every feature that sends it requests.
     *
     * @param onSaved Runs after the settings are saved.
     * @param onReset Runs after the settings are reset, or null for nothing.
     */
    static Dialog compatibleDialog(Activity context, @Nullable TextValue prompt,
                                   @Nullable TextValue rubyPrompt,
                                   Runnable onSaved, @Nullable Runnable onReset) {
        LinearLayout content = createContent(context);
        // The URL row is added last so the preset it triggers can fill the boxes above.
        EditText tokenInput = addInput(content,
                MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsAiConfigApiTokenLabel(),
                LyricsSettings.lyricsAiApiToken.getValue(), true);
        final EditText[] urlBox = new EditText[1];
        EditText modelInput = addModelInput(content, LyricsSettings.lyricsAiModel.getValue(),
                () -> urlBox[0] == null ? Collections.emptyList()
                        : OpenAIClient.fetchModels(urlBox[0].getText().toString().trim(),
                                tokenInput.getText().toString().trim()));
        EditText extraHeadersInput = addInput(content,
                MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsAiConfigExtraHeadersLabel(),
                LyricsSettings.lyricsAiExtraHeaders.getValue(), false);
        makeMultiLine(extraHeadersInput, 2, 5);
        setHint(extraHeadersInput, MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsAiConfigExtraHeadersHint());
        EditText extraBodyInput = addInput(content,
                MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsAiConfigExtraBodyLabel(),
                LyricsSettings.lyricsAiExtraBody.getValue(), false);
        makeMultiLine(extraBodyInput, 2, 5);
        setHint(extraBodyInput, MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsAiConfigExtraBodyHint());
        urlBox[0] = addBaseUrlInput(content, LyricsSettings.lyricsAiBaseUrl.getValue(), preset -> {
            modelInput.setText(preset.model());
        });
        final EditText urlInput = urlBox[0];
        addTestButton(context, content, () -> {
            final String url = urlInput.getText().toString().trim();
            if (url.isEmpty()) {
                Utils.showToastShort(MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsAiConfigStatusInvalidUrl());
                return;
            }
            test(context, () -> OpenAIClient.validateConfig(url,
                    tokenInput.getText().toString().trim(),
                    modelInput.getText().toString().trim()) ? List.of("ok") : null,
                    AiProviders.OPENAI_COMPATIBLE_LABEL);
        });
        addReasoningRow(content);
        final PromptField promptField = addPromptSection(content, prompt,
                MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsAiConfigPromptLabel());
        final PromptField rubyPromptField = addPromptSection(content, rubyPrompt,
                MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsAiConfigRubyPromptLabel());

        return createDialog(context,
                AiProviders.OPENAI_COMPATIBLE_LABEL,
                content,
                () -> {
                    final String extraBody = extraBodyInput.getText().toString().trim();
                    LyricsSettings.lyricsAiExtraBody.setValue(extraBody);
                    LyricsSettings.lyricsAiExtraHeaders.setValue(
                            extraHeadersInput.getText().toString().trim());
                    LyricsSettings.lyricsAiBaseUrl.setValue(urlInput.getText().toString().trim());
                    LyricsSettings.lyricsAiApiToken.setValue(tokenInput.getText().toString().trim());
                    LyricsSettings.lyricsAiModel.setValue(modelInput.getText().toString().trim());
                    promptField.save();
                    rubyPromptField.save();
                    onSaved.run();
                },
                () -> {
                    LyricsSettings.lyricsAiBaseUrl.reset();
                    LyricsSettings.lyricsAiApiToken.reset();
                    LyricsSettings.lyricsAiModel.reset();
                    LyricsSettings.lyricsAiExtraBody.reset();
                    LyricsSettings.lyricsAiExtraHeaders.reset();
                    promptField.reset();
                    rubyPromptField.reset();
                    if (onReset != null) {
                        onReset.run();
                    }
                },
                () -> !OpenAIClient.isValidExtraBody(
                        extraBodyInput.getText().toString().trim()),
                () -> !OpenAIClient.isValidExtraHeaders(
                        extraHeadersInput.getText().toString().trim()),
                () -> {
                    final String baseUrl = urlInput.getText().toString().trim();
                    return !baseUrl.isEmpty()
                            && !baseUrl.startsWith("http://")
                            && !baseUrl.startsWith("https://");
                });
    }

    private static final String DEEPL_DASHBOARD_URL = "https://www.deepl.com/en/pro-account";

    private static Dialog deepLDialog(Activity context, Runnable onSaved) {
        LinearLayout content = createContent(context);
        EditText keyInput = addInput(content,
                MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsAiConfigDeeplKeyLabel(),
                LyricsSettings.lyricsDeeplApiKey.getValue(), true);

        final Button getKeyButton = CustomDialog.createButton(context, null,
                MusicSettingsStrings.INSTANCE.getRevancedMusicTokenDialogGetToken(),
                () -> ThemedInput.openInBrowser(context, DEEPL_DASHBOARD_URL, "DeepL dashboard button"),
                false, false);
        final LinearLayout.LayoutParams getKeyParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Dim.dp36);
        getKeyParams.topMargin = Dim.dp12;
        content.addView(getKeyButton, getKeyParams);

        return createDialog(context,
                AiProviders.DEEPL_LABEL,
                content,
                () -> {
                    LyricsSettings.lyricsDeeplApiKey.setValue(keyInput.getText().toString().trim());
                    onSaved.run();
                },
                () -> {
                    LyricsSettings.lyricsDeeplApiKey.reset();
                    onSaved.run();
                },
                () -> keyInput.getText().toString().trim().isEmpty());
    }

    /** The prompt box and the setting behind it; a no-op pair when the service takes no prompt. */
    private static final class PromptField {
        @Nullable
        private final TextValue setting;
        @Nullable
        private final EditText input;

        PromptField(@Nullable TextValue setting, @Nullable EditText input) {
            this.setting = setting;
            this.input = input;
        }

        void save() {
            if (setting == null || input == null) {
                return;
            }
            final String text = input.getText().toString().trim();
            if (text.isEmpty()) {
                setting.reset();
            } else {
                setting.setValue(text);
            }
            input.setText(setting.getValue());
        }

        void reset() {
            if (setting == null) {
                return;
            }
            setting.reset();
            if (input != null) {
                input.setText(setting.getValue());
            }
        }
    }

    /** The prompt box for a list whose service reads one; null for both members otherwise. */
    private static PromptField addPromptSection(LinearLayout content,
                                                @Nullable TextValue prompt,
                                                String label) {
        if (prompt == null) {
            return new PromptField(null, null);
        }
        final EditText input = addInput(content, label, prompt.getValue(), false);
        makeMultiLine(input, 4, 8);
        content.addView(createHint(content.getContext(),
                MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsAiPromptDialogHint()));
        return new PromptField(prompt, input);
    }

    static TextView createHint(Context context, String text) {
        final int fg = BaseThemeUtils.getAppForegroundColor();
        TextView hint = new TextView(context);
        hint.setText(text);
        hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        hint.setTextColor((0x99 << 24) | (fg & 0x00FFFFFF));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Dim.dp8;
        hint.setLayoutParams(params);
        return hint;
    }

    interface Validator {
        boolean invalid();
    }

    static Dialog createDialog(Activity context, String title, LinearLayout content,
                               Runnable save, Runnable reset,
                               @Nullable Validator... validators) {
        final Pair<Dialog, LinearLayout> pair = CustomDialog.create(
                context,
                title,
                null,
                null,
                MusicSettingsStrings.INSTANCE.getRevancedSettingsSave(),
                () -> {
                    if (validators != null) {
                        for (Validator validator : validators) {
                            if (validator.invalid()) {
                                Utils.showToastShort(MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsAiConfigStatusInvalid());
                                return;
                            }
                        }
                    }
                    save.run();
                    Utils.showToastShort(MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsAiConfigToastSaved());
                },
                null,
                MusicSettingsStrings.INSTANCE.getRevancedSettingsReset(),
                () -> {
                    reset.run();
                    Utils.showToastShort(MusicSettingsStrings.INSTANCE.getRevancedSettingsImportReset());
                },
                true
        );

        final Dialog dialog = pair.first;
        final LinearLayout mainLayout = pair.second;
        final android.widget.ScrollView scrollView = new android.widget.ScrollView(context);
        scrollView.addView(content, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1.0f);
        scrollParams.bottomMargin = Dim.dp12;
        mainLayout.addView(scrollView, mainLayout.getChildCount() - 1, scrollParams);
        return dialog;
    }

    static LinearLayout createContent(Context context) {
        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        return content;
    }

    private static void test(Activity context, Supplier<List<String>> request, String label) {
        Utils.showToastShort(MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsAiConfigStatusValidating());
        Utils.runOnBackgroundThread(() -> {
            List<String> result;
            try {
                result = request.get();
            } catch (Exception ex) {
                Logger.printDebug(() -> label + " validation failed", ex);
                result = null;
            }
            final List<String> response = result;
            Utils.runOnMainThread(() -> {
                if (response != null && !response.isEmpty()) {
                    Utils.showToastShort(MusicSettingsStrings.INSTANCE.revancedMusicLyricsAiConfigStatusConnected(label, response.get(0)));
                } else {
                    Utils.showToastShort(MusicSettingsStrings.INSTANCE.revancedMusicLyricsAiConfigStatusFailed(label));
                }
            });
        });
    }

    /** The endpoint box and its preset button, added at the top of the form. */
    private static EditText addBaseUrlInput(LinearLayout section, String value,
                                           Consumer<AiProviders.EndpointPreset> onPresetPicked) {
        final Context context = section.getContext();
        EditText input = ThemedInput.create(context);
        input.setText(value);
        input.setHint(MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsAiConfigBaseUrlHint());
        Button presets = Glyph.DOWN.create(context);
        presets.setContentDescription(MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsAiConfigBaseUrlPresetsTitle());
        presets.setOnClickListener(v -> {
            final List<AiProviders.EndpointPreset> items =
                    new ArrayList<>(AiProviders.ENDPOINT_PRESETS);
            items.sort(Comparator.comparing(AiProviders.EndpointPreset::label,
                    String.CASE_INSENSITIVE_ORDER));
            final String[] labels = items.stream()
                    .map(AiProviders.EndpointPreset::label)
                    .toArray(String[]::new);
            CustomListDialog.createListDialog(context,
                    MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsAiConfigBaseUrlPresetsTitle(),
                    labels, labels, null, index -> {
                        final AiProviders.EndpointPreset preset = items.get(index);
                        input.setText(preset.baseUrl());
                        input.setSelection(input.getText().length());
                        onPresetPicked.accept(preset);
                    }).show();
        });

        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.addView(input, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f));
        LinearLayout.LayoutParams buttonParams = Glyph.DOWN.params();
        buttonParams.leftMargin = Dim.dp8;
        row.addView(presets, buttonParams);
        section.addView(row, 0);
        section.addView(createLabel(context, MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsAiConfigBaseUrlLabel()), 0);
        return input;
    }

    /**
     * The reasoning effort sent with each request. Which levels exist belongs to the endpoint, so the
     * row stays hidden until it has asked: an endpoint that names no levels takes no effort from us,
     * and showing a fixed list would offer choices the model cannot honor.
     */
    private static void addReasoningRow(LinearLayout section) {
        final Context context = section.getContext();
        final int fg = BaseThemeUtils.getAppForegroundColor();
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(CustomDialog.createRoundedBackground(Dim.dp8,
                BaseThemeUtils.getAppBackgroundColor() & 0x33FFFFFF));
        row.setPadding(Dim.dp12, Dim.dp10, Dim.dp12, Dim.dp10);
        row.setVisibility(View.GONE);

        TextView label = new TextView(context);
        label.setText(MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsAiConfigReasoningEffort());
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        label.setTextColor(fg);
        row.addView(label, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView value = new TextView(context);
        value.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        value.setTextColor(fg & 0xAAFFFFFF);
        value.setText(reasoningEffortLabel(LyricsSettings.lyricsAiReasoningEffort.getValue()));
        row.addView(value, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Dim.dp16;
        section.addView(row, params);

        Utils.runOnBackgroundThread(() -> {
            final String[] efforts = OpenAIClient.fetchReasoningEfforts(
                    LyricsSettings.lyricsAiBaseUrl.getValue(), LyricsSettings.lyricsAiApiToken.getValue(),
                    LyricsSettings.lyricsAiModel.getValue());
            if (efforts.length == 0) {
                return;
            }
            Utils.runOnMainThread(() -> {
                final CharSequence[] labels = new CharSequence[efforts.length];
                for (int i = 0; i < efforts.length; i++) {
                    labels[i] = reasoningEffortLabel(efforts[i]);
                }
                row.setVisibility(View.VISIBLE);
                row.setOnClickListener(v -> CustomListDialog.createListDialog(context,
                        MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsAiConfigReasoningEffort(), labels, efforts,
                        LyricsSettings.lyricsAiReasoningEffort.getValue(), index -> {
                            final String chosen = efforts[index];
                            LyricsSettings.lyricsAiReasoningEffort.setValue(chosen);
                            value.setText(reasoningEffortLabel(chosen));
                        }).show());
            });
        });
    }

    private static String reasoningEffortLabel(String effort) {
        if (effort.isEmpty()) {
            return MusicSettingsStrings.INSTANCE.getRevancedAppRefreshRateDefault();
        }
        return Character.toUpperCase(effort.charAt(0)) + effort.substring(1);
    }

    static TextView createLabel(Context context, String text) {
        TextView label = new TextView(context);
        label.setText(text);
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        label.setTextColor(BaseThemeUtils.getAppForegroundColor());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Dim.dp8;
        params.bottomMargin = Dim.dp4;
        label.setLayoutParams(params);
        return label;
    }

    /** A triangle reads as play for the action button and as a menu for the two drop-downs. */
    private enum Glyph {
        /** Filled, laid out along the line height so it reads like the app's own play icon. */
        PLAY('▶', 11),
        /** A small open arrow in the line's upper half, where a drop-down arrow sits. */
        DOWN('▾', 13);

        /** Circles, so they read as icon buttons rather than as one-letter labels. */
        private static final int SIZE_DP = 36;

        final char character;
        final int sizeSp;

        Glyph(char character, int sizeSp) {
            this.character = character;
            this.sizeSp = sizeSp;
        }

        Button create(Context context) {
            Button button = new Button(context);
            button.setText(String.valueOf(character));
            button.setAllCaps(false);
            button.setGravity(Gravity.CENTER);
            button.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
            button.setTextColor(BaseThemeUtils.getAppForegroundColor());
            button.setBackground(CustomDialog.createRoundedBackground(SIZE_DP / 2,
                    BaseThemeUtils.getEditTextBackground()));
            button.setPadding(0, 0, 0, 0);
            button.setMinWidth(0);
            button.setMinimumWidth(0);
            button.setMinHeight(0);
            button.setMinimumHeight(0);
            return button;
        }

        LinearLayout.LayoutParams params() {
            return new LinearLayout.LayoutParams(Dim.dp36, Dim.dp36);
        }
    }

    static EditText addInput(LinearLayout section, String label, String value, boolean secret) {
        Context context = section.getContext();
        section.addView(createLabel(context, label));
        EditText input = ThemedInput.create(context);
        if (secret) {
            input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        }
        input.setText(value);
        section.addView(input, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return input;
    }

    static void makeMultiLine(EditText input, int minLines, int maxLines) {
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        input.setSingleLine(false);
        input.setMinLines(minLines);
        input.setMaxLines(maxLines);
        input.setVerticalScrollBarEnabled(true);
    }

    /** A hint defaults to a fixed grey the dark theme leaves unreadable, so it follows the app. */
    static void setHint(EditText input, String hint) {
        input.setHint(hint);
        input.setHintTextColor((0x99 << 24) | (BaseThemeUtils.getAppForegroundColor() & 0x00FFFFFF));
    }

    /** A model name input with a button that lists the models the provider offers. */
    static EditText addModelInput(LinearLayout section, String value,
                                  Supplier<List<String>> fetchModels) {
        final Context context = section.getContext();
        section.addView(createLabel(context, MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsAiConfigModelLabel()));

        EditText input = ThemedInput.create(context);
        input.setText(value);
        Button fetch = Glyph.DOWN.create(context);
        fetch.setContentDescription(MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsAiConfigFetchModels());
        fetch.setOnClickListener(v -> {
            Utils.showToastShort(MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsAiConfigFetchingModels());
            Utils.runOnBackgroundThread(() -> {
                List<String> models;
                try {
                    models = fetchModels.get();
                } catch (Exception ex) {
                    Logger.printDebug(() -> "Could not fetch the models", ex);
                    models = null;
                }
                final List<String> fetched = models;
                Utils.runOnMainThread(() -> showModelPicker(context, fetched, input));
            });
        });

        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.addView(input, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f));
        LinearLayout.LayoutParams buttonParams = Glyph.DOWN.params();
        buttonParams.leftMargin = Dim.dp8;
        row.addView(fetch, buttonParams);
        section.addView(row);
        return input;
    }

    private static void showModelPicker(Context context, @Nullable List<String> models, EditText target) {
        if (models == null || models.isEmpty()) {
            Utils.showToastShort(MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsAiConfigFetchModelsFailed());
            return;
        }
        String[] items = models.toArray(new String[0]);
        CustomListDialog.createListDialog(context,
                MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsAiConfigFetchModelsSuccess(), items, items,
                target.getText().toString().trim(), index -> {
                    target.setText(items[index]);
                    target.setSelection(items[index].length());
                }).show();
    }

    private static void addTestButton(Context context, LinearLayout section, Runnable onTest) {
        Button testButton = Glyph.PLAY.create(context);
        testButton.setContentDescription(MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsAiConfigTestConnection());
        testButton.setOnClickListener(v -> onTest.run());
        LinearLayout.LayoutParams params = Glyph.PLAY.params();
        params.topMargin = Dim.dp8;
        params.bottomMargin = Dim.dp4;
        section.addView(testButton, params);
    }
}
