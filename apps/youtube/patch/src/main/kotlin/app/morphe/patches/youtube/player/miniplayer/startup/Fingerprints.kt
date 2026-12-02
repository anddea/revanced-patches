/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

@file:Suppress("SpellCheckingInspection")

package app.morphe.patches.youtube.player.miniplayer.startup

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.returnType
import app.reseam.patch.method
import app.reseam.patch.point

private val showMiniplayerCommandClassFingerprint = method("ShowMiniplayerCommandFingerprint classFingerprint") {
    literals(164817L, 121253L)
}

private val showMiniplayerCommandClass = classTarget("ShowMiniplayerCommandFingerprint class") {
    showMiniplayerCommandClassFingerprint.method.classDef
}

/**
 * 21.43+
 *
 * Matches the resume (Continue watching) check of the show miniplayer command.
 */
internal val ShowMiniplayerCommandFingerprint = method("ShowMiniplayerCommandFingerprint") {
    inClass(showMiniplayerCommandClass)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike("L", "L", "Ljava/util/Map;")
    opcodeSequence(Opcode.INVOKE_DIRECT, Opcode.MOVE_RESULT, Opcode.IF_EQZ)
    custom {
        instructions.any {
            it.opcode == Opcode.INVOKE_DIRECT &&
                    it.methodRef?.let { call -> call.definingClass == owner && call.returnType == "Z" } == true
        }
    }
}

internal val ShowMiniplayerCommandFingerprintMatch2 = ShowMiniplayerCommandFingerprint.point {
    invoke(Opcode.INVOKE_DIRECT) {
        owner(ShowMiniplayerCommandFingerprint.owner)
        returns("Z")
    }
    then { opcode(Opcode.MOVE_RESULT) }
    then { opcode(Opcode.IF_EQZ) }
}

/**
 * 21.42.
 *
 * Matches the resume (Continue watching) flag check of the show miniplayer command.
 */
internal val ShowMiniplayerCommandLegacy2142Fingerprint = method("ShowMiniplayerCommandLegacy2142Fingerprint") {
    inClass(showMiniplayerCommandClass)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike("L", "L", "Ljava/util/Map;")
    opcodeSequence(Opcode.IGET_BOOLEAN, Opcode.IF_EQZ)
    accesses { type("Z") }
}

internal val ShowMiniplayerCommandLegacy2142FingerprintMatch1 = ShowMiniplayerCommandLegacy2142Fingerprint.point {
    opcode(Opcode.IGET_BOOLEAN)
    field { type("Z") }
    then { opcode(Opcode.IF_EQZ) }
}

/**
 * 21.41 and lower.
 *
 * Matches the resume (Continue watching) flag check of the show miniplayer command.
 */
/**
 * Tested on YouTube 18.25.40 ~ 20.05.44
 *
 * This fingerprint is not compatible with YouTube 18.19.36 or earlier
 */
internal val ShowMiniplayerCommandLegacyFingerprint = method("ShowMiniplayerCommandLegacyFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike("L", "Ljava/util/Map;")
    opcodeSequence(Opcode.IF_NEZ, Opcode.IF_EQZ)
    opcode(Opcode.IGET_BOOLEAN)
    accesses { type("Z") }
    // The command IDs occur in the opposite order in older clients.
    literals(164817L, 121253L)
}

internal val ShowMiniplayerCommandLegacyFingerprintMatch3 = ShowMiniplayerCommandLegacyFingerprint.point {
    opcode(Opcode.IF_NEZ)
    then { opcode(Opcode.IF_EQZ) }
    then(within = 6) {
        opcode(Opcode.IGET_BOOLEAN)
        field { type("Z") }
    }
    // 19.28 loads command IDs and an empty string between the flag and its branch.
    then(within = 6) { opcode(Opcode.IF_EQZ) }
}
