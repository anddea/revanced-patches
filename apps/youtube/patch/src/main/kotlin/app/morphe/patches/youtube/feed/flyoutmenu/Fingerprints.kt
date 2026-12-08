/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.feed.flyoutmenu

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.returnsLike
import app.morphe.patches.shared.typeMatches
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.reseam.patch.MethodRefMatch
import app.reseam.patch.PointMatch
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.types.MethodRef
import app.reseam.patch.methods
import app.reseam.patch.points

private fun MethodRefMatch.textViewSetText() {
    owner("Landroid/widget/TextView;")
    name("setText")
    params("Ljava/lang/CharSequence;")
    returns("V")
}

private fun PointMatch.contextualMenuItemText() {
    invoke(Opcode.INVOKE_STATIC) { returns("Ljava/lang/CharSequence;") }
    then(within = 4) { checkCast("Landroid/widget/TextView;") }
    then(within = 6) { invoke { textViewSetText() } }
}

internal val ContextualMenuItemBuilderFingerprint = methods("ContextualMenuItemBuilderFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL or AccessFlags.SYNTHETIC)
    returns("V")
    paramsLike("L", "L")
    literals(getResourceId(ResourceType.ATTR, "ytTextPrimary"))
}.points {
    contextualMenuItemText()
    then(within = 8) { invoke(Opcode.INVOKE_STATIC) { returns("I") } }
    then(within = ANYWHERE) { literal(getResourceId(ResourceType.ATTR, "ytTextPrimary")) }
}.single().method

internal val ContextualMenuItemBuilderFingerprintMatch2 = ContextualMenuItemBuilderFingerprint.point {
    contextualMenuItemText()
}

internal val ContextualMenuItemBuilderFingerprintMatch0 = ContextualMenuItemBuilderFingerprintMatch2.previous {
    invoke(Opcode.INVOKE_STATIC) { returns("Ljava/lang/CharSequence;") }
}

private val MENU_ITEM_PARAMETERS = listOf("L", "Ljava/lang/Object;", "L", "L")

private fun MethodRef.buildsMenuItems() =
    typeMatches(returnType, "L") &&
            parameterTypes.size == MENU_ITEM_PARAMETERS.size &&
            parameterTypes.zip(MENU_ITEM_PARAMETERS).all { (actual, declared) -> typeMatches(actual, declared) }

/**
 * Lists the items of a menu for the popup menus.
 */
internal val MenuItemListBuilderFingerprint = method("MenuItemListBuilderFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    returnsLike("L")
    paramsLike(*MENU_ITEM_PARAMETERS.toTypedArray())
    calls { owner("Ljava/util/List;"); name("iterator"); params(); returns("Ljava/util/Iterator;") }
    calls { owner("Ljava/util/Iterator;"); name("hasNext"); params(); returns("Z") }
    calls { owner("Ljava/util/Iterator;"); name("next"); params(); returns("Ljava/lang/Object;") }
    opcodeSequence(Opcode.MOVE_RESULT_OBJECT, Opcode.CHECK_CAST, Opcode.INVOKE_STATIC, Opcode.MOVE_RESULT_OBJECT)
    callsMethod { buildsMenuItems() }
    calls { params("Ljava/lang/Iterable;") }
}

internal val MenuItemListBuilderFingerprintMatch7 = MenuItemListBuilderFingerprint.point {
    invoke { owner("Ljava/util/List;"); name("iterator"); params(); returns("Ljava/util/Iterator;") }
    then(within = ANYWHERE) { invoke { owner("Ljava/util/Iterator;"); name("hasNext"); params(); returns("Z") } }
    then(within = ANYWHERE) { invoke { owner("Ljava/util/Iterator;"); name("next"); params(); returns("Ljava/lang/Object;") } }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
    then { opcode(Opcode.CHECK_CAST) }
    then {
        opcode(Opcode.INVOKE_STATIC)
        where { methodRef?.buildsMenuItems() == true }
    }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
    then { invoke { params("Ljava/lang/Iterable;") } }
}

internal val MenuItemListBuilderFingerprintMatch4 =
    MenuItemListBuilderFingerprintMatch7.previous { opcode(Opcode.CHECK_CAST) }

/**
 * Adds the items of the toolbar menu, such as the overflow menu of a playlist page.
 */
internal val ActionBarMenuBuilderFingerprint = method("ActionBarMenuBuilderFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    returns("V")
    calls { owner("Landroid/util/SparseArray;"); name("size"); params(); returns("I") }
    calls { owner("Landroid/view/MenuInflater;"); name("inflate"); params("I", "Landroid/view/Menu;"); returns("V") }
    calls {
        owner("Landroid/view/Menu;")
        name("add")
        params("I", "I", "I", "Ljava/lang/CharSequence;")
        returns("Landroid/view/MenuItem;")
    }
}

internal val ActionBarMenuBuilderFingerprintMatch2 = ActionBarMenuBuilderFingerprint.point {
    invoke { owner("Landroid/util/SparseArray;"); name("size"); params(); returns("I") }
    then(within = ANYWHERE) {
        invoke { owner("Landroid/view/MenuInflater;"); name("inflate"); params("I", "Landroid/view/Menu;"); returns("V") }
    }
    then(within = ANYWHERE) {
        invoke {
            owner("Landroid/view/Menu;")
            name("add")
            params("I", "I", "I", "Ljava/lang/CharSequence;")
            returns("Landroid/view/MenuItem;")
        }
    }
}
