package app.morphe.patches.youtube.general.transcript

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.returnsLike
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.types.MethodRef

internal val transcriptUrlFingerprint = method("transcriptUrlFingerprint") {
    returnsLike("L")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    calls(MethodRef($$"Lorg/chromium/net/UrlRequest$Builder;", "build", "()Lorg/chromium/net/UrlRequest;"))
    calls(
        MethodRef(
            "Lorg/chromium/net/CronetEngine;",
            "newUrlRequestBuilder",
            $$"(Ljava/lang/String;Lorg/chromium/net/UrlRequest$Callback;Ljava/util/concurrent/Executor;)Lorg/chromium/net/UrlRequest$Builder;"
        )
    )
    calls(
        MethodRef(
            "Lorg/chromium/net/UploadDataProviders;",
            "create",
            "(Ljava/nio/ByteBuffer;)Lorg/chromium/net/UploadDataProvider;"
        )
    )
}

internal val transcriptUrlFingerprintNewUrlRequestBuilder = transcriptUrlFingerprint.point {
    invokeVirtual { owner("Lorg/chromium/net/CronetEngine;"); name("newUrlRequestBuilder") }
}
