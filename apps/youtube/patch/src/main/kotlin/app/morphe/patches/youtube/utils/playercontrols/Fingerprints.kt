package app.morphe.patches.youtube.utils.playercontrols

import app.morphe.patches.youtube.utils.resourceid.bottomUiContainerStub
import app.morphe.patches.youtube.utils.resourceid.controlsLayoutStub
import app.morphe.patches.youtube.utils.resourceid.fullScreenButton
import app.morphe.patches.youtube.utils.resourceid.heatseekerViewstub
import app.morphe.patches.youtube.utils.resourceid.videoExploderBottomUiContainerStub
import app.morphe.patches.youtube.utils.youtubeControlsOverlayFingerprint
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Method
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.literal
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point

internal val playerControlsVisibilityEntityModelFingerprint = method("playerControlsVisibilityEntityModelFingerprint") {
    flags(AccessFlags.PUBLIC)
    params()
    name("getPlayerControlsVisibility")
    opcodeSequence(
        Opcode.IGET,
        Opcode.INVOKE_STATIC
    )
    custom {
        info.accessFlags.toInt() == AccessFlags.PUBLIC &&
                returnType.startsWith("L")
    }
}

internal val playerControlsVisibilityEntityModelFingerprintMatch0 = playerControlsVisibilityEntityModelFingerprint.point {
    opcode(Opcode.IGET)
    then { opcode(Opcode.INVOKE_STATIC) }
}.previous { opcode(Opcode.IGET) }

internal val playerTopControlsInflateFingerprint = method("playerTopControlsInflateFingerprint") {
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params()
    literals(controlsLayoutStub)
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}

internal val playerBottomControlsInflateFingerprint = method("playerBottomControlsInflateFingerprint") {
    returns("Ljava/lang/Object;")
    params()
    // YouTube 21.51 removed the flag branch and always inflates video_exploder_bottom_ui_container_stub.
    custom {
        instructions.any {
            it.literal == bottomUiContainerStub ||
                (videoExploderBottomUiContainerStub != -1L && it.literal == videoExploderBottomUiContainerStub)
        }
    }
}

internal val overlayViewInflateFingerprint = method("overlayViewInflateFingerprint") {
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("Landroid/view/View;")
    literals(fullScreenButton, heatseekerViewstub)
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}

/**
 * Resolves to the class found in [playerTopControlsInflateFingerprint].
 */
internal val controlsOverlayVisibilityFingerprint = method("controlsOverlayVisibilityFingerprint") {
    inClass(classTarget("playerTopControlsInflateFingerprint class") { playerTopControlsInflateFingerprint.method.classDef })
    flags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    returns("V")
    params("Z", "Z")
    custom { info.accessFlags.toInt() == (AccessFlags.PRIVATE or AccessFlags.FINAL) }
}

// The patch resolves this against the class of youtubeControlsOverlayFingerprint.
internal val motionEventFingerprint = method("motionEventFingerprint") {
    inClass(classTarget("youtubeControlsOverlayFingerprint class") { youtubeControlsOverlayFingerprint.method.classDef })
    returns("V")
    params("Landroid/view/MotionEvent;")
    custom { indexOfTranslationInstruction(this) >= 0 }
}

/**
 * Up to YouTube 21.13 the "hide controls immediately" branch calls setTranslationY inline.
 * YouTube 21.39 moved that block into a no-arg helper, so fall back to the last such call
 */
internal fun indexOfTranslationInstruction(method: Method): Int =
    method.indexOfFirstInstructionReversed {
        methodRef?.name == "setTranslationY"
    } ?: method.indexOfFirstInstructionReversed {
        val reference = methodRef
        opcode == Opcode.INVOKE_VIRTUAL &&
                reference != null &&
                reference.parameterTypes.isEmpty() &&
                reference.returnType == "V" &&
                !reference.definingClass.startsWith("Landroid/") &&
                !reference.definingClass.startsWith("Ljava/")
    } ?: -1

internal const val PLAYER_BOTTOM_CONTROLS_EXPLODER_FEATURE_FLAG = 45643739L

internal val playerBottomControlsExploderFeatureFlagFingerprint = methods("playerBottomControlsExploderFeatureFlagFingerprint") {
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Z")
    params()
    literals(PLAYER_BOTTOM_CONTROLS_EXPLODER_FEATURE_FLAG)
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}

internal const val PLAYER_TOP_CONTROLS_EXPERIMENTAL_LAYOUT_FEATURE_FLAG = 45629424L

internal val playerTopControlsExperimentalLayoutFeatureFlagFingerprint = method("playerTopControlsExperimentalLayoutFeatureFlagFingerprint") {
    returns("I")
    literals(PLAYER_TOP_CONTROLS_EXPERIMENTAL_LAYOUT_FEATURE_FLAG)
}

internal const val PLAYER_CONTROLS_FULLSCREEN_LARGE_BUTTON_FEATURE_FLAG = 45686474L

internal val playerControlsFullscreenLargeButtonsFeatureFlagFingerprint = methods("playerControlsFullscreenLargeButtonsFeatureFlagFingerprint") {
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Z")
    params()
    literals(PLAYER_CONTROLS_FULLSCREEN_LARGE_BUTTON_FEATURE_FLAG)
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}

internal const val PLAYER_CONTROLS_FULLSCREEN_LARGE_OVERLAY_BUTTON_FEATURE_FLAG = 45709810L

internal val playerControlsLargeOverlayButtonsFeatureFlagFingerprint = methods("playerControlsLargeOverlayButtonsFeatureFlagFingerprint") {
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Z")
    params()
    literals(PLAYER_CONTROLS_FULLSCREEN_LARGE_OVERLAY_BUTTON_FEATURE_FLAG)
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}

internal const val PLAYER_CONTROLS_BUTTON_STROKE_FEATURE_FLAG = 45713296L

internal val playerControlsButtonStrokeFeatureFlagFingerprint = methods("playerControlsButtonStrokeFeatureFlagFingerprint") {
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Z")
    params()
    literals(PLAYER_CONTROLS_BUTTON_STROKE_FEATURE_FLAG)
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}
