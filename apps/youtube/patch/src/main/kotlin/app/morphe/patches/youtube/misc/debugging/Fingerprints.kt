package app.morphe.patches.youtube.misc.debugging

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.method

// Every patch resolves this against the class of currentWatchNextResponseParentFingerprint.
internal val currentWatchNextResponseFingerprint = method("currentWatchNextResponseFingerprint") {
    inClass(classTarget("currentWatchNextResponseParentFingerprint class") { currentWatchNextResponseParentFingerprint.method.classDef })
    returns("Z")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC or AccessFlags.FINAL)
    paramsLike("L")
}

internal val currentWatchNextResponseParentFingerprint = method("currentWatchNextResponseParentFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    stringsContaining("currentWatchNextResponse")
}
