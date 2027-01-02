/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.shorts.components

import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.reseam.patch.classTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point

private val reelWatchFragmentMethod = methods("ShortsNavigationBarModeFingerprint parent") {
    literals(getResourceId(ResourceType.LAYOUT, "reel_watch_fragment"))
}

// YouTube 21.51 omits the reel_watch_fragment layout id literal; match by reel_watch_fragment_root instead.
private val reelWatchFragmentRootMethods = methods("ShortsNavigationBarModeFingerprint root parent") {
    literals(getResourceId(ResourceType.ID, "reel_watch_fragment_root"))
}

/**
 * Reads from the configuration of a Shorts page whether the navigation bar is hidden.
 * The first instruction match is the field of the navigation bar settings in the configuration,
 * and the fourth one is the mode of the navigation bar.
 */
internal val ShortsNavigationBarModeFingerprint = method("ShortsNavigationBarModeFingerprint") {
    inClass(
        classTarget("ShortsNavigationBarModeFingerprint parent class") {
            val methods = reelWatchFragmentMethod.all.ifEmpty { reelWatchFragmentRootMethods.all }
            methods.map { it.method.classDef }.distinctBy { it.descriptor }.single()
        }
    )
    opcodeSequence(
        Opcode.IGET_OBJECT,
        Opcode.IF_NEZ,
        Opcode.SGET_OBJECT,
        Opcode.IGET,
        Opcode.INVOKE_STATIC,
        Opcode.MOVE_RESULT,
        Opcode.IF_NEZ,
        Opcode.CONST_4,
        Opcode.ADD_INT_LIT8
    )
    calls { params("I"); returns("I") }
}

private val ShortsNavigationBarModeFingerprintMatch8 = ShortsNavigationBarModeFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    then { opcode(Opcode.IF_NEZ) }
    then { opcode(Opcode.SGET_OBJECT) }
    then {
        opcode(Opcode.IGET)
        field { type("I") }
    }
    then { invoke(Opcode.INVOKE_STATIC) { params("I"); returns("I") } }
    then { opcode(Opcode.MOVE_RESULT) }
    then { opcode(Opcode.IF_NEZ) }
    then { opcode(Opcode.CONST_4) }
    then { opcode(Opcode.ADD_INT_LIT8) }
}

internal val ShortsNavigationBarModeFingerprintMatch3 = ShortsNavigationBarModeFingerprintMatch8
    .previous { opcode(Opcode.CONST_4) }
    .previous { opcode(Opcode.IF_NEZ) }
    .previous { opcode(Opcode.MOVE_RESULT) }
    .previous { opcode(Opcode.INVOKE_STATIC) }
    .previous { opcode(Opcode.IGET) }

internal val ShortsNavigationBarModeFingerprintMatch0 = ShortsNavigationBarModeFingerprintMatch3
    .previous { opcode(Opcode.SGET_OBJECT) }
    .previous { opcode(Opcode.IF_NEZ) }
    .previous { opcode(Opcode.IGET_OBJECT) }
