package app.morphe.patches.youtube.utils.fix.playbackspeed

import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Method
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.method

/**
 * This fingerprint is compatible with YouTube 17.34.36 ~ 19.50.40.
 *
 * This method is usually used to set the initial speed (1.0x) when playback starts from the feed.
 * For some reason, in the latest YouTube, it is invoked even after the video has already started.
 */
internal val playbackSpeedInFeedsFingerprint = method("playbackSpeedInFeedsFingerprint") {
    returns("V")
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramCount(1)
    opcodeSequence(
        Opcode.IGET,
        Opcode.MUL_INT_LIT16,
        Opcode.IGET_WIDE,
        Opcode.CONST_WIDE_16,
        Opcode.CMP_LONG,
        Opcode.IF_EQZ,
        Opcode.IF_LEZ,
        Opcode.SUB_LONG_2ADDR,
    )
    custom {
        info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) &&
                parameterTypes[0].startsWith("L") &&
                indexOfGetPlaybackSpeedInstruction(this) >= 0
    }
}

fun indexOfGetPlaybackSpeedInstruction(method: Method) =
    method.indexOfFirstInstructionReversed {
        opcode == Opcode.IGET &&
                fieldRef?.fieldType == "F"
    } ?: -1
