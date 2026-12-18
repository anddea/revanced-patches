/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 * Compatibility adaptations from lavinhoque33; modified for Reseam, 2026-12-03.
 */

package app.morphe.patches.youtube.general.formfactor

import app.morphe.patches.shared.exactFlags
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.opcode
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.types.MethodRef

internal val formFactorEnumConstructorFingerprint = method("formFactorEnumConstructorFingerprint") {
    exactFlags(AccessFlags.STATIC or AccessFlags.CONSTRUCTOR)
    strings(
        "UNKNOWN_FORM_FACTOR",
        "SMALL_FORM_FACTOR",
        "LARGE_FORM_FACTOR",
        "AUTOMOTIVE_FORM_FACTOR",
    )
}

internal val widthDpUIFingerprint = method("widthDpUIFingerprint") {
    returns("I")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    custom {
        val shape = instructions.map { if (it.opcode == Opcode.GOTO) Opcode.RETURN else it.opcode }
        val pattern = listOf(Opcode.IF_NEZ, Opcode.CONST_4, Opcode.RETURN,
            Opcode.CONST_16, Opcode.IF_GE, Opcode.CONST_4, Opcode.RETURN,
            Opcode.CONST_16, Opcode.IF_GE, Opcode.CONST_4, Opcode.RETURN,
            Opcode.CONST_16, Opcode.IF_GE, Opcode.CONST_4, Opcode.RETURN,
            Opcode.CONST_4, Opcode.RETURN)
        shape.windowed(pattern.size).any { it == pattern }
    }
    literals(480L, 600L, 720L)
}

private val listGet = MethodRef("Ljava/util/List;", "get", "(I)Ljava/lang/Object;")

internal val RepeatedItemSectionRendererFingerprint = method("RepeatedItemSectionRendererFingerprint") {
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    returns("V")
    strings("Number of sectionList models must be equal to the number of section states")
    accesses { type("Ljava/util/List;") }
    calls(listGet)
    opcodeSequence(
        Opcode.IGET_OBJECT,
        Opcode.INVOKE_INTERFACE,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.CHECK_CAST,
        Opcode.INVOKE_VIRTUAL,
        Opcode.INSTANCE_OF,
        Opcode.IF_EQZ,
        Opcode.CHECK_CAST,
        Opcode.IGET_OBJECT,
    )
}

internal val RepeatedItemSectionRendererFingerprintMatch1 = RepeatedItemSectionRendererFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    field { type("Ljava/util/List;") }
    then { invoke(Opcode.INVOKE_INTERFACE) { owner(listGet.definingClass); name(listGet.name); params("I"); returns("Ljava/lang/Object;") } }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
    then { opcode(Opcode.CHECK_CAST) }
    then { opcode(Opcode.INVOKE_VIRTUAL) }
    then { opcode(Opcode.INSTANCE_OF) }
    then { opcode(Opcode.IF_EQZ) }
    then { opcode(Opcode.CHECK_CAST) }
    then { opcode(Opcode.IGET_OBJECT) }
}.previous { opcode(Opcode.INVOKE_INTERFACE) }

private val ResponsiveContainerPropertiesToStringFingerprint =
    method("ResponsiveContainerPropertiesToStringFingerprint") {
        name("toString")
        strings("ResponsiveContainerProperties{usingResponsiveContainerConfiguration=")
    }

/**
 * Picks the responsive container properties by the width and height of a container.
 * Since 21.30 the home feed lays out its items by the size class of the picked properties.
 */
internal val getResponsiveContainerPropertiesFingerprint = method("getResponsiveContainerPropertiesFingerprint") {
    returns(ResponsiveContainerPropertiesToStringFingerprint.owner)
    params("I", "I")
}
