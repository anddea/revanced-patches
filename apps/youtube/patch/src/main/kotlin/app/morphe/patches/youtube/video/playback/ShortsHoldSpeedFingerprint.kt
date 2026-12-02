/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.video.playback

import app.morphe.patches.shared.ANYWHERE
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.method
import app.reseam.patch.point

private val SPEEDMASTER_SPEED = 2.0f.toRawBits().toLong()

/**
 * Plays a Short faster while the screen is held, at 2.0x, unless it already plays at 2.0x,
 * and shows "2x" above the player. Logs the gesture with its own id. 21.11+
 */
internal val SpeedmasterStartFingerprint = method("SpeedmasterStartFingerprint") {
    literals(307700L, SPEEDMASTER_SPEED)
    calls { params("F"); returns("V") }
    custom {
        instructions.any {
            it.opcode == Opcode.INVOKE_VIRTUAL && it.methodRef?.let { call ->
                call.parameterTypes == listOf("F") && call.returnType == "V"
            } == true
        }
    }
}

internal val SpeedmasterStartFingerprintMatch1 = SpeedmasterStartFingerprint.point {
    literal(307700L)
    then(within = ANYWHERE) { literal(SPEEDMASTER_SPEED) }
}
