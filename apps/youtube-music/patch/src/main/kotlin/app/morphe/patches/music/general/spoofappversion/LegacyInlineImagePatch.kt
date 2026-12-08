package app.morphe.patches.music.general.spoofappversion

import app.morphe.patches.music.utils.playservice.is_6_27_or_greater
import app.morphe.patches.music.utils.playservice.versionCheckPatch
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch

/** Inline attachment requester, vic.b in Music 6.20.51; not the global Glide target constructor. */
private val inlineImageRequest = method("legacy Music inline image request") {
    returns("V")
    paramCount(9)
    param(0, "Landroid/content/Context;")
    param(5, "I")
    param(6, "I")
    strings("Unexpected null requester")
}

/** Newer browse responses can contain zero-sized inline attachments that 6.20 passes to Glide. */
internal val legacyInlineImagePatch = patch {
    dependsOn(versionCheckPatch)

    execute {
        if (is_6_27_or_greater) return@execute

        inlineImageRequest.before {
            // Zero-sized attachments have nothing to draw. Skip the request before constructing
            // its Glide target, which throws on zero dimensions. Preserve SIZE_ORIGINAL and all
            // nonzero sizes, along with the stock text/layout handling outside this requester.
            whenEqual(param(5), int(0)) { returnVoid() }
            whenEqual(param(6), int(0)) { returnVoid() }
        }
    }
}
