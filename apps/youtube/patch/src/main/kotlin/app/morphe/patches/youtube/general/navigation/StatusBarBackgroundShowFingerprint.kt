/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3337
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 * Compatibility adaptations from lavinhoque33; modified for Reseam, 2026-12-03.
 */

package app.morphe.patches.youtube.general.navigation

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.methodRef
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.points
import app.reseam.patch.types.MethodRef

private val StatusBarBackgroundShowClassFingerprint = method("StatusBarBackgroundShowClassFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params()
    calls(MethodRef("Landroid/view/View;", "bringToFront", "()V"))
    calls(MethodRef("Landroid/view/View;", "getParent", "()Landroid/view/ViewParent;"))
    custom {
        instructions.count { it.methodRef == MethodRef("Landroid/view/View;", "bringToFront", "()V") } == 2
    }
}

/**
 * Shows the view drawn behind the status bar and sets its color.
 */
internal val StatusBarBackgroundShowFingerprint = methods("StatusBarBackgroundShowFingerprint") {
    inClass(classTarget("StatusBarBackgroundShowClassFingerprint class") {
        StatusBarBackgroundShowClassFingerprint.method.classDef
    })
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    returns("V")
    params("I")
    calls(MethodRef("Landroid/view/View;", "setVisibility", "(I)V"))
    calls(MethodRef("Landroid/view/View;", "setBackgroundColor", "(I)V"))
}

internal val StatusBarBackgroundShowFingerprintMatch1 = StatusBarBackgroundShowFingerprint.points {
    invoke { owner("Landroid/view/View;"); name("setVisibility"); params("I"); returns("V") }
    then(within = ANYWHERE) {
        invoke { owner("Landroid/view/View;"); name("setBackgroundColor"); params("I"); returns("V") }
    }
}
