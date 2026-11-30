/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2100
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */
package app.morphe.patches.youtube.misc.chapters

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.morphe.patches.shared.paramsLike
import app.reseam.patch.MethodTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.typeRef
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.points

private val icMarkerDecorationSize
    get() = getResourceId(ResourceType.DIMEN, "ic_marker_decoration_size")

internal val TimelineMarkerFingerprint = method("TimelineMarkerFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    name("toString")
    returns("Ljava/lang/String;")
    params()
    strings("TimelineMarker[title=",  ", startMillis=", ", endMillis=")
}

internal fun getTimelineMarkersArrayFingerprint(timelineMarkerClassName: String) = method("getTimelineMarkersArrayFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("[$timelineMarkerClassName")
    paramsLike("L")
    opcode(Opcode.RETURN_OBJECT)
    custom { instructions.any { it.opcode == Opcode.CHECK_CAST && it.typeRef == "[$timelineMarkerClassName" } }
}

// Morphe matched the last of these (MatchAfterLast).
internal fun getTimelineMarkersArrayFingerprintMatch1(fingerprint: MethodTarget) =
    fingerprint.points { opcode(Opcode.RETURN_OBJECT) }

internal val HeatMapPeakPointFingerprint = method("HeatMapPeakPointFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("Ljava/lang/Object;")
    calls { owner("Lj$/util/Optional;"); name("isPresent"); params(); returns("Z") }
    accesses { type("Lj$/util/Optional;") }
    literals(icMarkerDecorationSize)
}

internal val HeatMapPeakPointFingerprintMatch1 = HeatMapPeakPointFingerprint.point {
    invoke(Opcode.INVOKE_VIRTUAL) { owner("Lj$/util/Optional;"); name("isPresent"); params(); returns("Z") }
    then { opcode(Opcode.MOVE_RESULT) }
    then(within = 2) { opcode(Opcode.IGET_OBJECT); field { type("Lj$/util/Optional;") } }
}.previous { opcode(Opcode.MOVE_RESULT) }
