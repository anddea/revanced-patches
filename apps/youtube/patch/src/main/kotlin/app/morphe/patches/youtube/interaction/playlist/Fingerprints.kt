/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/4324
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.interaction.playlist

import app.morphe.patches.shared.paramsLike
import app.reseam.patch.classTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.types.Instruction

/**
 * Touch listener of the drag handle of a list row.
 */
internal val DragHandleTouchListenerFingerprint = method("DragHandleTouchListenerFingerprint") {
    name("<init>")
    paramsLike("Landroid/view/View;", "L", "L", "Landroid/os/Handler;", "I")
    calls { owner("Landroid/view/ViewConfiguration;"); name("getScaledTouchSlop"); params(); returns("I") }
    custom { "Landroid/view/View\$OnTouchListener;" in classDef.interfaces }
}

/**
 * Litho is not obfuscated and the method overrides the framework.
 */
internal val ComponentHostInterceptTouchFingerprint = method("ComponentHostInterceptTouchFingerprint") {
    inClass(klass("Lcom/facebook/litho/ComponentHost;"))
    name("onInterceptTouchEvent")
    returns("Z")
    params("Landroid/view/MotionEvent;")
}

private fun Instruction.putsOwnField(owner: String, type: String) =
    opcode == Opcode.IPUT_OBJECT && fieldRef?.let { it.definingClass == owner && it.fieldType == type } == true

/**
 * Constructor of the playlist edit callback, which keeps the playlist id and the edit actions.
 */
internal val PlaylistEditCallbackConstructorFingerprint = method("PlaylistEditCallbackConstructorFingerprint") {
    inClass(classTarget("QueueSaveEditErrorFingerprint class") { QueueSaveEditErrorFingerprint.method.classDef })
    name("<init>")
    opcodeSequence(Opcode.IPUT_OBJECT, Opcode.IPUT_OBJECT)
    custom {
        instructions.zipWithNext().any { (id, actions) ->
            id.putsOwnField(owner, "Ljava/lang/String;") && actions.putsOwnField(owner, "Ljava/util/List;")
        }
    }
}

internal val PlaylistEditCallbackConstructorFingerprintMatch1 = PlaylistEditCallbackConstructorFingerprint.point {
    where { putsOwnField(PlaylistEditCallbackConstructorFingerprint.owner, "Ljava/lang/String;") }
    then { where { putsOwnField(PlaylistEditCallbackConstructorFingerprint.owner, "Ljava/util/List;") } }
}

internal val PlaylistEditCallbackConstructorFingerprintMatch0 = PlaylistEditCallbackConstructorFingerprintMatch1.previous {
    where { putsOwnField(PlaylistEditCallbackConstructorFingerprint.owner, "Ljava/lang/String;") }
}

/** Native edit callback error diagnostics identify the same request's success listener. */
internal val QueueSaveEditErrorFingerprint = method("QueueSaveEditErrorFingerprint") {
    strings("Error editing the playlist")
}

internal fun queueSaveEditSuccessFingerprint(callbackType: String) = method("queueSaveEditSuccessFingerprint") {
    inClass(klass(callbackType))
    paramsLike("L")
    returns("V")
    calls { owner("Ljava/util/List;"); name("iterator"); params(); returns("Ljava/util/Iterator;") }
}
