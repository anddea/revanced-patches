/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2628
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 *
 * Modified by lavinhoque33, 2026-10-21.
 */

package app.morphe.patches.youtube.layout.playlistautoplay

import app.morphe.extension.youtube.patches.bindings.DisablePlaylistAutoplayPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.patch.PatchList.DISABLE_PLAYLIST_AUTOPLAY
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.before
import app.reseam.patch.fieldOfType
import app.reseam.patch.patch

private val rows = SettingsRows()

@Suppress("unused")
val disablePlaylistAutoplayPatch = patch(DISABLE_PLAYLIST_AUTOPLAY.title) {
    description(DISABLE_PLAYLIST_AUTOPLAY.summary)
    dependsOn(
        sharedExtensionPatch,
        settingsPatch,
    )

    compatibleWith(COMPATIBILITY_YOUTUBE)

    settings(youtubeSettings) { rows.sections() }

    execute {
        rows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: PLAYER",
                "SETTINGS: DISABLE_PLAYLIST_AUTOPLAY",
            )
        )
        DISABLE_PLAYLIST_AUTOPLAY.markIncluded()

        val navigationIntentField = navigationIntentWrapperClass.fieldOfType(NavigationIntentEnumFingerprint.owner)

        navigationIntentHandlerFingerprint.forEach {
            before {
                whenTrue(DisablePlaylistAutoplayPatch.shouldSkipPlaylistAutoplay(param(0).field(navigationIntentField))) {
                    returnVoid()
                }
            }
        }
    }
}
