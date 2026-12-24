/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.shared.settings.preference;

import app.morphe.extension.shared.settings.SharedSettingsStrings;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;

import app.morphe.extension.shared.patches.BaseAppRefreshRatePatch;
import app.morphe.extension.shared.settings.YouTubeSharedSettings;
import app.morphe.extension.shared.ui.CustomListDialog;
import app.reseam.runtime.Export;

/** The app refresh rate row: Default, then each refresh rate the device offers. */
public final class AppRefreshRateDialog {

    private AppRefreshRateDialog() {
    }

    private static List<String> values() {
        final List<String> values = new ArrayList<>();
        values.add(YouTubeSharedSettings.appRefreshRate.getDefault());
        final String[] available = BaseAppRefreshRatePatch.getAvailableRefreshRates();
        if (available != null) values.addAll(List.of(available));
        return values;
    }

    private static String label(String value) {
        return value.equals(YouTubeSharedSettings.appRefreshRate.getDefault())
                ? SharedSettingsStrings.INSTANCE.getRevancedAppRefreshRateDefault()
                : SharedSettingsStrings.INSTANCE.revancedAppRefreshRateFps(value);
    }

    /** The override type only matters once a refresh rate is picked. */
    @Export
    public static boolean overridable() {
        return !YouTubeSharedSettings.appRefreshRate.getValue().equals(YouTubeSharedSettings.appRefreshRate.getDefault());
    }

    @Export
    public static String summary() {
        return label(YouTubeSharedSettings.appRefreshRate.getValue());
    }

    @Export
    public static void show(Context context) {
        final List<String> values = values();
        final CharSequence[] entries = new CharSequence[values.size()];
        for (int i = 0; i < entries.length; i++) entries[i] = label(values.get(i));
        CustomListDialog.createListDialog(context, SharedSettingsStrings.INSTANCE.getRevancedAppRefreshRateTitle(), entries,
                values.toArray(new CharSequence[0]), YouTubeSharedSettings.appRefreshRate.getValue(),
                index -> YouTubeSharedSettings.appRefreshRate.setValue(values.get(index))).show();
    }
}
