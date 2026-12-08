/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.interaction.savetowatchlater

import app.morphe.extension.youtube.videoplayer.bindings.SaveToWatchLaterButton
import app.morphe.patches.shared.copyResources
import app.morphe.patches.youtube.general.downloads.downloadActionsPatch
import app.morphe.patches.youtube.utils.auth.authHookPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.patch.PatchList.SAVE_TO_WATCH_LATER
import app.morphe.patches.youtube.utils.playercontrols.addTopControl
import app.morphe.patches.youtube.utils.playercontrols.injectControl
import app.morphe.patches.youtube.utils.playercontrols.playerControlsPatch
import app.morphe.patches.youtube.utils.playlist.playlistPatch
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.morphe.patches.youtube.video.information.videoInformationPatch
import app.reseam.patch.patch

private val rows = SettingsRows()

internal val saveToWatchLaterButtonResourcePatch = patch {
    dependsOn(
        settingsPatch,
        playerControlsPatch,
    )

    execute {
        rows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: PLAYER",
                "PREFERENCE_SCREENS: PLAYER_BUTTONS",
                "SETTINGS: SAVE_TO_WATCH_LATER",
            )
        )
        SAVE_TO_WATCH_LATER.markIncluded()

        resources.copyResources(
            "youtube/savetowatchlaterbutton/default",
            "drawable",
            "revanced_save_to_watch_later_button.xml",
            "revanced_save_to_watch_later_button_bold.xml",
        )
    }
}

@Suppress("unused")
val saveToWatchLaterButtonPatch = patch(SAVE_TO_WATCH_LATER.title) {
    description(SAVE_TO_WATCH_LATER.summary)
    dependsOn(
        saveToWatchLaterButtonResourcePatch,
        playerControlsPatch,
        playlistPatch,
        videoInformationPatch,
        authHookPatch,
        downloadActionsPatch,
    )

    compatibleWith(COMPATIBILITY_YOUTUBE)

    settings(youtubeSettings) { rows.sections() }

    execute {
        injectControl(
            SaveToWatchLaterButton.initializeButton,
            SaveToWatchLaterButton.setVisibility,
            SaveToWatchLaterButton.setVisibilityImmediate,
            SaveToWatchLaterButton.setVisibilityNegatedImmediate,
        )
    }

    afterDependents {
        addTopControl(
            "youtube/savetowatchlaterbutton/shared",
            "@+id/revanced_save_to_watch_later_button",
            "@+id/revanced_save_to_watch_later_button",
        )
    }
}
