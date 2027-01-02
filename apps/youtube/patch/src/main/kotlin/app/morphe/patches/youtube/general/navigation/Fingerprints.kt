/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 *
 * Licensed under the GNU General Public License v3.0.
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
 * Compatibility adaptations from lavinhoque33; modified for Reseam, 2026-12-03.
 */

package app.morphe.patches.youtube.general.navigation

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.mapping.ResourceType.COLOR
import app.morphe.patches.shared.mapping.ResourceType.ID
import app.morphe.patches.shared.mapping.getResourceId
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.typeMatches
import app.morphe.patches.youtube.utils.YOUTUBE_PIVOT_BAR_CLASS_TYPE
import app.morphe.patches.youtube.utils.resourceid.actionBarSearchResultsViewMic
import app.morphe.patches.youtube.utils.resourceid.newContentCount
import app.morphe.patches.youtube.utils.resourceid.newContentDot
import app.morphe.patches.youtube.utils.resourceid.searchQuery
import app.morphe.patches.youtube.utils.resourceid.ytFillBell
import app.morphe.patches.youtube.utils.resourceid.ytOutlineLibrary
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.dex.typeRef
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.types.Instruction
import app.reseam.patch.types.MethodRef

internal const val UNKNOWN_STRING = "UNKNOWN"
internal const val SEARCH_STRING = "SEARCH"
internal const val TAB_ACTIVITY_STRING = "TAB_ACTIVITY"
internal const val TAB_ACTIVITY_CAIRO_STRING = "TAB_ACTIVITY_CAIRO"

internal val AnimatedNavigationTabsFeatureFlagFingerprint = methods("AnimatedNavigationTabsFeatureFlagFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Z")
    literals(45680008L)
}

internal val CollapsingToolbarLayoutFeatureFlagFingerprint = method("CollapsingToolbarLayoutFeatureFlagFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Z")
    params()
    literals(45736608L)
}

internal val CollapsingToolbarLayoutFeatureFlagFingerprintMatch0 =
    CollapsingToolbarLayoutFeatureFlagFingerprint.point { literal(45736608L) }

internal val ActionBarSearchResultsFingerprint = method("ActionBarSearchResultsFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Landroid/view/View;")
    literals(actionBarSearchResultsViewMic, searchQuery)
}

internal val ImageEnumConstructorFingerprint = method("ImageEnumConstructorFingerprint") {
    returns("V")
    strings(
        UNKNOWN_STRING,
        SEARCH_STRING,
        TAB_ACTIVITY_STRING
    )
}

internal val PivotBarBuilderFingerprint = method("PivotBarBuilderFingerprint") {
    returns("V")
    name("<init>")
    literals(newContentCount, newContentDot)
    custom { classDef.fields.any { it.fieldType.endsWith("/PivotBar;") } }
}

private fun Instruction.isItemConstructorCall(owner: String) =
    opcode == Opcode.INVOKE_DIRECT_RANGE &&
            methodRef?.let { it.definingClass == owner && it.name == "<init>" && it.returnType == "V" } == true

internal val PivotBarRendererFingerprint = method("PivotBarRendererFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    paramsLike("L")
    returns("Lj$/util/Optional;")
    literals(117501096L)
    opcode(Opcode.IF_NE, Opcode.CHECK_CAST, Opcode.RETURN_OBJECT)
    custom { instructions.any { it.isItemConstructorCall(owner) } }
}

internal val PivotBarRendererFingerprintMatch2 = PivotBarRendererFingerprint.point {
    literal(117501096L)
    then(within = ANYWHERE) { opcode(Opcode.IF_NE) }
    then(within = ANYWHERE) { opcode(Opcode.CHECK_CAST) }
}

internal val PivotBarRendererFingerprintMatch3 = PivotBarRendererFingerprint.point {
    literal(117501096L)
    then(within = ANYWHERE) { opcode(Opcode.IF_NE) }
    then(within = ANYWHERE) { opcode(Opcode.CHECK_CAST) }
    then(within = ANYWHERE) { where { isItemConstructorCall(PivotBarRendererFingerprint.owner) } }
}

internal val PivotBarRendererFingerprintMatch4 = PivotBarRendererFingerprint.point {
    literal(117501096L)
    then(within = ANYWHERE) { opcode(Opcode.IF_NE) }
    then(within = ANYWHERE) { opcode(Opcode.CHECK_CAST) }
    then(within = ANYWHERE) { where { isItemConstructorCall(PivotBarRendererFingerprint.owner) } }
    then(within = ANYWHERE) { opcode(Opcode.RETURN_OBJECT) }
}

internal val PivotBarIconOnlyRendererFingerprint = method("PivotBarIconOnlyRendererFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    paramsLike("L")
    returns("Lj$/util/Optional;")
    literals(117501096L, 318370163L)
    opcode(Opcode.IF_NE, Opcode.CHECK_CAST)
    // The button without a label.
    custom { instructions.any { it.isItemConstructorCall(owner) } }
}

