/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.swipe.controls

import app.morphe.extension.youtube.patches.swipe.bindings.SwipeControlsPatch
import app.morphe.extension.youtube.settings.SwipeControlsSettings
import app.morphe.extension.youtube.settings.preference.bindings.SwipeZonePreview
import app.morphe.extension.youtube.swipecontrols.bindings.SwipeControlsHostActivity
import app.morphe.patches.shared.copyResources
import app.morphe.patches.shared.mainactivity.mainActivityClass
import app.morphe.patches.shared.overrideFeatureFlag
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.lockmodestate.lockModeStateHookPatch
import app.morphe.patches.youtube.utils.mainactivity.mainActivityResolvePatch
import app.morphe.patches.youtube.utils.patch.PatchList.SWIPE_CONTROLS
import app.morphe.patches.youtube.utils.playertype.playerTypeHookPatch
import app.morphe.patches.youtube.utils.playservice.is_19_09_or_greater
import app.morphe.patches.youtube.utils.playservice.is_19_15_or_greater
import app.morphe.patches.youtube.utils.playservice.is_19_23_or_greater
import app.morphe.patches.youtube.utils.playservice.is_19_36_or_greater
import app.morphe.patches.youtube.utils.playservice.is_19_46_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_40_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_04_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.resourceid.autoNavScrollCancelPadding
import app.morphe.patches.youtube.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.morphe.patches.youtube.video.audio.soundBoostPatch
import app.reseam.patch.PointMatch
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.opcode
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.onView

private const val PLAYER_CONFIG_MODEL =
    "Lcom/google/android/libraries/youtube/innertube/model/media/PlayerConfigModel;"

private fun PointMatch.voidCall() = invokeVirtual { params(); returns("V") }

private val rows = SettingsRows()

