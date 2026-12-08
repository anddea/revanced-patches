/*
 * Copyright (C) 2026 anddea
 * https://github.com/anddea/revanced-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 * Compatibility adaptations from lavinhoque33; modified for Reseam, 2026-12-03.
 */

package app.morphe.patches.youtube.player.fullscreen

import app.morphe.extension.youtube.patches.bindings.FullscreenVideoScalePatch
import app.morphe.extension.youtube.videoplayer.bindings.FullscreenVideoScaleButton
import app.morphe.patches.shared.addInMorpheOrder
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.youtube.player.overlaybuttons.overlayButtonsPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.patch.PatchList.FULLSCREEN_VIDEO_SCALE
import app.morphe.patches.youtube.utils.playercontrols.injectControl
import app.morphe.patches.youtube.utils.playercontrols.playerControlsPatch
import app.morphe.patches.youtube.utils.playertype.PlayerTypeEnumFingerprint
import app.morphe.patches.youtube.utils.playertype.playerTypeHookPatch
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.before
import app.reseam.patch.after
import app.morphe.patches.youtube.utils.playservice.is_21_41_or_greater
import app.reseam.patch.klass
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point

private val rows = SettingsRows()

internal val fullscreenVideoScaleResourcePatch = patch {
    dependsOn(
        overlayButtonsPatch,
        settingsPatch,
        playerControlsPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {
        rows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: PLAYER",
                "PREFERENCE_SCREENS: PLAYER_BUTTONS",
                "SETTINGS: FULLSCREEN_VIDEO_SCALE",
            )
        )
        FULLSCREEN_VIDEO_SCALE.markIncluded()
    }
}

private val youTubePlayerOverlaysLayoutClass = classTarget("YouTubePlayerOverlaysLayoutConstructorFingerprint class") {
    YouTubePlayerOverlaysLayoutConstructorFingerprint.single().method.classDef
}

private val youTubePlayerOverlaysLayoutPlayerTypeFingerprint = method("youTubePlayerOverlaysLayoutPlayerTypeFingerprint") {
    if (is_21_41_or_greater) inClass(klass("Lcom/google/android/apps/youtube/app/player/YouTubePlayerViewNotForReflection;"))
    else inClass(youTubePlayerOverlaysLayoutClass)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params(PlayerTypeEnumFingerprint.descriptor)
}

@Suppress("unused")
val fullscreenVideoScalePatch = patch(FULLSCREEN_VIDEO_SCALE.title) {
    description(FULLSCREEN_VIDEO_SCALE.summary)
    dependsOn(
        sharedExtensionPatch,
        playerTypeHookPatch,
        playerControlsPatch,
        fullscreenVideoScaleResourcePatch,
    )

    compatibleWith(COMPATIBILITY_YOUTUBE)

    execute {
        injectControl(
            FullscreenVideoScaleButton.initializeButton,
            FullscreenVideoScaleButton.setVisibility,
            FullscreenVideoScaleButton.setVisibilityImmediate,
            FullscreenVideoScaleButton.setVisibilityNegatedImmediate,
            topControl = false,
        )

        if (is_21_41_or_greater) {
            youTubePlayerOverlaysLayoutPlayerTypeFingerprint.after {
                FullscreenVideoScalePatch.onPlayerViewLayout(thisObject)
            }
        } else {
            addInMorpheOrder(youTubePlayerOverlaysLayoutPlayerTypeFingerprint, FullscreenVideoScalePatch.attachPlayerOverlay) {
                youTubePlayerOverlaysLayoutPlayerTypeFingerprint.before {
                    FullscreenVideoScalePatch.attachPlayerOverlay(thisObject)
                }
            }
        }

        YouTubePlayerOverlaysLayoutConstructorFingerprint.forEach {
            point { opcode(Opcode.RETURN_VOID) }.before { FullscreenVideoScalePatch.attachPlayerOverlay(thisObject) }
        }

        YouTubePlayerViewOnLayoutFingerprintMatch0.before { FullscreenVideoScalePatch.onPlayerViewLayout(thisObject) }
    }
}
