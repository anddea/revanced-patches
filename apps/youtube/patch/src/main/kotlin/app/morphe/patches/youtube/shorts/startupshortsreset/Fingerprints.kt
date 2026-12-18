package app.morphe.patches.youtube.shorts.startupshortsreset

import app.morphe.patches.shared.exactFlags
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.descriptor
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.types.MethodRef

private fun MethodRef.isUserWasInShortsStateInit() =
    name == "<init>" &&
            parameterTypes.size == 5 &&
            parameterTypes[0].startsWith("L") &&
            parameterTypes[1] == "Z" &&
            parameterTypes[2] == "Z" &&
            parameterTypes[3].startsWith("L") &&
            parameterTypes[4] == "Z"

/**
 * 21.03+
 */
internal val UserWasInShortsEvaluateFingerprint = method("UserWasInShortsEvaluateFingerprint") {
    // 21.39 builds the same state object in an unrelated method without a Supplier.
    hasParam("Ljava/util/function/Supplier;")
    custom {
        instructions.any {
            it.opcode == Opcode.INVOKE_DIRECT_RANGE && it.methodRef?.isUserWasInShortsStateInit() == true
        }
    }
}

internal val UserWasInShortsEvaluateFingerprintMatch0 = UserWasInShortsEvaluateFingerprint.point {
    opcode(Opcode.INVOKE_DIRECT_RANGE)
    where { methodRef?.isUserWasInShortsStateInit() == true }
    // 21.39: second constructor became (L L L L L L L) instead of (L L L L L I); parameters no longer constrained.
    then(within = 51) { invoke(Opcode.INVOKE_DIRECT_RANGE) { name("<init>") } }
}.previous {
    opcode(Opcode.INVOKE_DIRECT_RANGE)
    where { methodRef?.isUserWasInShortsStateInit() == true }
}

/**
 * 20.02+
 */
internal val UserWasInShortsListenerFingerprint = method("UserWasInShortsListenerFingerprint") {
    returns("V")
    params("Ljava/lang/Object;")
    calls { owner("Ljava/lang/Boolean;"); name("booleanValue"); params(); returns("Z") }
    opcodeSequence(Opcode.CHECK_CAST, Opcode.INVOKE_VIRTUAL, Opcode.MOVE_RESULT)
    stringsContaining("ShortsStartup SetUserWasInShortsListener")
}

internal val UserWasInShortsListenerFingerprintMatch2 = UserWasInShortsListenerFingerprint.point {
    checkCast("Ljava/lang/Boolean;")
    then { where { methodRef?.descriptor == "Ljava/lang/Boolean;->booleanValue()Z" } }
    then { opcode(Opcode.MOVE_RESULT) }
}

internal val userWasInShortsAlternativeFingerprint = method("userWasInShortsAlternativeFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Ljava/lang/Object;")
    strings("userIsInShorts: ")
}

internal val userWasInShortsAlternativeFingerprintStringMatch0 = userWasInShortsAlternativeFingerprint.point {
    string("userIsInShorts: ")
}

/**
 * 18.15.40+
 */
internal val UserWasInShortsConfigFingerprint = methods("UserWasInShortsConfigFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Z")
    params()
    literals(45358360L)
}

internal val userWasInShortsFingerprint = method("userWasInShortsFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Ljava/lang/Object;")
    strings("Failed to read user_was_in_shorts proto after successful warmup")
}
