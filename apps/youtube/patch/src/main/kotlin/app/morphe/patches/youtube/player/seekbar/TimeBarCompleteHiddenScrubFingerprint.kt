/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.player.seekbar

import app.morphe.patches.shared.exactFlags
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.point

/**
 * The touch handler of the time bar, where the scrub is completed when the time bar cannot be
 * used, such as while the player controls are hidden. The first instruction match is the
 * getter of the scrubbing state and the call right after it completes the scrub.
 */
internal val TimeBarCompleteHiddenScrubFingerprint = method("TimeBarCompleteHiddenScrubFingerprint") {
    inClass(classTarget("ModernTapToSeekFingerprint class") { ModernTapToSeekFingerprint.method.classDef })
    name("onTouchEvent")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Z")
    params("Landroid/view/MotionEvent;")
    opcodeSequence(
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT,
        Opcode.IF_EQZ,
        Opcode.INVOKE_VIRTUAL,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT,
        Opcode.IF_EQZ,
        Opcode.INT_TO_FLOAT,
    )
    calls { params(); returns("Z") }
    calls { params(); returns("V") }
}

internal val TimeBarCompleteHiddenScrubFingerprintMatch3 = TimeBarCompleteHiddenScrubFingerprint.point {
    invoke(Opcode.INVOKE_VIRTUAL) { params(); returns("Z") }
    then { opcode(Opcode.MOVE_RESULT) }
    then { opcode(Opcode.IF_EQZ) }
    then { invoke(Opcode.INVOKE_VIRTUAL) { params(); returns("V") } }
    then { invoke(Opcode.INVOKE_VIRTUAL) { params(); returns("Z") } }
    then { opcode(Opcode.MOVE_RESULT) }
    then { opcode(Opcode.IF_EQZ) }
    then { opcode(Opcode.INT_TO_FLOAT) }
}.previous { invoke(Opcode.INVOKE_VIRTUAL) { params(); returns("V") } }

internal val TimeBarCompleteHiddenScrubFingerprintMatch0 = TimeBarCompleteHiddenScrubFingerprintMatch3.previous {
    invoke(Opcode.INVOKE_VIRTUAL) { params(); returns("Z") }
}
