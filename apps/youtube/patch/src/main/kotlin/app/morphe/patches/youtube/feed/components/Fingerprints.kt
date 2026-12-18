/*
 * Copyright (C) 2026 anddea
 * https://github.com/anddea/revanced-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 §7(b) and §7(c) terms that apply to Morphe contributions.
 * Compatibility adaptations from lavinhoque33; modified for Reseam, 2026-12-03.
 */

package app.morphe.patches.youtube.feed.components

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.youtube.utils.resourceid.bar
import app.morphe.patches.youtube.utils.resourceid.barContainerHeight
import app.morphe.patches.youtube.utils.resourceid.captionToggleContainer
import app.morphe.patches.youtube.utils.resourceid.channelListSubMenu
import app.morphe.patches.youtube.utils.resourceid.contentPill
import app.morphe.patches.youtube.utils.resourceid.drawerResults
import app.morphe.patches.youtube.utils.resourceid.expandButtonDown
import app.morphe.patches.youtube.utils.resourceid.filterBarHeight
import app.morphe.patches.youtube.utils.resourceid.horizontalCardList
import app.morphe.patches.youtube.utils.resourceid.relatedChipCloudMargin
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.dex.stringValue
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.types.MethodRef

internal val breakingNewsFingerprint = method("breakingNewsFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    literals(horizontalCardList)
}

internal val captionsButtonFingerprint = method("captionsButtonFingerprint") {
    returns("V")
    params()
    literals(captionToggleContainer)
}

internal val captionsButtonSyntheticFingerprint = method("captionsButtonSyntheticFingerprint") {
    returns("Landroid/view/View;")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL or AccessFlags.BRIDGE or AccessFlags.SYNTHETIC)
    params("Landroid/content/Context;")
    literals(captionToggleContainer)
}

/**
 * Matches the 21.13+ feed overlay state update that guards the captions container.
 */
internal val ModernCaptionsButtonFingerprint = methods("ModernCaptionsButtonFingerprint") {
    returns("V")
    params()
    literals(captionToggleContainer)
}

// The container setup loads the id too, without the null check of the button in front of it.
internal val ModernCaptionsButtonFingerprintMatch0 = ModernCaptionsButtonFingerprint.points {
    opcode(Opcode.IF_EQZ)
    then(within = 5) { literal(captionToggleContainer) }
}.single().previous { opcode(Opcode.IF_EQZ) }

/**
 * Matches the 21.13+ feed overlay setup that initializes the captions' container.
 */
internal val ModernCaptionsButtonSyntheticFingerprint = methods("ModernCaptionsButtonSyntheticFingerprint") {
    literals(captionToggleContainer)
}

// The overlay's large setup method loads the id too, without casting the view.
internal val ModernCaptionsButtonSyntheticFingerprintMatch1 = ModernCaptionsButtonSyntheticFingerprint.points {
    literal(captionToggleContainer)
    then(within = 11) { checkCast("Landroid/view/ViewGroup;") }
}.single()

internal val channelListSubMenuFingerprint = method("channelListSubMenuFingerprint") {
    literals(channelListSubMenu)
}

internal val channelListSubMenuTabletFingerprint = method("channelListSubMenuTabletFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    literals(drawerResults)
}

internal val channelListSubMenuTabletSyntheticFingerprint = method("channelListSubMenuTabletSyntheticFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL or AccessFlags.SYNTHETIC)
    strings("is_horizontal_drawer_context")
}

internal val channelTabBuilderFingerprint = methods("channelTabBuilderFingerprint") {
    returns("Landroid/view/View;")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("Ljava/lang/CharSequence;", "Ljava/lang/CharSequence;", "Z", "L")
}

private val CHANNEL_TAB_SELECTED_PARAMETERS = listOf(
    listOf("I", "Z", "Z", "Z"),
    listOf("I", "Z", "Z"), // ~21.25
    listOf("I"), // ~21.16 and older
)

private fun MethodRef.selectsChannelTab() = returnType == "V" && parameterTypes in CHANNEL_TAB_SELECTED_PARAMETERS

internal val channelTabRendererFingerprint = method("channelTabRendererFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    custom {
        parameterTypes.size in 3..4 && parameterTypes[0].startsWith("L") &&
            parameterTypes[1] == "Ljava/util/List;" && parameterTypes[2] == "I" &&
            (parameterTypes.size == 3 || parameterTypes[3].startsWith("L"))
    }
    opcode(Opcode.IF_EQ, Opcode.RETURN_VOID)
    callsMethod { selectsChannelTab() }
    strings("TabRenderer.content contains SectionListRenderer but the tab does not have a section list controller.")
}

