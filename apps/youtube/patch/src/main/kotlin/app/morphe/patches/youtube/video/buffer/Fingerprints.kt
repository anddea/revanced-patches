/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3386
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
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
    literals(500000L, 120000L, 15000L)
}

internal val ShouldContinueLoadingFingerprintMatch0 = ShouldContinueLoadingFingerprint.point {
    opcode(Opcode.IGET_WIDE)
}

/**
 * The player load control's onTracksSelected, where the memory limit is calculated.
 */
internal val TracksSelectedFingerprint = method("TracksSelectedFingerprint") {
    inClass(classTarget("ShouldContinueLoadingFingerprint class") { ShouldContinueLoadingFingerprint.method.classDef })
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    literals(389L, 38L)
    custom { instructions.any { it.opcode == Opcode.MUL_INT_LIT16 && it.literal == 1024L } }
}

internal val TracksSelectedFingerprintMatch2 = TracksSelectedFingerprint.point {
    literal(389L)
    then(within = ANYWHERE) { literal(38L) }
    then(within = ANYWHERE) {
        opcode(Opcode.MUL_INT_LIT16)
        literal(1024L)
    }
}
