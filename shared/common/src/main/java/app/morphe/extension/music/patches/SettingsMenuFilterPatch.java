/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2029
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.music.patches;

import app.morphe.extension.music.settings.GeneralSettings;
import app.morphe.extension.shared.patches.BaseSettingsMenuFilter;
import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public final class SettingsMenuFilterPatch extends BaseSettingsMenuFilter {

    private static final SettingsMenuFilterPatch INSTANCE = new SettingsMenuFilterPatch();

    private SettingsMenuFilterPatch() {
        super(GeneralSettings.settingsMenuFilterStrings,
                GeneralSettings.settingsMenuFilterDiscovered);
    }

    @Export
    public static String[] getNeedles() {
        return INSTANCE.needles();
    }
}
