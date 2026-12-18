/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3412
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.video.audio

import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point

private val audioTrackReleaseThreadClass = klass("AudioTrackSessionIdFingerprint class") {
    strings("ExoPlayer:AudioTrackReleaseThread")
}

/**
 * Media3 DefaultAudioSink, where the audio session id of a newly created AudioTrack is read.
 */
internal val AudioTrackSessionIdFingerprint = method("AudioTrackSessionIdFingerprint") {
    inClass(audioTrackReleaseThreadClass)
    calls { owner("Landroid/media/AudioTrack;"); name("getAudioSessionId"); params(); returns("I") }
    opcode(Opcode.MOVE_RESULT)
}

internal val AudioTrackSessionIdFingerprintMatch1 = AudioTrackSessionIdFingerprint.point {
    invoke { owner("Landroid/media/AudioTrack;"); name("getAudioSessionId"); params(); returns("I") }
    then { opcode(Opcode.MOVE_RESULT) }
}
