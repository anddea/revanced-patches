/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.video.information

import app.morphe.patches.shared.exactFlags
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method

private val PLAYER_STATUS_NAMES = arrayOf(
    "NEW",
    "PLAYBACK_PENDING",
    "PLAYBACK_LOADED",
    "PLAYBACK_INTERRUPTED",
    "INTERSTITIAL_REQUESTED",
    "INTERSTITIAL_PLAYING",
    "VIDEO_PLAYING",
    "ENDED",
)

internal val PlayerStatusEnumFingerprint = klass("PlayerStatusEnumFingerprint") {
    strings(*PLAYER_STATUS_NAMES)
    custom {
        methods.any { method ->
            method.info.accessFlags.toInt() == (AccessFlags.STATIC or AccessFlags.CONSTRUCTOR) &&
                    PLAYER_STATUS_NAMES.all { method.indexOfFirstString(it) != null }
        }
    }
}

internal val PlayerStatusFingerprint = method("PlayerStatusFingerprint") {
    inClass(PlayerInitFingerprint)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params(PlayerStatusEnumFingerprint.descriptor)
    // The opcode for the first index of the method is sget-object.
    // Even in sufficiently old versions, such as YT 17.34, the opcode for the first index is sget-object.
    opcode(Opcode.SGET_OBJECT)
    calls {
        owner("Lj$/time/Instant;")
        name("plus")
    }
}
