package app.morphe.patches.music.utils.dismiss

import app.morphe.extension.music.utils.bindings.PlayerActions
import app.morphe.extension.music.utils.bindings.VideoUtils
import app.morphe.patches.music.utils.keepInstanceFor
import app.reseam.patch.patch

@Suppress("unused")
val dismissQueueHookPatch = patch {
    execute {
        keepInstanceFor(dismissQueueInstruction.callee(), VideoUtils.dismissQueueClass, PlayerActions.dismissQueue)
    }
}
