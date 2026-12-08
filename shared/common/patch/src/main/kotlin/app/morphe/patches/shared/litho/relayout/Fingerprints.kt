/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3384
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.shared.litho.relayout

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.method
import app.reseam.patch.point

internal const val COMPONENT_HOST_CLASS = "Lcom/facebook/litho/ComponentHost;"
internal const val COMPONENT_TREE_CLASS = "Lcom/facebook/litho/ComponentTree;"
internal const val COMPONENT_TEXT_CONTENT = "Lcom/facebook/litho/TextContent;"

/**
 * Measures the Litho view. The force layout flag is read and cleared,
 * and passed to the component tree that calculates the layout again if set.
 */
internal val LithoViewOnMeasureFingerprint = method("LithoViewOnMeasureFingerprint") {
    name("onMeasure")
    returns("V")
    params("I", "I")
    calls { owner(COMPONENT_TREE_CLASS); returns("V"); params("I", "I", "[I", "Z") }
    opcode(Opcode.IGET_BOOLEAN, Opcode.IPUT_BOOLEAN)
    custom { classDef.superclass == COMPONENT_HOST_CLASS }
}

internal val LithoViewOnMeasureFingerprintMatch1 = LithoViewOnMeasureFingerprint.point {
    opcode(Opcode.IGET_BOOLEAN)
    field { owner(LithoViewOnMeasureFingerprint.owner); type("Z") }
    then {
        opcode(Opcode.IPUT_BOOLEAN)
        field { owner(LithoViewOnMeasureFingerprint.owner); type("Z") }
    }
    then(within = 21) { invoke { owner(COMPONENT_TREE_CLASS); returns("V"); params("I", "I", "[I", "Z") } }
}.previous {
    opcode(Opcode.IPUT_BOOLEAN)
    field { owner(LithoViewOnMeasureFingerprint.owner); type("Z") }
}

internal val LithoViewOnMeasureFingerprintMatch0 = LithoViewOnMeasureFingerprintMatch1.previous {
    opcode(Opcode.IGET_BOOLEAN)
    field { owner(LithoViewOnMeasureFingerprint.owner); type("Z") }
}

/**
 * Unmounts all mounted content of the Litho view. The content is mounted again by the next layout.
 */
internal val LithoViewUnmountAllItemsFingerprint = method("LithoViewUnmountAllItemsFingerprint") {
    inClass(classTarget("LithoViewOnMeasureFingerprint class") { LithoViewOnMeasureFingerprint.method.classDef })
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params()
    calls { owner("Landroid/graphics/Rect;"); name("setEmpty"); params(); returns("V") }
    custom {
        instructions.count {
            it.opcode == Opcode.INVOKE_VIRTUAL &&
                it.methodRef?.let { ref -> ref.definingClass == "Landroid/graphics/Rect;" && ref.name == "setEmpty" && ref.proto == "()V" } == true
        } >= 3
    }
}

/**
 * Mounts a Litho text. The text layout and the text are set on the text drawable,
 * which is a drawable that implements TextContent.
 */
internal val LithoTextMountFingerprint = method("LithoTextMountFingerprint") {
    exactFlags(AccessFlags.PROTECTED or AccessFlags.FINAL)
    returns("V")
    paramsLike("L", "Ljava/lang/Object;", "L")
    accesses { type("Landroid/text/Layout;") }
    accesses { type("Ljava/lang/CharSequence;") }
    opcode(Opcode.IPUT_OBJECT)
}

internal val LithoTextMountFingerprintMatch1 = LithoTextMountFingerprint.point {
    opcode(Opcode.IPUT_OBJECT)
    field { type("Landroid/text/Layout;") }
    then(within = 4) {
        opcode(Opcode.IPUT_OBJECT)
        field { type("Ljava/lang/CharSequence;") }
    }
}
