/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2029
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.layout.hide.settingsmenu

import app.morphe.extension.shared.patches.bindings.BaseSettingsMenuFilter
import app.morphe.extension.shared.patches.bindings.SettingsMenuFilterPicker
import app.morphe.extension.youtube.patches.bindings.SettingsMenuFilterPatch
import app.morphe.extension.youtube.settings.SettingsMenuFilterSettings
import app.morphe.patches.shared.misc.settingsmenu.injectSettingsMenuFilterHook
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.fix.preference.addPreferenceScreenHook
import app.morphe.patches.youtube.utils.fix.preference.fixPreferenceIconPatch
import app.morphe.patches.youtube.utils.patch.PatchList.SETTINGS_MENU_FILTER
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.patch
import app.reseam.patch.settings.onAction

private val rows = SettingsRows()

@Suppress("unused")
val hideSettingsMenuFilterPatch = patch(SETTINGS_MENU_FILTER.title) {
    description(SETTINGS_MENU_FILTER.summary)
    dependsOn(
        settingsPatch,
        sharedExtensionPatch,
        fixPreferenceIconPatch,
    )

    compatibleWith(COMPATIBILITY_YOUTUBE)

    settings(youtubeSettings) { rows.sections() }

    execute {
        rows.addPreference(
            arrayOf(
                "SETTINGS: HIDE_SETTINGS_MENU_FILTER"
            )
        )
        onAction(SettingsMenuFilterSettings.settingsMenuFilter) { SettingsMenuFilterPicker.show(activity) }
        SETTINGS_MENU_FILTER.markIncluded()

        injectSettingsMenuFilterHook(SettingsMenuFilterPatch.getNeedles)

        addPreferenceScreenHook { screen ->
            val needles = SettingsMenuFilterPatch.getNeedles()
            whenNotNull(needles) {
                BaseSettingsMenuFilter.beginCapture()
                BaseSettingsMenuFilter.hideMatching(screen, needles, nullObject)
                BaseSettingsMenuFilter.endCapture()
            }
        }
    }
}
