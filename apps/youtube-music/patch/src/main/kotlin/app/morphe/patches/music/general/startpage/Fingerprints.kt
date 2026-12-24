package app.morphe.patches.music.general.startpage

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.returnsLike
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method

const val DEFAULT_BROWSE_ID = "FEmusic_home"

internal val coldStartIntentFingerprint = method("coldStartIntentFingerprint") {
    returnsLike("L")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Landroid/content/Intent;")
    stringsContaining(
        "android.intent.action.SEARCH",
        "com.google.android.youtube.music.action.shortcut_type",
    )
}

internal val coldStartUpFingerprint = method("coldStartUpFingerprint") {
    returns("Ljava/lang/String;")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    opcodeSequence(
        Opcode.CONST_STRING,
        Opcode.RETURN_OBJECT
    )
    stringsContaining(
        "FEmusic_library_sideloaded_tracks",
        DEFAULT_BROWSE_ID
    )
}
