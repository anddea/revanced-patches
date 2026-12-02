/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.layout.notifications

import app.morphe.patches.shared.exactFlags
import app.reseam.patch.MethodQuery
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.typeRef
import app.reseam.patch.method

private fun MethodQuery.buildsHeaderMap() {
    accesses { owner("Ljava/lang/String;"); name("CASE_INSENSITIVE_ORDER") }
    custom { instructions.any { it.opcode == Opcode.NEW_INSTANCE && it.typeRef == "Ljava/util/TreeMap;" } }
}

/**
 * Header map helper of the network response class, which holds the raw response body.
 */
private val NetworkResponseHeadersFingerprint = method("NetworkResponseHeadersFingerprint") {
    exactFlags(AccessFlags.PRIVATE or AccessFlags.STATIC)
    returns("Ljava/util/Map;")
    params("Ljava/util/List;")
    buildsHeaderMap()
}

private val networkResponseClass = classTarget("NetworkResponseHeadersFingerprint class") {
    NetworkResponseHeadersFingerprint.method.classDef
}

/**
 * Constructor with the body as one byte array.
 */
internal val NetworkResponseBytesConstructorFingerprint = method("NetworkResponseBytesConstructorFingerprint") {
    inClass(networkResponseClass)
    name("<init>")
    params("I", "[B", "Ljava/util/Map;", "Ljava/util/List;", "Z")
}

/**
 * Constructor with the body as byte buffers. YouTube 21.40+.
 */
internal val NetworkResponseBuffersConstructorFingerprint = method("NetworkResponseBuffersConstructorFingerprint") {
    inClass(networkResponseClass)
    name("<init>")
    params("I", "Ljava/lang/Iterable;", "Ljava/util/List;", "Z", "Z")
}

/**
 * Constructor with the body as byte buffers. YouTube 21.39 and lower.
 */
internal val NetworkResponseBuffersConstructorLegacyFingerprint = method("NetworkResponseBuffersConstructorLegacyFingerprint") {
    inClass(networkResponseClass)
    name("<init>")
    params("I", "Ljava/lang/Iterable;", "Ljava/util/List;")
}

private val NetworkResponseOldHeadersFingerprint = method("NetworkResponseOldHeadersFingerprint") {
    name("<init>")
    params("I", "[B", "Ljava/util/List;")
    buildsHeaderMap()
}

private val networkResponseOldClass = classTarget("NetworkResponseOldHeadersFingerprint class") {
    NetworkResponseOldHeadersFingerprint.method.classDef
}

/**
 * Older responses store only a byte array and build the header map in a constructor.
 * Hook the shared four-argument constructor so delegating overloads transform the body once.
 */
internal val NetworkResponseBytesConstructorOldFingerprint = method("NetworkResponseBytesConstructorOldFingerprint") {
    inClass(networkResponseOldClass)
    name("<init>")
    params("I", "[B", "Ljava/util/Map;", "Ljava/util/List;")
}

private val NetworkResponseV1928HeadersFingerprint = method("NetworkResponseV1928HeadersFingerprint") {
    name("<init>")
    params("I", "[B", "Z", "J", "Ljava/util/List;")
    buildsHeaderMap()
}

private val networkResponseV1928Class = classTarget("NetworkResponseV1928HeadersFingerprint class") {
    NetworkResponseV1928HeadersFingerprint.method.classDef
}

/** YouTube 19.28 also carries cache status and network timing in its response. */
internal val NetworkResponseBytesConstructorV1928Fingerprint = method("NetworkResponseBytesConstructorV1928Fingerprint") {
    inClass(networkResponseV1928Class)
    name("<init>")
    params("I", "[B", "Ljava/util/Map;", "Ljava/util/List;", "Z", "J")
}