internal val PivotBarIconOnlyRendererFingerprintMatch4 = PivotBarIconOnlyRendererFingerprint.point {
    literal(117501096L)
    then(within = ANYWHERE) { literal(318370163L) }
    then(within = 4) { opcode(Opcode.IF_NE) }
    then(within = 7) { opcode(Opcode.CHECK_CAST) }
    then(within = ANYWHERE) { where { isItemConstructorCall(PivotBarIconOnlyRendererFingerprint.owner) } }
}


internal val PivotBarRendererListFingerprint = method("PivotBarRendererListFingerprint") {
    paramsLike("L")
    returns("V")
    calls { owner("Ljava/lang/Class;"); name("isInstance"); params("Ljava/lang/Object;"); returns("Z") }
    callsMethod { parameterTypes.size == 1 && typeMatches(parameterTypes[0], "L") && typeMatches(returnType, "L") }
    custom {
        // YouTube 21.51 also matches an unrelated creation view setup taking Android View.
        if (parameterTypes[0].startsWith("Landroid/")) return@custom false
        fun accessesOwnObjectField(opcode: Opcode) = instructions.any {
            it.opcode == opcode &&
                    it.fieldRef?.let { field -> field.definingClass == owner && typeMatches(field.fieldType, "L") } == true
        }
        accessesOwnObjectField(Opcode.IGET_OBJECT) && accessesOwnObjectField(Opcode.IPUT_OBJECT)
    }
}

internal val PivotBarRendererListFingerprintMatch2 = PivotBarRendererListFingerprint.point {
    val owner = PivotBarRendererListFingerprint.owner
    opcode(Opcode.IGET_OBJECT)
    where { fieldRef?.let { it.definingClass == owner && typeMatches(it.fieldType, "L") } == true }
    then(within = ANYWHERE) {
        invoke(Opcode.INVOKE_STATIC) { paramCount(1) }
        where {
            methodRef?.let { typeMatches(it.parameterTypes[0], "L") && typeMatches(it.returnType, "L") } == true
        }
    }
    then(within = ANYWHERE) {
        opcode(Opcode.IPUT_OBJECT)
        where { fieldRef?.let { it.definingClass == owner && typeMatches(it.fieldType, "L") } == true }
    }
}

internal val PivotBarChangedFingerprint = method("PivotBarChangedFingerprint") {
    name("onConfigurationChanged")
    returns("V")
    opcodeSequence(
        Opcode.INVOKE_STATIC,
        Opcode.MOVE_RESULT
    )
    custom { owner.endsWith("/PivotBar;") }
}

internal val PivotBarChangedFingerprintMatch0 = PivotBarChangedFingerprint.point {
    opcode(Opcode.INVOKE_STATIC)
    then { opcode(Opcode.MOVE_RESULT) }
}.previous { opcode(Opcode.INVOKE_STATIC) }

internal val PivotBarSetTextFingerprint = method("PivotBarSetTextFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    params(
        YOUTUBE_PIVOT_BAR_CLASS_TYPE,
        "Landroid/widget/TextView;",
        "Ljava/lang/CharSequence;"
    )
    opcodeSequence(
        Opcode.INVOKE_VIRTUAL,
        Opcode.RETURN_VOID
    )
}

internal val PivotBarStyleFingerprint = method("PivotBarStyleFingerprint") {
    inClass(klass("Lcom/google/android/libraries/youtube/rendering/ui/pivotbar/PivotBar;"))
    returns("V")
    paramsLike("L")
    opcodeSequence(
        Opcode.INVOKE_STATIC,
        Opcode.MOVE_RESULT,
        Opcode.XOR_INT_2ADDR
    )
}

internal val PivotBarStyleFingerprintMatch0 = PivotBarStyleFingerprint.point {
    opcode(Opcode.INVOKE_STATIC)
    then { opcode(Opcode.MOVE_RESULT) }
    then { opcode(Opcode.XOR_INT_2ADDR) }
}.previous { opcode(Opcode.INVOKE_STATIC) }

internal val TopBarRendererPrimaryFilterFingerprint = method("TopBarRendererPrimaryFilterFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    opcode(Opcode.SGET_OBJECT, Opcode.CHECK_CAST, Opcode.INVOKE_VIRTUAL)
    literals(120823052L)
    custom { instructions.any { it.opcode == Opcode.CHECK_CAST && it.typeRef == "Ljava/util/List;" } }
}

internal val TopBarRendererPrimaryFilterFingerprintMatch3 = TopBarRendererPrimaryFilterFingerprint.point {
    opcode(Opcode.SGET_OBJECT)
    then(within = 6) { checkCast("Ljava/util/List;") }
    then(within = 4) { opcode(Opcode.CHECK_CAST) }
    then(within = 4) {
        opcode(Opcode.INVOKE_VIRTUAL)
        where { methodRef?.let { typeMatches(it.returnType, "L") } == true }
    }
}

