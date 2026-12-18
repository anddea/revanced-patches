package app.morphe.patches.youtube.utils.lockmodestate

import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.point

internal val lockModeStateFingerprint = method("lockModeStateFingerprint") {
    flags(AccessFlags.PUBLIC)
    params()
    name("getLockModeStateEnum")
    opcode(Opcode.RETURN_OBJECT)
    custom {
        info.accessFlags.toInt() == AccessFlags.PUBLIC &&
                returnType.startsWith("L")
    }
}

internal val lockModeStateFingerprintMatch0 = lockModeStateFingerprint.point {
    opcode(Opcode.RETURN_OBJECT)
}
