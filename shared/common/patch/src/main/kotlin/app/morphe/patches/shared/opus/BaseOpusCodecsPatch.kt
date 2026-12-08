package app.morphe.patches.shared.opus

import app.morphe.extension.shared.patches.bindings.OpusCodecPatch
import app.reseam.patch.after
import app.reseam.patch.patch
import app.reseam.patch.point

fun baseOpusCodecsPatch() = patch {
    execute {
        val opusCodecs = codecReferenceFingerprint.point { invokeStatic { returns("Ljava/util/Set;") } }.callee()

        codecSelectorFingerprintMatch3.captureAs("codecs").after {
            whenTrue(OpusCodecPatch.enableOpusCodec()) { capture("codecs").assign(call(opusCodecs)) }
        }
    }
}
