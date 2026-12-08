package app.morphe.patches.youtube.utils.mainactivity

import app.reseam.patch.method

/**
 * 'WatchWhileActivity' has been renamed to 'MainActivity' in YouTube v18.48.xx+
 * This fingerprint was added to prepare for YouTube v18.48.xx+
 */
internal val mainActivityFingerprint = method("mainActivityFingerprint") {
    returns("V")
    params("Landroid/os/Bundle;")
    name("onCreate")
    strings("PostCreateCalledKey")
    custom { owner.endsWith("Activity;") }
}
