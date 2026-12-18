/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3384
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.shared.litho.relayout

import app.morphe.extension.shared.patches.bindings.LithoRelayoutPatch
import app.reseam.patch.addMethod
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.buildInstructions
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.regA
import app.reseam.patch.dex.regB
import app.reseam.patch.patch

private const val EXTENSION_LITHO_VIEW_INTERFACE =
    $$"Lapp/morphe/extension/shared/patches/LithoRelayoutPatch$LithoViewInterface;"

private val lithoView = classTarget("LithoViewOnMeasureFingerprint class") {
    LithoViewOnMeasureFingerprint.method.classDef
}

/**
 * Adds support to force Litho views to calculate their layout again,
 * such as to show texts that changed after the views were laid out.
 */
val lithoRelayoutPatch = patch {
    execute {
        // Verify stubbed classes are not obfuscated.
        checkNotNull(bytecode.findClass(COMPONENT_HOST_CLASS)) { "Missing $COMPONENT_HOST_CLASS" }
        checkNotNull(bytecode.findClass(COMPONENT_TEXT_CONTENT)) { "Missing $COMPONENT_TEXT_CONTENT" }

        val readFlag = LithoViewOnMeasureFingerprintMatch0.instruction.fieldRef!!
        val clearFlag = LithoViewOnMeasureFingerprintMatch1.instruction.fieldRef!!
        check(readFlag == clearFlag) { "Unexpected fields, read: $readFlag clear: $clearFlag" }

        lithoView.classDef.addInterface(EXTENSION_LITHO_VIEW_INTERFACE)
        lithoView.addMethod("patch_forceRelayout", "()V") {
            thisObject.set(readFlag, bool(true))
            thisObject.callVirtual(lithoView.descriptor, "requestLayout", "()V")
            returnVoid()
        }

        // Unmounting all content mounts it again with the next layout,
        // which loads the images again.
        lithoView.addMethod("patch_forceRemount", "()V") {
            thisObject.call(LithoViewUnmountAllItemsFingerprint)
            thisObject.callVirtual(lithoView.descriptor, "requestLayout", "()V")
            returnVoid()
        }

        // Remember the Litho views, so all shown views can be mounted again.
        LithoViewOnMeasureFingerprint.before { LithoRelayoutPatch.onLithoViewMeasured(thisObject) }

        // Remember the mounted texts that are laid out again when outdated.
        // The text drawable is the object the text is written to, which a code block cannot name.
        LithoTextMountFingerprintMatch1.let { text ->
            val textInstruction = text.instruction
            val textDrawableType = textInstruction.fieldRef!!.definingClass
            check(COMPONENT_TEXT_CONTENT in checkNotNull(bytecode.findClass(textDrawableType)).interfaces) {
                "Could not find the Litho text drawable"
            }

            text.method.method.apply {
                ensureOutsSize(2)
                insertInstructions(
                    text.index + 1,
                    buildInstructions {
                        invoke(
                            Opcode.INVOKE_STATIC,
                            LithoRelayoutPatch.onLithoTextMounted.ref,
                            listOf(textInstruction.regB!!, textInstruction.regA!!),
                        )
                    },
                )
            }
        }
    }
}
