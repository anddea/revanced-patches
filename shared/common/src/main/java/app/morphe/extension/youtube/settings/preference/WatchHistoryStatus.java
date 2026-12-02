/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.youtube.settings.preference;

import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;

import app.morphe.extension.shared.patches.WatchHistoryPatch.WatchHistoryType;
import app.morphe.extension.shared.settings.BaseAppSettings;
import app.morphe.extension.shared.settings.SettingValues;
import app.reseam.runtime.Export;

/** Whether watch history is kept, replaced or blocked, as the watch history type makes it. */
public final class WatchHistoryStatus {

    private WatchHistoryStatus() {
    }

    @Export
    public static String summary() {
        return switch (SettingValues.enumValue(BaseAppSettings.watchHistoryType, WatchHistoryType.class)) {
            case BLOCK -> YouTubeSettingsStrings.INSTANCE.getRevancedWatchHistoryAboutStatusBlocked();
            case REPLACE -> YouTubeSettingsStrings.INSTANCE.getRevancedWatchHistoryAboutStatusReplaced();
            case ORIGINAL -> YouTubeSettingsStrings.INSTANCE.getRevancedWatchHistoryAboutStatusOriginal();
        };
    }
}
