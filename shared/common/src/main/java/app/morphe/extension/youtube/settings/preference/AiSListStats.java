/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/1972
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.youtube.settings.preference;

import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;

import android.content.Context;

import java.text.NumberFormat;
import java.util.List;

import app.morphe.extension.shared.patches.components.BufferPhraseFilter.Source;
import app.morphe.extension.shared.settings.AppLanguage;
import app.morphe.extension.shared.settings.BaseAppSettings;
import app.morphe.extension.shared.settings.SettingValues;
import app.morphe.extension.shared.ui.CustomDialog;
import app.morphe.extension.youtube.patches.components.AiSListFilter;
import app.morphe.extension.youtube.settings.AisListSettings;
import app.reseam.runtime.Export;

/**
 * The stats rows of the AiSList filter: how many videos it hid, which a tap resets, and how many
 * channels its lists hold.
 */
public final class AiSListStats {

    static {
        // Fix bad imported data
        List.of(AisListSettings.aislistHideCountHome, AisListSettings.aislistHideCountSearch).forEach(
                setting -> {
                    if (SettingValues.intValue(setting) < 0) {
                        setting.reset();
                    }
                }
        );
    }

    private AiSListStats() {
    }

    private static NumberFormat numbers() {
        return NumberFormat.getInstance(
                SettingValues.enumValue(BaseAppSettings.revancedLanguage, AppLanguage.class).getLocale());
    }

    @Export
    public static String hiddenDaySummary() {
        final NumberFormat nf = numbers();
        return YouTubeSettingsStrings.INSTANCE.revancedHideAislistStatsHiddenBreakdown(nf.format(AiSListFilter.hidesInLast24Hours(Source.HOME)), nf.format(AiSListFilter.hidesInLast24Hours(Source.SEARCH)), nf.format(AiSListFilter.hidesInLast24Hours()));
    }

    @Export
    public static String hiddenAllTimeSummary() {
        final NumberFormat nf = numbers();
        final long home = SettingValues.longValue(AisListSettings.aislistHideCountHome);
        final long search = SettingValues.longValue(AisListSettings.aislistHideCountSearch);
        return YouTubeSettingsStrings.INSTANCE.revancedHideAislistStatsHiddenBreakdown(nf.format(home), nf.format(search), nf.format(home + search));
    }

    @Export
    public static String blocklistSummary() {
        return channelsSummary(AisListSettings.aislistBlocklistCache.getValue());
    }

    @Export
    public static String warnlistSummary() {
        return channelsSummary(AisListSettings.aislistWarnlistCache.getValue());
    }

    @Export
    public static void resetHiddenDay(Context context) {
        confirm(context, YouTubeSettingsStrings.INSTANCE.getRevancedHideStatsHidden24hResetTitle(), AiSListFilter::resetHidesTracker);
    }

    @Export
    public static void resetHiddenAllTime(Context context) {
        confirm(context, YouTubeSettingsStrings.INSTANCE.getRevancedHideStatsHiddenAllResetTitle(), () -> {
            AisListSettings.aislistHideCountHome.reset();
            AisListSettings.aislistHideCountSearch.reset();
            AiSListFilter.resetHidesTracker();
        });
    }

    /**
     * The count is the source of truth when the cache is populated. Otherwise, the summary
     * explains the reason it is empty: no toggle is on (nothing has been requested) or the
     * fetch is still in flight after the first toggle flip.
     */
    private static String channelsSummary(String cache) {
        if (cache != null && !cache.isBlank()) {
            return numbers().format(countHandles(cache));
        }
        return (listsRequested() ? YouTubeSettingsStrings.INSTANCE.getRevancedHideAislistStatsChannelsLoadingSummary() : YouTubeSettingsStrings.INSTANCE.getRevancedHideAislistStatsChannelsDisabledSummary());
    }

    private static boolean listsRequested() {
        return AisListSettings.hideAislistBlocklistHome.getValue()
                || AisListSettings.hideAislistBlocklistSearch.getValue()
                || AisListSettings.hideAislistWarnlistHome.getValue()
                || AisListSettings.hideAislistWarnlistSearch.getValue();
    }

    private static void confirm(Context context, String title, Runnable onConfirm) {
        CustomDialog.create(context, title, null, null, null, onConfirm, () -> {}, null, null, true)
                .first.show();
    }

    private static int countHandles(String raw) {
        if (raw == null || raw.isBlank()) return 0;
        int count = 0;
        for (String line : raw.split("\n")) {
            if (!line.isEmpty() && line.charAt(0) == '@') count++;
        }
        return count;
    }
}
