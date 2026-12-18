package app.morphe.patches.music.utils.returnyoutubedislike

import app.morphe.patches.music.utils.resourceid.buttonIconPaddingMedium
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method

internal val textComponentFingerprint = method("textComponentFingerprint") {
    returns("V")
    opcodeSequence(Opcode.CONST_HIGH16)
    literals(buttonIconPaddingMedium)
}
