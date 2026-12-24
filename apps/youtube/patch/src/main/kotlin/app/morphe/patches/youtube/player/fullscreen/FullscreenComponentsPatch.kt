/*
 * Portions of this file are ported from Morphe:
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 *
 * Modified by lavinhoque33, 2026-10-21.
 */

package app.morphe.patches.youtube.player.fullscreen

import app.morphe.extension.youtube.patches.bindings.QuickActionsMarginPatch
import app.morphe.extension.youtube.patches.player.bindings.ExitFullscreenPatch
import app.morphe.extension.youtube.patches.player.bindings.OpenVideosFullscreenHookPatch
import app.morphe.extension.youtube.patches.player.bindings.PlayerPatch
import app.morphe.extension.youtube.patches.utils.bindings.PatchStatus
import app.morphe.patches.shared.litho.addLithoFilter
import app.morphe.patches.shared.overrideResult
import app.morphe.patches.youtube.utils.litho.lithoFilterPatch
import app.morphe.patches.shared.mainactivity.onConfigurationChangedMethod
import app.morphe.patches.shared.mainactivity.onStartMethod
import app.morphe.patches.shared.mainactivity.onStopMethod
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.extension.Constants.COMPONENTS_PATH
import app.morphe.patches.youtube.utils.fix.litho.lithoLayoutPatch
import app.morphe.patches.youtube.utils.fullscreen.fullscreenButtonHookPatch
import app.morphe.patches.youtube.utils.layoutConstructorFingerprint
import app.morphe.patches.youtube.utils.mainactivity.mainActivityResolvePatch
import app.morphe.patches.youtube.utils.patch.PatchList.FULLSCREEN_COMPONENTS
import app.morphe.patches.youtube.utils.playertype.playerTypeHookPatch
import app.morphe.patches.youtube.utils.playservice.is_18_42_or_greater
import app.morphe.patches.youtube.utils.playservice.is_19_41_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_04_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_13_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.resourceid.autoNavPreviewStub
import app.morphe.patches.youtube.utils.resourceid.fullScreenEngagementPanel
import app.morphe.patches.youtube.utils.resourceid.quickActionsElementContainer
import app.morphe.patches.youtube.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.morphe.patches.youtube.utils.youtubeControlsOverlayFingerprint
import app.morphe.patches.youtube.video.information.hookBackgroundPlayVideoInformation
import app.morphe.patches.youtube.video.information.onCreateHook
import app.morphe.patches.youtube.video.information.playerStatusHook
import app.morphe.patches.youtube.video.information.videoEndMethod
import app.morphe.patches.youtube.video.information.videoInformationPatch
import app.reseam.patch.after
import app.reseam.patch.alwaysReturn
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.redirectTo

private const val FILTER_CLASS_DESCRIPTOR =
    "$COMPONENTS_PATH/QuickActionFilter;"

private val rows = SettingsRows()

