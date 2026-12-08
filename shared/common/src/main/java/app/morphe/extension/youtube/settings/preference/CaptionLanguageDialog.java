/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/4213
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.youtube.settings.preference;

import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;

import android.content.Context;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import app.morphe.extension.shared.ui.CustomListDialog;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.patches.AutoTranslateCaptionsPatch;
import app.morphe.extension.youtube.settings.CaptionsSettings;
import app.morphe.extension.youtube.settings.CoreSettings;
import app.reseam.runtime.Export;
import app.reseam.runtime.TextValue;

/**
 * The localized language list of the preferred and the secondary caption language: Off, the
 * preferred list's Default, then every translation language sorted by its name in the app's
 * language.
 */
public final class CaptionLanguageDialog {

    private CaptionLanguageDialog() {
    }

    private static TextValue setting(boolean preferred) {
        return preferred ? CaptionsSettings.preferredCaptionLanguage : CoreSettings.secondaryCaptionLanguage;
    }

    /** The selected language's name above the row's description, as RVX showed it. */
    @Export
    public static String summary(boolean preferred) {
        final Choices choices = choices(preferred);
        final int index = choices.values.indexOf(setting(preferred).getValue());
        final String description = (preferred ? YouTubeSettingsStrings.INSTANCE.getRevancedPreferredCaptionLanguageSummary() : YouTubeSettingsStrings.INSTANCE.getRevancedSecondaryCaptionLanguageSummary());
        return index < 0 ? description : choices.labels.get(index) + "\n" + description;
    }

    @Export
    public static void show(Context context, boolean preferred) {
        final Choices choices = choices(preferred);
        final CharSequence[] values = choices.values.toArray(new CharSequence[0]);
        CustomListDialog.createListDialog(context, (preferred ? YouTubeSettingsStrings.INSTANCE.getRevancedPreferredCaptionLanguageTitle() : YouTubeSettingsStrings.INSTANCE.getRevancedSecondaryCaptionLanguageTitle()),
                choices.labels.toArray(new CharSequence[0]), values, setting(preferred).getValue(),
                index -> setting(preferred).setValue(values[index].toString())).show();
    }

    private static Choices choices(boolean preferred) {
        final Choices choices = new Choices();
        choices.add(YouTubeSettingsStrings.INSTANCE.getRevancedPlaybackInFeedsEntryOff(), "off");
        if (preferred) {
            choices.add(YouTubeSettingsStrings.INSTANCE.getRevancedLanguageDefault(), "default");
        }
        final Locale locale = Utils.getContext().getResources().getConfiguration().getLocales().get(0);
        final String[] codes = AutoTranslateCaptionsPatch.translationLanguages(setting(preferred).getValue());
        final Map<String, String> names = new HashMap<>();
        for (String code : codes) {
            names.put(code, AutoTranslateCaptionsPatch.translationLanguageName(code, locale));
        }
        final Collator collator = Collator.getInstance(locale);
        Arrays.sort(codes, (first, second) -> collator.compare(names.get(first), names.get(second)));
        for (String code : codes) {
            choices.add(names.get(code), code);
        }
        return choices;
    }

    private static final class Choices {
        final List<String> labels = new ArrayList<>();
        final List<String> values = new ArrayList<>();

        void add(String label, String value) {
            labels.add(label);
            values.add(value);
        }
    }
}
