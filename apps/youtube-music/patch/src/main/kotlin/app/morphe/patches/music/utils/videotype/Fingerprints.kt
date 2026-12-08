package app.morphe.patches.music.utils.videotype

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.returnsLike
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.types.Instruction

internal val videoTypeFingerprint = method("videoTypeFingerprint") {
    inClass(classTarget("videoTypeParentFingerprint class") { videoTypeParentFingerprint.method.classDef })
    returnsLike("L")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    paramsLike("L")
    custom { instructions.any { it.isGetEnum() } }
}

private fun Instruction.isGetEnum(): Boolean {
    val reference = methodRef
    return opcode == Opcode.INVOKE_STATIC &&
            reference?.name == "a" &&
            reference.parameterTypes.firstOrNull() == "I" &&
            reference.definingClass == reference.returnType
}

internal val videoTypeGetEnum = videoTypeFingerprint.point { where { isGetEnum() } }

internal val videoTypeParentFingerprint = method("videoTypeParentFingerprint") {
    returns("Z")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    paramsLike("L", "L")
    stringsContaining("RQ")
}
