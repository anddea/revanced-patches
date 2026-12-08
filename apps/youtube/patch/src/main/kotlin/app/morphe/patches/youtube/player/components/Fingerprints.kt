/*
 * Portions of this file are ported from Morphe:
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 §7(b) and §7(c) terms that apply to Morphe contributions.
 * Compatibility adaptations from lavinhoque33; modified for Reseam, 2026-12-03.
 */

@file:Suppress("SpellCheckingInspection")

package app.morphe.patches.youtube.player.components

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.returnsLike
import app.morphe.patches.youtube.utils.PLAYER_RESPONSE_MODEL_CLASS_DESCRIPTOR
import app.morphe.patches.youtube.utils.resourceid.componentLongClickListener
import app.morphe.patches.youtube.utils.resourceid.darkBackground
import app.morphe.patches.youtube.utils.resourceid.donationCompanion
import app.morphe.patches.youtube.utils.resourceid.easySeekEduContainer
import app.morphe.patches.youtube.utils.resourceid.endScreenElementLayoutCircle
import app.morphe.patches.youtube.utils.resourceid.endScreenElementLayoutIcon
import app.morphe.patches.youtube.utils.resourceid.endScreenElementLayoutVideo
import app.morphe.patches.youtube.utils.resourceid.offlineActionsVideoDeletedUndoSnackbarText
import app.morphe.patches.youtube.utils.resourceid.seekEasyHorizontalTouchOffsetToStartScrubbing
import app.morphe.patches.youtube.utils.resourceid.suggestedAction
import app.morphe.patches.youtube.utils.resourceid.tapBloomView
import app.morphe.patches.youtube.utils.resourceid.touchArea
import app.morphe.patches.youtube.utils.resourceid.verticalTouchOffsetToEnterFineScrubbing
import app.morphe.patches.youtube.utils.resourceid.verticalTouchOffsetToStartFineScrubbing
import app.morphe.patches.youtube.utils.resourceid.videoZoomSnapIndicator
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.descriptor
import app.reseam.patch.dex.isSet
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.stringValue
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points

internal val horizontalTouchOffsetConstructorFingerprint = method("horizontalTouchOffsetConstructorFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    literals(seekEasyHorizontalTouchOffsetToStartScrubbing)
}

internal val nextGenWatchLayoutFingerprint = method("nextGenWatchLayoutFingerprint") {
    inClass(klass("Lcom/google/android/apps/youtube/app/watch/nextgenwatch/ui/NextGenWatchLayout;"))
    returns("Z")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    calls { name("booleanValue") }
}

internal const val RESTORE_SLIDE_TO_SEEK_FEATURE_FLAG = 45411329L

/**
 * This value restores the 'Slide to seek' behavior.
 * Deprecated in YouTube v19.18.41+.
 */
internal val restoreSlideToSeekBehaviorFingerprint = method("restoreSlideToSeekBehaviorFingerprint") {
    returns("Z")
    params()
    opcode(Opcode.MOVE_RESULT)
    literals(RESTORE_SLIDE_TO_SEEK_FEATURE_FLAG)
}

// The patch resolves this against the class of horizontalTouchOffsetConstructorFingerprint.
internal val slideToSeekMotionEventFingerprint = method("slideToSeekMotionEventFingerprint") {
    inClass(classTarget("horizontalTouchOffsetConstructorFingerprint class") { horizontalTouchOffsetConstructorFingerprint.method.classDef })
    returns("Z")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Landroid/view/View;", "Landroid/view/MotionEvent;")
    opcodeSequence(
        Opcode.SUB_FLOAT_2ADDR,
        Opcode.INVOKE_VIRTUAL,  // SlideToSeek Boolean method
        Opcode.MOVE_RESULT,
        Opcode.IF_NEZ,
        Opcode.IGET_OBJECT,     // insert index
        Opcode.INVOKE_VIRTUAL
    )
}

internal val slideToSeekMotionEventFingerprintMatch5 = slideToSeekMotionEventFingerprint.point {
    opcode(Opcode.SUB_FLOAT_2ADDR)
    then { opcode(Opcode.INVOKE_VIRTUAL) }
    then { opcode(Opcode.MOVE_RESULT) }
    then { opcode(Opcode.IF_NEZ) }
    then { opcode(Opcode.IGET_OBJECT) }
    then { opcode(Opcode.INVOKE_VIRTUAL) }
}

