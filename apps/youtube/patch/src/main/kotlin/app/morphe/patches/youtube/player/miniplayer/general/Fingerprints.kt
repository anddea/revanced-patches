/*
 * Portions of this file are ported from Morphe:
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 §7(b) and §7(c) terms that apply to this code.
 *
 * Modified by lavinhoque33, 2026-10-21.
 * Compatibility adaptations from lavinhoque33; modified for Reseam, 2026-12-03.
 */

@file:Suppress("SpellCheckingInspection")

package app.morphe.patches.youtube.player.miniplayer.general

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.returnsLike
import app.morphe.patches.youtube.utils.resourceid.floatyBarTopMargin
import app.morphe.patches.youtube.utils.resourceid.miniplayerMaxSize
import app.reseam.patch.MethodTarget
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.descriptor
import app.reseam.patch.dex.literal
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.typeRef
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points

// region legacy miniplayer

internal val miniplayerDimensionsCalculatorParentFingerprint = method("miniplayerDimensionsCalculatorParentFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("L")
    literals(floatyBarTopMargin)
}

/**
 * Matches using the class found in [miniplayerDimensionsCalculatorParentFingerprint].
 */
internal val miniplayerOverrideNoContextFingerprint = method("miniplayerOverrideNoContextFingerprint") {
    inClass(classTarget("miniplayerDimensionsCalculatorParentFingerprint class") { miniplayerDimensionsCalculatorParentFingerprint.method.classDef })
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    returns("Z")
    opcode(Opcode.IGET_BOOLEAN) // anchor to insert the instruction
}

internal val miniplayerOverrideFingerprint = method("miniplayerOverrideFingerprint") {
    returnsLike("L")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    stringsContaining("appName")
    calls { returns("Z"); params("Landroid/content/Context;") }
}

internal val miniplayerOverrideFingerprintMatch0 = miniplayerOverrideFingerprint.point {
    stringContains("appName")
}

internal val miniplayerResponseModelSizeCheckFingerprint = method("miniplayerResponseModelSizeCheckFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returnsLike("L")
    params("Ljava/lang/Object;", "Ljava/lang/Object;")
    opcodeSequence(
        Opcode.RETURN_OBJECT,
        Opcode.CHECK_CAST,
        Opcode.CHECK_CAST,
        Opcode.INVOKE_STATIC,
        Opcode.MOVE_RESULT,
        Opcode.IF_NEZ,
    )
}

internal val miniplayerResponseModelSizeCheckFingerprintMatch5 = miniplayerResponseModelSizeCheckFingerprint.point {
    opcode(Opcode.RETURN_OBJECT)
    then { opcode(Opcode.CHECK_CAST) }
    then { opcode(Opcode.CHECK_CAST) }
    then { opcode(Opcode.INVOKE_STATIC) }
    then { opcode(Opcode.MOVE_RESULT) }
    then { opcode(Opcode.IF_NEZ) }
}

// endregion

// region modern miniplayer

internal const val MINIPLAYER_MODERN_FEATURE_KEY = 45622882L

// In later targets this feature flag does nothing and is dead code.
internal const val MINIPLAYER_MODERN_FEATURE_LEGACY_KEY = 45630429L
internal const val MINIPLAYER_DOUBLE_TAP_FEATURE_KEY = 45628823L
internal const val MINIPLAYER_DRAG_DROP_FEATURE_KEY = 45628752L
internal const val MINIPLAYER_HORIZONTAL_DRAG_FEATURE_KEY = 45658112L
internal const val MINIPLAYER_ROUNDED_CORNERS_FEATURE_KEY = 45652224L
internal const val MINIPLAYER_INITIAL_SIZE_FEATURE_KEY = 45640023L
internal const val MINIPLAYER_DISABLED_FEATURE_KEY = 45657015L
internal const val MINIPLAYER_DISABLED_SEARCH_FEATURE_KEY = 45649493L
internal const val MINIPLAYER_ANIMATED_EXPAND_FEATURE_KEY = 45644360L

// Gone in 21.39, together with the miniplayer feature flags it read.
internal val miniplayerModernConstructorFingerprint = methods("miniplayerModernConstructorFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    literals(45623000L)
    firstInAppOrder()
}

