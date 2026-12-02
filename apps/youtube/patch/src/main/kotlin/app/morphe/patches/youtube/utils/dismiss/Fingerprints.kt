package app.morphe.patches.youtube.utils.dismiss

import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.method

internal const val DISMISS_PLAYER_LITERAL = 34699L
internal const val DISMISS_PLAYER_2031_LITERAL = 131070L

internal val dismissPlayerOnClickListenerFingerprint = method("dismissPlayerOnClickListenerFingerprint") {
    returns("V")
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    name("onClick")
    literals(DISMISS_PLAYER_LITERAL)
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}

internal val dismissPlayerOnClickListener2031Fingerprint = method("dismissPlayerOnClickListener2031Fingerprint") {
    returns("V")
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    name("onClick")
    literals(DISMISS_PLAYER_2031_LITERAL)
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}