internal val slideToSeekMotionEventFingerprintMatch0 = slideToSeekMotionEventFingerprintMatch5.previous {
    opcode(Opcode.SUB_FLOAT_2ADDR)
}

internal const val SPEED_OVERLAY_FEATURE_FLAG = 45411330L

/**
 * This value disables 'Playing at 2x speed' while holding down.
 * Deprecated in YouTube v19.18.41+.
 */
internal val speedOverlayFingerprint = method("speedOverlayFingerprint") {
    returns("Z")
    params()
    opcode(Opcode.MOVE_RESULT)
    literals(SPEED_OVERLAY_FEATURE_FLAG)
}

internal const val SPEED_OVERLAY_LEGACY_FEATURE_FLAG = 45411328L

/**
 * This value is the key for the playback speed overlay value.
 * Deprecated in YouTube v19.18.41+.
 */
internal val speedOverlayFloatValueFingerprint = method("speedOverlayFloatValueFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    opcode(Opcode.DOUBLE_TO_FLOAT)
    literals(SPEED_OVERLAY_LEGACY_FEATURE_FLAG)
}

internal val speedOverlayTextValueFingerprint = method("speedOverlayTextValueFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    params()
    opcode(Opcode.CONST_WIDE_HIGH16)
    calls { owner("Ljava/math/BigDecimal;"); name("signum"); params(); returns("I") }
}

internal val crowdfundingBoxFingerprint = method("crowdfundingBoxFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    opcodeSequence(
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.IPUT_OBJECT
    )
    literals(donationCompanion)
}

internal val crowdfundingBoxFingerprintMatch2 = crowdfundingBoxFingerprint.point {
    opcode(Opcode.INVOKE_VIRTUAL)
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
    then { opcode(Opcode.IPUT_OBJECT) }
}

private val doubleTapInfoClass = classTarget("doubleTapInfoFloatFingerprint class") {
    doubleTapInfoFloatFingerprint.method.classDef
}

// The patch resolves this against the class of doubleTapInfoFloatFingerprint.
internal val doubleTapInfoConstructorFingerprint = method("doubleTapInfoConstructorFingerprint") {
    inClass(doubleTapInfoClass)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    params(
        "Landroid/view/MotionEvent;",
        "I",
        "Z",
        "Lj$/time/Duration;"
    )
}

internal val doubleTapInfoFloatFingerprint = method("doubleTapInfoFloatFingerprint") {
    returns("I")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    params("I", "I", "Z")
    literals(1051372203L, 2.0f.toRawBits().toLong())
}

// The patch resolves this against the class of doubleTapInfoFloatFingerprint.
internal val doubleTapInfoGetSeekSourceFingerprint = method("doubleTapInfoGetSeekSourceFingerprint") {
    inClass(doubleTapInfoClass)
    returnsLike("L")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Z")
    opcodeSequence(
        Opcode.IF_EQZ,
        Opcode.SGET_OBJECT,
    )
}

internal val endScreenElementLayoutCircleFingerprint = method("endScreenElementLayoutCircleFingerprint") {
    returns("Landroid/view/View;")
    opcodeSequence(
        Opcode.CONST,
        Opcode.CONST_4,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.CHECK_CAST,
    )
    literals(endScreenElementLayoutCircle)
}

internal val endScreenElementLayoutCircleFingerprintMatch4 = endScreenElementLayoutCircleFingerprint.point {
    opcode(Opcode.CONST)
    then { opcode(Opcode.CONST_4) }
    then { opcode(Opcode.INVOKE_VIRTUAL) }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
    then { opcode(Opcode.CHECK_CAST) }
}

internal val endScreenElementLayoutIconFingerprint = method("endScreenElementLayoutIconFingerprint") {
    returns("Landroid/view/View;")
    opcodeSequence(
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.CHECK_CAST,
    )
    literals(endScreenElementLayoutIcon)
}

internal val endScreenElementLayoutIconFingerprintMatch2 = endScreenElementLayoutIconFingerprint.point {
    opcode(Opcode.INVOKE_VIRTUAL)
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
    then { opcode(Opcode.CHECK_CAST) }
}

internal val endScreenElementLayoutVideoFingerprint = method("endScreenElementLayoutVideoFingerprint") {
    returns("Landroid/view/View;")
    opcodeSequence(
        Opcode.CONST,
        Opcode.CONST_4,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.CHECK_CAST,
    )
    literals(endScreenElementLayoutVideo)
}

