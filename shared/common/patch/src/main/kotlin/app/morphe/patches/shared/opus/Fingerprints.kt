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
import app.reseam.patch.dex.typeRef
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.types.MethodRef

internal val codecReferenceFingerprint = method("codecReferenceFingerprint") {
    returns("J")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("L")
    opcode(Opcode.INVOKE_SUPER)
    stringsContaining("itag")
}

private fun isHashSetCollectionInit(ref: MethodRef?) =
    ref?.definingClass == "Ljava/util/HashSet;" &&
        ref.name == "<init>" &&
        ref.parameterTypes.firstOrNull() == "Ljava/util/Collection;"

internal val codecSelectorFingerprint = method("codecSelectorFingerprint") {
    returnsLike("L")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    // YouTube 21.39 removed the "Audio track id %s not in audio streams" string, so match either the
    // string (older versions) or the (..., String)L static method that builds a HashSet from a codec set.
    // YouTube 21.51 fetches the codec set through a static field provider and casts it to Set before HashSet.<init>.
    custom {
        val hasLegacySequence = instructions.windowed(4).any {
            it[0].opcode == Opcode.NEW_INSTANCE &&
                it[1].opcode == Opcode.NEW_INSTANCE &&
                it[2].opcode == Opcode.INVOKE_STATIC &&
                it[3].opcode == Opcode.MOVE_RESULT_OBJECT
        }
        val hasProviderSequence = instructions.windowed(7).any {
            it[0].opcode == Opcode.NEW_INSTANCE &&
                it[1].opcode == Opcode.NEW_INSTANCE &&
                it[1].typeRef == "Ljava/util/HashSet;" &&
                it[2].opcode == Opcode.SGET_OBJECT &&
                it[3].opcode == Opcode.INVOKE_VIRTUAL &&
                it[4].opcode == Opcode.MOVE_RESULT_OBJECT &&
                it[5].opcode == Opcode.CHECK_CAST &&
                it[5].typeRef == "Ljava/util/Set;" &&
                it[6].opcode == Opcode.INVOKE_DIRECT &&
                isHashSetCollectionInit(it[6].methodRef)
        }
        (hasLegacySequence || hasProviderSequence) && (
            instructions.any { it.stringValue == "Audio track id %s not in audio streams" } ||
                (parameterTypes.size == 5 &&
                    parameterTypes.last() == "Ljava/lang/String;" &&
                    instructions.any {
                        it.opcode == Opcode.INVOKE_DIRECT && isHashSetCollectionInit(it.methodRef)
                    })
            )
    }
}

internal val codecSelectorFingerprintMatch3 = codecSelectorFingerprint.point {
    opcode(Opcode.NEW_INSTANCE)
    then { opcode(Opcode.NEW_INSTANCE) }
    then { opcode(Opcode.INVOKE_STATIC) }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
}

internal val codecSelectorFingerprintProviderMatch5 = codecSelectorFingerprint.point {
    opcode(Opcode.NEW_INSTANCE)
    then {
        opcode(Opcode.NEW_INSTANCE)
        type("Ljava/util/HashSet;")
    }
    then { opcode(Opcode.SGET_OBJECT) }
    then { opcode(Opcode.INVOKE_VIRTUAL) }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
    then { checkCast("Ljava/util/Set;") }
}
