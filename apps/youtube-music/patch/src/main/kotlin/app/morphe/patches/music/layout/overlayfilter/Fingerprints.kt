package app.morphe.patches.music.layout.overlayfilter

import app.morphe.patches.music.utils.resourceid.designBottomSheetDialog
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.point

internal val designBottomSheetDialogFingerprint = method("designBottomSheetDialogFingerprint") {
    returns("V")
    params()
    opcodeSequence(
        Opcode.IF_NEZ,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_OBJECT
    )
    literals(designBottomSheetDialog)
}

internal val designBottomSheetDialogFingerprintMatch2 = designBottomSheetDialogFingerprint.point {
    opcode(Opcode.IF_NEZ)
    then { opcode(Opcode.INVOKE_VIRTUAL) }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
}
