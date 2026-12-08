package app.morphe.patches.music.general.oldstylelibraryshelf

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.returnsLike
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.method

internal val browseIdFingerprint = method("browseIdFingerprint") {
    returnsLike("L")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("L")
    stringsContaining("FEmusic_offline")
    literals(45358178L)
}

