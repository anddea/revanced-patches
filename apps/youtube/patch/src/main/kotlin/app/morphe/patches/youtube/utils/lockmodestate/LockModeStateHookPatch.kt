package app.morphe.patches.youtube.utils.lockmodestate

import app.morphe.extension.youtube.patches.utils.bindings.LockModeStateHookPatch
import app.reseam.patch.before
import app.reseam.patch.patch

val lockModeStateHookPatch = patch {

    execute {

        lockModeStateFingerprintMatch0.captureAs("lockModeState", "Ljava/lang/Enum;").before {
            LockModeStateHookPatch.setLockModeState(capture("lockModeState"))
        }

    }
}
