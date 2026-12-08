package app.morphe.patches.youtube.utils.lottie

import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method

internal const val LOTTIE_ANIMATION_VIEW_CLASS_DESCRIPTOR =
    "Lcom/airbnb/lottie/LottieAnimationView;"

internal val setAnimationFingerprint = method("setAnimationFingerprint") {
    inClass(klass(LOTTIE_ANIMATION_VIEW_CLASS_DESCRIPTOR))
    returns("V")
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("I")
    opcodeSequence(
        Opcode.IF_EQZ,
        Opcode.NEW_INSTANCE,
        Opcode.NEW_INSTANCE,
    )
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}
