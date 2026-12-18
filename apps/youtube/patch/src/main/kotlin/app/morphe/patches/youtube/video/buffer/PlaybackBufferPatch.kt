/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3386
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 * Compatibility adaptations from lavinhoque33; modified for Reseam, 2026-12-03.
 */

package app.morphe.patches.youtube.video.buffer

import app.morphe.extension.youtube.patches.bindings.PlaybackBufferPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.patch.PatchList.PLAYBACK_BUFFER
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.after
import app.reseam.patch.patch
import app.reseam.patch.points
import app.reseam.patch.dex.Opcode

private val rows = SettingsRows()

@Suppress("unused")
val playbackBufferPatch = patch(PLAYBACK_BUFFER.title) { // TODO: Make this an internal patch of "Video quality" patch?
    description(PLAYBACK_BUFFER.summary)
    dependsOn(
        sharedExtensionPatch,
        settingsPatch
    )

    compatibleWith(COMPATIBILITY_YOUTUBE)

    settings(youtubeSettings) { rows.sections() }

    execute {
        rows.addPreference(arrayOf("PREFERENCE_SCREEN: VIDEO", "SETTINGS: PLAYBACK_BUFFER"))
        PLAYBACK_BUFFER.markIncluded()

        // 21.45 reads the buffered duration on two paths. Scale both consistently.
        val duration = ShouldContinueLoadingFingerprintMatch0.field()
        ShouldContinueLoadingFingerprint.points {
            opcode(Opcode.IGET_WIDE)
            field { owner(duration.owner); name(duration.name); type("J") }
        }.forEach {
            captureAs("bufferedDurationUs").after {
                capture("bufferedDurationUs").assign(PlaybackBufferPatch.scaleBufferedDurationUs(capture("bufferedDurationUs")))
            }
        }

        TracksSelectedFingerprintMatch2.captureAs("byteLimit").after {
            capture("byteLimit").assign(PlaybackBufferPatch.scaleByteLimit(capture("byteLimit")))
        }
    }
}
