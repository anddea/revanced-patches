package app.morphe.patches.music.misc.tracking

import app.reseam.patch.method

/**
 * Sharing panel of Lyrics
 */
internal val imageShareLinkFormatterFingerprint = method("imageShareLinkFormatterFingerprint") {
    returns("V")
    strings("Image Uri is null.")
    stringsContaining("android.intent.extra.TEXT")
}