internal val channelTabRendererFingerprintMatch1 = channelTabRendererFingerprint.point {
    opcode(Opcode.IF_EQ)
    then(within = 4) {
        opcode(Opcode.INVOKE_INTERFACE)
        where { methodRef?.selectsChannelTab() == true }
    }
    then { opcode(Opcode.RETURN_VOID) }
}.previous {
    opcode(Opcode.INVOKE_INTERFACE)
    where { methodRef?.selectsChannelTab() == true }
}

internal val contentPillFingerprint = method("contentPillFingerprint") {
    returns("V")
    literals(contentPill)
}

private fun MethodRef.buildsElement() =
    returnType.startsWith("L") && parameterTypes.size == 1 && parameterTypes[0].startsWith("L")

internal val ParseElementFromBufferFingerprint = method("ParseElementFromBufferFingerprint") {
    paramsLike("L", "L", "[B", "L", "L")
    opcode(Opcode.IGET_OBJECT, Opcode.RETURN_OBJECT)
    // IGET_BOOLEAN // 20.07+
    opcodeSequence(Opcode.INVOKE_INTERFACE, Opcode.MOVE_RESULT_OBJECT)
    stringsStartingWith("Failed to parse Element")
    callsMethod { buildsElement() }
}

internal val ParseElementFromBufferFingerprintMatch0 = ParseElementFromBufferFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    then(within = 2) { opcode(Opcode.INVOKE_INTERFACE) }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
}.previous { opcode(Opcode.IGET_OBJECT) }

internal val ParseElementFromBufferFingerprintMatch4 = ParseElementFromBufferFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    then(within = 2) { opcode(Opcode.INVOKE_INTERFACE) }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
    then(within = ANYWHERE) { where { stringValue?.startsWith("Failed to parse Element") == true } }
    then(within = ANYWHERE) {
        opcode(Opcode.INVOKE_STATIC)
        where { methodRef?.buildsElement() == true }
    }
    then(within = 5) { opcode(Opcode.RETURN_OBJECT) }
}.previous {
    opcode(Opcode.INVOKE_STATIC)
    where { methodRef?.buildsElement() == true }
}

internal val filterBarHeightFingerprint = method("filterBarHeightFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    opcodeSequence(
        Opcode.CONST,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT,
        Opcode.IPUT,
    )
    literals(filterBarHeight)
}

internal val filterBarHeightFingerprintMatch3 = filterBarHeightFingerprint.point {
    opcode(Opcode.CONST)
    then { opcode(Opcode.INVOKE_VIRTUAL) }
    then { opcode(Opcode.MOVE_RESULT) }
    then { opcode(Opcode.IPUT) }
}

internal val latestVideosButtonFingerprint = method("latestVideosButtonFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("L", "Z")
    literals(bar)
}

internal val relatedChipCloudFingerprint = method("relatedChipCloudFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    literals(relatedChipCloudMargin)
}

internal val searchResultsChipBarFingerprint = method("searchResultsChipBarFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    opcodeSequence(
        Opcode.CONST,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_OBJECT,
    )
    literals(barContainerHeight)
}

internal val searchResultsChipBarFingerprintMatch4 = searchResultsChipBarFingerprint.point {
    opcode(Opcode.CONST)
    then { opcode(Opcode.INVOKE_VIRTUAL) }
    then { opcode(Opcode.MOVE_RESULT) }
    then { opcode(Opcode.INVOKE_VIRTUAL) }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
}

internal val showMoreButtonParentFingerprint = method("showMoreButtonParentFingerprint") {
    returns("V")
    literals(expandButtonDown)
}

// Every patch resolves this against the class of showMoreButtonParentFingerprint.
internal val showMoreButtonFingerprint = method("showMoreButtonFingerprint") {
    inClass(classTarget("showMoreButtonParentFingerprint class") { showMoreButtonParentFingerprint.method.classDef })
    returns("Landroid/view/View;")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
}

internal val ParseElementFromBufferModernFingerprint = method("ParseElementFromBufferModernFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("L", "L", "[B", "L", "L")
    stringsStartingWith("Failed to parse Element")
    callsMethod { buildsElement() }
}
internal val ParseElementFromBufferModernEmpty = ParseElementFromBufferModernFingerprint.point {
    where { stringValue?.startsWith("Failed to parse Element") == true }
    then(within = ANYWHERE) { opcode(Opcode.INVOKE_STATIC); where { methodRef?.buildsElement() == true } }
    then(within = 5) { opcode(Opcode.RETURN_OBJECT) }
}.previous { opcode(Opcode.INVOKE_STATIC); where { methodRef?.buildsElement() == true } }
