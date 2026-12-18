package app.morphe.patches.shared.viewgroup

import app.morphe.patches.shared.exactFlags
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.method

internal val viewGroupMarginFingerprint = method("viewGroupMarginFingerprint") {
    inClass(classTarget("viewGroupMarginParentFingerprint class") { viewGroupMarginParentFingerprint.method.classDef })
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    params("Landroid/view/View;", "I", "I")
}

internal val viewGroupMarginParentFingerprint = method("viewGroupMarginParentFingerprint") {
    returns("Landroid/view/ViewGroup${'$'}LayoutParams;")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    params("Ljava/lang/Class;", "Landroid/view/ViewGroup${'$'}LayoutParams;")
    stringsContaining("SafeLayoutParams")
}