/**
 * Matches the animation callback used when horizontal drag moves the miniplayer off-screen.
 */
private val MiniplayerHorizontalDragPlaybackFingerprint = methods("MiniplayerHorizontalDragPlaybackFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params()
    calls { owner("Landroid/animation/ValueAnimator;"); name("addUpdateListener") }
    calls { owner("Landroid/animation/ValueAnimator;"); name("addListener") }
}

/** The constructor call of the listener the animation that drags the miniplayer off-screen ends with. */
internal val MiniplayerHorizontalDragPlaybackFingerprintMatch2 = MiniplayerHorizontalDragPlaybackFingerprint.points {
    invokeVirtual { owner("Landroid/animation/ValueAnimator;"); name("addUpdateListener") }
    then(within = 5) { opcode(Opcode.NEW_INSTANCE) }
    then(within = 5) { invoke(Opcode.INVOKE_DIRECT) { name("<init>") } }
    then(within = 5) { invokeVirtual { owner("Landroid/animation/ValueAnimator;"); name("addListener") } }
    then(within = 5) { opcode(Opcode.IGET_OBJECT) }
    then(within = 5) { invokeInterface { returns("Ljava/lang/Object;") } }
}.single().previous { invoke(Opcode.INVOKE_DIRECT) { name("<init>") } }

/**
 * Matches the Rect drag method so its previous bounds and screen width fields can be reused.
 */
internal val MiniplayerRectDragFieldsNameFingerprint = methods("MiniplayerRectDragFieldsNameFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Landroid/graphics/Rect;")
    params("I", "I")
    opcodeSequence(
        Opcode.IF_GEZ,
        Opcode.IGET_OBJECT,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT,
        Opcode.NEG_INT,
        Opcode.GOTO,
        Opcode.IGET,
    )
    accesses { type("Landroid/graphics/Rect;") }
    calls { owner("Landroid/graphics/Rect;"); name("width"); params(); returns("I") }
}

internal val MiniplayerRectDragFieldsNameFingerprintMatch1 = MiniplayerRectDragFieldsNameFingerprint.single().point {
    opcode(Opcode.IF_GEZ)
    then {
        opcode(Opcode.IGET_OBJECT)
        field { type("Landroid/graphics/Rect;") }
    }
    then {
        opcode(Opcode.INVOKE_VIRTUAL)
        where { methodRef?.descriptor == "Landroid/graphics/Rect;->width()I" }
    }
    then { opcode(Opcode.MOVE_RESULT) }
    then { opcode(Opcode.NEG_INT) }
    then { opcode(Opcode.GOTO) }
    then {
        opcode(Opcode.IGET)
        field { type("I") }
    }
}.previous {
    opcode(Opcode.IGET_OBJECT)
    field { type("Landroid/graphics/Rect;") }
}

// YouTube 21.51 removed the `(II)Rect` drag helper; identify the controller and its previous bounds field
// from the `(IIII)V` bounds updater that calls Rect.set, Rect.width, and Rect.centerX.
internal val MiniplayerOffscreenBounds2151Fingerprint = method("MiniplayerOffscreenBounds2151Fingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("I", "I", "I", "I")
    calls { owner("Landroid/graphics/Rect;"); name("set"); params("I", "I", "I", "I"); returns("V") }
    calls { owner("Landroid/graphics/Rect;"); name("width"); params(); returns("I") }
    calls { owner("Landroid/graphics/Rect;"); name("centerX"); params(); returns("I") }
}

internal val MiniplayerOffscreenBounds2151PreviousRect = MiniplayerOffscreenBounds2151Fingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    field { type("Landroid/graphics/Rect;") }
    then {
        invoke(Opcode.INVOKE_VIRTUAL) { owner("Landroid/graphics/Rect;"); name("set"); params("I", "I", "I", "I"); returns("V") }
    }
}.previous {
    opcode(Opcode.IGET_OBJECT)
    field { type("Landroid/graphics/Rect;") }
}

internal val miniplayerRectDragClass = classTarget("MiniplayerRectDragFieldsNameFingerprint class") {
    (MiniplayerRectDragFieldsNameFingerprint.all.singleOrNull() ?: MiniplayerOffscreenBounds2151Fingerprint).method.classDef
}

