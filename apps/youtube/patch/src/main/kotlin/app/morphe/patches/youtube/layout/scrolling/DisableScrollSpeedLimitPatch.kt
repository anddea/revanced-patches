/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2582
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.layout.scrolling

import app.morphe.extension.youtube.patches.bindings.DisableScrollSpeedLimitPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.patch.PatchList.DISABLE_SCROLLING_SPEED_LIMIT
import app.morphe.patches.youtube.utils.playservice.is_20_35_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.after
import app.reseam.patch.dex.Opcode
import app.reseam.patch.field
import app.reseam.patch.patch
import app.reseam.patch.point

private val rows = SettingsRows()

@Suppress("unused")
val disableScrollSpeedLimitPatch = patch(DISABLE_SCROLLING_SPEED_LIMIT.title) {
    description(DISABLE_SCROLLING_SPEED_LIMIT.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        sharedExtensionPatch,
        settingsPatch,
        versionCheckPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {
        if (!is_20_35_or_greater) {
            return@execute
        }

        rows.addPreference(
            arrayOf(
                "SETTINGS: DISABLE_SCROLLING_SPEED_LIMIT"
            )
        )
        DISABLE_SCROLLING_SPEED_LIMIT.markIncluded()

        // The fling limit of the cast recycler view is stored, and stored again with the extension's value.
        val flingLimit = SnappyRecyclerViewSetFlingLimitFingerprintMatch1.field()
        SnappyRecyclerViewSetFlingLimitFingerprint.point { checkCast(SNAPPY_RECYCLER_VIEW) }
            .captureAs("recyclerView")
            .next {
                opcode(Opcode.IPUT_BOOLEAN)
                field { owner(SNAPPY_RECYCLER_VIEW); type("Z") }
            }
            .after {
                val recyclerView = capture("recyclerView")
                recyclerView.set(flingLimit, DisableScrollSpeedLimitPatch.disableSpeedScrolling(recyclerView.field(flingLimit)))
            }
    }
}
