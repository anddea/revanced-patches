/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.video.format

import app.morphe.extension.youtube.patches.bindings.VideoFormat
import app.morphe.patches.shared.FormatStreamModelToStringFingerprint
import app.morphe.patches.shared.FormatStreamModelToStringFingerprintMatch5
import app.morphe.patches.shared.methodFromToString
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.video.quality.overrideAdaptiveFormats
import app.reseam.patch.ExtMethod
import app.reseam.patch.addMethod
import app.reseam.patch.before
import app.reseam.patch.dex.returnType
import app.reseam.patch.field
import app.reseam.patch.patch

internal const val EXTENSION_CLASS =
    "Lapp/morphe/extension/youtube/patches/VideoFormat;"
private const val EXTENSION_FORMAT_INTERFACE =
    $$"Lapp/morphe/extension/youtube/patches/VideoFormat$FormatInterface;"

val videoFormatPatch = patch {
    dependsOn(sharedExtensionPatch)

    execute {
        val formatStreamModelFormatField = FormatStreamModelToStringFingerprintMatch5.field("formatStreamModelFormat")
        val format = getFormatFingerprint(formatStreamModelFormatField.type)
        format.classDef.addInterface(EXTENSION_FORMAT_INTERFACE)

        mapOf(
            "width" to "patch_getWidth",
            "height" to "patch_getHeight",
            "mimeType" to "patch_getMimeType",
            "itag" to "patch_getItag"
        ).forEach { (protoFieldName, patchInterfaceMethodName) ->
            val targetMethod = FormatStreamModelToStringFingerprint.methodFromToString(protoFieldName).ref
            val protoField = getFormatStreamModelMethodFingerprintMatch1(
                getFormatStreamModelMethodFingerprint(formatStreamModelFormatField.ref, targetMethod),
                formatStreamModelFormatField.ref,
                targetMethod,
            ).field(protoFieldName)

            format.addMethod(patchInterfaceMethodName, "()${targetMethod.returnType}") {
                returnValue(thisObject.field(protoField))
            }
        }

        overrideAdaptiveFormats(VideoFormat.hookAdaptiveFormats)
    }
}

internal fun hookAdaptiveFormat(hook: ExtMethod) = HookAdaptiveFormatsFingerprint.before {
    param(1).assign(call(hook, param(0), param(1)))
}
