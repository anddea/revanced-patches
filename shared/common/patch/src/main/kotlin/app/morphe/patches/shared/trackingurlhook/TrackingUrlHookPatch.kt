package app.morphe.patches.shared.trackingurlhook

import app.morphe.extension.shared.patches.bindings.WatchHistoryPatch
import app.reseam.patch.after
import app.reseam.patch.patch
import app.reseam.patch.point

private val parsedTrackingUrl =
    trackingUrlModelFingerprint.point { invokeStatic { name("parse") } }.next { resultOf() }

/**
 * This patch is currently used only for the 'Watch history' patch.
 * In some versions, it can be used to forcibly generate 'Watch history'.
 */
val trackingUrlHookPatch = patch {
    execute {
        parsedTrackingUrl.index
    }
}

fun hookWatchHistory() = parsedTrackingUrl.captureAs("trackingUrl").after {
    capture("trackingUrl").assign(WatchHistoryPatch.replaceTrackingUrl(capture("trackingUrl")))
}
