package app.morphe.patches.shared.imageurl

import app.morphe.patches.shared.exactFlags
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method

// YouTube has two Cronet callbacks of this shape; the hooks go on the one the class loader meets first.
internal val onResponseStartedFingerprint = method("onResponseStartedFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Lorg/chromium/net/UrlRequest;", "Lorg/chromium/net/UrlResponseInfo;")
    stringsContaining(
        "Content-Length",
        "Content-Type",
        "identity",
        "application/x-protobuf"
    )
    name("onResponseStarted")
    firstInAppOrder()
}

internal const val CRONET_URL_REQUEST_CLASS_DESCRIPTOR = "Lorg/chromium/net/impl/CronetUrlRequest;"

internal val requestFingerprint = method("requestFingerprint") {
    inClass(klass(CRONET_URL_REQUEST_CLASS_DESCRIPTOR))
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
}

internal val messageDigestImageUrlFingerprint = method("messageDigestImageUrlFingerprint") {
    inClass(classTarget("messageDigestImageUrlParentFingerprint class") { messageDigestImageUrlParentFingerprint.method.classDef })
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    opcode(Opcode.IPUT_OBJECT)
    param(0, "Ljava/lang/String;")
}

internal val messageDigestImageUrlParentFingerprint = method("messageDigestImageUrlParentFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Ljava/lang/String;")
    params()
    stringsContaining("@#&=*+-_.,:!?()/~'%;\$")
}
