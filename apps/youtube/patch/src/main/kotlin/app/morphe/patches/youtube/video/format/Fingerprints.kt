/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.video.format

import app.morphe.patches.shared.FormatStreamModelToStringFingerprint
import app.morphe.patches.shared.exactFlags
import app.reseam.patch.MethodTarget
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.returnType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.types.FieldRef
import app.reseam.patch.types.MethodRef

internal val HookAdaptiveFormatsFingerprint = method("HookAdaptiveFormatsFingerprint") {
    includeExtensions()
    inClass(klass(EXTENSION_CLASS))
    exactFlags(AccessFlags.PRIVATE or AccessFlags.STATIC)
    name("privateHookAdaptiveFormats")
}

private val formatStreamModelClass = classTarget("FormatStreamModelToStringFingerprint class") {
    FormatStreamModelToStringFingerprint.method.classDef
}

internal fun getFormatStreamModelMethodFingerprint(
    formatStreamModelFormatField: FieldRef,
    targetMethod: MethodRef
) = method("getFormatStreamModelMethodFingerprint") {
    inClass(formatStreamModelClass)
    name(targetMethod.name)
    returns(targetMethod.returnType)
    custom {
        instructions.getOrNull(0)?.fieldRef == formatStreamModelFormatField &&
                instructions.getOrNull(1)?.fieldRef?.fieldType == targetMethod.returnType &&
                instructions.getOrNull(2)?.opcode.let { it == Opcode.RETURN || it == Opcode.RETURN_OBJECT }
    }
}

internal fun getFormatStreamModelMethodFingerprintMatch1(
    fingerprint: MethodTarget,
    formatStreamModelFormatField: FieldRef,
    targetMethod: MethodRef
) = fingerprint.point {
    field {
        owner(formatStreamModelFormatField.definingClass)
        name(formatStreamModelFormatField.name)
        type(formatStreamModelFormatField.fieldType)
    }
    then { field { type(targetMethod.returnType) } }
}

internal fun getFormatStreamModelMethodFingerprintMatch2(
    fingerprint: MethodTarget,
    formatStreamModelFormatField: FieldRef,
    targetMethod: MethodRef
) = getFormatStreamModelMethodFingerprintMatch1(fingerprint, formatStreamModelFormatField, targetMethod)
    .next { opcode(Opcode.RETURN, Opcode.RETURN_OBJECT) }

internal fun getFormatFingerprint(formatClass: String) = klass(formatClass)
