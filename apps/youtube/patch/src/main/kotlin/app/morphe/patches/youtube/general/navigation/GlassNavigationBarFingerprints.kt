/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.general.navigation

import app.reseam.patch.PointTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.types.MethodRef

private const val PIVOT_BAR_CLASS = "Lcom/google/android/libraries/youtube/rendering/ui/pivotbar/PivotBar;"

/**
 * Sets the bottom padding of the navigation bar to the bottom window inset, the room for
 * the system navigation buttons when the bar is drawn behind them. The bar height also grows
 * by the same value, which is first stored in a field of the bar and then added to its height.
 */
internal val NavigationBarBottomPaddingFingerprint = methods("NavigationBarBottomPaddingFingerprint") {
    accesses { owner(PIVOT_BAR_CLASS); type("I") }
    // Sets the bar height to its content height and the room in the field.
    calls { owner(PIVOT_BAR_CLASS); params(); returns("V") }
    calls { owner(PIVOT_BAR_CLASS); name("setPadding") }
    opcode(Opcode.IPUT, Opcode.INVOKE_VIRTUAL)
}

internal val NavigationBarBottomPaddingFingerprintMatch2 = NavigationBarBottomPaddingFingerprint.points {
    opcode(Opcode.IPUT)
    field { owner(PIVOT_BAR_CLASS); type("I") }
    then { invoke(Opcode.INVOKE_VIRTUAL) { owner(PIVOT_BAR_CLASS); params(); returns("V") } }
    then(within = 11) { invoke { owner(PIVOT_BAR_CLASS); name("setPadding") } }
}

internal val NavigationBarBottomPaddingFingerprintMatch1: List<PointTarget>
    get() = NavigationBarBottomPaddingFingerprintMatch2.all.map { match ->
        match.previous { invoke(Opcode.INVOKE_VIRTUAL) { owner(PIVOT_BAR_CLASS); params(); returns("V") } }
    }

internal val NavigationBarBottomPaddingFingerprintMatch0: List<PointTarget>
    get() = NavigationBarBottomPaddingFingerprintMatch1.map { match ->
        match.previous {
            opcode(Opcode.IPUT)
            field { owner(PIVOT_BAR_CLASS); type("I") }
        }
    }

/**
 * Gives the blurred background of the navigation bar its tint color, read from the theme.
 * The last filter calls the method that makes the tint paint, [NavigationBarBlurTintFingerprint].
 */
internal val NavigationBarBlurTintCallFingerprint = methods("NavigationBarBlurTintCallFingerprint") {
    inClass(klass(PIVOT_BAR_CLASS))
    calls(MethodRef("Landroid/content/res/TypedArray;", "getColor", "(II)I"))
    calls(MethodRef(PIVOT_BAR_CLASS, "setBackground", "(Landroid/graphics/drawable/Drawable;)V"))
}

// Another PivotBar method sets a theme color the same way, with more code between the calls.
internal val NavigationBarBlurTintCallFingerprintMatch2 = NavigationBarBlurTintCallFingerprint.points {
    invoke { owner("Landroid/content/res/TypedArray;"); name("getColor"); params("I", "I"); returns("I") }
    then { opcode(Opcode.MOVE_RESULT) }
    then { invoke(Opcode.INVOKE_VIRTUAL) { params("I"); returns("V") } }
    then(within = 4) {
        invoke {
            owner(PIVOT_BAR_CLASS)
            name("setBackground")
            params("Landroid/graphics/drawable/Drawable;")
            returns("V")
        }
    }
}.single().previous { invoke(Opcode.INVOKE_VIRTUAL) { params("I"); returns("V") } }

private val navigationBarBlurTintCallee = NavigationBarBlurTintCallFingerprintMatch2.callee()

/**
 * Makes the tint paint of the blurred background of the navigation bar, drawn over the blur.
 * Resolved against the method called by [NavigationBarBlurTintCallFingerprint].
 */
internal val NavigationBarBlurTintFingerprint = method("NavigationBarBlurTintFingerprint") {
    returns("V")
    params("I")
    calls(MethodRef("Landroid/graphics/Paint;", "setColor", "(I)V"))
    calls(MethodRef("Landroid/graphics/Paint;", "setAlpha", "(I)V"))
    custom { this == navigationBarBlurTintCallee.method }
}

internal val NavigationBarBlurTintFingerprintMatch1 = NavigationBarBlurTintFingerprint.point {
    invoke { owner("Landroid/graphics/Paint;"); name("setColor"); params("I"); returns("V") }
    then(within = 5) { invoke { owner("Landroid/graphics/Paint;"); name("setAlpha"); params("I"); returns("V") } }
}


internal val BottomUiContainerOnLayoutFingerprint = method("BottomUiContainerOnLayoutFingerprint") {
    inClass(klass("Lcom/google/android/apps/youtube/app/common/ui/bottomui/BottomUiContainer;"))
    name("onLayout")
    calls(MethodRef("Landroid/widget/FrameLayout;", "onLayout", "(ZIIII)V"))
}

internal val BottomUiContainerOnLayoutFingerprintMatch0 = BottomUiContainerOnLayoutFingerprint.point {
    invoke { owner("Landroid/widget/FrameLayout;"); name("onLayout"); params("Z", "I", "I", "I", "I"); returns("V") }
}
