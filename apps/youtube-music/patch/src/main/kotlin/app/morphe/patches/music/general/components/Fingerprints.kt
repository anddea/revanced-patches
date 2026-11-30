/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 * - inotia00 (https://github.com/inotia00)
 *
 * Licensed under the GNU General Public License v3.0.
 * Modified by lavinhoque33, 2026-10-21.
 *
 * ------------------------------------------------------------------------
 * GPLv3 Section 7 – Additional Terms & Attribution Requirements
 * ------------------------------------------------------------------------
 *
 * This file contains substantial original work by the author(s) listed above.
 *
 * In accordance with Section 7 of the GNU General Public License v3.0,
 * the following additional terms apply to this file:
 *
 * 1. Source Credit Preservation (Section 7(b)): This specific copyright notice
 *    and the list of original authors above must be preserved in any copy
 *    or derivative work. You may add your own copyright notice below it,
 *    but you may not remove the original one.
 *
 * 2. Origin & Modification Marking (Section 7(c)): Modified versions must be
 *    clearly marked as such (e.g., by adding a "Modified by" line or a new
 *    copyright notice) and must not be misrepresented as the original work.
 *
 * 3. Version Control Attribution (Section 7(b)): Any ports or substantial
 *    modifications must retain historical authorship credit in version control
 *    systems (e.g., Git), listing original author(s) appropriately and
 *    modifiers as committers or co-authors.
 *
 * 4. User Interface Attribution (Section 7(b)): Any works containing or
 *    derived from this material must maintain a visible credit or
 *    acknowledgment to the original author(s) within the application's
 *    user interface (e.g., in an "About" or "Credits" section).
 */

package app.morphe.patches.music.general.components

import app.morphe.patches.music.utils.resourceid.chipCloud
import app.morphe.patches.music.utils.resourceid.musicTasteBuilderShelf
import app.morphe.patches.music.utils.resourceid.playerOverlayChip
import app.morphe.patches.music.utils.resourceid.searchButton
import app.morphe.patches.music.utils.resourceid.toolTipContentView
import app.morphe.patches.music.utils.resourceid.topBarMenuItemImageView
import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.returnsLike
import app.reseam.patch.MethodRefMatch
import app.reseam.patch.MethodTarget
import app.reseam.patch.PointMatch
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.descriptor
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points

internal val chipCloudFingerprint = method("chipCloudFingerprint") {
    returns("V")
    opcodeSequence(
        Opcode.CONST,
        Opcode.CONST_4,
        Opcode.INVOKE_STATIC,
        Opcode.MOVE_RESULT_OBJECT
    )
    literals(chipCloud)
}

internal val chipCloudFingerprintMatch3 = chipCloudFingerprint.point {
    opcode(Opcode.CONST)
    then { opcode(Opcode.CONST_4) }
    then { opcode(Opcode.INVOKE_STATIC) }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
}

internal val contentPillFingerprint = method("contentPillFingerprint") {
    returns("V")
    strings("Content pill VE is null")
}

internal val floatingButtonFingerprint = method("floatingButtonFingerprint") {
    inClass(classTarget("floatingButtonParentFingerprint class") { floatingButtonParentFingerprint.method.classDef })
    returns("V")
    paramsLike("L")
    opcodeSequence(Opcode.AND_INT_LIT16)
}

internal val floatingButtonParentFingerprint = method("floatingButtonParentFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PROTECTED or AccessFlags.FINAL)
    paramsLike("L")
    opcodeSequence(Opcode.INVOKE_DIRECT)
    literals(259982244L)
}

private val setVisible: MethodRefMatch.() -> Unit = {
    owner("Landroid/view/MenuItem;")
    name("setVisible")
    params("Z")
    returns("Landroid/view/MenuItem;")
}

/** Matches the history menu item before and after the 9.x menu-class split. */
internal val HistoryMenuItemFingerprint = methods("HistoryMenuItemFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Landroid/view/Menu;")
    literals(getResourceId(ResourceType.ID, "history_menu_item"))
    calls(setVisible)
    opcode(Opcode.RETURN_VOID)
    custom { classDef.methods.size == 4 || classDef.methods.size == 5 }
}.points {
    literal(getResourceId(ResourceType.ID, "history_menu_item"))
    then(within = ANYWHERE) { invoke(block = setVisible) }
    then { opcode(Opcode.RETURN_VOID) }
}.single().method

internal val HistoryMenuItemOfflineTabFingerprint = methods("HistoryMenuItemOfflineTabFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Landroid/view/Menu;")
    literals(
        getResourceId(ResourceType.ID, "offline_settings_menu_item"),
        getResourceId(ResourceType.ID, "history_menu_item"),
    )
    calls(setVisible)
    opcode(Opcode.RETURN_VOID)
}.points {
    literal(getResourceId(ResourceType.ID, "offline_settings_menu_item"))
    then(within = ANYWHERE) { literal(getResourceId(ResourceType.ID, "history_menu_item")) }
    then(within = ANYWHERE) { invoke(block = setVisible) }
    then { opcode(Opcode.RETURN_VOID) }
}

