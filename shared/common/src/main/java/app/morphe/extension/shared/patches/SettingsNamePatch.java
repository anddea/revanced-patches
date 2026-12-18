/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2691
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.shared.patches;

import app.morphe.extension.shared.settings.SharedSettingsStrings;
import app.reseam.runtime.Export;

import app.morphe.extension.shared.settings.YouTubeSharedSettings;
import androidx.annotation.Nullable;

import app.morphe.extension.shared.utils.Logger;

/**
 * Resolves the name shown for the Morphe settings, both the entry added to the
 * app settings screen and the toolbar of the Morphe settings itself.
 */
public final class SettingsNamePatch {

    /**
     * Injection point.
     * <p>
     * Null keeps the name declared during patching, which is 'Settings' for the YouTube
     * Cairo layout and the Morphe name everywhere else.
     */
    @Export
    @Nullable
    public static String getCustomSettingsName() {
        try {
            String value = YouTubeSharedSettings.settingsName.getValue().trim();
            if (value.isEmpty() || value.equals(YouTubeSharedSettings.settingsName.getDefault())) {
                return null;
            }

            // A preset is stored by its entry value.
            return switch (value) {
                case "PREMIUM" -> SharedSettingsStrings.INSTANCE.getRevancedSettingsNameEntry1();
                case "EXTRAS" -> SharedSettingsStrings.INSTANCE.getRevancedSettingsNameEntry2();
                case "TWEAKS" -> SharedSettingsStrings.INSTANCE.getRevancedSettingsNameEntry3();
                case "MORPHING_TIME" -> SharedSettingsStrings.INSTANCE.getRevancedSettingsNameEntry4();
                default -> value;
            };
        } catch (Exception ex) {
            Logger.printException(() -> "getCustomSettingsName failure", ex);
        }

        return null;
    }

    /**
     * The name to show where nothing was declared during patching, such as the toolbar.
     */
    public static String getSettingsName() {
        String customName = getCustomSettingsName();
        return customName != null
                ? customName
                : getDefaultSettingsName();
    }

    /** The settings label chosen while patching. */
    @Export
    public static String getDefaultSettingsName() {
        return "RVX";
    }

    private SettingsNamePatch() {
    }
}
