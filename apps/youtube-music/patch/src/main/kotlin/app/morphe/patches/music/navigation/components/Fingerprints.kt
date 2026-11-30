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

package app.morphe.patches.music.navigation.components

import app.morphe.patches.music.utils.resourceid.text1
import app.morphe.patches.music.utils.resourceid.ytOutlineSamples
import app.morphe.patches.music.utils.resourceid.ytOutlineYouTubeMusic
import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.morphe.patches.shared.paramsLike
import app.reseam.patch.MethodRefMatch
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Method as ReseamMethod
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.descriptor
import app.reseam.patch.dex.literal
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.dex.stringValue
import app.reseam.patch.dex.typeRef
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.types.Instruction

internal val tabLayoutFingerprint = method("tabLayoutFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    strings("FEmusic_radio_builder")
    literals(getResourceId(ResourceType.COLOR, "ytm_color_grey_12"))
}

private fun Instruction.isTabLayoutTextAnchor() =
    stringValue == "FEmusic_search" ||
            stringValue == "FEsearch" ||
            (opcode == Opcode.NEW_INSTANCE || opcode == Opcode.NEW_ARRAY) && typeRef == "Ljava/util/ArrayList;"

private val findViewById: MethodRefMatch.() -> Unit = {
    owner("Landroid/view/View;")
    name("findViewById")
    params("I")
    returns("Landroid/view/View;")
}

private fun Instruction.isEnumFromOrdinalCall() =
    opcode == Opcode.INVOKE_STATIC &&
            methodRef?.let { it.parameterTypes == listOf("I") && it.returnType.startsWith("L") } == true

/** Matches navigation tab creation across the legacy and Cairo navigation implementations. */
internal val TabLayoutTextFingerprint = method("TabLayoutTextFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("L")
    literals(getResourceId(ResourceType.ID, "text1"))
    calls(findViewById)
    opcode(Opcode.CHECK_CAST, Opcode.IGET)
    accesses { type("I") }
    opcodeSequence(Opcode.INVOKE_STATIC, Opcode.MOVE_RESULT_OBJECT)
    calls { name("getVisibility") }
    custom {
        instructions.any { it.isTabLayoutTextAnchor() } &&
                instructions.any { it.opcode == Opcode.CHECK_CAST && it.typeRef == "Landroid/widget/TextView;" } &&
                instructions.any { it.opcode == Opcode.SGET_OBJECT || it.opcode == Opcode.IGET_OBJECT } &&
                instructions.any { it.isEnumFromOrdinalCall() }
    }
}

internal val TabLayoutTextFingerprintMatch3 = TabLayoutTextFingerprint.point {
    where { isTabLayoutTextAnchor() }
}.next {
    literal(getResourceId(ResourceType.ID, "text1"))
    then(within = 6) { invoke(block = findViewById) }
    then(within = 6) { checkCast("Landroid/widget/TextView;") }
}

internal val TabLayoutTextFingerprintMatch7 = TabLayoutTextFingerprintMatch3.next {
    opcode(Opcode.SGET_OBJECT, Opcode.IGET_OBJECT)
    then(within = 6) {
        opcode(Opcode.IGET)
        field { type("I") }
    }
    then(within = 6) { where { isEnumFromOrdinalCall() } }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
}

internal val TabLayoutTextFingerprintMatch8 = TabLayoutTextFingerprintMatch7.next {
    invoke { name("getVisibility") }
}

/** Legacy navigation tab match retained for replacement hooks that only exist before 8.51. */
internal val legacyTabLayoutTextFingerprint = method("legacyTabLayoutTextFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("L")
    opcodeSequence(
        Opcode.IGET,
        Opcode.INVOKE_STATIC,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.IF_NEZ,
        Opcode.SGET_OBJECT,
        Opcode.INVOKE_INTERFACE,
        Opcode.MOVE_RESULT
    )
    strings("FEmusic_search")
    literals(text1)
    custom {
        instructions.any {
            it.opcode == Opcode.INVOKE_INTERFACE &&
                    it.methodRef?.descriptor == "Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"
        } && listOf("getVisibility", "setText").all { name ->
            instructions.any { it.opcode == Opcode.INVOKE_VIRTUAL && it.methodRef?.name == name }
        }
    }
}

