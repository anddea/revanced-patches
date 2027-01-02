/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3942
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.interaction.searchcomments

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.types.Instruction

private val panelHeader
    get() = getResourceId(ResourceType.ID, "panel_header")

private val closeButton
    get() = getResourceId(ResourceType.ID, "close_button")

private val panelSubheader
    get() = getResourceId(ResourceType.ID, "panel_subheader")

/**
 * Sets up the header of an engagement panel, such as the comments panel.
 */
internal val PanelSubheaderFingerprint = method("PanelSubheaderFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    returns("V")
    literals(panelHeader, closeButton, panelSubheader)
    calls { name("removeAllViews") }
}

// Match the close-button lookup rather than the optional subheader setup.
internal val PanelSubheaderCloseButtonLookup = PanelSubheaderFingerprint.point { literal(closeButton) }
    .next { invokeVirtual { name("findViewById") } }

/**
 * A method of the controller of a section list, such as the list of the comments panel.
 */
internal val SectionListControllerFingerprint = method("SectionListControllerFingerprint") {
    strings("Number of sectionList models must be equal to the number of section states")
}

private val sectionListControllerClass = classTarget("SectionListControllerFingerprint class") {
    SectionListControllerFingerprint.method.classDef
}

/**
 * Creates the controller of a section list. The match is the write of the list view.
 */
internal val SectionListControllerConstructorFingerprint = method("SectionListControllerConstructorFingerprint") {
    inClass(sectionListControllerClass)
    name("<init>")
    // YouTube 21.51 narrows the stored list view field from View to RecyclerView.
    custom {
        instructions.any {
            it.opcode == Opcode.IPUT_OBJECT &&
                (it.fieldRef?.fieldType == "Landroid/view/View;" ||
                    it.fieldRef?.fieldType == "Landroid/support/v7/widget/RecyclerView;")
        }
    }
    opcode(Opcode.IPUT_OBJECT, Opcode.RETURN_VOID)
}

internal val SectionListControllerConstructorFingerprintMatch0 = SectionListControllerConstructorFingerprint.point {
    opcode(Opcode.IPUT_OBJECT)
    where {
        fieldRef?.fieldType == "Landroid/view/View;" ||
            fieldRef?.fieldType == "Landroid/support/v7/widget/RecyclerView;"
    }
}

// Morphe matched the last of these (MatchAfterLast).
internal val SectionListControllerConstructorFingerprintMatch1 =
    SectionListControllerConstructorFingerprint.points { opcode(Opcode.RETURN_VOID) }

private fun Instruction.checksContinuation() = opcode == Opcode.INVOKE_VIRTUAL && methodRef?.let {
    it.returnType == "Z" && it.parameterTypes.size == 1 && it.parameterTypes[0].startsWith("L")
} == true

private fun Instruction.reloads() = opcode == Opcode.INVOKE_VIRTUAL && methodRef?.let {
    it.returnType == "V" && it.parameterTypes.isEmpty()
} == true

/**
 * Refreshes a section list. If the list has a reload continuation, as the comments have
 * for their sort order, the list is reloaded with it.
 * The first match reads the reload continuation type, the second checks that the list has
 * a continuation of the type, and the last reloads the list with it.
 */
internal val SectionListRefreshFingerprint = method("SectionListRefreshFingerprint") {
    inClass(sectionListControllerClass)
    exactFlags(AccessFlags.PUBLIC)
    returns("V")
    params()
    custom {
        instructions.size > 4 &&
                instructions[0].opcode == Opcode.SGET_OBJECT &&
                instructions[1].checksContinuation() &&
                instructions[2].opcode == Opcode.MOVE_RESULT &&
                instructions[3].opcode == Opcode.IF_EQZ &&
                instructions[4].reloads()
    }
}

internal val SectionListRefreshFingerprintMatch0 = SectionListRefreshFingerprint.point { opcode(Opcode.SGET_OBJECT) }

internal val SectionListRefreshFingerprintMatch1 = SectionListRefreshFingerprintMatch0.next { where { checksContinuation() } }

internal val SectionListRefreshFingerprintMatch4 = SectionListRefreshFingerprintMatch1.next {
    opcode(Opcode.MOVE_RESULT)
    then { opcode(Opcode.IF_EQZ) }
    then { where { reloads() } }
}

/** Older section-list controllers expose the list through an abstract getter. */
internal val SectionListViewFingerprint = method("SectionListViewFingerprint") {
    inClass(sectionListControllerClass)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.ABSTRACT)
    returns("Landroid/view/View;")
    params()
}

/** The older controller has no View field in its constructor. */
internal val SectionListLegacyConstructorFingerprint = method("SectionListLegacyConstructorFingerprint") {
    inClass(sectionListControllerClass)
    name("<init>")
    opcode(Opcode.RETURN_VOID)
}

// Morphe matched the last of these (MatchAfterLast).
internal val SectionListLegacyConstructorFingerprintMatch0 =
    SectionListLegacyConstructorFingerprint.points { opcode(Opcode.RETURN_VOID) }
