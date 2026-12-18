package app.morphe.patches.music.utils.playertype

import app.morphe.extension.music.patches.utils.bindings.PlayerTypeHookPatch
import app.reseam.patch.before
import app.reseam.patch.patch

@Suppress("unused")
val playerTypeHookPatch = patch {
    execute {
        playerTypeFingerprint.before { PlayerTypeHookPatch.setPlayerType(param(0)) }
    }
}
