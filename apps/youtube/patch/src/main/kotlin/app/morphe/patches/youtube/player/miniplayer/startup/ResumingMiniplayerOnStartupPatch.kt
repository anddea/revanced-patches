/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

@file:Suppress("SpellCheckingInspection")

package app.morphe.patches.youtube.player.miniplayer.startup

import app.morphe.extension.youtube.patches.player.bindings.MiniplayerPatch
import app.morphe.patches.youtube.utils.playservice.is_21_42_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_43_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.patch.PatchList.DISABLE_RESUMING_MINIPLAYER_ON_STARTUP
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.after
import app.reseam.patch.patch

private val rows = SettingsRows()

// YT uses "Miniplayer" without a space between 'mini' and 'player: https://support.google.com/youtube/answer/9162927.
@Suppress("unused", "SpellCheckingInspection")
val resumingMiniplayerOnStartupPatch = patch(DISABLE_RESUMING_MINIPLAYER_ON_STARTUP.title) {
    description(DISABLE_RESUMING_MINIPLAYER_ON_STARTUP.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(settingsPatch, versionCheckPatch)

    settings(youtubeSettings) { rows.sections() }

    execute {

        // Only skip the resume branch of the command. Other show miniplayer commands,
        // such as "Play next in queue" from the feed when no video is open, still work.
        when {
            is_21_43_or_greater -> ShowMiniplayerCommandFingerprintMatch2
            is_21_42_or_greater -> ShowMiniplayerCommandLegacy2142FingerprintMatch1
            else -> ShowMiniplayerCommandLegacyFingerprintMatch3
        }.after {
            whenTrue(MiniplayerPatch.disableResumingStartupMiniPlayer()) { returnVoid() }
        }

        rows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: PLAYER",
                "SETTINGS: MINIPLAYER_COMPONENTS",
                "SETTINGS: DISABLE_RESUMING_MINIPLAYER"
            )
        )
        DISABLE_RESUMING_MINIPLAYER_ON_STARTUP.markIncluded()

    }
}
