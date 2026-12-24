/*
 * Portions of this file are ported from Morphe:
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 §7(b) and §7(c) terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.utils.fix.fullscreen

import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.dex.typeRef
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points

/**
 * Handles the "More videos" button of the fullscreen player.
 * Opens the related videos panel only if the panel peeks.
 */
internal val FullscreenMoreVideosButtonFingerprint = methods("FullscreenMoreVideosButtonFingerprint") {
    returns("V")
    paramCount(2)
    param(1, "Ljava/util/Map;")
    calls { returns("Z"); params() }
    calls { returns("V"); params("I", "I") }
    custom { parameterTypes[0].startsWith("L") }
}.points {
    opcode(Opcode.IGET_OBJECT)
    then { invokeVirtual { returns("Z"); params() } }
    then { opcode(Opcode.MOVE_RESULT) }
    then(within = 5) { invokeVirtual { returns("V"); params("I", "I") } }
    then { opcode(Opcode.RETURN_VOID) }
}

internal val FullscreenMoreVideosButtonFingerprintMatch2 = FullscreenMoreVideosButtonFingerprint.single().method.point {
    // The state of the panel.
    opcode(Opcode.IGET_OBJECT)
    then { invoke(Opcode.INVOKE_VIRTUAL) { returns("Z"); params() } }
    then { opcode(Opcode.MOVE_RESULT) }
}

/** Older merged handlers open the panel directly and do not have the peeking-state bug. */
internal val FullscreenMoreVideosUnconditionalFingerprint = method("FullscreenMoreVideosUnconditionalFingerprint") {
    returns("V")
    paramCount(2)
    param(1, "Ljava/util/Map;")
    calls { returns("V"); params("I", "I") }
    opcodeSequence(Opcode.IGET_OBJECT, Opcode.CHECK_CAST, Opcode.INVOKE_VIRTUAL, Opcode.RETURN_VOID)
    custom {
        parameterTypes[0].startsWith("L") &&
                (0 until instructions.size - 3).any { index ->
                    val call = instructions[index + 2].methodRef
                    instructions[index].opcode == Opcode.IGET_OBJECT &&
                            instructions[index + 1].opcode == Opcode.CHECK_CAST &&
                            instructions[index + 1].typeRef?.startsWith("L") == true &&
                            instructions[index + 2].opcode == Opcode.INVOKE_VIRTUAL &&
                            call?.returnType == "V" && call.parameterTypes == listOf("I", "I") &&
                            instructions[index + 3].opcode == Opcode.RETURN_VOID
                }
    }
}
