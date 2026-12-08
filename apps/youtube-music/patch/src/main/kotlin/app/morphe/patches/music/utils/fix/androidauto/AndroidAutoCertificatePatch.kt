package app.morphe.patches.music.utils.fix.androidauto

import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.patch.PatchList.CERTIFICATE_SPOOF
import app.reseam.patch.alwaysReturn
import app.reseam.patch.patch

@Suppress("unused")
val androidAutoCertificatePatch = patch(CERTIFICATE_SPOOF.title) {
    description(CERTIFICATE_SPOOF.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

    execute {
        certificateCheckFingerprint.alwaysReturn(true)

        CERTIFICATE_SPOOF.markIncluded()
    }
}
