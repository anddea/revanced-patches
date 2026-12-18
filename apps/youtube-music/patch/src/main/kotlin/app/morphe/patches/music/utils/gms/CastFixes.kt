/*
 * Copyright 2026 Morphe.
 * Current Cast route and queue fixes adapted for Reseam RVX, 2026-12-10.
 * https://github.com/MorpheApp/morphe-patches/pull/3899
 * https://github.com/MorpheApp/morphe-patches/pull/4268
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.music.utils.gms

import app.morphe.extension.music.patches.bindings.CastFixesPatch
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.alwaysReturn
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.after
import app.morphe.patches.shared.insertLiteralOverride

/**
 * Accounts without Premium cannot cast songs to audio only devices such as speakers and
 * Chromecast Audio. The app shows a Premium dialog instead of connecting, removes songs from the
 * queue and disconnects the session. All of these use the same account check, which is forced on.
 */
internal fun allowCastingToAudioOnlyDevices() =
    AudioCastAccountStateChangedFingerprintMatch0.callee().alwaysReturn(true)

/** Current Morphe Cast fixes, including route de-duplication and receiver queue edits. */
internal fun fixCastRoutesAndQueue() {
    method("Music MediaRouter2 refresh routes") {
        returns("V"); params()
        strings("androidx.mediarouter.media.KEY_ORIGINAL_ROUTE_ID", "Cannot find the original route Id. route=")
    }.point {
        invoke { returns("Ljava/util/List;") }
        where {
            val ref = methodRef!!
            // Music 6.x calls the framework directly; later builds use an R8 API outline.
            ref.definingClass == "Landroid/media/MediaRouter2;" && ref.name == "getRoutes" ||
                    ref.parameterTypes == listOf("Landroid/media/MediaRouter2;")
        }
        then { opcode(Opcode.MOVE_RESULT_OBJECT) }
    }.captureAs("routes").after {
        capture("routes").assign(CastFixesPatch.filterRoutes(capture("routes")))
    }
    // Before 9.30 the move is already sent directly to the receiver.
    methods("Music receiver queue edits") { literals(45418016L) }
        .points { literal(45418016L) }.all.forEach { it.insertLiteralOverride(false) }
    // Older Music clients have no homepage queue-restoration controller.
    methods("Music restore queue from homepage") {
        returns("V"); params(); strings("restoreFromHomepage(currentPlayerViewMode: %s)")
    }.forEach { point {
        invoke { owner("Ljava/util/concurrent/atomic/AtomicBoolean;"); name("compareAndSet") }
        then { opcode(Opcode.MOVE_RESULT) }
        then { opcode(Opcode.IF_EQZ) }
    }.after {
        whenTrue(CastFixesPatch.skipQueueRestoration()) { returnVoid() }
    } }
}
