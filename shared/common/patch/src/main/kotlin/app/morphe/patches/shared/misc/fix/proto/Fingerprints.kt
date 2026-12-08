/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 */

package app.morphe.patches.shared.misc.fix.proto

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.returnsLike
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point

/**
 * A generated protobuf message creates its default instance in its static initializer.
 */
internal fun protoDefaultInstanceFingerprint(messageType: String) = method("protoDefaultInstanceFingerprint") {
    inClass(klass(messageType))
    name("<clinit>")
    accesses { owner(messageType); type(messageType) }
    opcode(Opcode.SPUT_OBJECT)
}

fun protoDefaultInstanceFingerprintMatch0(messageType: String) =
    protoDefaultInstanceFingerprint(messageType).point {
        opcode(Opcode.SPUT_OBJECT)
        field { owner(messageType); type(messageType) }
    }

internal val MessageLiteWriteToFingerprint = method("MessageLiteWriteToFingerprint") {
    inClass(klass("Lcom/google/protobuf/MessageLite;"))
    name("writeTo")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.ABSTRACT)
    paramsLike("L")
    returns("V")
    // The obfuscated CodedOutputStream overload, not writeTo(OutputStream).
    custom { parameterTypes.first() != "Ljava/io/OutputStream;" }
}

val ProtobufClassParseByteArrayFingerprint = method("ProtobufClassParseByteArrayFingerprint") {
    name("parseFrom")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    returnsLike("L")
    paramsLike("L", "[B")
    accesses {
        owner("Lcom/google/protobuf/ExtensionRegistryLite;")
        type("Lcom/google/protobuf/ExtensionRegistryLite;")
    }
    opcode(Opcode.SGET_OBJECT)
}

val ProtobufClassParseByteArrayWithRegistryFingerprint =
    method("ProtobufClassParseByteArrayWithRegistryFingerprint") {
        inClass(
            classTarget("ProtobufClassParseByteArrayFingerprint class") {
                ProtobufClassParseByteArrayFingerprint.method.classDef
            }
        )
        name("parseFrom")
        exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
        returnsLike("L")
        paramsLike("L", "[B", "Lcom/google/protobuf/ExtensionRegistryLite;")
    }

private const val STREAMING_DATA = "Lcom/google/protos/youtube/api/innertube/StreamingDataOuterClass\$StreamingData;"

// One method per repeated field: all of them call the same check and the same copy.
internal val StreamingDataOuterClassFingerprint = methods("StreamingDataOuterClassFingerprint") {
    inClass(klass(STREAMING_DATA))
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params()
    calls { params(); returns("Z") }
    calls { name("mutableCopy") }
    opcode(Opcode.INVOKE_INTERFACE, Opcode.IF_NEZ, Opcode.INVOKE_STATIC)
}

