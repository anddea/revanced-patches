/*
 * Copyright (C) 2026 anddea
 * https://github.com/anddea/revanced-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.music.layout.hide.settingsmenu

import app.morphe.extension.music.patches.bindings.SettingsMenuFilterPatch
import app.morphe.extension.music.settings.GeneralSettings
import app.morphe.extension.shared.patches.bindings.BaseSettingsMenuFilter
import app.morphe.extension.shared.patches.bindings.SettingsMenuFilterPicker
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.extension.sharedExtensionPatch
import app.morphe.patches.music.utils.patch.PatchList.SETTINGS_MENU_FILTER
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.SettingsRows
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.shared.misc.settingsmenu.injectSettingsMenuFilterHook
import app.reseam.patch.after
import app.reseam.patch.patch
import app.reseam.patch.settings.onAction

private const val SETTINGS_HEADERS_FRAGMENT_CLASS =
    "Lcom/google/android/apps/youtube/music/settings/fragment/SettingsHeadersFragment;"

private val rows = SettingsRows()

@Suppress("unused")
val hideSettingsMenuFilterPatch = patch(SETTINGS_MENU_FILTER.title) {
    description(SETTINGS_MENU_FILTER.summary)
    dependsOn(
        settingsPatch,
        sharedExtensionPatch
    )

    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

    settings(musicSettings) { rows.sections() }

    execute {
        rows.add(CategoryType.GENERAL, "revanced_settings_menu_filter_screen")
        rows.addTextPreference(CategoryType.GENERAL, "revanced_settings_menu_filter_strings")
        onAction(GeneralSettings.settingsMenuFilterScreen) { SettingsMenuFilterPicker.show(activity) }

        SETTINGS_MENU_FILTER.markIncluded()

        injectSettingsMenuFilterHook(SettingsMenuFilterPatch.getNeedles)

        SettingsHeadersOnCreatePreferencesFingerprint.after {
            val screen = thisObject.callVirtual(
                SETTINGS_HEADERS_FRAGMENT_CLASS,
                "getPreferenceScreen",
                "()Landroidx/preference/PreferenceScreen;",
            )
            whenNotNull(screen) {
                val needles = SettingsMenuFilterPatch.getNeedles()
                whenNotNull(needles) {
                    BaseSettingsMenuFilter.beginCapture()
                    BaseSettingsMenuFilter.hideMatching(screen, needles, nullObject)
                    BaseSettingsMenuFilter.endCapture()
                }
            }
        }
    }
}
