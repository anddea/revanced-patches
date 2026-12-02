package app.morphe.patches.music.video.playback

import app.morphe.patches.music.utils.resourceid.qualityAuto
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point

internal val userQualityChangeFingerprint = method("userQualityChangeFingerprint") {
    returns("V")
    opcodeSequence(
        Opcode.CONST_STRING,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.IF_EQZ,
        Opcode.CHECK_CAST
    )
    stringsStartingWith("VIDEO_QUALITIES_MENU_BOTTOM_SHEET_FRAGMENT")
}

internal val userQualityChangeFingerprintMatch4 = userQualityChangeFingerprint.point {
    opcode(Opcode.CONST_STRING)
    then { opcode(Opcode.INVOKE_VIRTUAL) }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
    then { opcode(Opcode.IF_EQZ) }
    then { opcode(Opcode.CHECK_CAST) }
}

internal val videoQualityListFingerprint = methods("videoQualityListFingerprint") {
    returns("V")
    paramsLike("L")
    opcodeSequence(
        Opcode.INVOKE_INTERFACE,
        Opcode.RETURN_VOID
    )
    literals(qualityAuto)
}

/**
 * Locates the playback speed bottom sheet fragment through its static factory, whose return type is the fragment class.
 */
// YouTube Music 9.40: the string moved out of the fragment class into `gxx.d(Activity)Lhwo;`.
internal val ModernPlaybackSpeedBottomSheetFingerprint = method("ModernPlaybackSpeedBottomSheetFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    params("Landroid/app/Activity;")
    strings("PLAYBACK_RATE_MENU_BOTTOM_SHEET_FRAGMENT")
}

// YouTube Music 9.40: the quality list callback (`abdy.handleFormatStreamChangeEvent`) now ends with
// `invoke-virtual {v1, v5, v3, p0}, Lhxe;->d([Lwdz;IZ)V` instead of an interface call.
internal val videoQualityListModernFingerprint = method("videoQualityListModernFingerprint") {
    returns("V")
    paramsLike("L")
    opcodeSequence(
        Opcode.INVOKE_VIRTUAL,
        Opcode.RETURN_VOID
    )
    literals(qualityAuto)
}

internal val videoQualityListFingerprintMatch0 = videoQualityListFingerprint.single().point {
    opcode(Opcode.INVOKE_INTERFACE)
    then { opcode(Opcode.RETURN_VOID) }
}.previous { opcode(Opcode.INVOKE_INTERFACE) }

internal val videoQualityListModernFingerprintMatch0 = videoQualityListModernFingerprint.point {
    opcode(Opcode.INVOKE_VIRTUAL)
    then { opcode(Opcode.RETURN_VOID) }
}.previous { opcode(Opcode.INVOKE_VIRTUAL) }
