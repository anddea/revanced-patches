package app.morphe.patches.all.misc.signature

import app.morphe.extension.all.misc.signature.bindings.SpoofSignaturePatch
import app.morphe.patches.all.UniversalPatchStrings
import app.reseam.patch.patch
import app.reseam.patch.after
import app.reseam.patch.point

@Suppress("unused")
val spoofSignaturePatch = patch(UniversalPatchStrings.spoofSignature) {
    description(UniversalPatchStrings.spoofSignatureDescription)

    val packageName = stringOption(
        key = "packageName",
        default = "",
        title = UniversalPatchStrings.spoofSignaturePackageName,
        description = UniversalPatchStrings.spoofSignaturePackageNameDescription,
    )

    val certificateData = stringOption(
        key = "certificateData",
        default = "",
        title = UniversalPatchStrings.spoofSignatureCertificateData,
        description = UniversalPatchStrings.spoofSignatureCertificateDataDescription,
    )

    execute {
        val replacements = buildMap {
            options[packageName].takeIf { it.isNotEmpty() }?.let { put(PACKAGE_NAME, it) }
            options[certificateData].takeIf { it.isNotEmpty() }?.let { put(CERTIFICATE_BASE64, it) }
        }
        if (replacements.size != 2) {
            log.warn("Invalid package name or certificate data, skipping patch")
            return@execute
        }

        replacements.forEach { (placeholder, value) ->
            spoofSignatureFingerprint.point { string(placeholder) }
                .captureAs(placeholder)
                .after { capture(placeholder).assign(string(value)) }
        }

        applicationFingerprint.classDef.setSuperclass(SpoofSignaturePatch.descriptor)
    }
}
