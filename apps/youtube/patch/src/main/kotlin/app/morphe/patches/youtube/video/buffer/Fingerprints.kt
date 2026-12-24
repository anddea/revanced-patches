/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3386
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 * Compatibility adaptations from lavinhoque33; modified for Reseam, 2026-12-03.
 */

package app.morphe.patches.youtube.video.buffer

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.literal
import app.reseam.patch.dex.opcode
import app.reseam.patch.method
import app.reseam.patch.point

/**
 * The player load control's shouldContinueLoading.
 */
internal val ShouldContinueLoadingFingerprint = method("ShouldContinueLoadingFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Z")
    paramsLike("L")
    opcode(Opcode.IGET_WIDE)
    literals(120000L, 15000L)
}

internal val ShouldContinueLoadingFingerprintMatch0 = ShouldContinueLoadingFingerprint.point {
    opcode(Opcode.IGET_WIDE)
    then(within = 4) { opcode(Opcode.CMP_LONG) }
}.previous { opcode(Opcode.IGET_WIDE) }

/**
 * The player load control's onTracksSelected, where the memory limit is calculated.
 */
internal val TracksSelectedFingerprint = method("TracksSelectedFingerprint") {
    inClass(classTarget("ShouldContinueLoadingFingerprint class") { ShouldContinueLoadingFingerprint.method.classDef })
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    literals(389L, 38L)
    custom { instructions.any { (it.opcode == Opcode.MUL_INT_LIT16 && it.literal == 1024L) ||
        (it.opcode == Opcode.SHL_INT_LIT8 && it.literal == 10L) } }
}

internal val TracksSelectedFingerprintMatch2 = TracksSelectedFingerprint.point {
    literal(389L)
    then(within = ANYWHERE) { literal(38L) }
    then(within = ANYWHERE) {
        where { (opcode == Opcode.MUL_INT_LIT16 && literal == 1024L) ||
            (opcode == Opcode.SHL_INT_LIT8 && literal == 10L) }
    }
}
