package app.morphe.patches.music.utils.settings

import app.morphe.patches.shared.exactFlags
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.method

internal val accountIdentityConstructorFingerprint = method("accountIdentityConstructorFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    strings("Null getDataSyncId")
}
