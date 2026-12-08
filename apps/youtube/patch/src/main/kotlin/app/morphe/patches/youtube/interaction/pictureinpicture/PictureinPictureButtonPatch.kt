/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3397
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.interaction.pictureinpicture

import app.morphe.extension.youtube.patches.bindings.PictureinPictureButtonPatch
import app.morphe.extension.youtube.videoplayer.bindings.PictureinPictureButton
import app.morphe.patches.shared.copyResources
import app.morphe.patches.youtube.general.downloads.downloadActionsPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.patch.PatchList.PICTURE_IN_PICTURE_BUTTON
import app.morphe.patches.youtube.utils.playercontrols.addTopControl
import app.morphe.patches.youtube.utils.playercontrols.injectControl
import app.morphe.patches.youtube.utils.playercontrols.playerControlsPatch
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.alwaysReturn
import app.reseam.patch.patch

private val rows = SettingsRows()

internal val pictureinPictureButtonResourcePatch = patch {
    dependsOn(
        settingsPatch,
        playerControlsPatch,
    )

    execute {
        resources.copyResources(
            "youtube/pictureinpicturebutton",
            "drawable",
            "revanced_pip_button.xml",
            "revanced_pip_button_bold.xml",
        )

        rows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: PLAYER",
                "PREFERENCE_SCREENS: PLAYER_BUTTONS",
                "PREFERENCE_SCREENS: FLYOUT_MENU",
                "SETTINGS: PICTURE_IN_PICTURE_OVERLAY_BUTTON",
                "SETTINGS: PICTURE_IN_PICTURE_FLYOUT_BUTTON",
            )
        )
        PICTURE_IN_PICTURE_BUTTON.markIncluded()
    }
}

@Suppress("unused")
val pictureinPictureButtonPatch = patch(PICTURE_IN_PICTURE_BUTTON.title) {
    description(PICTURE_IN_PICTURE_BUTTON.summary)
    dependsOn(
        pictureinPictureButtonResourcePatch,
        sharedExtensionPatch,
        settingsPatch,
        playerControlsPatch,
        downloadActionsPatch,
    )

    compatibleWith(COMPATIBILITY_YOUTUBE)

    settings(youtubeSettings) { rows.sections() }

    execute {
        injectControl(
            PictureinPictureButton.initializeButton,
            PictureinPictureButton.setVisibility,
            PictureinPictureButton.setVisibilityImmediate,
            PictureinPictureButton.setVisibilityNegatedImmediate,
        )

        PictureinPictureButtonPatch.isPatchIncluded.target.alwaysReturn(true)
    }

    afterDependents {
        addTopControl(
            "youtube/pictureinpicturebutton",
            "@+id/revanced_pip_button",
            "@+id/revanced_pip_button",
        )
    }
}
