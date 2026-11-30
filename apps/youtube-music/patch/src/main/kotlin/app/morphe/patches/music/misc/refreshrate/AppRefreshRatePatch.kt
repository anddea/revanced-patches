/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2695
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.music.misc.refreshrate

import app.morphe.extension.shared.settings.YouTubeSharedSettings
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.extension.sharedExtensionPatch
import app.morphe.patches.music.utils.patch.PatchList.APP_REFRESH_RATE
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.SettingsRows
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.shared.misc.refreshrate.baseAppRefreshRatePatch

private val rows = SettingsRows()

@Suppress("unused")
val appRefreshRatePatch = baseAppRefreshRatePatch(
    APP_REFRESH_RATE.title,
    APP_REFRESH_RATE.summary,
    block = {
        dependsOn(
            sharedExtensionPatch,
            settingsPatch
        )

        compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

        settings(musicSettings) { rows.sections() }
    },
    executeBlock = {
        rows.show(CategoryType.MISC, YouTubeSharedSettings.appRefreshRateDialog)
        rows.store(YouTubeSharedSettings.appRefreshRate)
        APP_REFRESH_RATE.markIncluded()
    }
)