@Suppress("unused")
val swipeControlsPatch = patch(SWIPE_CONTROLS.title) {
    description(SWIPE_CONTROLS.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        lockModeStateHookPatch,
        mainActivityResolvePatch,
        playerTypeHookPatch,
        sharedResourceIdPatch,
        settingsPatch,
        versionCheckPatch,
        soundBoostPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {

        // region patch for swipe controls patch

        // Inject the host activity of the extension into the class hierarchy of the main activity,
        // and make the hierarchy non-final, so the extension can override its methods.
        val hostActivity = SwipeControlsHostActivity.target.classDef
        val mainActivity = mainActivityClass.classDef
        (listOf(mainActivity, hostActivity) + mainActivity.superclassChain).forEach { activityClass ->
            activityClass.definal()
            activityClass.methods.forEach { method ->
                method.setAccessFlags(method.info.accessFlags.toInt() and AccessFlags.FINAL.inv())
            }
        }
        hostActivity.setSuperclass(mainActivity.superclass!!)
        mainActivity.setSuperclass(hostActivity.descriptor)

        // endregion

        var settingArray = arrayOf(
            "PREFERENCE_SCREEN: SWIPE_CONTROLS",
        )
        onView(SwipeControlsSettings.swipeVerticalZonePreview) { returnValue(SwipeZonePreview.create(context, bool(false))) }
        onView(SwipeControlsSettings.swipeHorizontalZonePreview) { returnValue(SwipeZonePreview.create(context, bool(true))) }

        // region patch for disable HDR auto brightness

        // Since it does not support all versions,
        // add settings only if the patch is successful.
        if (!is_19_09_or_greater) {
            hdrBrightnessFingerprint.before {
                whenTrue(SwipeControlsPatch.disableHDRAutoBrightness()) { returnVoid() }
            }
            settingArray += "SETTINGS: DISABLE_HDR_BRIGHTNESS"
        }

        // endregion

        // region patch for enable swipe to switch video

        // For some reason, enabling this flag in YT 19.47 causes a specific bug related to the miniplayer:
        // https://github.com/inotia00/ReVanced_Extended/issues/2871.
        //
        // It's likely caused by another experimental flag, but it's not yet known which flag is causing the bug.
        // This flag has been temporarily restricted to YT 19.43 and 19.44.
        if (is_19_23_or_greater) {
            if (!is_19_46_or_greater) {
                settingArray += "SETTINGS: ENABLE_SWIPE_TO_SWITCH_VIDEO"
            }

            if (!is_20_40_or_greater) {
                overrideFeatureFlag(swipeToSwitchVideoFingerprint, SWIPE_TO_SWITCH_VIDEO_FEATURE_FLAG) {
                    if (is_19_46_or_greater) bool(false) else SwipeControlsPatch.enableSwipeToSwitchVideo()
                }
            }
        }

        // endregion

        // region patch for disable swipe to enter fullscreen mode (below the player)

        if (!is_20_40_or_greater) {
            if (!is_19_36_or_greater) {
                overrideFeatureFlag(watchPanelGesturesFingerprint, WATCH_PANEL_GESTURES_PRIMARY_FEATURE_FLAG) {
                    SwipeControlsPatch.disableSwipeToEnterFullscreenModeBelowThePlayer()
                }
            } else {
                val gestureCall = watchPanelGesturesAlternativeFingerprint.point { literal(autoNavScrollCancelPadding) }
                    .next { voidCall() }
                    .next { voidCall() }
                check(gestureCall.previous { }.instruction.opcode == Opcode.IGET_OBJECT) {
                    "Previous Opcode pattern does not match: ${gestureCall.previous { }.instruction.opcode}"
                }
                check(gestureCall.next { }.instruction.opcode == Opcode.IF_EQZ) {
                    "Next Opcode pattern does not match: ${gestureCall.next { }.instruction.opcode}"
                }

                gate(SwipeControlsSettings.disableSwipeToEnterFullscreenModeBelowThePlayer) { gestureCall.skip() }
            }

            if (is_19_15_or_greater) {
                overrideFeatureFlag(watchPanelGesturesChannelBarFingerprint, WATCH_PANEL_GESTURES_SECONDARY_FEATURE_FLAG) {
                    SwipeControlsPatch.disableSwipeToEnterFullscreenModeBelowThePlayer()
                }
            }

        } else {
            val playerDragGestureType = PlayerDragGestureTypeFingerprint.method
            playerDragGestureType.setAccessFlags(
                (playerDragGestureType.info.accessFlags.toInt() and (AccessFlags.PRIVATE or AccessFlags.PROTECTED).inv()) or
                        AccessFlags.PUBLIC
            )

            PlayerDragGestureInitFingerprintMatch9.before {
                val nextGestureType = call(PlayerDragGestureTypeFingerprint, param(3))
                whenTrue(SwipeControlsPatch.disableSwipeToEnterFullscreenModeBelowThePlayerGesture(nextGestureType)) {
                    returnValue(int(0))
                }
            }
        }

        settingArray += "SETTINGS: DISABLE_SWIPE_TO_ENTER_FULLSCREEN_MODE_BELOW_THE_PLAYER"

        // endregion

        // region patch for disable swipe to enter fullscreen mode (in the player) and disable swipe to exit fullscreen mode

        if (!is_21_04_or_greater) {
            val playerConfigGetterPairs = playerGestureConfigSyntheticFingerprint.all.map { candidate ->
                candidate.points {
                    invokeVirtual { owner(PLAYER_CONFIG_MODEL); params(); returns("Z") }
                }.all.map { it.callee() }
            }.distinctBy { getters -> getters.map { it.method.descriptor } }

            playerConfigGetterPairs.singleOrNull()?.takeIf { it.size == 2 }?.let { (exit, enter) ->
                exit.after { returnValue(SwipeControlsPatch.disableSwipeToExitFullscreenMode(result)) }
                enter.after { returnValue(SwipeControlsPatch.disableSwipeToEnterFullscreenModeInThePlayer(result)) }
                settingArray += "SETTINGS: PLAYER_FULLSCREEN_SWIPE_GESTURES"
            }
        } else {
            settingArray += "SETTINGS: PLAYER_FULLSCREEN_SWIPE_GESTURES"
        }

        // endregion

        // region patch for disable pinch-to-zoom gesture

        VideoZoomScaleBeginFingerprint.before {
            whenTrue(SwipeControlsPatch.disableZoomGestureBegin(param(0))) { returnFalse() }
        }

        // The zoom begins only after the touch can no longer be a tap with two fingers.
        VideoZoomTouchFingerprint.before { SwipeControlsPatch.onZoomTouchEvent(param(0), param(1)) }

        // endregion

        // region copy resources

        resources.copyResources(
            "youtube/swipecontrols",
            "drawable",
            // Legacy
            "ic_sc_brightness_auto.xml",
            "ic_sc_brightness_manual.xml",
            "ic_sc_volume_mute.xml",
            "ic_sc_volume_normal.xml",
            // Modern
            "revanced_ic_sc_brightness_auto.xml",
            "revanced_ic_sc_brightness_full.xml",
            "revanced_ic_sc_brightness_high.xml",
            "revanced_ic_sc_brightness_low.xml",
            "revanced_ic_sc_brightness_manual.xml",
            "revanced_ic_sc_brightness_medium.xml",
            "revanced_ic_sc_seek.xml",
            "revanced_ic_sc_speed.xml",
            "revanced_ic_sc_volume_high.xml",
            "revanced_ic_sc_volume_low.xml",
            "revanced_ic_sc_volume_mute.xml",
            "revanced_ic_sc_volume_normal.xml",
        )

        // endregion

        // region add settings

        rows.addPreference(settingArray)
        SWIPE_CONTROLS.markIncluded()

        // endregion

    }
}
