package app.morphe.patches.music.misc.share

import app.morphe.patches.music.utils.resourceid.bottomSheetRecyclerView
import app.morphe.patches.shared.exactFlags
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.method

internal val bottomSheetRecyclerViewFingerprint = method("bottomSheetRecyclerViewFingerprint") {
    returns("Lj${'$'}/util/Optional;")
    exactFlags(AccessFlags.PROTECTED or AccessFlags.FINAL)
    params()
    literals(bottomSheetRecyclerView)
}
