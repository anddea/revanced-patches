/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.swipe.controls

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.youtube.utils.resourceid.autoNavScrollCancelPadding
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point

internal val hdrBrightnessFingerprint = method("hdrBrightnessFingerprint") {
    returns("V")
    stringsContaining("mediaViewambientBrightnessSensor")
}

internal const val SWIPE_TO_SWITCH_VIDEO_FEATURE_FLAG = 45631116L

/**
 * This fingerprint is compatible with YouTube v19.19.39+
 */
internal val swipeToSwitchVideoFingerprint = methods("swipeToSwitchVideoFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    literals(SWIPE_TO_SWITCH_VIDEO_FEATURE_FLAG)
}

internal const val WATCH_PANEL_GESTURES_PRIMARY_FEATURE_FLAG = 45372793L

/**
 * This fingerprint is compatible with YouTube v18.29.38 ~ v19.34.42
 */
internal val watchPanelGesturesFingerprint = methods("watchPanelGesturesFingerprint") {
    returns("V")
    literals(WATCH_PANEL_GESTURES_PRIMARY_FEATURE_FLAG)
}

internal val watchPanelGesturesAlternativeFingerprint = method("watchPanelGesturesAlternativeFingerprint") {
    literals(autoNavScrollCancelPadding)
}

internal const val WATCH_PANEL_GESTURES_SECONDARY_FEATURE_FLAG = 45619395L

/**
 * Watch panel gestures in channel bar
 * This fingerprint is compatible with YouTube v19.15.36 ~
 */
internal val watchPanelGesturesChannelBarFingerprint = methods("watchPanelGesturesChannelBarFingerprint") {
    returns("Z")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Landroid/view/MotionEvent;")
    name("onInterceptTouchEvent")
    literals(WATCH_PANEL_GESTURES_SECONDARY_FEATURE_FLAG)
}

internal val PlayerDragGestureTypeFingerprint = method("PlayerDragGestureTypeFingerprint") {
    exactFlags(AccessFlags.PRIVATE or AccessFlags.STATIC)
    returns("Ljava/lang/String;")
    params("I")
    strings(
        "FULLSCREEN_DRAGGED_DOWN",
        "MAXIMIZED_PULLED_UP"
    )
}

internal val PlayerDragGestureInitFingerprint = method("PlayerDragGestureInitFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("I")
    params("I", "I", "I", "I")
    opcodeSequence(
        Opcode.IGET_OBJECT,
        Opcode.IF_EQZ,
        Opcode.INVOKE_VIRTUAL,
        Opcode.IGET,
        Opcode.IF_NE,
        Opcode.IGET,
        Opcode.IF_NE,
        Opcode.CONST_4,
        Opcode.RETURN,
        Opcode.IGET_OBJECT,
    )
    custom {
        instructions.any {
            it.opcode == Opcode.IGET_OBJECT && it.fieldRef?.fieldType?.endsWith("/NextGenWatchLayout;") == true
        }
    }
}

internal val PlayerDragGestureInitFingerprintMatch9 = PlayerDragGestureInitFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    then { opcode(Opcode.IF_EQZ) }
    then { opcode(Opcode.INVOKE_VIRTUAL) }
    then { opcode(Opcode.IGET) }
    then { opcode(Opcode.IF_NE) }
    then { opcode(Opcode.IGET) }
    then { opcode(Opcode.IF_NE) }
    then { opcode(Opcode.CONST_4) }
    then { opcode(Opcode.RETURN) }
    then {
        opcode(Opcode.IGET_OBJECT)
        where { fieldRef?.fieldType?.endsWith("/NextGenWatchLayout;") == true }
    }
}

internal val playerGestureConfigSyntheticFingerprint = methods("playerGestureConfigSyntheticFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Ljava/lang/Object;")
    opcodeSequence(
        Opcode.SGET_OBJECT,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT,
        Opcode.IF_EQZ,
        Opcode.IF_EQZ,
        Opcode.IGET_OBJECT,
        Opcode.INVOKE_INTERFACE,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.INVOKE_VIRTUAL,      // playerGestureConfig.downAndOutLandscapeAllowed
        Opcode.MOVE_RESULT,
        Opcode.CHECK_CAST,
        Opcode.IPUT_BOOLEAN,
        Opcode.INVOKE_INTERFACE,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.INVOKE_VIRTUAL,      // playerGestureConfig.downAndOutPortraitAllowed
        Opcode.MOVE_RESULT,
        Opcode.IPUT_BOOLEAN,
        Opcode.RETURN_VOID,
    )
    // This method is always called "a" because this kind of class always has a single method.
    name("a")
    calls {
        owner("Lcom/google/android/libraries/youtube/innertube/model/media/PlayerConfigModel;")
        params()
        returns("Z")
    }
    custom {
        classDef.methods.size == 2 &&
                instructions.any {
                    it.opcode == Opcode.INVOKE_VIRTUAL && it.methodRef?.let { ref ->
                        ref.definingClass == "Lcom/google/android/libraries/youtube/innertube/model/media/PlayerConfigModel;" &&
                                ref.parameterTypes.isEmpty() &&
                                ref.returnType == "Z"
                    } == true
                }
    }
}

/**
 * YouTube player pinch-to-zoom listener.
 *
 * Unique among other ScaleGestureDetector listeners (photo picker, creation, etc.):
 * it implements only OnScaleGestureListener and has both ScaleGestureDetector and GestureDetector fields.
 */
internal val VideoZoomScaleBeginFingerprint = method("VideoZoomScaleBeginFingerprint") {
    name("onScaleBegin")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Z")
    params("Landroid/view/ScaleGestureDetector;")
    custom {
        classDef.interfaces == listOf($$"Landroid/view/ScaleGestureDetector$OnScaleGestureListener;") &&
                classDef.fields.any { it.fieldType == "Landroid/view/ScaleGestureDetector;" } &&
                classDef.fields.any { it.fieldType == "Landroid/view/GestureDetector;" }
    }
}

/**
 * Touch events of the player, in the class of [VideoZoomScaleBeginFingerprint].
 */
internal val VideoZoomTouchFingerprint = method("VideoZoomTouchFingerprint") {
    inClass(classTarget("VideoZoomScaleBeginFingerprint class") { VideoZoomScaleBeginFingerprint.method.classDef })
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Z")
    params("Landroid/view/View;", "Landroid/view/MotionEvent;")
}
