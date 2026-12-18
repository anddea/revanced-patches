/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2695
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.misc.refreshrate

import app.morphe.extension.youtube.patches.bindings.AppRefreshRatePatch
import app.morphe.patches.shared.addInMorpheOrder
import app.morphe.patches.shared.misc.refreshrate.baseAppRefreshRatePatch
import app.morphe.patches.youtube.shared.YouTubeActivityOnCreateFingerprint
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.patch.PatchList.APP_REFRESH_RATE
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.before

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

        compatibleWith(COMPATIBILITY_YOUTUBE)

        settings(youtubeSettings) { rows.sections() }
    },
    executeBlock = {
        rows.addPreference(
            arrayOf(
                "SETTINGS: APP_REFRESH_RATE"
            )
        )
        APP_REFRESH_RATE.markIncluded()

        addInMorpheOrder(YouTubeActivityOnCreateFingerprint, AppRefreshRatePatch.initialize) { YouTubeActivityOnCreateFingerprint.before { AppRefreshRatePatch.initialize(thisObject) } }
    }
)