@Suppress("unused")
val fullscreenComponentsPatch = patch(FULLSCREEN_COMPONENTS.title) {
    description(FULLSCREEN_COMPONENTS.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        settingsPatch,
        playerTypeHookPatch,
        lithoFilterPatch,
        lithoLayoutPatch,
        mainActivityResolvePatch,
        fullscreenButtonHookPatch,
        openVideosFullscreenHookPatch,
        videoInformationPatch,
        sharedResourceIdPatch,
        versionCheckPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {

        var settingArray = arrayOf(
            "PREFERENCE_SCREEN: PLAYER",
            "SETTINGS: FULLSCREEN_COMPONENTS"
        )

        // region patch for disable engagement panel

        FullScreenEngagementPanelFingerprint.point { literal(fullScreenEngagementPanel) }
            .next { opcode(Opcode.CHECK_CAST) }
            .captureAs("engagementPanel")
            .after { PlayerPatch.disableEngagementPanels(capture("engagementPanel")) }

        PlayerTitleViewFingerprint.point { invokeVirtual { name("addView") } }.apply {
            val reference = instruction.methodRef!!
            check(reference.definingClass == "Landroid/widget/FrameLayout;") { "Reference does not match: $reference" }
            redirectTo(PlayerPatch.showVideoTitleSection)
        }

        // endregion

        // region patch for enter fullscreen

        OpenVideosFullscreenHookPatch.isPatchIncluded.target.alwaysReturn(true)
        onCreateHook(OpenVideosFullscreenHookPatch.initialize)

        if (is_21_13_or_greater) {
            playerStatusHook(OpenVideosFullscreenHookPatch.playerStatusChanged)
        } else {
            mapOf(
                onStartMethod to OpenVideosFullscreenHookPatch.onAppForegrounded,
                onStopMethod to OpenVideosFullscreenHookPatch.onAppBackgrounded
            ).forEach { (method, hook) ->
                method.before { call(hook) }
            }

            hookBackgroundPlayVideoInformation(OpenVideosFullscreenHookPatch.enterFullscreen)
        }

        // endregion

        // region patch for exit fullscreen

        if (is_21_13_or_greater) {
            playerStatusHook(ExitFullscreenPatch.endOfVideoReachedStatus)
        } else {
            videoEndMethod.points { opcode(Opcode.RETURN_VOID) }.all.last()
                .before { ExitFullscreenPatch.endOfVideoReached() }
        }

        // endregion

        // region patch for hide autoplay preview

        val previewStubId = layoutConstructorFingerprint.point { literal(autoNavPreviewStub) }
        val previewInflate = previewStubId.next { where { true } }.next { opcode(Opcode.INVOKE_VIRTUAL) }
        val afterPreview = previewInflate.next { where { true } }
        // 21.39 sets up a register between the stub id and the inflate call that is used after it,
        // so only the call is skipped there.
        val setsUpRegister = (previewStubId.index + 1 until previewInflate.index).any {
            previewStubId.method.method.instructions[it].opcode?.name
                ?.let { name -> name.startsWith("MOVE") && !name.startsWith("MOVE_RESULT") } == true
        }
        (if (setsUpRegister) previewInflate else previewStubId).before {
            whenTrue(PlayerPatch.hideAutoPlayPreview()) { jumpTo(afterPreview) }
        }

        // endregion

        // region patch for hide related video overlay

        RelatedEndScreenResultsFingerprint.methods("relatedEndScreenResultsOverlayFingerprint") {
            params("I", "Z", "I")
        }.single().before {
            whenTrue(PlayerPatch.hideRelatedVideoOverlay()) { returnVoid() }
        }

        // endregion

        // region patch for quick actions

        if (is_21_13_or_greater) {
            QuickActionsElementSyntheticFingerprintMatch1.captureAs("quickActions").after {
                QuickActionsMarginPatch.setQuickActionsMargin(capture("quickActions"))
            }
        } else {
            val quickActionsCast = LegacyQuickActionsElementSyntheticFingerprint
                .points { literal(quickActionsElementContainer) }.all.last()
                .next { opcode(Opcode.CHECK_CAST) }

            quickActionsCast.captureAs("quickActions").after { PlayerPatch.setQuickActionMargin(capture("quickActions")) }
            quickActionsCast.captureAs("quickActionsView", "Landroid/view/View;").before {
                PlayerPatch.hideQuickActions(capture("quickActionsView"))
            }
        }

        PatchStatus.QuickActions.target.alwaysReturn(true)

        // endregion

        // region patch for compact control overlay

        youtubeControlsOverlayFingerprint.point { invokeVirtual { name("setFocusableInTouchMode") } }
            .next { invokeStatic { returns("Z"); paramCount(1) } }
            .callee()
            .after { returnValue(PlayerPatch.enableCompactControlsOverlay(result)) }

        // endregion

        // region patch for disable landscape mode

        if (!is_21_04_or_greater) {
            val walkerMethod = onConfigurationChangedMethod.point {
                invoke { params("Landroid/content/res/Configuration;"); returns("V") }
                where { methodRef?.name != "onConfigurationChanged" }
            }.callee()

            val constructorMethod = method("landscapeModeConstructorFingerprint") {
                inClass(classTarget("landscapeMode class") { walkerMethod.method.classDef })
                name("<init>")
                params("Landroid/app/Activity;")
            }

            arrayOf(
                walkerMethod,
                constructorMethod
            ).forEach { method ->
                method.point { invoke { params("Landroid/content/Context;"); returns("Z") } }
                    .next { resultOf() }
                    .overrideResult { PlayerPatch.disableLandScapeMode(it) }
            }
        } else {
            log.warn("\"Disable landscape mode\" is not supported in this version. Use YouTube versions up to 20.51.")
        }

        // endregion

        // region patch for keep landscape mode

        if (is_18_42_or_greater && !is_19_41_or_greater) {
            LandScapeModeConfigFingerprint.after { returnValue(PlayerPatch.keepFullscreen(result)) }

            BroadcastReceiverFingerprint.point { string("android.intent.action.SCREEN_ON") }
                .next { opcode(Opcode.IF_EQZ) }
                .after { PlayerPatch.setScreenOn() }

            settingArray += "SETTINGS: KEEP_LANDSCAPE_MODE"
        }

        // endregion

        addLithoFilter(FILTER_CLASS_DESCRIPTOR)

        // region add settings

        rows.addPreference(settingArray)
        FULLSCREEN_COMPONENTS.markIncluded()

        // endregion

    }
}
