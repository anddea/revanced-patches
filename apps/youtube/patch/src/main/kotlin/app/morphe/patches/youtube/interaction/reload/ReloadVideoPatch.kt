/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 §7(b) and §7(c) terms that apply to Morphe contributions.
 *
 * Modified by lavinhoque33, 2026-10-21.
 */

package app.morphe.patches.youtube.interaction.reload

import app.morphe.extension.youtube.patches.bindings.ReloadVideoActions
import app.morphe.extension.youtube.patches.bindings.ReloadVideoPatch
import app.morphe.extension.youtube.videoplayer.bindings.ReloadVideoButton
import app.morphe.patches.shared.addInMorpheOrder
import app.morphe.patches.shared.copyResources
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_RELOAD_VIDEO
import app.morphe.patches.youtube.utils.mainactivity.mainActivityFingerprint
import app.morphe.patches.youtube.utils.patch.PatchList.RELOAD_VIDEO
import app.morphe.patches.youtube.utils.playercontrols.addTopControl
import app.morphe.patches.youtube.utils.playercontrols.injectControl
import app.morphe.patches.youtube.utils.playercontrols.playerControlsPatch
import app.morphe.patches.youtube.utils.playservice.is_20_00_or_greater
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.morphe.patches.youtube.video.information.videoInformationPatch
import app.reseam.patch.after
import app.reseam.patch.alwaysReturn
import app.reseam.patch.before
import app.reseam.patch.dex.methodRef
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch

private val rows = SettingsRows()

internal val reloadVideoResourcePatch = patch {
    dependsOn(
        settingsPatch,
        playerControlsPatch,
    )

    execute {
        if (is_20_00_or_greater) {
            rows.addPreference(
                arrayOf(
                    "PREFERENCE_SCREEN: PLAYER",
                    "PREFERENCE_SCREENS: PLAYER_BUTTONS",
                    "SETTINGS: RELOAD_VIDEO",
                )
            )
            RELOAD_VIDEO.markIncluded()

            resources.copyResources(
                "youtube/reloadbutton/default",
                "drawable",
                "revanced_reload_video.xml",
                "revanced_reload_video_bold.xml",
            )
        }
    }
}

/** Shared by the patches that open videos from a new intent, which both need the activity to stay. */
internal val backButtonKeepsActivityPatch = patch {
    execute { BackButtonFinishActivityOnNewVideoIntentFingerprint.alwaysReturn() }
}

@Suppress("unused")
val reloadVideoPatch = patch(RELOAD_VIDEO.title) {
    description(RELOAD_VIDEO.summary)
    dependsOn(
        reloadVideoResourcePatch,
        playerControlsPatch,
        videoInformationPatch,
        backButtonKeepsActivityPatch,
    )

    compatibleWith(COMPATIBILITY_YOUTUBE_RELOAD_VIDEO)

    settings(youtubeSettings) { rows.sections() }

    execute {
        if (is_20_00_or_greater) {
            injectControl(
                ReloadVideoButton.initializeButton,
                ReloadVideoButton.setVisibility,
                ReloadVideoButton.setVisibilityImmediate,
                ReloadVideoButton.setVisibilityNegatedImmediate,
            )

            // Main activity is used to launch downloader intent.
            addInMorpheOrder(mainActivityFingerprint, ReloadVideoPatch.setMainActivity) { mainActivityFingerprint.before { ReloadVideoPatch.setMainActivity(thisObject) } }

            // YouTube 21.39 moved the dismiss player call; try the old shape first, then the new one.
            val dismissPlayer = (
                if (MiniAppOpenYtContentCommandEndpointFingerprint.all.isNotEmpty()) {
                    MiniAppOpenYtContentCommandEndpointFingerprintMatch2
                } else {
                    MiniAppOpenYtContentCommandEndpointFingerprint2139Match8
                }
            ).instruction.methodRef!!
            val playerClass = dismissPlayer.definingClass

            // The extension calls the obfuscated dismiss method through a function this patch implements.
            ReloadVideoActions.dismissPlayer.implement {
                param(0).cast(playerClass).callVirtual(playerClass, dismissPlayer.name, dismissPlayer.proto)
                returnVoid()
            }

            klass(playerClass).method("<init>").after { ReloadVideoPatch.initialize(thisObject) }
        } else {
            log.warn("\"Reload video\" is not supported in this version. Use YouTube 20.00 or greater.")
        }
    }

    afterDependents {
        if (is_20_00_or_greater) {
            addTopControl(
                "youtube/reloadbutton/shared",
                "@+id/revanced_reload_video_button",
                "@+id/revanced_reload_video_button"
            )
        }
    }
}
