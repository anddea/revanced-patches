/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.general.signintotvpopup

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.point

internal val SignInToTVPopupFingerprint = method("SignInToTVPopupFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Landroid/view/View;")
    literals(getResourceId(ResourceType.ID, "express_sign_in_modal"))
    opcode(Opcode.RETURN_OBJECT)
}

internal val SignInToTVPopupFingerprintMatch1 = SignInToTVPopupFingerprint.point {
    literal(getResourceId(ResourceType.ID, "express_sign_in_modal"))
    then(within = ANYWHERE) { opcode(Opcode.RETURN_OBJECT) }
}

internal val SignInToTVPopupDismissFingerprint = method("SignInToTVPopupDismissFingerprint") {
    inClass(classTarget("SignInToTVPopupFingerprint class") { SignInToTVPopupFingerprint.method.classDef })
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params()
    calls { owner("Lcom/google/android/libraries/onegoogle/expresssignin/ExpressSignInLayout;") }
    calls { name("dismiss") }
    accesses { type("Ljava/lang/Runnable;") }
    opcodeSequence(Opcode.INVOKE_VIRTUAL, Opcode.INVOKE_VIRTUAL, Opcode.IGET_OBJECT)
}
