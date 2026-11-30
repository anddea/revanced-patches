package app.morphe.patches.music.utils.dismiss

import app.morphe.patches.shared.paramsLike
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.method
import app.reseam.patch.point

internal val dismissQueueFingerprint = method("dismissQueueFingerprint") {
    returns("V")
    paramsLike("L")
    name("handleDismissWatchEvent")
    custom {
        instructions.any {
            it.opcode == Opcode.INVOKE_VIRTUAL &&
                    it.methodRef?.definingClass?.endsWith("/MppWatchWhileLayout;") == true
        }
    }
}

internal val dismissQueueInstruction = dismissQueueFingerprint.point {
    where {
        opcode == Opcode.INVOKE_VIRTUAL &&
                methodRef?.definingClass?.endsWith("/MppWatchWhileLayout;") == true
    }
}
