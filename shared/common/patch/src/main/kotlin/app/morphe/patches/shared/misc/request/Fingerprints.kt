/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.shared.misc.request

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.returnsLike
import app.reseam.patch.MethodRefMatch
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point

private val newUrlRequestBuilder: MethodRefMatch.() -> Unit = {
    name("newUrlRequestBuilder")
    params(
        "Ljava/lang/String;",
        $$"Lorg/chromium/net/UrlRequest$Callback;",
        "Ljava/util/concurrent/Executor;"
    )
}

private val uploadDataProvidersCreate: MethodRefMatch.() -> Unit = {
    owner("Lorg/chromium/net/UploadDataProviders;")
    name("create")
    params("[B")
    returns("Lorg/chromium/net/UploadDataProvider;")
}

private val mapEntrySet: MethodRefMatch.() -> Unit = {
    owner("Ljava/util/Map;")
    name("entrySet")
    params()
    returns("Ljava/util/Set;")
}

internal val BuildRequestFingerprint = method("BuildRequestFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    returnsLike("Lorg/chromium/net/UrlRequest")
    calls(newUrlRequestBuilder)
    calls(uploadDataProvidersCreate)
    calls(mapEntrySet)
    // The request priority enum has identical copies in some versions; the ordinal() call is enough.
    calls { name("ordinal"); params(); returns("I") }
    calls { name("setPriority") }
}

// The body is a parameter, and is not changed before it is uploaded.
internal val BuildRequestFingerprintMatch1 = BuildRequestFingerprint.point {
    invokeVirtual(newUrlRequestBuilder)
    then(within = 7) { invoke(block = uploadDataProvidersCreate) }
}

internal val BuildRequestFingerprintMatch0 = BuildRequestFingerprintMatch1.previous { invokeVirtual(newUrlRequestBuilder) }

internal val BuildRequestFingerprintMatch2 = BuildRequestFingerprint.point {
    invokeVirtual(newUrlRequestBuilder)
    then(within = 7) { invoke(block = uploadDataProvidersCreate) }
    then(within = 11) { invokeInterface(mapEntrySet) }
}

private const val MEDIA_INTERFACES = "Lcom/google/android/libraries/youtube/media/interfaces/"

internal const val HTTP_REQUEST_CLASS_TYPE = "${MEDIA_INTERFACES}HttpRequest;"
internal const val HTTP_HEADER_CLASS_TYPE = "${MEDIA_INTERFACES}HttpHeader;"

/**
 * The parameters depend on the app version. Newer versions also take a boolean.
 */
internal val HttpRequestConstructorFingerprint = method("HttpRequestConstructorFingerprint") {
    inClass(klass(HTTP_REQUEST_CLASS_TYPE))
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
}

/**
 * Sets the name of the header, and then its value.
 */
internal val HttpHeaderConstructorFingerprint = method("HttpHeaderConstructorFingerprint") {
    inClass(klass(HTTP_HEADER_CLASS_TYPE))
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    params("Ljava/lang/String;", "Ljava/lang/String;")
    accesses { owner(HTTP_HEADER_CLASS_TYPE); type("Ljava/lang/String;") }
}

internal val HttpHeaderConstructorFingerprintMatch0 = HttpHeaderConstructorFingerprint.point {
    opcode(Opcode.IPUT_OBJECT)
    field { owner(HTTP_HEADER_CLASS_TYPE); type("Ljava/lang/String;") }
}

internal val HttpHeaderConstructorFingerprintMatch1 = HttpHeaderConstructorFingerprint.point {
    opcode(Opcode.IPUT_OBJECT)
    field { owner(HTTP_HEADER_CLASS_TYPE); type("Ljava/lang/String;") }
    then(within = ANYWHERE) {
        opcode(Opcode.IPUT_OBJECT)
        field { owner(HTTP_HEADER_CLASS_TYPE); type("Ljava/lang/String;") }
    }
}

/**
 * The app's own implementation of the media request interface, which native code calls to start a request.
 */
internal val NetFetchStartFetchTaskFingerprint = method("NetFetchStartFetchTaskFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("${MEDIA_INTERFACES}NetFetchTask;")
    params(HTTP_REQUEST_CLASS_TYPE, "${MEDIA_INTERFACES}NetFetchCallbacks;")
    custom { classDef.superclass == "${MEDIA_INTERFACES}NetFetch;" && !owner.endsWith($$"$CppProxy;") }
}

/**
 * Receives each chunk of a media response before native code reads it.
 * The native method it calls has the native pointer as an extra parameter.
 */
internal val NetFetchResponseChunkFingerprint = method("NetFetchResponseChunkFingerprint") {
    inClass(klass($$"$${MEDIA_INTERFACES}NetFetchCallbacks$CppProxy;"))
    returns("V")
    params("Ljava/nio/ByteBuffer;")
}
