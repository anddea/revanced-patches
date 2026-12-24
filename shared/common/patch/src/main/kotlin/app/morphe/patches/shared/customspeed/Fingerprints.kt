package app.morphe.patches.shared.customspeed

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.returnsLike
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.point

internal val ArrayGeneratorFingerprint = method("ArrayGeneratorFingerprint") {
    returnsLike("[L")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    opcodeSequence(
        Opcode.CONST_4,
        Opcode.NEW_ARRAY,
    )
    strings("0.0#")
}

internal val ArrayGeneratorFingerprintMatch0 = ArrayGeneratorFingerprint.point {
    opcode(Opcode.CONST_4)
    then { opcode(Opcode.NEW_ARRAY) }
}.previous { opcode(Opcode.CONST_4) }

internal val LimiterFingerprint = method("LimiterFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("F", "L")
    strings("setPlaybackRate")
    literals(0.25f.toRawBits().toLong(), 4.0f.toRawBits().toLong())
}

internal val ServerSideMaxSpeedFeatureFlagFingerprint = method("ServerSideMaxSpeedFeatureFlagFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Z")
    literals(45719140L)
}

internal val LimiterFallBackFingerprint = method("LimiterFallBackFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("L")
    opcodeSequence(
        Opcode.CONST_HIGH16,
        Opcode.CONST_HIGH16,
        Opcode.INVOKE_STATIC,
    )
    strings("Playback rate: %f")
}

internal val LimiterLegacyFingerprint = method("LimiterLegacyFingerprint") {
    inClass(classTarget("LimiterFallBackFingerprint class") { LimiterFallBackFingerprint.method.classDef })
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("F")
    opcodeSequence(
        Opcode.CONST_HIGH16,
        Opcode.CONST_HIGH16,
        Opcode.INVOKE_STATIC,
    )
}
