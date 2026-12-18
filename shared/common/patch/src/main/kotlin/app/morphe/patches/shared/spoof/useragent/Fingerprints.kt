package app.morphe.patches.shared.spoof.useragent

import app.morphe.patches.shared.exactFlags
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.method

const val CLIENT_PACKAGE_NAME = "cbr"

internal val apiStatsFingerprint = method("apiStatsFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    stringsContaining(CLIENT_PACKAGE_NAME)
}
