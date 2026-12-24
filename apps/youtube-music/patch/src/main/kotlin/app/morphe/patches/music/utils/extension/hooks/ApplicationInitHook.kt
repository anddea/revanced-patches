package app.morphe.patches.music.utils.extension.hooks

import app.morphe.patches.shared.extension.extensionHook
import app.reseam.patch.method

internal val applicationInitHook = extensionHook(
    fingerprint = method("applicationInitHook") {
        name("onCreate")
        returns("V")
        params()
        strings("activity")
    }
)
