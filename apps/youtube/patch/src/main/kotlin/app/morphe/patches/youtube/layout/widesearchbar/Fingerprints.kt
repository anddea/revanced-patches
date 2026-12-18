/*
 * Copyright (C) 2026 anddea
 * https://github.com/anddea/revanced-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.layout.widesearchbar

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.youtube.utils.resourceid.youTubeLogo
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.point

private const val IMAGE_VIEW = "Landroid/widget/ImageView;"

private val YouTubeDoodlesImageViewFingerprint = method("YouTubeDoodlesImageViewFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Landroid/view/View;")
    paramsLike("L", "L")
    literals(youTubeLogo)
}

internal val ActionbarRingoViewFingerprint = method("ActionbarRingoViewFingerprint") {
    inClass(classTarget("YouTubeDoodlesImageViewFingerprint class") { YouTubeDoodlesImageViewFingerprint.method.classDef })
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Landroid/view/View;")
    paramsLike("L", "L")
    calls { owner(IMAGE_VIEW); name("setContentDescription"); params("Ljava/lang/CharSequence;"); returns("V") }
    calls { owner(IMAGE_VIEW); name("setOnClickListener"); params($$"Landroid/view/View$OnClickListener;"); returns("V") }
    calls { owner(IMAGE_VIEW); name("setClickable"); params("Z"); returns("V") }
}

internal val ActionbarRingoViewFingerprintMatch1 = ActionbarRingoViewFingerprint.point {
    invoke(Opcode.INVOKE_VIRTUAL) {
        owner(IMAGE_VIEW); name("setContentDescription"); params("Ljava/lang/CharSequence;"); returns("V")
    }
    then { opcode(Opcode.RETURN_OBJECT) }
}

internal val ActionbarRingoViewFingerprintMatch3 = ActionbarRingoViewFingerprintMatch1.next {
    invoke(Opcode.INVOKE_VIRTUAL) {
        owner(IMAGE_VIEW); name("setOnClickListener"); params($$"Landroid/view/View$OnClickListener;"); returns("V")
    }
    then { opcode(Opcode.RETURN_OBJECT) }
}

internal val ActionbarRingoViewFingerprintMatch5 = ActionbarRingoViewFingerprintMatch3.next {
    invoke(Opcode.INVOKE_VIRTUAL) { owner(IMAGE_VIEW); name("setClickable"); params("Z"); returns("V") }
    then { opcode(Opcode.RETURN_OBJECT) }
}

internal val YouActionBarViewFingerprint2031 = method("YouActionBarViewFingerprint2031") {
    inClass(classTarget("ActionbarRingoViewFingerprint class") { ActionbarRingoViewFingerprint.method.classDef })
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    returns("V")
    paramsLike("L")
    strings("FElibrary")
    opcode(Opcode.IF_NEZ)
}
