/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 *
 * Modified by lavinhoque33, 2026-10-21.
 */

package app.morphe.patches.youtube.player.ambientmode

import app.morphe.extension.youtube.ambientlight.bindings.AmbientLightController
import app.morphe.extension.youtube.patches.player.bindings.AmbientModeRenderer
import app.morphe.extension.youtube.patches.player.bindings.PlayerPatch
import app.morphe.patches.shared.addInMorpheOrder
import app.morphe.patches.shared.drawable.addDrawableColorHook
import app.morphe.patches.shared.drawable.drawableColorHookPatch
import app.morphe.patches.shared.fieldFromToString
import app.morphe.patches.shared.insertLiteralOverride
import app.morphe.patches.shared.makePublic
import app.morphe.patches.shared.misc.fix.proto.ProtobufClassParseByteArrayFingerprint
import app.morphe.patches.shared.misc.fix.proto.fixProtoLibraryPatch
import app.morphe.patches.shared.morpheOrderPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.patch.PatchList.AMBIENT_MODE_CONTROL
import app.morphe.patches.youtube.utils.playertype.playerTypeHookPatch
import app.morphe.patches.youtube.utils.playservice.is_21_12_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.resourceid.insetOverlayViewLayout
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.morphe.patches.youtube.utils.youtubeControlsOverlayFingerprint
import app.morphe.patches.youtube.video.information.videoInformationPatch
import app.morphe.patches.youtube.video.information.videoTimeHook
import app.reseam.patch.MethodTarget
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.literal
import app.reseam.patch.dex.methodRef
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.methodTarget
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.skipWhen

private val rows = SettingsRows()

/** The class of the direct call next to the power save mode broadcast, after it or [before] it. */
private fun MethodTarget.powerSaveModeCallbackClass(before: Boolean): String? {
    val broadcast = point { string(POWER_SAVE_MODE_CHANGED) }.index
    val calls = points { opcode(Opcode.INVOKE_DIRECT) }.all
    val call = if (before) calls.lastOrNull { it.index < broadcast } else calls.firstOrNull { it.index > broadcast }
    return call?.instruction?.methodRef?.definingClass
}

