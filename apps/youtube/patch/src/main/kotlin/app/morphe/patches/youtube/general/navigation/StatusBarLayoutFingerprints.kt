/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3337
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.general.navigation

import app.morphe.patches.shared.exactFlags
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.types.MethodRef

/**
 * Colors the status bar like the top bar while it scrolls. Needs the edge to edge top bar.
 * Not present in older targets.
 */
internal val StatusBarScrollColorFeatureFlagFingerprint = methods("StatusBarScrollColorFeatureFlagFingerprint") {
    literals(45830993L)
}

/**
 * Sends a copy of the system window insets to the views that lay out below the status bar,
 * together with the view the insets are read from.
 */
internal val SystemWindowInsetsChangedFingerprint = methods("SystemWindowInsetsChangedFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params()
    calls(MethodRef("Landroid/graphics/Rect;", "<init>", "(Landroid/graphics/Rect;)V"))
    custom {
        instructions.any {
            it.opcode == Opcode.IGET_OBJECT &&
                    it.fieldRef?.let { field -> field.definingClass == owner && field.fieldType == "Landroid/view/View;" } == true
        }
    }
}

/** The view the new insets are applied to, right after they are copied. */
internal val SystemWindowInsetsChangedFingerprintMatch1 = SystemWindowInsetsChangedFingerprint.points {
    invoke { owner("Landroid/graphics/Rect;"); name("<init>"); params("Landroid/graphics/Rect;"); returns("V") }
    then {
        opcode(Opcode.IGET_OBJECT)
        where { fieldRef?.fieldType == "Landroid/view/View;" }
    }
}

/**
 * Maps the window insets to the insets the player is laid out with.
 * Reads the stable insets from the window insets.
 */
internal val PlayerStableInsetsFingerprint = method("PlayerStableInsetsFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Ljava/lang/Object;")
    params("Ljava/lang/Object;", "Ljava/lang/Object;")
    opcodeSequence(Opcode.IGET_OBJECT, Opcode.IGET_OBJECT)
    accesses { type("Landroid/graphics/Rect;") }
    calls { name("isInMultiWindowMode") }
    calls(MethodRef("Landroid/graphics/Rect;", "<init>", "(IIII)V"))
}

internal val PlayerStableInsetsFingerprintMatch1 = PlayerStableInsetsFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    then {
        opcode(Opcode.IGET_OBJECT)
        field { type("Landroid/graphics/Rect;") }
    }
}