internal val MiniplayerHorizontalRepositionFingerprint = method("MiniplayerHorizontalRepositionFingerprint") {
    inClass(miniplayerRectDragClass)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("Landroid/graphics/Rect;")
    opcode(Opcode.IGET)
    accesses { owner("Landroid/graphics/Rect;"); name("left") }
}

internal val MiniplayerHorizontalRepositionFingerprintMatch0 = MiniplayerHorizontalRepositionFingerprint.point {
    invokeVirtual { owner("Landroid/graphics/Rect;"); name("equals") }
}.next { invoke(Opcode.INVOKE_DIRECT) { returns("Z") } }

internal val NextGenWatchLayoutOnInterceptTouchEventFingerprint = method("NextGenWatchLayoutOnInterceptTouchEventFingerprint") {
    inClass(klass("Lcom/google/android/apps/youtube/app/watch/nextgenwatch/ui/NextGenWatchLayout;"))
    name("onInterceptTouchEvent")
    params("Landroid/view/MotionEvent;")
}

private val MiniplayerModernViewParentFingerprint = method("MiniplayerModernViewParentFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Ljava/lang/String;")
    params()
    strings("player_overlay_modern_mini_player_controls")
}

private val miniplayerModernViewParentClass = classTarget("MiniplayerModernViewParentFingerprint class") {
    MiniplayerModernViewParentFingerprint.method.classDef
}

internal val MiniplayerModernCloseButtonFingerprint = method("MiniplayerModernCloseButtonFingerprint") {
    inClass(miniplayerModernViewParentClass)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returnsLike("L")
    params()
    literals(getResourceId(ResourceType.ID, "modern_miniplayer_close"))
    opcode(Opcode.CHECK_CAST)
    custom { instructions.any { it.opcode == Opcode.CHECK_CAST && it.typeRef == "Landroid/widget/ImageView;" } }
}

internal val MiniplayerModernCloseButtonFingerprintMatch1 = MiniplayerModernCloseButtonFingerprint.point {
    literal(getResourceId(ResourceType.ID, "modern_miniplayer_close"))
    then(within = ANYWHERE) { checkCast("Landroid/widget/ImageView;") }
}

internal val MiniplayerModernExpandButtonFingerprint = method("MiniplayerModernExpandButtonFingerprint") {
    inClass(miniplayerModernViewParentClass)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returnsLike("L")
    params()
    literals(getResourceId(ResourceType.ID, "modern_miniplayer_expand"))
    opcode(Opcode.CHECK_CAST)
    custom { instructions.any { it.opcode == Opcode.CHECK_CAST && it.typeRef == "Landroid/widget/ImageView;" } }
}

internal val MiniplayerModernExpandButtonFingerprintMatch1 = MiniplayerModernExpandButtonFingerprint.point {
    literal(getResourceId(ResourceType.ID, "modern_miniplayer_expand"))
    then(within = ANYWHERE) { checkCast("Landroid/widget/ImageView;") }
}

internal val MiniplayerModernOverlayViewFingerprint = method("MiniplayerModernOverlayViewFingerprint") {
    inClass(miniplayerModernViewParentClass)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    literals(getResourceId(ResourceType.ID, "scrim_overlay"))
    opcode(Opcode.MOVE_RESULT_OBJECT)
}

internal val MiniplayerModernOverlayViewFingerprintMatch1 = MiniplayerModernOverlayViewFingerprint.point {
    literal(getResourceId(ResourceType.ID, "scrim_overlay"))
    then(within = 6) { opcode(Opcode.MOVE_RESULT_OBJECT) }
}

internal val MiniplayerModernActionButtonFingerprint = method("MiniplayerModernActionButtonFingerprint") {
    inClass(miniplayerModernViewParentClass)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returnsLike("L")
    params()
    literals(getResourceId(ResourceType.ID, "modern_miniplayer_overlay_action_button"))
    opcode(Opcode.MOVE_RESULT_OBJECT)
}

