/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.music.player.components

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point

/**
 * Matches the miniplayer method that animates its colors back to the color in its color field.
 * It compares the color last applied with the color field, and if they differ,
 * saves the color field as the color applied and animates to it for 200 Ms.
 * The second instruction match reads the color field.
 */
internal fun miniplayerResetColorsFingerprint(miniplayerClass: String) = method("miniplayerResetColorsFingerprint") {
    inClass(klass(miniplayerClass))
    returns("V")
    params()
    opcodeSequence(Opcode.IGET, Opcode.IGET, null, Opcode.IF_EQ, Opcode.IPUT)
    literals(200L)
    accesses { owner(miniplayerClass); type("I") }
}

internal fun miniplayerResetColorsFingerprintMatch1(miniplayerClass: String) =
    miniplayerResetColorsFingerprint(miniplayerClass).point {
        opcode(Opcode.IGET)
        field { owner(miniplayerClass); type("I") }
        then {
            opcode(Opcode.IGET)
            field { owner(miniplayerClass); type("I") }
        }
        then { literal(200L) }
        then { opcode(Opcode.IF_EQ) }
        then {
            opcode(Opcode.IPUT)
            field { owner(miniplayerClass); type("I") }
        }
    }
        .previous { opcode(Opcode.IF_EQ) }
        .previous { literal(200L) }
        .previous {
            opcode(Opcode.IGET)
            field { owner(miniplayerClass); type("I") }
        }

/**
 * 9.03+
 */
internal val MiniplayerEmptyTextFingerprint = methods("MiniplayerEmptyTextFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    returns("V")
    literals(getResourceId(ResourceType.STRING, "mini_player_default_text"))
}
