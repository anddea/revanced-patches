package app.morphe.patches.shared.drc

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.formatStreamModelConstructorFingerprint
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.returnsLike
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point

internal val formatStreamModelClass =
    classTarget("formatStreamModelConstructorFingerprint class") { formatStreamModelConstructorFingerprint.method.classDef }

/**
 * YouTube 19.30 ~
 * YouTube Music 7.13 ~
 */
internal val compressionRatioFingerprint = method("compressionRatioFingerprint") {
    inClass(formatStreamModelClass)
    returns("Lj${'$'}/util/Optional;")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    opcodeSequence(
        Opcode.IF_EQZ,
        Opcode.IGET,
        Opcode.NEG_FLOAT,
    )
}

internal val compressionRatioLoudnessDb = compressionRatioFingerprint.point {
    opcode(Opcode.IF_EQZ)
    then { opcode(Opcode.IGET) }
    then { opcode(Opcode.NEG_FLOAT) }
}.previous { opcode(Opcode.IGET) }

/**
 * ~ YouTube 19.29
 * ~ YouTube Music 7.12
 */
internal val compressionRatioLegacyFingerprint = method("compressionRatioLegacyFingerprint") {
    inClass(formatStreamModelClass)
    returns("F")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    opcodeSequence(
        Opcode.IGET_OBJECT,
        Opcode.IGET,
        Opcode.RETURN,
    )
}

internal val compressionRatioLegacyLoudnessDb = compressionRatioLegacyFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    then { opcode(Opcode.IGET) }
    then { opcode(Opcode.RETURN) }
}.previous { opcode(Opcode.IGET) }

internal const val VOLUME_NORMALIZATION_EXPERIMENTAL_FEATURE_FLAG = 45425391L

internal val volumeNormalizationConfigFingerprint = methods("volumeNormalizationConfigFingerprint") {
    literals(VOLUME_NORMALIZATION_EXPERIMENTAL_FEATURE_FLAG)
}

// YouTube 21.39 / YT Music 9.40 removed the flag; the new
// loudness algorithm is unconditional inside this method (chm.ax / hct.t). Does not match older versions.
internal val volumeNormalizationMethodFingerprint = methods("volumeNormalizationMethodFingerprint") {
    returnsLike("L")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("L", "L", "F", "Z")
    stringsContaining("xheaac", ";rng.0;trkcfg.0")
}
