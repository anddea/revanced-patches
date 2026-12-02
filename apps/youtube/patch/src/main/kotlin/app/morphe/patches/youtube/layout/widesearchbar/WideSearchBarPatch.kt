/*
 * Copyright (C) 2026 anddea
 * https://github.com/anddea/revanced-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.layout.widesearchbar

import app.morphe.extension.youtube.patches.bindings.WideSearchBarPatch
import app.morphe.patches.shared.mapping.resourceMappingPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.patch.PatchList.WIDE_SEARCH_BAR
import app.morphe.patches.youtube.utils.playservice.is_20_31_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_02_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.morphe.patches.youtube.utils.toolbar.hookToolBarWithImageView
import app.morphe.patches.youtube.utils.toolbar.toolBarHookPatch
import app.reseam.patch.before
import app.reseam.patch.patch

private val rows = SettingsRows()

@Suppress("unused")
val wideSearchBarPatch = patch(WIDE_SEARCH_BAR.title) {
    description(WIDE_SEARCH_BAR.summary)
    dependsOn(
        sharedExtensionPatch,
        resourceMappingPatch,
        sharedResourceIdPatch,
        settingsPatch,
        versionCheckPatch,
        toolBarHookPatch
    )

    compatibleWith(COMPATIBILITY_YOUTUBE)

    settings(youtubeSettings) { rows.sections() }

    execute {
        rows.addPreference(arrayOf("SETTINGS: ENABLE_WIDE_SEARCH_BAR"))
        WIDE_SEARCH_BAR.markIncluded()

        if (!is_20_31_or_greater) {
            applyLegacyWideSearchBar()
            return@execute
        }

        hookToolBarWithImageView(WideSearchBarPatch.setSearchButtonView)

        listOf(
            ActionbarRingoViewFingerprintMatch5,
            ActionbarRingoViewFingerprintMatch3,
            ActionbarRingoViewFingerprintMatch1,
        ).forEach {
            it.captureArgumentAs("toolbar", 0).before { WideSearchBarPatch.initializeWideSearchbar(capture("toolbar")) }
        }

        if (is_21_02_or_greater) {
            applyYouTabWideSearchBar2031()
        }
    }
}
