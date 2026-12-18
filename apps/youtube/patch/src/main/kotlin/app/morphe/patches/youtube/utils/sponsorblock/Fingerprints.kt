/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 */

package app.morphe.patches.youtube.utils.sponsorblock

import app.morphe.patches.youtube.utils.seekbarFingerprint
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Method
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.method

private val seekbarClass = classTarget("seekbarFingerprint class") { seekbarFingerprint.method.classDef }

// Every patch resolves this against the class of seekbarFingerprint.
internal val rectangleFieldInvalidatorFingerprint = method("rectangleFieldInvalidatorFingerprint") {
    inClass(seekbarClass)
    returns("V")
    params()
    custom { indexOfInvalidateInstruction(this) >= 0 }
}

internal fun indexOfInvalidateInstruction(method: Method) =
    method.indexOfFirstInstructionReversed {
        methodRef?.name == "invalidate"
    } ?: -1

/**
 * The shared timebar dispatches event 3 when scrubbing finishes. Calling this method routes
 * seeking through the active Shorts controller, including versions with preloaded players.
 */
// The patch takes the first superclass of the seekbar, below View, that declares this method.
internal val shortsSeekCompleteFingerprint = method("shortsSeekCompleteFingerprint") {
    val seekbar = seekbarClass.classDef
    val seekbarParents = seekbar.superclassChain.map { it.descriptor }
        .filter { it != seekbar.descriptor }
        .takeWhile { it != "Landroid/view/View;" }
    inClass(seekbarClass, inherited = true)
    flags(AccessFlags.PROTECTED or AccessFlags.FINAL)
    params("J")
    returns("V")
    literals(3)
    calls { params("I", "J"); returns("V") }
    custom {
        info.accessFlags.toInt() == (AccessFlags.PROTECTED or AccessFlags.FINAL) &&
                owner in seekbarParents
    }
    rankBy("nearest seekbar superclass") { -seekbarParents.indexOf(type) }
}

// The patch resolves this against the class of shortsSeekCompleteFingerprint.
internal val shortsIsScrubbingFingerprint = method("shortsIsScrubbingFingerprint") {
    inClass(classTarget("shortsSeekCompleteFingerprint class") { shortsSeekCompleteFingerprint.method.classDef })
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    returns("Z")
    opcodeSequence(
        Opcode.IGET_OBJECT,
        Opcode.IGET_BOOLEAN,
        Opcode.RETURN,
    )
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}
