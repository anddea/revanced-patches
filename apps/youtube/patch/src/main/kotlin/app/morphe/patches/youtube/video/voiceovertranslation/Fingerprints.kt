/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 §7(b) and §7(c) terms that apply to this code.
 */

@file:Suppress("SpellCheckingInspection")

package app.morphe.patches.youtube.video.voiceovertranslation

import app.morphe.patches.shared.exactFlags
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.descriptor
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.stringValue
import app.reseam.patch.dex.typeRef
import app.reseam.patch.klass
import app.reseam.patch.method

private val AudioSinkSetSpeedMethodFingerprint = klass("AudioSinkSetSpeedMethodFingerprint") {
    strings("Failed to set playback params")
    custom {
        methods.any { method ->
            method.returnType == "V" &&
                    method.parameterTypes.isEmpty() &&
                    method.indexOfFirstString("Failed to set playback params") != null &&
                    method.instructions.any {
                        it.methodRef?.descriptor == "Landroid/media/PlaybackParams;->setSpeed(F)Landroid/media/PlaybackParams;"
                    } &&
                    method.instructions.any {
                        it.stringValue == "AudioTrackAudioOutput" ||
                                it.stringValue == "DefaultAudioSink" // 20.21.37
                    }
        }
    }
}

internal val AudioSinkSetVolumeFingerprint = method("AudioSinkSetVolumeFingerprint") {
    inClass(AudioSinkSetSpeedMethodFingerprint)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("F")
    opcode(Opcode.CMPL_FLOAT, Opcode.RETURN_VOID)
    accesses { type("F") }
    custom {
        instructions.any {
            it.opcode == Opcode.IGET && it.fieldRef?.let { field -> field.definingClass == owner && field.fieldType == "F" } == true
        } && instructions.any {
            it.opcode == Opcode.IPUT && it.fieldRef?.let { field -> field.definingClass == owner && field.fieldType == "F" } == true
        }
    }
}

internal val AudioTrackWrapperInitFingerprint = method("AudioTrackWrapperInitFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    returns("V")
    params("Landroid/media/AudioTrack;")
    accesses { type("Landroid/media/AudioTimestamp;") }
    custom {
        instructions.any {
            (it.opcode == Opcode.NEW_INSTANCE || it.opcode == Opcode.NEW_ARRAY) &&
                    it.typeRef == "Landroid/media/AudioTimestamp;"
        } && instructions.any {
            it.opcode == Opcode.IPUT_OBJECT && it.fieldRef?.let { field ->
                field.definingClass == owner && field.fieldType == "Landroid/media/AudioTimestamp;"
            } == true
        }
    }
}
