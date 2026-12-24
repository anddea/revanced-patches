/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.shared.misc.fix.proto

import app.reseam.patch.addMethod
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.klass
import app.reseam.patch.methodTarget
import app.reseam.patch.patch
import app.reseam.patch.points
import app.reseam.patch.types.NewMethod

private const val EXTENSION_REGISTRY_LITE = "Lcom/google/protobuf/ExtensionRegistryLite;"

val immutableMethod = methodTarget("immutableMethod") {
    StreamingDataOuterClassFingerprint.points { invokeInterface { params(); returns("Z") } }
        .all.map { it.callee() }.distinctBy { it.descriptor }.single().method
}

val mutableCopyMethod = methodTarget("mutableCopyMethod") {
    StreamingDataOuterClassFingerprint.points { invokeStatic { name("mutableCopy") } }
        .all.map { it.callee() }.distinctBy { it.descriptor }.single().method
}

/**
 * Some classes that exist in YouTube are not merged.
 * Instead of relocating all classes in the extension,
 * Only the methods necessary for the patch to function are added.
 */
val fixProtoLibraryPatch = patch {
    execute {
        klass(EXTENSION_REGISTRY_LITE).addMethod(
            "getEmptyRegistry",
            "()$EXTENSION_REGISTRY_LITE",
            AccessFlags.PUBLIC or AccessFlags.STATIC,
        ) {
            returnValue(newInstance(EXTENSION_REGISTRY_LITE))
        }

        MessageLiteWriteToFingerprint.method.classDef.addMethod(
            NewMethod(
                MessageLiteWriteToFingerprint.name,
                "(Lcom/google/protobuf/CodedOutputStream;)V",
                (AccessFlags.PUBLIC or AccessFlags.ABSTRACT).toUInt(),
                0u,
                0u,
                0u,
                emptyList(),
                emptyList(),
                emptyList(),
            )
        )
    }
}
