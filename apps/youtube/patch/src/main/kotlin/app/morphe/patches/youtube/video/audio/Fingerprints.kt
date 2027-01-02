/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3412
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.video.audio

import app.reseam.patch.classTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.stringValue
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point

private val audioTrackReleaseThreadClass = klass("AudioTrackSessionIdFingerprint class") {
    strings("ExoPlayer:AudioTrackReleaseThread")
}

private val audioSinkFingerprint = method("SoundBoostAudioSinkFingerprint") {
    strings("Failed to set playback params")
    custom { instructions.any { it.stringValue == "AudioTrackAudioOutput" || it.stringValue == "DefaultAudioSink" } }
}

/**
 * Media3 DefaultAudioSink, where the audio session id of a newly created AudioTrack is read.
 */
internal val AudioTrackSessionIdFingerprint = methods("AudioTrackSessionIdFingerprint") {
    inClass(audioTrackReleaseThreadClass)
    calls { owner("Landroid/media/AudioTrack;"); name("getAudioSessionId"); params(); returns("I") }
    opcode(Opcode.MOVE_RESULT)
}

internal val AudioTrackSessionIdFingerprintMatch1 = AudioTrackSessionIdFingerprint.single().point {
    invoke { owner("Landroid/media/AudioTrack;"); name("getAudioSessionId"); params(); returns("I") }
    then { opcode(Opcode.MOVE_RESULT) }
}

// YouTube 21.51 moves getAudioSessionId() out of the release-thread lambda into DefaultAudioSink directly.
internal val AudioTrackSessionIdSinkFingerprint = method("AudioTrackSessionIdSinkFingerprint") {
    inClass(classTarget("SoundBoostAudioSink class") { audioSinkFingerprint.method.classDef })
    calls { owner("Landroid/media/AudioTrack;"); name("getAudioSessionId"); params(); returns("I") }
    opcode(Opcode.MOVE_RESULT)
}

internal val AudioTrackSessionIdSinkFingerprintMatch1 = AudioTrackSessionIdSinkFingerprint.point {
    invoke { owner("Landroid/media/AudioTrack;"); name("getAudioSessionId"); params(); returns("I") }
    then { opcode(Opcode.MOVE_RESULT) }
}
