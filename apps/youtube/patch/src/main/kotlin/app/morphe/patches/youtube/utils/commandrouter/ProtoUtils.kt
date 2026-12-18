/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3953
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.utils.commandrouter

import app.morphe.patches.shared.misc.fix.proto.ProtobufClassParseByteArrayWithRegistryFingerprint
import app.morphe.patches.shared.misc.fix.proto.protoDefaultInstanceFingerprintMatch0
import app.reseam.patch.CodeScope
import app.reseam.patch.ValueRef
import app.reseam.patch.field

/**
 * Parses the byte array [bytes] to a new [messageType] instance, using the app's own protobuf runtime.
 */
internal fun CodeScope.parseProto(messageType: String, bytes: ValueRef): ValueRef {
    val defaultInstance = protoDefaultInstanceFingerprintMatch0(messageType).field()
    val registry = callStatic(
        "Lcom/google/protobuf/ExtensionRegistryLite;",
        "getGeneratedRegistry",
        "()Lcom/google/protobuf/ExtensionRegistryLite;",
    )

    // Generated messages share the static parseFrom of the protobuf runtime's message class.
    return call(ProtobufClassParseByteArrayWithRegistryFingerprint, staticField(defaultInstance), bytes, registry)
        .cast(messageType)
}
