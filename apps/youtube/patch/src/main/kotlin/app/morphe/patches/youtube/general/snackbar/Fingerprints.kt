/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.general.snackbar

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.youtube.utils.resourceid.insetElementsWrapper
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point

private const val BOTTOM_UI_CONTAINER_CLASS_DESCRIPTOR =
    "Lcom/google/android/apps/youtube/app/common/ui/bottomui/BottomUiContainer;"

internal val BottomUiContainerFingerprint = method("BottomUiContainerFingerprint") {
    inClass(klass(BOTTOM_UI_CONTAINER_CLASS_DESCRIPTOR))
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("Landroid/view/View;", "L")
    calls { name("addView"); params("Landroid/view/View;") }
}

internal val BottomUiContainerFingerprintMatch0 = BottomUiContainerFingerprint.point {
    invoke { name("addView"); params("Landroid/view/View;") }
}

internal val BottomUiContainerThemeFingerprint = method("BottomUiContainerThemeFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params(BOTTOM_UI_CONTAINER_CLASS_DESCRIPTOR)
    opcodeSequence(
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.SGET_OBJECT,
        Opcode.IF_NE,
        Opcode.CONST,
    )
}

internal val BottomUiContainerThemeFingerprintMatch0 = BottomUiContainerThemeFingerprint.point {
    opcode(Opcode.INVOKE_VIRTUAL)
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
    then { opcode(Opcode.SGET_OBJECT) }
    then { opcode(Opcode.IF_NE) }
    then { opcode(Opcode.CONST) }
}.previous { opcode(Opcode.INVOKE_VIRTUAL) }

internal val LithoSnackBarFingerprint = method("LithoSnackBarFingerprint") {
    returns("Landroid/view/View;")
    literals(insetElementsWrapper)
    calls { name("setBackgroundColor") }
}

internal val LegacySnackBarConstructorFingerprint = method("LegacySnackBarConstructorFingerprint") {
    inClass(klass("Lcom/google/android/libraries/quantum/snackbar/Snackbar;"))
    name("<init>")
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    params(
        "Landroid/content/Context;",
        "Landroid/util/AttributeSet;",
        "I"
    )
}

internal val YouTubeSnackBarConstructorFingerprint = method("YouTubeSnackBarConstructorFingerprint") {
    inClass(klass("Lcom/google/android/apps/youtube/app/common/ui/bottomui/YouTubeSnackbar;"))
    name("<init>")
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    params(
        "Landroid/content/Context;",
        "Landroid/util/AttributeSet;",
        "I"
    )
}


internal val SnackbarDisplayFingerprint = method("SnackbarDisplayFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike("L")
    calls { owner(BOTTOM_UI_CONTAINER_CLASS_DESCRIPTOR); returns("V"); paramCount(3) }
    accesses { owner(BOTTOM_UI_CONTAINER_CLASS_DESCRIPTOR); type("Z") }
    // The container's own view setup does both too.
    custom { owner != BOTTOM_UI_CONTAINER_CLASS_DESCRIPTOR }
}

internal val SnackbarDisplayFingerprintMatch0 = SnackbarDisplayFingerprint.point {
    invokeInterface { params(); returns("Z") }
}