@Suppress("unused")
val ambientModeSwitchPatch = patch(AMBIENT_MODE_CONTROL.title) {
    description(AMBIENT_MODE_CONTROL.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        morpheOrderPatch,
        settingsPatch,
        versionCheckPatch,
        fixProtoLibraryPatch,
        playerTypeHookPatch,
        videoInformationPatch,
        drawableColorHookPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {
        //
        // Enhanced Ambient mode.
        //
        addDrawableColorHook(AmbientLightController.getLithoColor, passDrawable = true)
        videoTimeHook(AmbientLightController.setVideoTime)
        // Without this the rows of the playlist panel keep their plain background.
        TouchFeedbackDrawableDrawFingerprintMatch0.captureArgumentAs("background", 0).captureArgumentAs("canvas", 1)
            .skipWhen { AmbientLightController.drawTouchFeedbackBackground(capture("background"), capture("canvas"), thisObject) }
        AmbientModeToggleFingerprintMatch2.captureArgumentAs("toggle", 2).before {
            AmbientLightController.setAmbientModeToggle(capture("toggle"))
        }
        addInMorpheOrder(youtubeControlsOverlayFingerprint, AmbientLightController.initialize, prepends = true) {
            youtubeControlsOverlayFingerprint.point { literal(insetOverlayViewLayout) }
                .next { opcode(Opcode.CHECK_CAST) }
                .captureAs("controlsOverlay")
                .after { AmbientLightController.initialize(capture("controlsOverlay")) }
        }

        // region patch for bypass ambient mode restrictions

        // 21.39: there are two matching BroadcastReceivers (each with its own synthetic Consumer),
        // and the "(Object)V" fingerprint now matches an unrelated method whose nearest invoke-direct
        // class has no `accept`. Patch every receiver match and skip classes without `accept`.
        (powerSaveModeBroadcastReceiverFingerprint.all.mapNotNull { it.powerSaveModeCallbackClass(before = false) } +
                listOfNotNull(powerSaveModeSyntheticFingerprint.all.firstOrNull()?.powerSaveModeCallbackClass(before = true)))
            .distinct()
            .mapNotNull { className -> bytecode.findClass(className)?.methods?.firstOrNull { it.name == "accept" } }
            .forEach { accept ->
                methodTarget("power save mode accept") { accept }
                    .points { invokeVirtual { name("isPowerSaveMode") } }
                    .forEach {
                        next { opcode(Opcode.MOVE_RESULT) }.captureAs("powerSaveMode").after {
                            capture("powerSaveMode").assign(PlayerPatch.bypassAmbientModeRestrictions(capture("powerSaveMode")))
                        }
                    }
            }

        // endregion

        //
        // Force ambient mode, unless it is disabled in the Morphe settings.
        // The flyout menu toggle of the player still turns it on and off.
        //

        // Feature flags. Each flag is on if ambient mode is not disabled.
        AMBIENT_MODE_FEATURE_FLAGS.forEach { flag ->
            methods("AmbientModeFeatureFlagFingerprint") { literals(flag) }.points { literal(flag) }.forEach {
                next { opcode(Opcode.MOVE_RESULT) }.captureAs("flag").after {
                    capture("flag").assign(PlayerPatch.disableAmbientMode(bool(true)))
                }
            }
        }

        // Black background experiment: ambient mode is always inactive, whatever the
        // CinematicContainerRenderer, power save mode or flyout menu toggle say.
        // Turn it off, so the watch page uses the same ambient mode and layout as outside the experiment.
        if (is_21_12_or_greater) AmbientModeBlackBackgroundFeatureFlagFingerprintMatch0.forEach { insertLiteralOverride(false) }

        // The /next response can have no CinematicContainerRenderer, a static color style
        // (the background does not change with the video, issue #3783)
        // or ambient mode off by default. Override what the server decides.
        val rendererType = CinematicContainerRendererFingerprint.descriptor
        val presentationStyle = cinematicContainerPresentationStyleFingerprint(rendererType)
        val hasBitsField = cinematicContainerPresentationStyleFingerprintMatch0(presentationStyle, rendererType).field()
        val styleHasBit = requireNotNull(cinematicContainerPresentationStyleFingerprintMatch1(presentationStyle, rendererType).instruction.literal)
        val styleField = cinematicContainerPresentationStyleFingerprintMatch3(presentationStyle, rendererType).field()
        val configRef = cinematicContainerConfigReads(rendererType).all.mapNotNull { it.instruction.fieldRef }.distinct().single()
        val configField = field(configRef.definingClass, configRef.name, configRef.fieldType)
        val configType = configRef.fieldType
        val enabledByDefaultRef = cinematicContainerEnabledByDefaultReads(configType).all
            .map { it.previous { opcode(Opcode.IGET_BOOLEAN) }.instruction.fieldRef!! }
            .distinct().single()
        val enabledByDefaultField = field(enabledByDefaultRef.definingClass, enabledByDefaultRef.name, enabledByDefaultRef.fieldType)
        val defaultRendererField = CinematicContainerRendererFingerprint.classDef.staticFields.first { it.fieldType == rendererType }
            .let { field(rendererType, it.name, rendererType) }

        val stateType = CinematicContainerRendererWithStateFingerprint.fieldFromToString("rendererLoadedState=").type
        val loadedStates = cinematicContainerRendererLoadedStateFingerprint(stateType)
        val waitingStateField = cinematicContainerRendererLoadedStateFingerprintMatch1(loadedStates, stateType).field()
        val loadedStateField = cinematicContainerRendererLoadedStateFingerprintMatch3(loadedStates, stateType).field()

        val constructor = klass(CinematicContainerRendererWithStateFingerprint.owner)
            .methods("CinematicContainerRendererWithState constructor") { name("<init>"); paramCount(2); param(0, stateType) }
            .single()
        val optionalType = constructor.parameterTypes[1]

        makePublic(hasBitsField, styleField, configField, enabledByDefaultField, defaultRendererField)
        AmbientModeRenderer.emptyRenderer.implement { returnValue(callStatic(optionalType, "empty", "()$optionalType")) }
        AmbientModeRenderer.isWaiting.implement {
            whenEqual(param(0), staticField(waitingStateField)) { returnTrue() }
            returnFalse()
        }
        AmbientModeRenderer.loadedState.implement { returnValue(staticField(loadedStateField)) }
        AmbientModeRenderer.renderer.implement {
            val optional = param(0).cast(optionalType)
            whenTrue(optional.callVirtual(optionalType, "isPresent", "()Z")) {
                returnValue(optional.callVirtual(optionalType, "get", "()Ljava/lang/Object;"))
            }
            returnNull()
        }
        AmbientModeRenderer.withRenderer.implement {
            returnValue(callStatic(optionalType, "of", "(Ljava/lang/Object;)$optionalType", param(0)))
        }
        AmbientModeRenderer.parseRenderer.implement {
            returnValue(call(ProtobufClassParseByteArrayFingerprint, staticField(defaultRendererField), param(0)))
        }
        AmbientModeRenderer.hasBits.implement { returnValue(param(0).cast(rendererType).field(hasBitsField)) }
        AmbientModeRenderer.setHasBits.implement {
            param(0).cast(rendererType).set(hasBitsField, param(1))
            returnVoid()
        }
        AmbientModeRenderer.presentationStyleHasBit.implement { returnValue(int(styleHasBit.toInt())) }
        AmbientModeRenderer.setPresentationStyle.implement {
            param(0).cast(rendererType).set(styleField, param(1))
            returnVoid()
        }
        AmbientModeRenderer.config.implement { returnValue(param(0).cast(rendererType).field(configField)) }
        AmbientModeRenderer.setEnabledByDefault.implement {
            param(0).cast(configType).set(enabledByDefaultField, param(1))
            returnVoid()
        }

        // p1 and p2 are not written yet at the start, so they are replaced before the constructor reads them.
        constructor.before {
            param(1).assign(PlayerPatch.forceAmbientModeRenderer(param(0), param(1)).cast(optionalType))
            param(0).assign(PlayerPatch.ambientModeRendererState(param(0), param(1)).cast(stateType))
        }

        // region patch for disable ambient mode in fullscreen

        setFullScreenBackgroundColorFingerprint.points { invokeVirtual { name("setBackgroundColor") } }.all.last()
            .captureArgumentAs("color", 1)
            .before { capture("color").assign(PlayerPatch.getFullScreenBackgroundColor(capture("color"))) }

        // endregion

        // region add settings

        rows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: PLAYER",
                "SETTINGS: AMBIENT_MODE_CONTROLS"
            )
        )
        AMBIENT_MODE_CONTROL.markIncluded()

        // endregion
    }
}
