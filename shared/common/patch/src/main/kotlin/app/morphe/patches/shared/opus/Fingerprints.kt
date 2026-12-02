package app.morphe.patches.shared.opus

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.returnsLike
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.stringValue
import app.reseam.patch.method
import app.reseam.patch.point

internal val codecReferenceFingerprint = method("codecReferenceFingerprint") {
    returns("J")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("L")
    opcode(Opcode.INVOKE_SUPER)
    stringsContaining("itag")
}

internal val codecSelectorFingerprint = method("codecSelectorFingerprint") {
    returnsLike("L")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    opcodeSequence(
        Opcode.NEW_INSTANCE,
        Opcode.NEW_INSTANCE,
        Opcode.INVOKE_STATIC,
        Opcode.MOVE_RESULT_OBJECT
    )
    // YouTube 21.39 removed the "Audio track id %s not in audio streams" string, so match either the
    // string (older versions) or the (..., String)L static method that builds a HashSet from a codec set.
    custom {
        instructions.any { it.stringValue == "Audio track id %s not in audio streams" } ||
            (parameterTypes.size == 5 &&
                parameterTypes.last() == "Ljava/lang/String;" &&
                instructions.any {
                    val ref = it.methodRef
                    it.opcode == Opcode.INVOKE_DIRECT &&
                        ref?.definingClass == "Ljava/util/HashSet;" &&
                        ref.name == "<init>" &&
                        ref.parameterTypes.firstOrNull() == "Ljava/util/Collection;"
                })
    }
}

internal val codecSelectorFingerprintMatch3 = codecSelectorFingerprint.point {
    opcode(Opcode.NEW_INSTANCE)
    then { opcode(Opcode.NEW_INSTANCE) }
    then { opcode(Opcode.INVOKE_STATIC) }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
}
