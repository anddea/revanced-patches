package app.morphe.patches.shared.customspeed

import app.morphe.patches.music.utils.playservice.is_8_51_or_greater
import app.morphe.patches.music.utils.playservice.versionCheckPatch as musicVersionCheckPatch
import app.morphe.patches.youtube.utils.playservice.is_20_34_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch as youtubeVersionCheckPatch
import app.reseam.patch.ExtMethod
import app.reseam.patch.PointTarget
import app.reseam.patch.after
import app.reseam.patch.alwaysReturn
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.buildInstructions
import app.reseam.patch.dex.regA
import app.reseam.patch.patch
import app.reseam.patch.point

private val MIN_SPEED_LITERAL = 0.25f.toRawBits().toLong()
private val MAX_SPEED_LITERAL = 4.0f.toRawBits().toLong()

/**
 * @param getLength `(I)I`, the number of speeds the menu shows.
 * @param getSize `(I)I`, the number of speeds the menu lists.
 * @param getArray `([F)[F`, the speeds of the menu.
 */
fun customPlaybackSpeedPatch(
    getLength: ExtMethod,
    getSize: ExtMethod,
    getArray: ExtMethod,
    maxSpeed: Float
) = patch {
    dependsOn(youtubeVersionCheckPatch, musicVersionCheckPatch)

    execute {
        ArrayGeneratorFingerprintMatch0.captureAs("length", "I").after {
            capture("length").assign(call(getLength, capture("length")))
        }
        ArrayGeneratorFingerprint.point { invoke { name("size") } }.next { resultOf() }
            .captureAs("size").after { capture("size").assign(call(getSize, capture("size"))) }
        ArrayGeneratorFingerprint.point { field { type("[F") } }
            .captureAs("speeds").after { capture("speeds").assign(call(getArray, capture("speeds"))) }

        // YouTube Music 8.51+ uses the same modern limiter contract as YouTube 20.34+.
        val useNewLimiter = is_20_34_or_greater || is_8_51_or_greater
        val limiterMethods = if (useNewLimiter) {
            listOf(LimiterFingerprint)
        } else {
            listOf(LimiterFallBackFingerprint, LimiterLegacyFingerprint).distinctBy { it.descriptor }
        }

        limiterMethods.forEach { limiter ->
            val limitMin = limiter.point { literal(MIN_SPEED_LITERAL) }
            val limitMax = if (useNewLimiter) {
                limiter.point { literal(MAX_SPEED_LITERAL) }
            } else {
                limitMin.next { opcode(Opcode.CONST_HIGH16) }
            }

            // Code blocks have no float constants, so the limits are loaded by raw instructions.
            limitMin.replaceConstant(0)
            limitMax.replaceConstant(maxSpeed.toRawBits())
        }

        if (is_20_34_or_greater) {
            ServerSideMaxSpeedFeatureFlagFingerprint.alwaysReturn(false)
        }
    }
}

private fun PointTarget.replaceConstant(bits: Int) {
    val register = instruction.regA ?: error("$this loads no register")
    method.method.replaceInstruction(index, buildInstructions { constInt(register, bits) }.single())
}