internal val TopBarRendererPrimaryFilterFingerprintMatch4 = TopBarRendererPrimaryFilterFingerprint.point {
    opcode(Opcode.SGET_OBJECT)
    then(within = 6) { checkCast("Ljava/util/List;") }
    then(within = 4) { opcode(Opcode.CHECK_CAST) }
    then(within = 4) {
        opcode(Opcode.INVOKE_VIRTUAL)
        where { methodRef?.let { typeMatches(it.returnType, "L") } == true }
    }
    then(within = 6) { opcode(Opcode.CHECK_CAST) }
}

internal val SetEnumMapFingerprint = methods("SetEnumMapFingerprint") {
    literals(ytFillBell)
    calls(MethodRef("Ljava/lang/Integer;", "valueOf", "(I)Ljava/lang/Integer;"))
    calls(MethodRef("Ljava/util/EnumMap;", "put", "(Ljava/lang/Enum;Ljava/lang/Object;)Ljava/lang/Object;"))
}

internal val SetEnumMapFingerprintMatch2 = SetEnumMapFingerprint.points {
    literal(ytFillBell)
    then(within = 11) {
        invoke { owner("Ljava/lang/Integer;"); name("valueOf"); params("I"); returns("Ljava/lang/Integer;") }
    }
    then(within = 11) {
        invoke {
            owner("Ljava/util/EnumMap;")
            name("put")
            params("Ljava/lang/Enum;", "Ljava/lang/Object;")
            returns("Ljava/lang/Object;")
        }
    }
}

internal val SetEnumMapSecondaryFingerprint = methods("SetEnumMapSecondaryFingerprint") {
    literals(ytOutlineLibrary)
}

/**
 * Identifies the top-bar method that supplies YouTube's status-bar fallback color.
 *
 * We can't simply change the color everywhere because it might affect other places
 * (e.g., the player with active controls, which uses the same semi-transparent color).
 * Technically, we could disable it when the player is maximized, but we don't know
 * what other places might use the same color value.
 *
 * Therefore, we change the color based on this fingerprint.
 */
internal val StatusBarColorFingerprint = method("StatusBarColorFingerprint") {
    name("a")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params()
    literals(
        getResourceId(COLOR, "yt_black_pure_opacity60"),
        getResourceId(COLOR, "yt_white1_opacity70")
    )
}

/**
 * YouTube nav buttons.
 */
internal val TranslucentNavigationButtonsFeatureFlagFingerprint =
    method("TranslucentNavigationButtonsFeatureFlagFingerprint") {
        exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
        returns("V")
        literals(45630927L) // Translucent navigation bar buttons feature flag.
    }

/**
 * Applies the system navigation bar color of the app theme to the window.
 */
internal val SystemNavigationBarColorFingerprint = method("SystemNavigationBarColorFingerprint") {
    returns("V")
    params("Landroid/content/res/TypedArray;")
    calls(MethodRef("Landroid/content/res/TypedArray;", "getColor", "(II)I"))
    opcode(Opcode.MOVE_RESULT)
    calls(MethodRef("Landroid/view/Window;", "getNavigationBarColor", "()I"))
    calls(MethodRef("Landroid/view/Window;", "setNavigationBarColor", "(I)V"))
}

internal val SystemNavigationBarColorFingerprintMatch1 = SystemNavigationBarColorFingerprint.point {
    invoke { owner("Landroid/content/res/TypedArray;"); name("getColor"); params("I", "I"); returns("I") }
    then { opcode(Opcode.MOVE_RESULT) }
}

internal val AutoHideNavigationBarFingerprint = method("AutoHideNavigationBarFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("Landroid/support/v7/widget/RecyclerView;", "I", "I")
    calls(
        MethodRef(
            "Landroid/view/ViewConfiguration;",
            "get",
            "(Landroid/content/Context;)Landroid/view/ViewConfiguration;"
        )
    )
    calls(MethodRef("Landroid/view/ViewConfiguration;", "getScaledTouchSlop", "()I"))
}

internal val WatchLaterIconEnumFingerprint = method("WatchLaterIconEnumFingerprint") {
    inClass(classTarget("ImageEnumConstructorFingerprint class") { ImageEnumConstructorFingerprint.method.classDef })
    strings("WATCH_LATER")
    opcode(Opcode.SPUT_OBJECT)
}

internal val WatchLaterIconEnumFingerprintMatch1 = WatchLaterIconEnumFingerprint.point {
    string("WATCH_LATER")
    then(within = 6) { opcode(Opcode.SPUT_OBJECT) }
}


// Matches the view getter used by the live chat to position the scroll-to-bottom button.
internal val LiveChatScrollButtonFingerprint = methods("LiveChatScrollButtonFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Landroid/view/View;")
    params()
    literals(getResourceId(ID, "more_comments_icon"))
}
