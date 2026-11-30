/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3467
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.shared.misc.audio.silence

import app.morphe.extension.shared.patches.bindings.SkipSilencePatch
import app.reseam.patch.PatchBuilder
import app.reseam.patch.PatchRuntime
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.StringRef

fun skipSilencePatch(
    name: StringRef,
    description: StringRef,
    block: PatchBuilder.() -> Unit,
    targetCompatible: () -> Boolean = { true },
    executeBlock: PatchRuntime.() -> Unit,
) = patch(name) {
    description(description)

    block()

    execute {
        // Older app versions use an older Media3 with a different silence skipping processor.
        if (!targetCompatible()) {
            log.warn("'Skip silence' does not support older legacy app targets.")
            return@execute
        }

        executeBlock()

        ApplySkipSilenceFingerprintMatch1.captureAs("enabled").after {
            capture("enabled").assign(SkipSilencePatch.isSkipSilenceEnabled(capture("enabled")))
        }

        SetSkipSilenceEnabledFingerprint.before {
            param(0).assign(SkipSilencePatch.isSkipSilenceEnabled(param(0)))
        }

        val constructor = SilenceSkippingProcessorConstructorFingerprint.all.singleOrNull()
        if (constructor == null) {
            LegacySilenceSkippingProcessorFlushFingerprintMatch0.captureAs("duration", "J").after {
                capture("duration").assign(SkipSilencePatch.minimumSilenceDurationUs(capture("duration")))
            }

            LegacySilenceSkippingProcessorRetentionFingerprint.forEach {
                point { literal(0.2f.toRawBits().toLong()) }.captureAs("ratio", "F").after {
                    capture("ratio").assign(SkipSilencePatch.silenceRetentionRatio(capture("ratio")))
                }
            }

            LegacySilenceSkippingProcessorNoiseFingerprint.forEach {
                point {
                    invoke { owner("Ljava/lang/Math;"); name("abs"); params("I"); returns("I") }
                    then(within = 3) { literal(1024) }
                }.captureAs("threshold", "S").after {
                    capture("threshold").assign(SkipSilencePatch.adaptiveSilenceThresholdLevel(capture("threshold")))
                }
            }

            LegacySilenceSkippingProcessorQueueInputFingerprint.before {
                SkipSilencePatch.updateSilenceThresholdLevel(param(0))
            }
            LegacySilenceSkippingProcessorFlushFingerprint.before {
                SkipSilencePatch.resetSilenceThresholdLevel()
            }
            return@execute
        }

        constructor.before {
            param(0).assign(SkipSilencePatch.minimumSilenceDurationUs(param(0)))
            param(1).assign(SkipSilencePatch.silenceRetentionRatio(param(1)))
            param(4).assign(SkipSilencePatch.silenceThresholdLevel(param(4)))
        }

        // Lower the silence threshold for quiet audio.
        SilenceSkippingProcessorQueueInputFingerprint.before {
            SkipSilencePatch.updateSilenceThresholdLevel(param(0))
        }

        SilenceSkippingProcessorFlushFingerprint.before {
            SkipSilencePatch.resetSilenceThresholdLevel()
        }

        SilenceSkippingProcessorIsNoiseFingerprintMatch0.captureAs("threshold").after {
            capture("threshold").assign(SkipSilencePatch.adaptiveSilenceThresholdLevel(capture("threshold")))
        }
    }
}
