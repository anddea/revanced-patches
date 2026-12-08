/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3387
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.layout.feedrefresh

import app.morphe.extension.youtube.patches.bindings.DisableAutoFeedRefreshPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.patch.PatchList.DISABLE_AUTO_FEED_REFRESH
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.after
import app.reseam.patch.dex.Opcode
import app.reseam.patch.patch

private val rows = SettingsRows()

@Suppress("unused")
val disableAutoFeedRefreshPatch = patch(DISABLE_AUTO_FEED_REFRESH.title) {
    description(DISABLE_AUTO_FEED_REFRESH.summary)
    dependsOn(
        sharedExtensionPatch,
        settingsPatch
    )

    compatibleWith(COMPATIBILITY_YOUTUBE)

    settings(youtubeSettings) { rows.sections() }

    execute {
        rows.addPreference(arrayOf("PREFERENCE_SCREEN: FEED", "SETTINGS: DISABLE_AUTO_FEED_REFRESH"))
        DISABLE_AUTO_FEED_REFRESH.markIncluded()

        // Both expiration times are computed by the addition right before they are stored.
        feedExpirationStores.forEach {
            previous { opcode(Opcode.ADD_LONG, Opcode.ADD_LONG_2ADDR) }
                .captureAs("expiration", "J")
                .after { capture("expiration").assign(DisableAutoFeedRefreshPatch.getFeedExpirationTime(capture("expiration"))) }
        }
    }
}
