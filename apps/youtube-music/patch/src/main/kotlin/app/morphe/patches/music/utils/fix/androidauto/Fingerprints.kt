package app.morphe.patches.music.utils.fix.androidauto

import app.morphe.patches.shared.paramsLike
import app.reseam.patch.method

internal val certificateCheckFingerprint = method("certificateCheckFingerprint") {
    returns("Z")
    paramsLike("L")
    strings("X509")
}