internal val endScreenElementLayoutVideoFingerprintMatch4 = endScreenElementLayoutVideoFingerprint.point {
    opcode(Opcode.CONST)
    then { opcode(Opcode.CONST_4) }
    then { opcode(Opcode.INVOKE_VIRTUAL) }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
    then { opcode(Opcode.CHECK_CAST) }
}

internal val endScreenPlayerResponseModelFingerprint = method("endScreenPlayerResponseModelFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike("L")
    literals(0L, 5L, 8L)
    accesses { type(PLAYER_RESPONSE_MODEL_CLASS_DESCRIPTOR) }
    custom { classDef.methods.count() == 5 }
}

/**
 * ~ YouTube 20.11
 */
internal val filmStripOverlayConfigFingerprint = method("filmStripOverlayConfigFingerprint") {
    inClass(filmStripOverlayEnterParentClass)
    returns("Z")
    params()
    literals(45381958L)
}

// The patch resolves this against the class of filmStripOverlayEnterParentFingerprint.
internal val filmStripOverlayInteractionFingerprint = method("filmStripOverlayInteractionFingerprint") {
    inClass(filmStripOverlayEnterParentClass)
    returns("Z")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    paramsLike("L")
}

internal val filmStripOverlayEnterParentFingerprint = method("filmStripOverlayEnterParentFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    literals(verticalTouchOffsetToEnterFineScrubbing)
}

private val filmStripOverlayEnterParentClass = classTarget("filmStripOverlayEnterParentFingerprint class") {
    filmStripOverlayEnterParentFingerprint.method.classDef
}

private val filmStripOverlayStartParentClass = classTarget("filmStripOverlayStartParentFingerprint class") {
    filmStripOverlayStartParentFingerprint.method.classDef
}

/**
 * YouTube 20.12 ~
 */
internal val filmStripOverlayMotionEventPrimaryFingerprint = method("filmStripOverlayMotionEventPrimaryFingerprint") {
    inClass(filmStripOverlayStartParentClass)
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Landroid/view/MotionEvent;")
    opcodeSequence(
        Opcode.IGET_OBJECT,
        Opcode.INVOKE_INTERFACE,
    )
}

internal val filmStripOverlayMotionEventPrimaryFingerprintMatch0 = filmStripOverlayMotionEventPrimaryFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    then { opcode(Opcode.INVOKE_INTERFACE) }
}.previous { opcode(Opcode.IGET_OBJECT) }

/**
 * YouTube 20.12 ~
 */
internal val filmStripOverlayMotionEventSecondaryFingerprint = method("filmStripOverlayMotionEventSecondaryFingerprint") {
    inClass(filmStripOverlayStartParentClass)
    returns("Z")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Landroid/view/MotionEvent;")
    opcodeSequence(
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT,
        Opcode.IF_EQZ,
        Opcode.NEG_FLOAT,
    )
}

internal val filmStripOverlayMotionEventSecondaryFingerprintMatch0 = filmStripOverlayMotionEventSecondaryFingerprint.point {
    opcode(Opcode.INVOKE_VIRTUAL)
    then { opcode(Opcode.MOVE_RESULT) }
    then { opcode(Opcode.IF_EQZ) }
    then { opcode(Opcode.NEG_FLOAT) }
}.previous { opcode(Opcode.INVOKE_VIRTUAL) }

internal val filmStripOverlayStartParentFingerprint = method("filmStripOverlayStartParentFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    literals(verticalTouchOffsetToStartFineScrubbing)
}

// The patch resolves this against the class of filmStripOverlayEnterParentFingerprint.
internal val filmStripOverlayPreviewFingerprint = method("filmStripOverlayPreviewFingerprint") {
    inClass(filmStripOverlayEnterParentClass)
    returns("Z")
    params("F")
    opcodeSequence(
        Opcode.SUB_FLOAT,
        Opcode.INVOKE_STATIC,
        Opcode.MOVE_RESULT
    )
}

internal const val FILM_STRIP_OVERLAY_V2_FEATURE_FLAG = 45420198L

internal val filmStripOverlayConfigV2Fingerprints = methods("filmStripOverlayConfigV2Fingerprint") {
    literals(FILM_STRIP_OVERLAY_V2_FEATURE_FLAG)
    firstInAppOrder()
}

