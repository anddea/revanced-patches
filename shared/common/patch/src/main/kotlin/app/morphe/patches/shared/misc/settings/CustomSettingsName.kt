/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2691
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.shared.misc.settings

import app.morphe.extension.shared.patches.bindings.SettingsNamePatch
import app.morphe.patches.shared.misc.settingsmenu.PreferenceSetTitleFingerprint
import app.morphe.patches.shared.settingmenu.PreferenceGroupFindPreferenceFingerprint
import app.reseam.patch.CodeScope
import app.reseam.patch.ValueRef

/** Key used by the YouTube settings screen for the RVX entry. */
const val YOUTUBE_SETTINGS_ENTRY_KEY = "revanced_settings_key"

/** Renames the entry of [screen] keyed by [preferenceKey], and does nothing if the user set no name of their own. */
fun CodeScope.applyCustomSettingsName(screen: ValueRef, preferenceKey: String) {
    val name = SettingsNamePatch.getCustomSettingsName()
    whenNotNull(name) {
        val preference = screen.call(PreferenceGroupFindPreferenceFingerprint, string(preferenceKey))
        whenNotNull(preference) { preference.call(PreferenceSetTitleFingerprint, name) }
    }
}