/** The lookup that takes the navigation enum, or its default when the enum is unknown. */
internal val legacyTabLayoutTextEnumLookup = legacyTabLayoutTextFingerprint.point {
    opcode(Opcode.IGET)
    then { opcode(Opcode.INVOKE_STATIC) }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
    then { opcode(Opcode.IF_NEZ) }
    then { opcode(Opcode.SGET_OBJECT) }
    then { opcode(Opcode.INVOKE_INTERFACE) }
    then { opcode(Opcode.MOVE_RESULT) }
}.previous { opcode(Opcode.INVOKE_INTERFACE) }

private fun ReseamMethod.loadsOutlineDrawables() =
    listOf(ytOutlineSamples, ytOutlineYouTubeMusic).all { literal ->
        instructions.any { it.opcode == Opcode.CONST && it.literal == literal }
    }

internal val ThemeMapConstructorFingerprint = methods("ThemeMapConstructorFingerprint") {
    returns("V")
    name("<init>")
    literals(ytOutlineSamples, ytOutlineYouTubeMusic)
    custom { loadsOutlineDrawables() }
}

// 9.40: the outline drawable literals moved from the theme class constructor into a private helper
// (Lixj;->c(Optional)V) that <init> calls. Match that helper; the patch then hooks the class constructor.
internal val ThemeMapHelperFingerprint = method("ThemeMapHelperFingerprint") {
    returns("V")
    literals(ytOutlineSamples, ytOutlineYouTubeMusic)
    custom { name != "<init>" && name != "<clinit>" && loadsOutlineDrawables() }
}

/**
 * Matches the onMeasure method of the watch-while layout, which gives the view the pages are in
 * its height, the height of the layout without the height of the navigation bar.
 * The height is the third argument of the first static call that takes a view and two sizes
 * after the log of a navigation bar without height.
 */
internal val WatchWhileLayoutOnMeasureFingerprint = method("WatchWhileLayoutOnMeasureFingerprint") {
    custom { owner.endsWith("WatchWhileLayout;") }
    name("onMeasure")
    returns("V")
    params("I", "I")
    strings("visiblePivotBarHeight is 0")
    opcode(Opcode.INVOKE_STATIC)
    calls { returns("V"); params("Landroid/view/View;", "I", "I") }
}

internal val WatchWhileLayoutOnMeasureFingerprintMatch1 = WatchWhileLayoutOnMeasureFingerprint.point {
    string("visiblePivotBarHeight is 0")
    then(within = ANYWHERE) {
        invoke(Opcode.INVOKE_STATIC) { returns("V"); params("Landroid/view/View;", "I", "I") }
    }
}

/**
 * Matches every method that reads the feature flag of the floating miniplayer,
 * a rounded card with room on its sides and below it. 9.39+
 */
internal const val FLOATING_MINIPLAYER_FEATURE_FLAG = 45823962L

internal val FloatingMiniplayerFeatureFlagFingerprint = methods("FloatingMiniplayerFeatureFlagFingerprint") {
    literals(FLOATING_MINIPLAYER_FEATURE_FLAG)
}

internal val PlayerPageTouchFingerprint = methods("PlayerPageTouchFingerprint") {
    inClass(klass("Lcom/google/android/apps/youtube/music/watchpage/ui/PlayerPageBehavior;"))
    returns("Z")
    params(
        "Landroidx/coordinatorlayout/widget/CoordinatorLayout;",
        "Landroid/view/View;",
        "Landroid/view/MotionEvent;"
    )
    custom { name == "onInterceptTouchEvent" || name == "onTouchEvent" }
}

private val getDimensionPixelSize: MethodRefMatch.() -> Unit = {
    owner("Landroid/content/res/TypedArray;")
    name("getDimensionPixelSize")
}

/**
 * The WatchWhileLayout styleable entry 7 is floatingMiniPlayerBottomMargin (9.39+).
 * Follow its dimension read to the field also used for the collapsed player height.
 */
internal val FloatingMiniplayerBottomMarginFingerprint = method("FloatingMiniplayerBottomMarginFingerprint") {
    custom { owner.endsWith("WatchWhileLayout;") }
    name("<init>")
    params("Landroid/content/Context;", "Landroid/util/AttributeSet;")
    literals(7L)
    calls(getDimensionPixelSize)
    opcodeSequence(Opcode.MOVE_RESULT, Opcode.IPUT)
    accesses { type("I") }
}

internal val FloatingMiniplayerBottomMarginFingerprintMatch3 = FloatingMiniplayerBottomMarginFingerprint.point {
    literal(7L)
    then(within = 4) { invoke(block = getDimensionPixelSize) }
    then { opcode(Opcode.MOVE_RESULT) }
    then {
        opcode(Opcode.IPUT)
        field { type("I") }
    }
}