internal val infoCardsIncognitoFingerprint = method("infoCardsIncognitoFingerprint") {
    returns("Ljava/lang/Boolean;")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("L", "J")
    opcode(Opcode.IGET_BOOLEAN)
    stringsContaining("vibrator")
}

internal val infoCardsIncognitoFingerprintMatch0 = infoCardsIncognitoFingerprint.point {
    opcode(Opcode.IGET_BOOLEAN)
}

internal val RelatedItemSectionFingerprint = method("RelatedItemSectionFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    returns("Z")
    paramsLike("L")
    opcode(Opcode.AND_INT_LIT8, Opcode.IGET_OBJECT)
    accesses { type("Ljava/lang/String;") }
    strings("related-items")
}

internal val RelatedItemSectionFingerprintMatch1 = RelatedItemSectionFingerprint.point {
    opcode(Opcode.AND_INT_LIT8)
    then(within = ANYWHERE) {
        opcode(Opcode.IGET_OBJECT)
        field { type("Ljava/lang/String;") }
    }
    then(within = 4) { string("related-items") }
}.previous {
    opcode(Opcode.IGET_OBJECT)
    field { type("Ljava/lang/String;") }
}

internal val WatchNextResponseModelClassResolverFingerprint = method("WatchNextResponseModelClassResolverFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params()
    strings("Request being made from non-critical thread")
    calls { owner("Lcom/google/common/util/concurrent/ListenableFuture;"); name("get"); params(); returns("Ljava/lang/Object;") }
    opcode(Opcode.CHECK_CAST)
}

internal val WatchNextResponseModelClassResolverFingerprintMatch2 = WatchNextResponseModelClassResolverFingerprint.point {
    string("Request being made from non-critical thread")
    then(within = ANYWHERE) {
        invokeInterface { owner("Lcom/google/common/util/concurrent/ListenableFuture;"); name("get"); params(); returns("Ljava/lang/Object;") }
    }
    then(within = 4) { opcode(Opcode.CHECK_CAST) }
}

internal val lithoComponentOnClickListenerFingerprint = method("lithoComponentOnClickListenerFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PRIVATE or AccessFlags.STATIC)
    paramsLike("L")
    literals(componentLongClickListener)
}

internal val engagementPanelPlaylistSyntheticFingerprint = method("engagementPanelPlaylistSyntheticFingerprint") {
    stringsContaining("engagement-panel-playlist")
    custom { classDef.interfaces.contains($$"Landroid/view/View$OnClickListener;") }
}

internal val offlineActionsOnClickListenerFingerprint = method("offlineActionsOnClickListenerFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Ljava/lang/String;")
    literals(offlineActionsVideoDeletedUndoSnackbarText)
}

internal val quickSeekOverlayFingerprint = method("quickSeekOverlayFingerprint") {
    returns("V")
    params()
    literals(darkBackground, tapBloomView)
}

/**
 * YouTube 18.39 - 20.02
 */
internal val seekEduContainerFingerprint = method("seekEduContainerFingerprint") {
    returns("V")
    literals(easySeekEduContainer)
}

/**
 * YouTube 18.39 - 20.02
 */
internal val playerEduOverlayFeatureFlagFingerprint = method("playerEduOverlayFeatureFlagFingerprint") {
    returns("Z")
    literals(45427491L)
}

internal val suggestedActionsFingerprint = method("suggestedActionsFingerprint") {
    returns("V")
    opcodeSequence(
        Opcode.CONST,
        Opcode.CONST_4,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_OBJECT
    )
    literals(suggestedAction)
}

internal val suggestedActionsFingerprintMatch3 = suggestedActionsFingerprint.point {
    opcode(Opcode.CONST)
    then { opcode(Opcode.CONST_4) }
    then { opcode(Opcode.INVOKE_VIRTUAL) }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
}

private val touchAreaConstructors = methods("touchAreaConstructors") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    returns("V")
    literals(touchArea)
}

// Only its class is used.
internal val touchAreaOnClickListenerFingerprint = classTarget("touchAreaOnClickListenerFingerprint") {
    touchAreaConstructors.all.map { it.method.classDef }.distinctBy { it.descriptor }.single()
}

internal val videoZoomSnapIndicatorFingerprint = method("videoZoomSnapIndicatorFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    literals(videoZoomSnapIndicator)
}

