/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 * - Jav1x (https://github.com/Jav1x)
 *
 * Licensed under the GNU General Public License v3.0.
 *
 * ------------------------------------------------------------------------
 * GPLv3 Section 7 – Additional Terms & Attribution Requirements
 * ------------------------------------------------------------------------
 *
 * This file contains substantial original work by the author(s) listed above.
 *
 * In accordance with Section 7 of the GNU General Public License v3.0,
 * the following additional terms apply to this file:
 *
 * 1. Source Credit Preservation (Section 7(b)): This specific copyright notice
 *    and the list of original authors above must be preserved in any copy
 *    or derivative work. You may add your own copyright notice below it,
 *    but you may not remove the original one.
 *
 * 2. Origin & Modification Marking (Section 7(c)): Modified versions must be
 *    clearly marked as such (e.g., by adding a "Modified by" line or a new
 *    copyright notice) and must not be misrepresented as the original work.
 *
 * 3. Version Control Attribution (Section 7(b)): Any ports or substantial
 *    modifications must retain historical authorship credit in version control
 *    systems (e.g., Git), listing original author(s) appropriately and
 *    modifiers as committers or co-authors.
 *
 * 4. User Interface Attribution (Section 7(b)): Any works containing or
 *    derived from this material must maintain a visible credit or
 *    acknowledgment to the original author(s) within the application's
 *    user interface (e.g., in an "About" or "Credits" section).
 */

package app.morphe.patches.youtube.video.voiceovertranslation

import app.morphe.extension.youtube.patches.voiceovertranslation.bindings.VotOriginalVolumePatch
import app.reseam.patch.PatchRuntime
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.dex.typeRef
import app.reseam.patch.method
import app.reseam.patch.methodTarget
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.replace
import app.reseam.patch.types.FieldRef

// Two audio sinks set the track volume this way; the hook goes on the one the class loader meets first.
private val AudioTrackSetVolumeMethodFingerprint = method("AudioTrackSetVolumeMethodFingerprint") {
    returns("V")
    params()
    calls {
        owner("Landroid/media/AudioTrack;")
        name("setVolume")
        params("F")
        returns("I")
    }
    firstInAppOrder()
}

// AudioSink.handleBuffer. Never match by an obfuscated method or class name.
private val audioBuffers = methods("VotAudioSinkBuffers") {
    params("Ljava/nio/ByteBuffer;", "J", "I")
    returns("Z")
    custom {
        classDef.methods.any { sibling ->
            sibling.instructions.any {
                it.methodRef?.let { call ->
                    call.definingClass == "Landroid/media/AudioTrack;" && call.name == "write"
                } == true
            }
        }
    }
}

// Keep the input and output references across R8's parameter reuse.
// If the Media3 decoder layout differs, the sink alone remains usable.
private const val OPUS = "Landroidx/media3/decoder/opus/OpusDecoder;"
private const val OUTPUT = "Landroidx/media3/decoder/SimpleDecoderOutputBuffer;"
private const val INPUT = "Landroidx/media3/decoder/DecoderInputBuffer;"

private fun PatchRuntime.observeOpus() {
    val codec = bytecode.findClass(OPUS) ?: return
    val output = bytecode.findClass(OUTPUT) ?: return
    val data = output.fields.singleOrNull { it.name == "data" && it.fieldType == "Ljava/nio/ByteBuffer;" } ?: return
    val stamp = bytecode.findClass(INPUT)?.fields?.singleOrNull { it.name == "timeUs" && it.fieldType == "J" } ?: return
    val decode = codec.methods.singleOrNull { candidate ->
        val params = candidate.parameterTypes
        params.size == 3 && params[0] == INPUT && params[2] == "Z" && candidate.returnType.startsWith("L") &&
            candidate.instructions.any { it.opcode == Opcode.CHECK_CAST && it.typeRef == OUTPUT } &&
            candidate.instructions.any { it.methodRef?.name == "opusDecode" }
    } ?: return
    val constructor = codec.methods.singleOrNull { m ->
        m.name == "<init>" && m.instructions.count { it.opcode == Opcode.NEW_ARRAY && it.typeRef == "[$OUTPUT" } == 1
    } ?: return
    val init = methodTarget("Opus output pool") { constructor }
    init.point { where { opcode == Opcode.NEW_ARRAY && typeRef == "[$OUTPUT" } }
        .captureAs("outputs", "[$OUTPUT").after {
            capture("outputs").assign(VotOriginalVolumePatch.outputPool(capture("outputs")).cast("[$OUTPUT"))
        }
    val worker = codec.superclass?.let { bytecode.findClass(it) }?.methods?.singleOrNull { m ->
        m.returnType == "Z" && m.parameterTypes.isEmpty() && m.instructions.count {
            it.methodRef?.name == "isEndOfStream" && it.methodRef?.returnType == "Z"
        } == 1 && m.instructions.any { it.methodRef?.name == decode.name && it.methodRef?.parameterTypes == decode.parameterTypes }
    }
    if (worker != null) {
        methodTarget("VOT decoder end") { worker }.point {
            invoke(Opcode.INVOKE_VIRTUAL, Opcode.INVOKE_VIRTUAL_RANGE) { name("isEndOfStream") }
        }.next { resultOf() }.captureAs("finished", "Z").after {
            whenTrue(capture("finished")) { VotOriginalVolumePatch.finished(thisObject) }
        }
    }
    val original = decode.clone("patch_decodeOpus")
    val originalTarget = methodTarget("patch_decodeOpus") { original }
    methodTarget("VOT Opus decoder") { decode }.replace {
        val error = thisObject.call(originalTarget, param(0), param(1), param(2))
        whenNull(error) {
            VotOriginalVolumePatch.decoded(
                thisObject,
                param(1).cast(OUTPUT).field(FieldRef(OUTPUT, data.name, data.fieldType)),
                param(0).field(FieldRef(INPUT, stamp.name, stamp.fieldType)),
                param(2),
            )
        }
        returnValue(error)
    }
}

val votOriginalVolumeBytecodePatch = patch {
    dependsOn(voiceOverTranslationBytecodePatch)

    execute {
        observeOpus()
        audioBuffers.all.forEach { target ->
            target.before {
                whenTrue(VotOriginalVolumePatch.waitForSpeech(thisObject, param(0), param(1))) { returnFalse() }
                param(0).assign(VotOriginalVolumePatch.audioBuffer(param(0)))
            }
        }
        AudioTrackSetVolumeMethodFingerprint.point {
            invoke(Opcode.INVOKE_VIRTUAL, Opcode.INVOKE_VIRTUAL_RANGE) {
                owner("Landroid/media/AudioTrack;")
                name("setVolume")
                params("F")
                returns("I")
            }
        }.captureArgumentAs("audioTrack", 0).captureArgumentAs("volume", 1).before {
            capture("volume").assign(VotOriginalVolumePatch.applyVolumeMultiplier(capture("audioTrack"), capture("volume")))
        }
    }
}
