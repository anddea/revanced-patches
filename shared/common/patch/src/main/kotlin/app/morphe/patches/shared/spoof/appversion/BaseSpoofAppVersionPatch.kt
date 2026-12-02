package app.morphe.patches.shared.spoof.appversion

import app.morphe.patches.shared.createPlayerRequestBodyWithModelFingerprint
import app.reseam.patch.ExtMethod
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.patch
import app.reseam.patch.point

fun baseSpoofAppVersionPatch(appVersion: ExtMethod) = patch {
    execute {
        createPlayerRequestBodyWithModelFingerprint.point {
            field { owner("Landroid/os/Build\$VERSION;"); name("RELEASE") }
        }.previous {
            opcode(Opcode.IPUT_OBJECT)
        }.captureArgumentAs("appVersion", 1).before {
            capture("appVersion").assign(appVersion(capture("appVersion")))
        }
    }
}
