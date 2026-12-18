package app.morphe.patches.shared.drc

import app.morphe.extension.shared.patches.bindings.DrcAudioPatch
import app.morphe.patches.shared.formatStreamModelConstructorFingerprint
import app.morphe.patches.shared.overrideFeatureFlag
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.fieldOfType
import app.reseam.patch.patch

fun drcAudioPatch(
    useLatestFingerprint: () -> Boolean = { false },
) = patch {
    execute {
        val loudnessDb = if (useLatestFingerprint()) {
            compressionRatioLoudnessDb
        } else {
            compressionRatioLegacyLoudnessDb
        }.field()
        val format = formatStreamModelClass.fieldOfType(loudnessDb.owner)

        formatStreamModelConstructorFingerprint.after {
            whenTrue(DrcAudioPatch.disableDrcAudio()) { thisObject.field(format).set(loudnessDb, float(0f)) }
        }

        // when the flag is gone (YouTube 21.39 / YT Music 9.40),
        // null the first argument of the unconditional loudness method so it returns a neutral result.
        val flagHooked = overrideFeatureFlag(
            volumeNormalizationConfigFingerprint,
            VOLUME_NORMALIZATION_EXPERIMENTAL_FEATURE_FLAG,
            warnIfMissing = false,
        ) { DrcAudioPatch.disableDrcAudioFeatureFlag(it) }

        if (!flagHooked) {
            if (volumeNormalizationMethodFingerprint.all.isEmpty()) {
                log.warn("\"Disable DRC audio\" is not supported in this version. Use YouTube versions up to 21.39 or YouTube Music versions up to 9.40.")
            } else {
                volumeNormalizationMethodFingerprint.single().before {
                    whenTrue(DrcAudioPatch.disableDrcAudio()) { param(0).assign(nullObject) }
                }
            }
        }
    }
}
