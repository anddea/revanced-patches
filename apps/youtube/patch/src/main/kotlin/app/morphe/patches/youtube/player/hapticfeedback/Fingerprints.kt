package app.morphe.patches.youtube.player.hapticfeedback

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.typeRef
import app.reseam.patch.method
import app.reseam.patch.point

internal val MarkerHapticsFingerprint = method("MarkerHapticsFingerprint") {
    returns("V")
    strings("Failed to execute markers haptics vibrate.")
}

internal val ScrubbingHapticsFingerprint = method("ScrubbingHapticsFingerprint") {
    returns("V")
    strings("Failed to haptics vibrate for fine scrubbing.")
}

internal val SeekUndoHapticsFingerprint = method("SeekUndoHapticsFingerprint") {
    returns("V")
    strings("Failed to execute seek undo haptics vibrate.")
}

internal val TapAndHoldHapticsHandlerFingerprint = method("TapAndHoldHapticsHandlerFingerprint") {
    name("<init>")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    params("Landroid/content/Context;", "Landroid/os/Handler;")
    strings("vibrator")
    opcode(Opcode.CHECK_CAST, Opcode.IPUT_OBJECT)
    accesses { type("Ljava/lang/Object;") }
    custom { instructions.any { it.opcode == Opcode.CHECK_CAST && it.typeRef == "Landroid/os/Vibrator;" } }
}

internal val TapAndHoldHapticsHandlerFingerprintMatch2 = TapAndHoldHapticsHandlerFingerprint.point {
    string("vibrator")
    then(within = ANYWHERE) { checkCast("Landroid/os/Vibrator;") }
    then {
        opcode(Opcode.IPUT_OBJECT)
        field { type("Ljava/lang/Object;") }
    }
}

internal val ZoomHapticsFingerprint = method("ZoomHapticsFingerprint") {
    returns("V")
    strings("Failed to haptics vibrate for video zoom")
}