// The patch resolves this against the class of watermarkParentFingerprint.
internal val watermarkFingerprint = method("watermarkFingerprint") {
    inClass(classTarget("watermarkParentFingerprint class") { watermarkParentFingerprint.method.classDef })
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("L", "L")
    opcodeSequence(
        Opcode.IF_EQZ,
        Opcode.IGET_OBJECT,
        Opcode.IGET_BOOLEAN
    )
}

internal val watermarkFingerprintMatch2 = watermarkFingerprint.point {
    opcode(Opcode.IF_EQZ)
    then { opcode(Opcode.IGET_OBJECT) }
    then { opcode(Opcode.IGET_BOOLEAN) }
}

internal val watermarkParentFingerprint = method("watermarkParentFingerprint") {
    returnsLike("L")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    stringsContaining("player_overlay_in_video_programming")
}

internal val ModernEndScreenPlayerResponseFingerprint = methods("ModernEndScreenPlayerResponseFingerprint") {
    returns("V")
    paramsLike("L")
    accesses { type("Ljava/lang/String;") }
    calls { name("ordinal") }
    literals(5L, 8L, 9L)
    custom { classDef.methods.count() == 5 && AccessFlags.FINAL.isSet(info.accessFlags) }
}.points {
    opcode(Opcode.IPUT_OBJECT)
    field { type("Ljava/lang/String;") }
    then { opcode(Opcode.IGET_OBJECT); field { type("Ljava/lang/String;") } }
    then(within = 8) { invokeVirtual { name("ordinal") } }
    then(within = ANYWHERE) { literal(5L) }
    then(within = ANYWHERE) { literal(8L) }
    then(within = ANYWHERE) { literal(9L) }
}.single().method

// 21.42+ moves Boolean unboxing to the speed controller.
internal val nextGenWatchLayoutSpeedStateFingerprint = method("nextGenWatchLayoutSpeedStateFingerprint") {
    inClass(klass("Lcom/google/android/apps/youtube/app/watch/nextgenwatch/ui/NextGenWatchLayout;"))
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Z"); params()
    literals(45798911L, 45783248L)
    opcodeSequence(Opcode.IGET_OBJECT, Opcode.INVOKE_VIRTUAL, Opcode.MOVE_RESULT, Opcode.IF_NEZ,
        Opcode.IGET_OBJECT, Opcode.INVOKE_VIRTUAL, Opcode.MOVE_RESULT, Opcode.IF_NEZ)
}
internal val nextGenWatchLayoutSpeedState = nextGenWatchLayoutSpeedStateFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    then { opcode(Opcode.INVOKE_VIRTUAL) }
    then { opcode(Opcode.MOVE_RESULT) }
    then { opcode(Opcode.IF_NEZ) }
    then { opcode(Opcode.IGET_OBJECT) }
    then { opcode(Opcode.INVOKE_VIRTUAL) }
    then { opcode(Opcode.MOVE_RESULT) }
    then { opcode(Opcode.IF_NEZ) }
}.previous { opcode(Opcode.IGET_OBJECT) }.previous { opcode(Opcode.IGET_OBJECT) }

/** Morphe's UI-ready dispatcher hook, including the Boolean.TRUE load in newer YouTube. */
internal val playerPopupPanelsFingerprint = method("PlayerPopupPanelsFingerprint") {
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike("L", "Ljava/util/Map;", "L")
    strings("triggered_on_ui_ready")
    custom {
        val readyIndex = instructions.indexOfFirst { it.stringValue == "triggered_on_ui_ready" }
        val putIndex = (readyIndex + 1..readyIndex + 3).firstOrNull {
            instructions.getOrNull(it)?.methodRef?.descriptor ==
                    "Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"
        }
        readyIndex in 0..6 && putIndex != null && (putIndex + 1..putIndex + 4).any {
            instructions.getOrNull(it)?.methodRef?.descriptor == "Ljava/util/Iterator;->hasNext()Z"
        }
    }
}

/** 19.28 can dispatch the same startup endpoint without going through the new dispatcher. */
internal val legacyPlayerPopupPanelsFingerprint = method("LegacyPlayerPopupPanelsFingerprint") {
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("Lcom/google/android/libraries/youtube/innertube/model/WatchNextResponseModel;")
    strings(
        "com.google.android.libraries.youtube.innertube.endpoint.tag",
        "sectionListController",
        "triggered_on_ui_ready",
    )
}
