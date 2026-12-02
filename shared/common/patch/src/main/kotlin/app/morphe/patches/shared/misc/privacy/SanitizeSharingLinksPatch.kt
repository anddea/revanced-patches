package app.morphe.patches.shared.misc.privacy

import app.morphe.extension.shared.patches.bindings.SanitizeSharingLinksPatch
import app.reseam.patch.PatchBuilder
import app.reseam.patch.PatchRuntime
import app.reseam.patch.PointTarget
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.settings.StringRef

fun sanitizeSharingLinksPatch(
    name: StringRef,
    description: StringRef,
    block: PatchBuilder.() -> Unit = {},
    executeBlock: PatchRuntime.() -> Unit = {},
) = patch(name) {
    description(description)

    block()

    execute {
        executeBlock()

        // YouTube share sheet copy link.
        YouTubeCopyTextFingerprintMatch0.captureAs("url").after {
            capture("url").assign(SanitizeSharingLinksPatch.sanitize(capture("url")))
        }

        // YouTube share sheet other apps.
        YouTubeShareSheetFingerprintMatch3.hookQueryParameters()

        // Native system share sheet.
        YouTubeSystemShareSheetFingerprintMatch3.hookQueryParameters()
    }
}

/** Sanitizes the url this `Intent.putExtra(String, String)` call puts. */
fun PointTarget.hookQueryParameters() =
    captureArgumentAs("url", 2).before { capture("url").assign(SanitizeSharingLinksPatch.sanitize(capture("url"))) }
