package app.morphe.patches.all.misc.signature

import app.morphe.extension.all.misc.signature.bindings.SpoofSignaturePatch
import app.reseam.patch.klass
import app.reseam.patch.method

internal const val PACKAGE_NAME = "PACKAGE_NAME"
internal const val CERTIFICATE_BASE64 = "CERTIFICATE_BASE64"

internal val applicationFingerprint = klass("applicationFingerprint") {
    extends("Landroid/app/Application;")
    custom { superclass == "Landroid/app/Application;" && methods.any { it.returnType == "V" } }
}

internal val spoofSignatureFingerprint = SpoofSignaturePatch.target.method("<clinit>")
