/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.shared.litho.context

import app.morphe.patches.shared.conversionContextFingerprintToString2
import app.reseam.patch.MethodTarget
import app.reseam.patch.PointTarget
import app.reseam.patch.Type
import app.reseam.patch.classTarget
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.returnType
import app.reseam.patch.fieldOfType
import app.reseam.patch.fieldTarget
import app.reseam.patch.method
import app.reseam.patch.point

internal const val IDENTIFIER_PROPERTY = ", identifierProperty="
internal const val HORIZONTAL_COLLECTION_SWIPE_PROTECTOR_PROPERTY = "horizontalCollectionSwipeProtector="
internal const val HEIGHT_CONSTRAINT_PROPERTY = "heightConstraint="

internal val ConversionContextToStringFingerprint = method("ConversionContextToStringFingerprint") {
    name("toString")
    params()
    returns("Ljava/lang/String;")
    // Older apps fold constant null properties into adjacent strings.
    stringsContaining(
        "ConversionContext{",
        ", widthConstraint=",
        ", templateLoggerFactory=",
        ", rootDisposableContainer=",
        IDENTIFIER_PROPERTY,
    )
}

private const val STRING_BUILDER = "Ljava/lang/StringBuilder;"

/**
 * The instruction that loads the value toString() appends right after the [label] it appends first,
 * followed through up to three conversions such as `String.valueOf(value)`.
 */
internal fun MethodTarget.toStringValue(label: String): PointTarget {
    var value = point { stringContains(label) }
        .next {
            invoke { owner(STRING_BUILDER) }
            argument(1) { stringContains(label) }
        }
        .next { invokeVirtual { owner(STRING_BUILDER); name("append") } }
        .writer(1)
    repeat(3) {
        if (value.instruction.opcode?.isMoveResult != true) return value
        val conversion = value.previous { invoke() }
        check(conversion.instruction.methodRef?.returnType == Type.String) {
            "Unknown conversion of the value after $label: ${conversion.instruction}"
        }
        value = conversion.writer(0)
    }
    return value
}

val conversionContextClass = classTarget("conversionContextClass") {
    conversionContextFingerprintToString2.method.classDef
}

val conversionContextIdentifier = fieldTarget("conversionContextIdentifier") {
    conversionContextFingerprintToString2.toStringValue("identifierProperty=").field().ref
}

val conversionContextPathBuilder = conversionContextClass.fieldOfType(STRING_BUILDER)