internal val MiniplayerModernActionButtonFingerprintMatch1 = MiniplayerModernActionButtonFingerprint.point {
    literal(getResourceId(ResourceType.ID, "modern_miniplayer_overlay_action_button"))
    then(within = 6) { opcode(Opcode.MOVE_RESULT_OBJECT) }
}

internal val miniplayerModernViewParentFingerprint = method("miniplayerModernViewParentFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Ljava/lang/String;")
    params()
    stringsContaining("player_overlay_modern_mini_player_controls")
}

private val miniplayerModernViewParentFingerprintClass = classTarget("miniplayerModernViewParentFingerprint class") {
    miniplayerModernViewParentFingerprint.method.classDef
}

/**
 * Matches using the class found in [miniplayerModernViewParentFingerprint].
 */
internal val miniplayerModernAddViewListenerFingerprint = methods("miniplayerModernAddViewListenerFingerprint") {
    inClass(miniplayerModernViewParentFingerprintClass)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("Landroid/view/View;")
    firstInAppOrder()
}

/**
 * Matches using the class found in [miniplayerModernViewParentFingerprint].
 */
internal val miniplayerMinimumSizeFingerprint = method("miniplayerMinimumSizeFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    // These literals may appear in any order, as in the legacy fingerprint.
    literals(192L, 128L, miniplayerMaxSize)
}

internal val miniplayerOnCloseHandlerFingerprint = methods("miniplayerOnCloseHandlerFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Z")
    literals(MINIPLAYER_DISABLED_FEATURE_KEY)
    firstInAppOrder()
}

/**
 * The search results page does not use [MINIPLAYER_DISABLED_FEATURE_KEY], and minimizes
 * the player when going back to the page unless this flag is on.
 */
internal val SearchMiniplayerOnCloseHandlerFingerprint = methods("SearchMiniplayerOnCloseHandlerFingerprint") {
    literals(MINIPLAYER_DISABLED_SEARCH_FEATURE_KEY)
}

private val miniplayerSetIconsClassFingerprint = method("MiniplayerSetIconsFingerprint classFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Landroid/graphics/drawable/Drawable;")
    literals(
        getResourceId(ResourceType.DIMEN, "shadow_icon_offset_x"),
        getResourceId(ResourceType.DIMEN, "shadow_icon_offset_y"),
    )
}

// 21.17+
internal val MiniplayerSetIconsFingerprint = method("MiniplayerSetIconsFingerprint") {
    inClass(classTarget("MiniplayerSetIconsFingerprint class") { miniplayerSetIconsClassFingerprint.method.classDef })
    returns("V")
    params("Landroid/graphics/drawable/Drawable;", "I")
    calls {
        owner("Landroid/widget/ImageView;")
        name("setImageDrawable")
        params("Landroid/graphics/drawable/Drawable;")
        returns("V")
    }
}

internal val MiniplayerSetIconsFingerprintMatch0 = MiniplayerSetIconsFingerprint.point {
    where { methodRef?.descriptor == "Landroid/widget/ImageView;->setImageDrawable(Landroid/graphics/drawable/Drawable;)V" }
}

// 21.16 and lower
internal val MiniplayerSetIconsLegacyFingerprint = method("MiniplayerSetIconsLegacyFingerprint") {
    returns("V")
    params("I", "Ljava/lang/Runnable;")
    literals(
        getResourceId(ResourceType.DRAWABLE, "yt_fill_pause_white_36"),
        getResourceId(ResourceType.DRAWABLE, "yt_fill_pause_black_36"),
    )
}

private val MINIPLAYER_MINIMUM_SIZE_192 = listOf(192L, 192.0f.toRawBits().toLong())
private val MINIPLAYER_MINIMUM_SIZE_128 = listOf(128L, 128.0f.toRawBits().toLong())

internal val ModernMiniplayerMinimumSizeFingerprint = methods("ModernMiniplayerMinimumSizeFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    literals(getResourceId(ResourceType.DIMEN, "miniplayer_max_size"))
    custom {
        instructions.any { it.literal in MINIPLAYER_MINIMUM_SIZE_192 } &&
                instructions.any { it.literal in MINIPLAYER_MINIMUM_SIZE_128 }
    }
    firstInAppOrder()
}

