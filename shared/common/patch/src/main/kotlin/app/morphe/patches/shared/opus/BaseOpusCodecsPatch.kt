package app.morphe.patches.shared.opus

import app.morphe.extension.shared.patches.bindings.OpusCodecPatch
import app.reseam.patch.after
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.opcode
import app.reseam.patch.patch
import app.reseam.patch.point

fun baseOpusCodecsPatch() = patch {
    execute {
        val opusCodecs = codecReferenceFingerprint.point { invokeStatic { returns("Ljava/util/Set;") } }.callee()
        val hasLegacySequence = codecSelectorFingerprint.method.instructions.windowed(4).any {
            it[0].opcode == Opcode.NEW_INSTANCE &&
                it[1].opcode == Opcode.NEW_INSTANCE &&
                it[2].opcode == Opcode.INVOKE_STATIC &&
                it[3].opcode == Opcode.MOVE_RESULT_OBJECT
        }
        val codecsMatch = if (hasLegacySequence) {
            codecSelectorFingerprintMatch3
        } else {
            codecSelectorFingerprintProviderMatch5
        }

        codecsMatch.captureAs("codecs").after {
            whenTrue(OpusCodecPatch.enableOpusCodec()) { capture("codecs").assign(call(opusCodecs)) }
        }
    }
}
