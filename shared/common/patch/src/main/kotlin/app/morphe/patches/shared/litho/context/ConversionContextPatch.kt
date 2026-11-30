/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/1919
 * https://github.com/MorpheApp/morphe-patches/pull/3120
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

@file:Suppress("SpellCheckingInspection")

package app.morphe.patches.shared.litho.context

import app.morphe.extension.shared.patches.bindings.ConversionContext
import app.reseam.patch.ClassTarget
import app.reseam.patch.addMethod
import app.reseam.patch.after
import app.reseam.patch.classTarget
import app.reseam.patch.dex.literal
import app.reseam.patch.dex.stringValue
import app.reseam.patch.fieldOfType
import app.reseam.patch.patch
import app.reseam.patch.types.FieldRef

const val EXTENSION_CONTEXT_INTERFACE =
    "Lapp/morphe/extension/shared/patches/components/ContextInterface;"

private val conversionContextToStringClass: ClassTarget = classTarget("ConversionContextToStringFingerprint class") {
    ConversionContextToStringFingerprint.method.classDef
}

/**
 * Shared factory for the ConversionContext patch used by both YouTube and YT Music.
 *
 * Adds the [EXTENSION_CONTEXT_INTERFACE] interface to the app's ConversionContext class (or its
 * abstract superclass in some versions), exposing helper methods that extension code can call to
 * read the identifier and the path-builder StringBuilder via obfuscation-safe names.
 *
 */
val conversionContextPatch = patch {
    execute {
        val identifierField = ConversionContextToStringFingerprint.toStringValue(IDENTIFIER_PROPERTY).field().ref
        val stringBuilderField = conversionContextToStringClass.fieldOfType("Ljava/lang/StringBuilder;").ref

        // Older apps inline unused context properties as null instead of retaining a field.
        fun optionalContextField(property: String): FieldRef? {
            if (ConversionContextToStringFingerprint.method.instructions.any {
                    it.stringValue?.contains("${property}null") == true
                }
            ) return null
            val value = ConversionContextToStringFingerprint.toStringValue(property)
            return if (value.instruction.literal == 0L) null else value.field().ref
        }

        val horizontalSwipeField = optionalContextField(HORIZONTAL_COLLECTION_SWIPE_PROTECTOR_PROPERTY)
        val heightConstraint = optionalContextField(HEIGHT_CONSTRAINT_PROPERTY)

        // Add interface and helper methods to allow extension code to call obfuscated methods.
        conversionContextToStringClass.classDef.addInterface(EXTENSION_CONTEXT_INTERFACE)

        arrayOf(
            Triple("patch_getIdentifier", "Ljava/lang/String;", identifierField),
            Triple("patch_getPathBuilder", "Ljava/lang/StringBuilder;", stringBuilderField),
            Triple("patch_getHorizontalCollectionSwipeProtector", "Ljava/lang/Object;", horizontalSwipeField),
            Triple("patch_getHeightConstraint", "Ljava/lang/Integer;", heightConstraint),
        ).forEach { (interfaceMethodName, interfaceMethodReturnType, classFieldReference) ->
            conversionContextToStringClass.addMethod(interfaceMethodName, "()$interfaceMethodReturnType") {
                if (classFieldReference == null) returnNull()
                else returnValue(thisObject.field(classFieldReference))
            }
        }

        // Replace toString() to only include information patches care about.
        // Edit: This change is no longer needed as toString() is no longer called on the context.
        // The result is replaced rather than the code skipped, so other patches can still find
        // the fields toString() appends.
        ConversionContextToStringFingerprint.after {
            returnValue(ConversionContext.describe(thisObject))
        }
    }
}
