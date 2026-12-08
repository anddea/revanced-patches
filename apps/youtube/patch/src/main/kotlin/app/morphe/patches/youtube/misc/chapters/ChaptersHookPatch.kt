/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2214
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.misc.chapters

import app.morphe.extension.youtube.patches.bindings.ChaptersHookPatch
import app.morphe.extension.youtube.patches.bindings.TimelineMarkerFields
import app.morphe.patches.shared.fieldFromToString
import app.morphe.patches.shared.mapping.resourceMappingPatch
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.playservice.is_20_21_or_greater
import app.morphe.patches.youtube.video.videoid.hookVideoId
import app.morphe.patches.youtube.video.videoid.videoIdPatch
import app.reseam.patch.after
import app.reseam.patch.patch

val chaptersHookPatch = patch {
    dependsOn(sharedExtensionPatch, resourceMappingPatch, videoIdPatch)

    execute {
        hookVideoId(ChaptersHookPatch.newVideoLoaded)

        val timelineMarkerClass = TimelineMarkerFingerprint.owner
        getTimelineMarkersArrayFingerprintMatch1(getTimelineMarkersArrayFingerprint(timelineMarkerClass)).all.last()
            .previous { checkCast("[$timelineMarkerClass") }
            .captureAs("markers")
            .after { ChaptersHookPatch.setTimelineMarkers(capture("markers")) }

        mapOf(
            TimelineMarkerFields.startMillis to "startMillis=",
            TimelineMarkerFields.endMillis to "endMillis=",
            TimelineMarkerFields.title to "title=",
        ).forEach { (getter, label) ->
            val field = TimelineMarkerFingerprint.fieldFromToString(label)
            getter.implement { returnValue(param(0).cast(timelineMarkerClass).field(field)) }
        }

        if (is_20_21_or_greater) {
            HeatMapPeakPointFingerprintMatch1.captureAs("peakPoint").after {
                ChaptersHookPatch.setHeatMapPeakPoint(capture("peakPoint"))
            }
        }
    }
}
