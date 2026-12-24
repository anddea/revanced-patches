/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 *
 * Modified by lavinhoque33, 2026-10-13.
 * Compatibility adaptations from lavinhoque33; modified for Reseam, 2026-12-03.
 */

package app.morphe.patches.youtube.utils.playertype

import app.morphe.extension.youtube.patches.utils.bindings.PlayerControlsPatch
import app.morphe.patches.shared.overrideLiteralResult
import app.morphe.patches.shared.overrideResult
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.playservice.is_20_29_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_04_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_36_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_41_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.reseam.patch.classTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.points

private val NewPlayerTypeEnumFeatureFlagFingerprint = methods("NewPlayerTypeEnumFeatureFlagFingerprint") {
    literals(45698813)
}

private val NewPlayerTypeEnumFeatureFlagFingerprintMatch0 = NewPlayerTypeEnumFeatureFlagFingerprint.points {
    literal(45698813)
}

private val NewPlayerOverlaysFeatureFlagFingerprint = methods("NewPlayerOverlaysFeatureFlagFingerprint") {
    returns("Z")
    params()
    literals(45752335L)
}

private val NewPlayerOverlaysFeatureFlagFingerprintMatch0 = NewPlayerOverlaysFeatureFlagFingerprint.points {
    literal(45752335L)
}

// Ported from Morphe c3431a3 (#3649).
private val AutonavEndscreenOverlayFingerprint = method("AutonavEndscreenOverlayFingerprint") {
    returns("Ljava/lang/String;")
    params()
    strings("player_overlay_player_autonav_endscreen")
}

private val autonavEndscreenOverlayClass = classTarget("autonavEndscreenOverlayClass") {
    AutonavEndscreenOverlayFingerprint.method.classDef
}

// YouTube 21.39 also inlines the flag into methods that are not flag getters.
// The getters hooked by NewPlayerOverlaysFeatureFlagFingerprint are left out.
private val NewPlayerOverlaysInlinedFlagSites = methods("NewPlayerOverlaysInlinedFlagSites") {
    literals(45752335L)
    custom { !(returnType == "Z" && parameterTypes.isEmpty()) }
}.points {
    literal(45752335L)
    then(within = 3) { invoke { hasParam("J"); returns("Z") } }
    then { opcode(Opcode.MOVE_RESULT) }
}

internal val legacyPlayerStatePatch = patch {
    dependsOn(
        sharedExtensionPatch,
        versionCheckPatch,
    )

    execute {
        if (is_21_36_or_greater) {
            NewPlayerTypeEnumFeatureFlagFingerprintMatch0.forEach {
                overrideLiteralResult { PlayerControlsPatch.forcePlayerSeekbar(it) }
            }
        } else if (is_20_29_or_greater) {
            // Client flag that interferes with background playback of some video types.
            // Exact purpose is not clear and it's used in ~ 100 locations.
            // Flag cannot be forced off with 21.36+ or the player seekbar is missing.
            //
            // Edit: This override may not be needed and only 45752335L override might be needed.
            NewPlayerTypeEnumFeatureFlagFingerprintMatch0.forEach {
                overrideLiteralResult { bool(false) }
            }
        }

        // If NewPlayerTypeEnumFeatureFlagFingerprint is overridden then must also
        // force off new player control flags otherwise player has no buttons visible.
        if (is_21_04_or_greater && !is_21_41_or_greater) {
            // Keep the real value for the autonav end screen.
            val flagMethods = NewPlayerOverlaysFeatureFlagFingerprint.all
            NewPlayerOverlaysFeatureFlagFingerprintMatch0.forEach {
                overrideLiteralResult { PlayerControlsPatch.disableNewPlayerOverlays(it) }
            }

            if (is_21_36_or_greater) {
                // With the flag off, the autonav end screen is laid out over the miniplayer
                // as if it was the full player, so it is given the value the app has.
                val flagReads = autonavEndscreenOverlayClass.methods("autonavEndscreenOverlayMethods") { }.points {
                    where {
                        val reference = methodRef
                        opcode == Opcode.INVOKE_VIRTUAL && reference != null && flagMethods.any {
                            reference.definingClass == it.owner &&
                                    reference.name == it.name &&
                                    reference.returnType == "Z" &&
                                    reference.parameterTypes.isEmpty()
                        }
                    }
                    then { opcode(Opcode.MOVE_RESULT) }
                }.all
                check(flagReads.isNotEmpty()) { "Did not apply autonav end screen changes" }
                flagReads.forEach { read -> read.overrideResult { PlayerControlsPatch.getOriginalNewPlayerOverlays(it) } }
            }

            NewPlayerOverlaysInlinedFlagSites.forEach { overrideResult { bool(false) } }
        }
    }
}
