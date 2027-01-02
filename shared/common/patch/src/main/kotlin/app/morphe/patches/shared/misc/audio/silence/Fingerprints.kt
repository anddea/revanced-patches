/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 * Compatibility adaptations from lavinhoque33; modified for Reseam, 2026-12-03.
 */

package app.morphe.patches.shared.misc.audio.silence

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.literal
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.stringValue
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point

private val audioSinkFingerprint = method("audioSinkFingerprint") {
    strings("Failed to set playback params")
    custom { instructions.any { it.stringValue == "AudioTrackAudioOutput" || it.stringValue == "DefaultAudioSink" } }
}

private val audioSinkClass = classTarget("audioSinkFingerprint class") { audioSinkFingerprint.method.classDef }

/**
 * DefaultAudioSink's applyAudioProcessorPlaybackParameters,
 * where the silence skipping processor flag is set.
 */
internal val ApplySkipSilenceFingerprint = method("ApplySkipSilenceFingerprint") {
    inClass(audioSinkClass)
    returns("V")
    // YouTube 21.51 adds a boolean parameter to applyAudioProcessorPlaybackParameters.
    custom { parameterTypes == listOf("J") || parameterTypes == listOf("J", "Z") }
    accesses { owner(audioSinkClass.descriptor) }
    opcode(Opcode.IGET_OBJECT, Opcode.IGET_BOOLEAN, Opcode.IPUT_BOOLEAN)
}

internal val ApplySkipSilenceFingerprintMatch1 = ApplySkipSilenceFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    field { owner(audioSinkClass.descriptor) }
    where { fieldRef?.fieldType?.startsWith("L") == true }
    then(within = 3) {
        opcode(Opcode.IGET_BOOLEAN)
        field { owner(audioSinkClass.descriptor) }
    }
}

/**
 * DefaultAudioSink's setSkipSilenceEnabled.
 */
internal val SetSkipSilenceEnabledFingerprint = method("SetSkipSilenceEnabledFingerprint") {
    inClass(audioSinkClass)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("Z")
    // 9.45 adds another boolean setter; only this one writes the flag read by the processor.
    custom {
        val flag = ApplySkipSilenceFingerprintMatch1.field().ref
        instructions.any { it.opcode == Opcode.IPUT_BOOLEAN && it.fieldRef == flag }
    }
}

/**
 * Writes the sink's silence flag to its audio processor, identifying the processor even on legacy players.
 */
internal val SkipSilenceProcessorEnabledFingerprint = method("SkipSilenceProcessorEnabledFingerprint") {
    inClass(audioSinkClass)
    returns("V")
    // YouTube 21.51 adds a boolean parameter alongside J.
    custom { parameterTypes == listOf("J") || parameterTypes == listOf("J", "Z") }
    accesses { owner(audioSinkClass.descriptor) }
    opcode(Opcode.IGET_BOOLEAN, Opcode.IPUT_BOOLEAN)
}

internal val SkipSilenceProcessorEnabledFingerprintMatch1 = SkipSilenceProcessorEnabledFingerprint.point {
    opcode(Opcode.IGET_BOOLEAN)
    field { owner(audioSinkClass.descriptor) }
    then(within = ANYWHERE) { opcode(Opcode.IPUT_BOOLEAN) }
}

private val silenceProcessorClass = classTarget("silence processor class") {
    bytecode.findClass(SkipSilenceProcessorEnabledFingerprintMatch1.field().owner)!!
}

/**
 * Legacy onFlush calculates its silence buffer length from an inlined minimum duration.
 */
internal val LegacySilenceSkippingProcessorFlushFingerprint = method("LegacySilenceSkippingProcessorFlushFingerprint") {
    inClass(silenceProcessorClass)
    returns("V")
    params()
    opcode(Opcode.NEW_ARRAY)
    custom { containsLiteral(100000L) || containsLiteral(150000L) }
}

internal val LegacySilenceSkippingProcessorFlushFingerprintMatch0 = LegacySilenceSkippingProcessorFlushFingerprint.point {
    where { literal == 100000L || literal == 150000L }
    then(within = ANYWHERE) { opcode(Opcode.NEW_ARRAY) }
}.previous { where { literal == 100000L || literal == 150000L } }

/**
 * Legacy queueInput, resolved inside the processor identified by the sink's enabled flag.
 */
internal val LegacySilenceSkippingProcessorQueueInputFingerprint =
    method("LegacySilenceSkippingProcessorQueueInputFingerprint") {
        inClass(silenceProcessorClass)
        exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
        returns("V")
        params("Ljava/nio/ByteBuffer;")
    }

/**
 * Legacy processors compare the absolute sample value with an inlined threshold.
 * The oldest processor does this in both queueInput and its noise scanning method.
 */
internal val LegacySilenceSkippingProcessorNoiseFingerprint = methods("LegacySilenceSkippingProcessorNoiseFingerprint") {
    inClass(silenceProcessorClass)
    calls { owner("Ljava/lang/Math;"); name("abs"); params("I"); returns("I") }
    literals(1024)
}

/**
 * Intermediate processors inline the retention ratio; the oldest ones retain a fixed padding duration.
 */
internal val LegacySilenceSkippingProcessorRetentionFingerprint =
    methods("LegacySilenceSkippingProcessorRetentionFingerprint") {
        inClass(silenceProcessorClass)
        returns("I")
        params("I")
        literals(0.2f.toRawBits().toLong())
    }

/**
 * Constructor of the silence skipping audio processor:
 * minimum silence duration (us), retention ratio, max silence to keep (us), min volume percentage, threshold level.
 * Legacy processors inline these settings and have no such constructor.
 */
internal val SilenceSkippingProcessorConstructorFingerprint = methods("SilenceSkippingProcessorConstructorFingerprint") {
    inClass(silenceProcessorClass)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    params("J", "F", "J", "I", "S")
}

/**
 * Silence skipping processor's queueInput, which receives the decoded audio.
 */
internal val SilenceSkippingProcessorQueueInputFingerprint = method("SilenceSkippingProcessorQueueInputFingerprint") {
    inClass(silenceProcessorClass)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("Ljava/nio/ByteBuffer;")
}

/**
 * Silence skipping processor's isNoise, which compares an audio sample with the silence threshold level.
 */
internal val SilenceSkippingProcessorIsNoiseFingerprint = method("SilenceSkippingProcessorIsNoiseFingerprint") {
    inClass(silenceProcessorClass)
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    returns("Z")
    params("B", "B")
    accesses { owner(silenceProcessorClass.descriptor) }
    opcode(Opcode.IGET_SHORT)
}

internal val SilenceSkippingProcessorIsNoiseFingerprintMatch0 = SilenceSkippingProcessorIsNoiseFingerprint.point {
    opcode(Opcode.IGET_SHORT)
    field { owner(silenceProcessorClass.descriptor) }
}

/**
 * Silence skipping processor's onFlush, the only method without parameters that allocates the silence buffers.
 */
internal val SilenceSkippingProcessorFlushFingerprint = method("SilenceSkippingProcessorFlushFingerprint") {
    inClass(silenceProcessorClass)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params()
    opcode(Opcode.NEW_ARRAY)
}