internal fun MethodTarget.modernMiniplayerMinimumSize() = point("ModernMiniplayerMinimumSizeFingerprintMatch1") {
    literal(getResourceId(ResourceType.DIMEN, "miniplayer_max_size"))
    then(within = ANYWHERE) { where { literal in MINIPLAYER_MINIMUM_SIZE_192 } }
}

// 21.39: the miniplayer subtitle TextView is looked up lazily by the modern controls class,
// replacing the old (View)V view listener used for hiding subtexts.
internal val MiniplayerModernSubtitleTextFingerprint = methods("MiniplayerModernSubtitleTextFingerprint") {
    literals(getResourceId(ResourceType.ID, "modern_miniplayer_subtitle_text"))
    opcode(Opcode.CHECK_CAST)
    custom { instructions.any { it.opcode == Opcode.CHECK_CAST && it.typeRef == "Landroid/widget/TextView;" } }
    firstInAppOrder()
}

internal fun MethodTarget.miniplayerModernSubtitleText() = point("MiniplayerModernSubtitleTextFingerprintMatch1") {
    literal(getResourceId(ResourceType.ID, "modern_miniplayer_subtitle_text"))
    then(within = ANYWHERE) { checkCast("Landroid/widget/TextView;") }
}

private val miniplayerDragRecognizerClassFingerprint = method("MiniplayerDragRecognizerFingerprint classFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    paramsLike("Landroid/content/Context;", "L")
    calls { owner("Landroid/view/GestureDetector;"); name("setIsLongpressEnabled"); params("Z"); returns("V") }
    calls { owner("Ljava/lang/Math;"); name("pow"); params("D", "D"); returns("D") }
}

// 21.39: the drag and drop flag is gone. The drag recogniser class is the only one with a (Context, L)
// constructor that creates a GestureDetector with long press disabled and computes touch slop squares.
internal val MiniplayerDragRecognizerFingerprint = methods("MiniplayerDragRecognizerFingerprint") {
    inClass(classTarget("MiniplayerDragRecognizerFingerprint class") { miniplayerDragRecognizerClassFingerprint.method.classDef })
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Z")
    params("Landroid/view/View;", "Landroid/view/MotionEvent;")
    firstInAppOrder()
}

private val miniplayerRoundedCornersClassFingerprint = method("MiniplayerRoundedCornersFingerprint classFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    literals(getResourceId(ResourceType.DIMEN, "miniplayer_corner_radius"))
}

// 21.39: the rounded corners flag is gone. Matches the method of the corner applier class that clips
// a view to an outline and sets the outline provider, `(View, L)V` (the sibling with the same signature
// does not call these directly).
internal val MiniplayerRoundedCornersFingerprint = methods("MiniplayerRoundedCornersFingerprint") {
    inClass(classTarget("MiniplayerRoundedCornersFingerprint class") { miniplayerRoundedCornersClassFingerprint.method.classDef })
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike("Landroid/view/View;", "L")
    calls { owner("Landroid/view/View;"); name("setClipToOutline"); params("Z"); returns("V") }
    calls { owner("Landroid/view/View;"); name("setOutlineProvider"); params("Landroid/view/ViewOutlineProvider;"); returns("V") }
    firstInAppOrder()
}

internal fun MethodTarget.miniplayerRoundedCornersOutlineProvider() = point("MiniplayerRoundedCornersFingerprintMatch1") {
    where { methodRef?.descriptor == "Landroid/view/View;->setClipToOutline(Z)V" }
    then(within = ANYWHERE) {
        where { methodRef?.descriptor == "Landroid/view/View;->setOutlineProvider(Landroid/view/ViewOutlineProvider;)V" }
    }
}

// 21.45 passes transition state directly to a private outline setter.
internal val MiniplayerRoundedCornersModernFingerprint = methods("MiniplayerRoundedCornersModernFingerprint") {
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    returns("V")
    params("Landroid/view/View;", "Z", "Z")
    calls { owner("Landroid/view/View;"); name("setClipToOutline"); params("Z"); returns("V") }
    calls { owner("Landroid/view/View;"); name("setOutlineProvider"); params("Landroid/view/ViewOutlineProvider;"); returns("V") }
}