// 9.40: the offline-tab menu method (gmn.b) looks up three menu items and calls setVisible
// on each non-null item (offline settings, offline fallback, history), so the history
// setVisible is the third call before return-void.
internal val HistoryMenuItemOfflineTabV940Fingerprint = methods("HistoryMenuItemOfflineTabV940Fingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Landroid/view/Menu;")
    literals(
        getResourceId(ResourceType.ID, "offline_settings_menu_item"),
        getResourceId(ResourceType.ID, "history_menu_item"),
    )
    calls(setVisible)
    opcode(Opcode.RETURN_VOID)
    custom {
        instructions.count {
            it.methodRef?.descriptor == "Landroid/view/MenuItem;->setVisible(Z)Landroid/view/MenuItem;"
        } >= 3
    }
}.points {
    literal(getResourceId(ResourceType.ID, "offline_settings_menu_item"))
    then(within = ANYWHERE) { literal(getResourceId(ResourceType.ID, "history_menu_item")) }
    then(within = ANYWHERE) { invoke(block = setVisible) }
    then(within = ANYWHERE) { invoke(block = setVisible) }
    then(within = ANYWHERE) { invoke(block = setVisible) }
    then { opcode(Opcode.RETURN_VOID) }
}.single().method

/** The history item's `setVisible` call, right before the method returns. */
internal fun MethodTarget.historyMenuItemSetVisible() = point {
    invoke(block = setVisible)
    then { opcode(Opcode.RETURN_VOID) }
}.previous { invoke(block = setVisible) }

internal val mediaRouteButtonFingerprint = method("mediaRouteButtonFingerprint") {
    returns("Z")
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    stringsContaining("MediaRouteButton")
}

internal val playerOverlayChipFingerprint = method("playerOverlayChipFingerprint") {
    returnsLike("L")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    literals(playerOverlayChip)
}

internal val searchActionViewFingerprint = method("searchActionViewFingerprint") {
    returns("Landroid/view/View;")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    literals(searchButton)
    custom { owner.endsWith("/SearchActionProvider;") }
}

internal val searchBarFingerprint = method("searchBarFingerprint") {
    inClass(classTarget("searchBarParentFingerprint class") { searchBarParentFingerprint.method.classDef })
    returns("V")
    custom {
        instructions.any { it.opcode == Opcode.INVOKE_VIRTUAL && it.methodRef?.name == "setVisibility" }
    }
}

internal val searchBarParentFingerprint = method("searchBarParentFingerprint") {
    returns("Landroid/content/Intent;")
    strings("web_search")
}

internal const val SOUND_SEARCH_BUTTON_FEATURE_FLAG = 45625491L

/**
 * This fingerprint is compatible with YouTube Music 6.48.52 ~ 8.04.53.
 */
internal val soundSearchLegacyFingerprint = method("soundSearchLegacyFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    literals(SOUND_SEARCH_BUTTON_FEATURE_FLAG)
}

/**
 * This fingerprint is compatible with YouTube Music 6.48.52+.
 */
internal val soundSearchFingerprint = method("soundSearchFingerprint") {
    inClass(classTarget("soundSearchConstructorFingerprint class") { soundSearchConstructorFingerprint.method.classDef })
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    opcodeSequence(Opcode.INVOKE_INTERFACE)
}

/**
 * This fingerprint is compatible with YouTube Music 6.48.52+.
 */
internal val soundSearchConstructorFingerprint = method("soundSearchConstructorFingerprint") {
    returns("V")
    exactFlags(AccessFlags.STATIC or AccessFlags.CONSTRUCTOR)
    params()
    literals(208485L)
}

internal val tasteBuilderConstructorFingerprint = method("tasteBuilderConstructorFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    literals(musicTasteBuilderShelf)
}

internal val tasteBuilderSyntheticFingerprint = methods("tasteBuilderSyntheticFingerprint") {
    inClass(classTarget("tasteBuilderConstructorFingerprint class") { tasteBuilderConstructorFingerprint.method.classDef })
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL or AccessFlags.SYNTHETIC)
    paramsLike("L", "Ljava/lang/Object;")
    opcodeSequence(
        Opcode.IF_NEZ,
        Opcode.IGET_OBJECT
    )
}

// 9.40: the taste builder bind method (jdo.d) is now "public final bridge synthetic" instead of "public final synthetic".
internal val tasteBuilderSyntheticV940Fingerprint = method("tasteBuilderSyntheticV940Fingerprint") {
    inClass(classTarget("tasteBuilderConstructorFingerprint class") { tasteBuilderConstructorFingerprint.method.classDef })
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL or AccessFlags.BRIDGE or AccessFlags.SYNTHETIC)
    paramsLike("L", "Ljava/lang/Object;")
    opcodeSequence(
        Opcode.IF_NEZ,
        Opcode.IGET_OBJECT
    )
}

/** The visibility check of the taste builder shelf. */
internal val tasteBuilderVisibilityCheck: PointMatch.() -> Unit = {
    opcode(Opcode.IF_NEZ)
    then { opcode(Opcode.IGET_OBJECT) }
}

internal val tooltipContentViewFingerprint = method("tooltipContentViewFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("L")
    literals(toolTipContentView)
}

internal val topBarMenuItemImageViewFingerprint = method("topBarMenuItemImageViewFingerprint") {
    returns("Landroid/view/View;")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    literals(topBarMenuItemImageView)
}
