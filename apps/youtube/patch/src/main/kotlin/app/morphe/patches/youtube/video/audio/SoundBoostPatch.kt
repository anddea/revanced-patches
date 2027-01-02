/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3412
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.video.audio

import app.morphe.extension.youtube.patches.bindings.SoundBoostPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.after
import app.reseam.patch.patch

private val rows = SettingsRows()

@Suppress("unused")
val soundBoostPatch = patch {
    dependsOn(
        sharedExtensionPatch,
        settingsPatch,
    )

    compatibleWith(COMPATIBILITY_YOUTUBE)

    settings(youtubeSettings) { rows.sections() }

    execute {
        rows.addPreference(arrayOf("SETTINGS: VOLUME_BOOST"))

        (if (AudioTrackSessionIdFingerprint.all.isNotEmpty()) {
            AudioTrackSessionIdFingerprintMatch1
        } else {
            AudioTrackSessionIdSinkFingerprintMatch1
        }).captureAs("audioSessionId").after {
            SoundBoostPatch.onAudioSessionId(capture("audioSessionId"))
        }
    }
}
