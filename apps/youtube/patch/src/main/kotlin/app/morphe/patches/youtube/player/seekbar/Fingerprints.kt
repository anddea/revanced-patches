/*
 * Portions of this file are ported from Morphe:
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 *
 * Modified by lavinhoque33, 2026-10-21.
 * Compatibility adaptations from lavinhoque33; modified for Reseam, 2026-12-03.
 */

package app.morphe.patches.youtube.player.seekbar

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.VideoStreamingDataToStringFingerprint
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.returnsLike
import app.morphe.patches.youtube.utils.playerButtonsResourcesFingerprint
import app.morphe.patches.youtube.utils.playerSeekbarColorFingerprint
import app.morphe.patches.youtube.utils.resourceid.inlineTimeBarLiveSeekAbleRange
import app.morphe.patches.youtube.utils.resourceid.reelTimeBarPlayedColor
import app.morphe.patches.youtube.utils.resourceid.ytStaticBrandRed
import app.morphe.patches.youtube.utils.resourceid.ytTextSecondary
import app.morphe.patches.youtube.utils.resourceid.ytYoutubeMagenta
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Method
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.descriptor
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.literal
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

internal val ShortsSeekbarColorFingerprint = method("ShortsSeekbarColorFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    literals(reelTimeBarPlayedColor)
}

internal const val SHORTS_WHITE_SEEKBAR_FEATURE_FLAG = 45787913L

internal val ShortsWhiteSeekbarFeatureFlagFingerprint = methods("ShortsWhiteSeekbarFeatureFlagFingerprint") {
    literals(SHORTS_WHITE_SEEKBAR_FEATURE_FLAG)
}

internal val ControlsOverlayStyleFingerprint = method("ControlsOverlayStyleFingerprint") {
    opcode(Opcode.CONST_HIGH16)
    strings("YOUTUBE", "PREROLL", "POSTROLL", "REMOTE_LIVE", "AD_LARGE_CONTROLS")
}

internal val ControlsOverlayStyleFingerprintMatch0 = ControlsOverlayStyleFingerprint.point {
    opcode(Opcode.CONST_HIGH16)
}

internal const val PLAYER_SEEKBAR_GRADIENT_FEATURE_FLAG = 45617850L

internal val PlayerSeekbarGradientConfigFingerprint = method("PlayerSeekbarGradientConfigFingerprint") {
    returns("Z")
    params()
    literals(PLAYER_SEEKBAR_GRADIENT_FEATURE_FLAG)
}

internal val PlayerSeekbarHandleColorPrimaryFingerprint = method("PlayerSeekbarHandleColorPrimaryFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    params("Landroid/content/Context;")
    literals(ytTextSecondary, ytStaticBrandRed)
}

internal val PlayerSeekbarHandleColorSecondaryFingerprint = method("PlayerSeekbarHandleColorSecondaryFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    literals(inlineTimeBarLiveSeekAbleRange, ytStaticBrandRed)
}

internal val WatchHistoryMenuUseProgressDrawableFingerprint = methods("WatchHistoryMenuUseProgressDrawableFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike("L")
    literals(-1712394514L)
}

internal val LithoLinearGradientFingerprint = method("LithoLinearGradientFingerprint") {
    exactFlags(AccessFlags.STATIC)
    returns("Landroid/graphics/LinearGradient;")
    params("F", "F", "F", "F", "[I", "[F")
}

/**
 * YouTube 19.49+
 */
internal val PlayerLinearGradientFingerprint = method("PlayerLinearGradientFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    params("I", "I", "I", "I", "Landroid/content/Context;", "I")
    returns("Landroid/graphics/LinearGradient;")
    opcodeSequence(
        Opcode.FILLED_NEW_ARRAY,
        Opcode.MOVE_RESULT_OBJECT
    )
    literals(ytYoutubeMagenta)
}

internal val PlayerLinearGradientFingerprintMatch1 = PlayerLinearGradientFingerprint.point {
    opcode(Opcode.FILLED_NEW_ARRAY)
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
}

/**
 * YouTube 19.25 - 19.47
 */
internal val PlayerLinearGradientLegacyFingerprint = method("PlayerLinearGradientLegacyFingerprint") {
    returns("V")
    opcodeSequence(
        Opcode.FILLED_NEW_ARRAY,
        Opcode.MOVE_RESULT_OBJECT
    )
    literals(ytYoutubeMagenta)
}

internal val PlayerLinearGradientLegacyFingerprintMatch1 = PlayerLinearGradientLegacyFingerprint.point {
    opcode(Opcode.FILLED_NEW_ARRAY)
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
}

internal const val LOTTIE_ANIMATION_VIEW_CLASS_TYPE = "Lcom/airbnb/lottie/LottieAnimationView;"

internal val LottieAnimationViewSetAnimationIntFingerprint = method("LottieAnimationViewSetAnimationIntFingerprint") {
    inClass(klass(LOTTIE_ANIMATION_VIEW_CLASS_TYPE))
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("I")
    returns("V")
    calls { owner(LOTTIE_ANIMATION_VIEW_CLASS_TYPE); name("isInEditMode") }
}

private val LottieCompositionFactoryZipFingerprint = method("LottieCompositionFactoryZipFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    params("Landroid/content/Context;", "Ljava/util/zip/ZipInputStream;", "Ljava/lang/String;")
    returnsLike("L")
    strings("Unable to parse composition", " however it was not found in the animation.")
}

/**
 * [Original method](https://github.com/airbnb/lottie-android/blob/26ad8bab274eac3f93dccccfa0cafc39f7408d13/lottie/src/main/java/com/airbnb/lottie/LottieCompositionFactory.java#L386)
 */
internal val LottieCompositionFactoryFromJsonInputStreamFingerprint = method("LottieCompositionFactoryFromJsonInputStreamFingerprint") {
    inClass(classTarget("LottieCompositionFactoryZipFingerprint class") { LottieCompositionFactoryZipFingerprint.method.classDef })
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    params("Ljava/io/InputStream;", "Ljava/lang/String;")
    returnsLike("L")
    // YouTube 21.51 changes lambda discriminators away from 2/3; match the async task helper call as well.
    custom {
        instructions.any { it.literal == 2L || it.literal == 3L } ||
            instructions.any {
                it.opcode == Opcode.INVOKE_STATIC &&
                    it.methodRef?.parameterTypes == listOf(
                        "Ljava/lang/String;",
                        "Ljava/util/concurrent/Callable;",
                        "Ljava/lang/Runnable;",
                    )
            }
    }
}

internal val SetBoundsFingerprint = method("SetBoundsFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("I", "I", "I", "I")
    opcodeSequence(
        Opcode.NEW_ARRAY,
        Opcode.FILL_ARRAY_DATA
    )
}

internal val SeekbarThumbFingerprint = methods("SeekbarThumbFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    returns("V")
    params("Landroid/content/Context;")
    opcodeSequence(
        Opcode.CONST,
        Opcode.INVOKE_STATIC,
        Opcode.MOVE_RESULT,
        Opcode.INVOKE_VIRTUAL
    )
    firstInAppOrder()
}

internal val SeekbarTappingFingerprint = method("SeekbarTappingFingerprint") {
    name("onTouchEvent")
    returns("Z")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Landroid/view/MotionEvent;")
    calls { owner("Landroid/graphics/Point;"); name("<init>"); params("I", "I"); returns("V") }
    custom {
        classDef.interfaces.contains($$"Landroid/view/View$OnLayoutChangeListener;") &&
                classDef.fields.any { it.fieldType == "[Lcom/google/android/libraries/youtube/player/features/overlay/timebar/TimelineMarker;" } &&
                indexOfPointInstruction(this) >= 0
    }
}

internal val ModernOnTouchEventHandlerFingerprint = method("ModernOnTouchEventHandlerFingerprint") {
    name("onTouchEvent")
    exactFlags(AccessFlags.PUBLIC)
    returns("Z")
    params("Landroid/view/MotionEvent;")
    calls { params("F", "F"); returns("Z") }
    opcodeSequence(Opcode.IGET_OBJECT, Opcode.IGET_BOOLEAN, Opcode.IF_EQZ, Opcode.INVOKE_VIRTUAL)
    opcodeSequence(Opcode.INT_TO_FLOAT, Opcode.INT_TO_FLOAT, Opcode.INVOKE_VIRTUAL, Opcode.MOVE_RESULT,
        Opcode.IF_EQZ, Opcode.INVOKE_VIRTUAL, Opcode.INVOKE_VIRTUAL)
}

// 21.42 joins the move branch at a shared return label.
internal val ModernOnTouchEventHandlerFingerprintMatch13 = ModernOnTouchEventHandlerFingerprint.point {
    invokeVirtual { owner(ModernOnTouchEventHandlerFingerprint.owner); params("I"); returns("V") }
    then(within = 2) { opcode(Opcode.IGET_OBJECT); field { owner(ModernOnTouchEventHandlerFingerprint.owner) } }
    then { opcode(Opcode.IGET_BOOLEAN) }
    then { opcode(Opcode.IF_EQZ) }
    then { invokeVirtual { owner(ModernOnTouchEventHandlerFingerprint.owner); params(); returns("V") } }
    then(within = 2) { opcode(Opcode.INT_TO_FLOAT) }
    then { opcode(Opcode.INT_TO_FLOAT) }
    then { invokeVirtual { owner(ModernOnTouchEventHandlerFingerprint.owner); params("F", "F"); returns("Z") } }
    then { opcode(Opcode.MOVE_RESULT) }
    then { opcode(Opcode.IF_EQZ) }
    then { invokeVirtual { owner(ModernOnTouchEventHandlerFingerprint.owner); params(); returns("V") } }
    then { invokeVirtual { owner(ModernOnTouchEventHandlerFingerprint.owner); params("I"); returns("V") } }
}

internal val ModernOnTouchEventHandlerFingerprintMatch0 = ModernOnTouchEventHandlerFingerprint.point {
    invokeVirtual { owner(ModernOnTouchEventHandlerFingerprint.owner); params("I"); returns("V") }
    then(within = 2) { opcode(Opcode.IGET_OBJECT); field { owner(ModernOnTouchEventHandlerFingerprint.owner) } }
    then { opcode(Opcode.IGET_BOOLEAN) }
    then { opcode(Opcode.IF_EQZ) }
    then { invokeVirtual { owner(ModernOnTouchEventHandlerFingerprint.owner); params(); returns("V") } }
}.previous { opcode(Opcode.IGET_OBJECT) }.previous { opcode(Opcode.INVOKE_VIRTUAL) }

private const val POINT_INIT = "Landroid/graphics/Point;-><init>(II)V"

internal val ModernTapToSeekFingerprint = method("ModernTapToSeekFingerprint") {
    name("onTouchEvent")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Z")
    params("Landroid/view/MotionEvent;")
    literals(Int.MAX_VALUE.toLong())
    opcode(Opcode.NEW_INSTANCE, Opcode.MOVE_RESULT_OBJECT, Opcode.IPUT_OBJECT, Opcode.INVOKE_VIRTUAL)
    calls { owner("Landroid/graphics/Point;"); name("<init>"); params("I", "I"); returns("V") }
    calls { owner("Lj$/util/Optional;"); name("of"); params("Ljava/lang/Object;"); returns("Lj$/util/Optional;") }
    accesses { type("Lj$/util/Optional;") }
    custom { instructions.any { it.opcode == Opcode.NEW_INSTANCE && it.typeRef == "Landroid/graphics/Point;" } }
}

internal val ModernTapToSeekFingerprintMatch2 = ModernTapToSeekFingerprint.point {
    literal(Int.MAX_VALUE.toLong())
    then(within = ANYWHERE) { newInstance("Landroid/graphics/Point;") }
    then { where { methodRef?.descriptor == POINT_INIT } }
}

internal val ModernTapToSeekFingerprintMatch6 = ModernTapToSeekFingerprint.point {
    literal(Int.MAX_VALUE.toLong())
    then(within = ANYWHERE) { newInstance("Landroid/graphics/Point;") }
    then { where { methodRef?.descriptor == POINT_INIT } }
    then { where { methodRef?.descriptor == "Lj$/util/Optional;->of(Ljava/lang/Object;)Lj$/util/Optional;" } }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
    then {
        opcode(Opcode.IPUT_OBJECT)
        field { type("Lj$/util/Optional;") }
    }
    then(within = 11) { opcode(Opcode.INVOKE_VIRTUAL) }
}

internal fun indexOfPointInstruction(method: Method) =
    method.indexOfFirstInstructionReversed {
        opcode == Opcode.INVOKE_DIRECT &&
                methodRef?.descriptor == POINT_INIT
    } ?: -1


// The patch resolves this against the class of playerSeekbarColorFingerprint.
internal val TimeCounterFingerprint = method("TimeCounterFingerprint") {
    inClass(classTarget("playerSeekbarColorFingerprint class") { playerSeekbarColorFingerprint.method.classDef })
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    returns("V")
    opcodeSequence(
        Opcode.SUB_LONG_2ADDR,
        Opcode.IGET_WIDE,
        Opcode.SUB_LONG_2ADDR
    )
}

internal val TimelineMarkerArrayFingerprint = method("TimelineMarkerArrayFingerprint") {
    returns("[Lcom/google/android/libraries/youtube/player/features/overlay/timebar/TimelineMarker;")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
}

/**
 * YouTube 20.28+ feature flag controlling the fullscreen seekbar size.
 */
internal val FullscreenLargeSeekbarFeatureFlagFingerprint = methods("FullscreenLargeSeekbarFeatureFlagFingerprint") {
    literals(45691569L)
}

internal val FullscreenLargeSeekbarFeatureFlagFingerprintMatch0 = FullscreenLargeSeekbarFeatureFlagFingerprint.points {
    literal(45691569L)
}

// 21.39: the flag (45691569) was removed. The rounded fullscreen seekbar is driven by a boolean
// field on the seekbar state class, written by this method (state == FULLSCREEN && !flag).
// Used to resolve that field reference. Matches ofv.L()V in YouTube 21.39.525 only.
private val watchWhileLayoutStateEnumFingerprint = method("watchWhileLayoutStateEnumFingerprint") {
    name("<clinit>")
    strings("SLIDING_MINIMIZED_DISMISSED")
}

internal val FullscreenLargeSeekbarStateWriterFingerprint = methods("FullscreenLargeSeekbarStateWriterFingerprint") {
    accesses { owner(watchWhileLayoutStateEnumFingerprint.method.classDef.descriptor) }
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    returns("V")
    params()
    opcodeSequence(
        Opcode.IGET_OBJECT,
        Opcode.IGET_OBJECT,
        Opcode.SGET_OBJECT,
        Opcode.CONST_4,
        Opcode.IF_NE,
        Opcode.IGET_BOOLEAN,
        Opcode.IF_NEZ,
        Opcode.CONST_4,
        Opcode.IGET_OBJECT,
        Opcode.IPUT_BOOLEAN,
        Opcode.RETURN_VOID,
    )
}

internal val FullscreenLargeSeekbarStateWriterFingerprintMatch9 = FullscreenLargeSeekbarStateWriterFingerprint.points {
    opcode(Opcode.IGET_OBJECT)
    then { opcode(Opcode.IGET_OBJECT) }
    then { opcode(Opcode.SGET_OBJECT) }
    then { opcode(Opcode.CONST_4) }
    then { opcode(Opcode.IF_NE) }
    then { opcode(Opcode.IGET_BOOLEAN) }
    then { opcode(Opcode.IF_NEZ) }
    then { opcode(Opcode.CONST_4) }
    then { opcode(Opcode.IGET_OBJECT) }
    then { opcode(Opcode.IPUT_BOOLEAN) }
}

// region Livestream DVR

internal val VideoStreamingDataAllowSeekingFingerprint = methods("VideoStreamingDataAllowSeekingFingerprint") {
    inClass(classTarget("VideoStreamingDataToStringFingerprint class") { VideoStreamingDataToStringFingerprint.method.classDef })
    returns("Z")
    params()
    literals(8L, 1L)
    opcode(Opcode.IF_EQ)
}.points {
    literal(8L)
    then { opcode(Opcode.IF_EQ) }
    then { literal(1L) }
}.single().method

private val FormatStreamModelClassFingerprint = method("FormatStreamModelClassFingerprint") {
    returns("Ljava/lang/String;")
    strings("FormatStream(itag=")
}

internal val FormatStreamModelMaxDVRDurationFingerprint = method("FormatStreamModelMaxDVRDurationFingerprint") {
    inClass(classTarget("FormatStreamModelClassFingerprint class") { FormatStreamModelClassFingerprint.method.classDef })
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("D")
    params()
    opcodeSequence(Opcode.IGET_OBJECT, Opcode.IGET_WIDE, Opcode.RETURN_WIDE)
    accesses { type("D") }
}

internal val FormatStreamModelMaxDVRDurationFingerprintMatch2 = FormatStreamModelMaxDVRDurationFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    then {
        opcode(Opcode.IGET_WIDE)
        field { type("D") }
    }
    then { opcode(Opcode.RETURN_WIDE) }
}

// endregion

internal val SeekbarFingerprint = method("SeekbarFingerprint") {
    returns("V")
    strings("timed_markers_width")
}

private val seekbarClass = classTarget("SeekbarFingerprint class") { SeekbarFingerprint.method.classDef }

internal val SeekbarHandlerOnTouchFingerprint = method("SeekbarHandlerOnTouchFingerprint") {
    inClass(seekbarClass)
    name("onTouchEvent")
}

internal val SeekbarUpdatePointFingerprint = method("SeekbarUpdatePointFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    returns("V")
    accesses { type("Landroid/graphics/Point;") }
    calls { params("Landroid/graphics/Point;"); returns("V") }
    accesses { type("Landroid/graphics/Rect;") }
    accesses { owner("Landroid/graphics/Rect;"); name("left"); type("I") }
    opcode(Opcode.INVOKE_INTERFACE, Opcode.IGET_OBJECT, Opcode.IGET)
}

internal val SeekbarUpdatePointFingerprintMatch1 = SeekbarUpdatePointFingerprint.point {
    field { owner(SeekbarUpdatePointFingerprint.owner); type("Landroid/graphics/Point;") }
    then(within = 6) { // Get seekbar point.
        invoke(Opcode.INVOKE_INTERFACE) { params("Landroid/graphics/Point;"); returns("V") }
    }
}

private val slideSeekbarClassFingerprint = method("SlideSeekbarHandlerOnTouchFingerprint classFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    literals(getResourceId(ResourceType.DIMEN, "seek_easy_horizontal_touch_offset_to_start_scrubbing"))
}

internal val SlideSeekbarHandlerOnTouchFingerprint = method("SlideSeekbarHandlerOnTouchFingerprint") {
    inClass(classTarget("SlideSeekbarHandlerOnTouchFingerprint class") { slideSeekbarClassFingerprint.method.classDef })
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Z")
    params("Landroid/view/View;", "Landroid/view/MotionEvent;")
}

internal val SlideSeekbarGetViewControllerFingerprint = method("SlideSeekbarGetViewControllerFingerprint") {
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    returns("V")
    params("Landroid/view/View;", "F")
    opcode(Opcode.IGET_OBJECT)
    literals(124587L, 67108864L)
    custom {
        // Match close to start of method.
        instructions.take(11).any { it.opcode == Opcode.IGET_OBJECT && it.fieldRef?.definingClass == owner }
    }
}

internal val SlideSeekbarGetViewControllerFingerprintMatch1 = SlideSeekbarGetViewControllerFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    field { owner(SlideSeekbarGetViewControllerFingerprint.owner) }
    then(within = 11) { opcode(Opcode.IGET_OBJECT) }
}

internal val SlideSeekbarGetViewControllerFingerprintMatch0 = SlideSeekbarGetViewControllerFingerprintMatch1.previous {
    opcode(Opcode.IGET_OBJECT)
    field { owner(SlideSeekbarGetViewControllerFingerprint.owner) }
}

internal val SlideSeekbarGetViewControllerFingerprintMatch3 = SlideSeekbarGetViewControllerFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    field { owner(SlideSeekbarGetViewControllerFingerprint.owner) }
    then(within = 11) { opcode(Opcode.IGET_OBJECT) }
    then(within = 21) { literal(124587L) }
    then(within = 11) { opcode(Opcode.IGET_OBJECT) }
}

private const val DECODE_REGION =
    $$"Landroid/graphics/BitmapRegionDecoder;->decodeRegion(Landroid/graphics/Rect;Landroid/graphics/BitmapFactory$Options;)Landroid/graphics/Bitmap;"

/**
 * Where a storyboard frame is cut from its storyboard image: the frame rectangle, then the region decode.
 */
internal val StoryboardFrameRegionFingerprint = method("StoryboardFrameRegionFingerprint") {
    returns("Landroid/graphics/Bitmap;")
    paramsLike("L", "I", "Landroid/graphics/Bitmap;")
    opcode(Opcode.INVOKE_VIRTUAL, Opcode.MOVE_RESULT_OBJECT)
    calls { params("I"); returns("Landroid/graphics/Rect;") }
    calls {
        owner("Landroid/graphics/BitmapRegionDecoder;")
        name("decodeRegion")
        params("Landroid/graphics/Rect;", $$"Landroid/graphics/BitmapFactory$Options;")
        returns("Landroid/graphics/Bitmap;")
    }
    strings("Storyboard regionDecoder.decodeRegion exception - ")
}

internal val StoryboardFrameRegionFingerprintMatch1 = StoryboardFrameRegionFingerprint.point {
    invoke(Opcode.INVOKE_VIRTUAL) { params("I"); returns("Landroid/graphics/Rect;") }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
}

internal val StoryboardFrameRegionFingerprintMatch2 = StoryboardFrameRegionFingerprint.point {
    invoke(Opcode.INVOKE_VIRTUAL) { params("I"); returns("Landroid/graphics/Rect;") }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
    then(within = ANYWHERE) { where { methodRef?.descriptor == DECODE_REGION } }
}

internal val SeekbarFineScrubbingBitmapFingerprint = method("SeekbarFineScrubbingBitmapFingerprint") {
    inClass(classTarget("StoryboardFrameRegionFingerprint class") { StoryboardFrameRegionFingerprint.method.classDef })
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL or AccessFlags.DECLARED_SYNCHRONIZED)
    returns("V")
    params("Landroid/graphics/Bitmap;")
}

private val seekbarBigBoardsClassFingerprint = method("SeekbarBigBoardsUpdateFingerprint classFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Ljava/lang/String;")
    params()
    strings("player_overlay_big_boards")
}

internal val SeekbarBigBoardsUpdateFingerprint = method("SeekbarBigBoardsUpdateFingerprint") {
    inClass(classTarget("SeekbarBigBoardsUpdateFingerprint class") { seekbarBigBoardsClassFingerprint.method.classDef })
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    returns("Z")
    params()
    literals(1L)
    // YouTube 21.51 inserts `const/4 v3, 0` between the first `sget-object` and `if-eq`.
    custom {
        instructions.windowed(5).any {
            it[0].opcode == Opcode.SGET_OBJECT &&
                it[1].opcode == Opcode.IF_EQ &&
                it[2].opcode == Opcode.SGET_OBJECT &&
                it[3].opcode == Opcode.IF_EQ &&
                it[4].opcode == Opcode.SGET_OBJECT
        } || instructions.windowed(6).any {
            it[0].opcode == Opcode.SGET_OBJECT &&
                it[1].opcode == Opcode.CONST_4 &&
                it[2].opcode == Opcode.IF_EQ &&
                it[3].opcode == Opcode.SGET_OBJECT &&
                it[4].opcode == Opcode.IF_EQ &&
                it[5].opcode == Opcode.SGET_OBJECT
        }
    }
}

/**
 * Where the full screen seek preview (big boards) sets the scale of its image: center crop or fit center.
 */
internal val SeekbarBigBoardsScaleTypeFingerprint = method("SeekbarBigBoardsScaleTypeFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("Z")
    opcode(Opcode.SGET_OBJECT)
    accesses { owner($$"Landroid/widget/ImageView$ScaleType;"); name("CENTER_CROP"); type($$"Landroid/widget/ImageView$ScaleType;") }
    accesses { owner($$"Landroid/widget/ImageView$ScaleType;"); name("FIT_CENTER"); type($$"Landroid/widget/ImageView$ScaleType;") }
}

private val seekbarBigBoardsScaleTypeClass = classTarget("SeekbarBigBoardsScaleTypeFingerprint class") {
    SeekbarBigBoardsScaleTypeFingerprint.method.classDef
}

internal val SeekbarBigBoardsUpdateLegacyFingerprint = method("SeekbarBigBoardsUpdateLegacyFingerprint") {
    inClass(seekbarBigBoardsScaleTypeClass)
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    returns("Z")
    params()
    literals(1L)
    opcodeSequence(Opcode.IF_NEZ, Opcode.RETURN)
}

/**
 * Where the full screen seek preview handles a scrub start (1), move (2) or end (3, 4).
 * A scrub start shows the preview, then seeks it, and that is the last call of the seek method.
 */
internal val SeekbarBigBoardsScrubFingerprint = method("SeekbarBigBoardsScrubFingerprint") {
    inClass(seekbarBigBoardsScaleTypeClass)
    returns("V")
    opcode(Opcode.INVOKE_DIRECT)
    custom {
        val expectedCalleeParams = when {
            parameterTypes == listOf("I", "J") -> listOf("J")
            parameterTypes.size == 3 &&
                parameterTypes[0] == "I" &&
                parameterTypes[1].startsWith("L") &&
                parameterTypes[2] == "J" -> listOf(parameterTypes[1], "J")
            else -> return@custom false
        }
        instructions.any {
            it.opcode == Opcode.INVOKE_DIRECT &&
                it.methodRef?.let { ref ->
                    ref.definingClass == owner &&
                        ref.returnType == "V" &&
                        ref.parameterTypes == expectedCalleeParams
                } == true
        }
    }
}

internal val SeekbarBigBoardsScrubFingerprintMatch0 = SeekbarBigBoardsScrubFingerprint.point {
    invoke(Opcode.INVOKE_DIRECT) { owner(SeekbarBigBoardsScrubFingerprint.owner); returns("V") }
    where {
        methodRef?.parameterTypes?.let {
            it == listOf("J") || (it.size == 2 && it[0].startsWith("L") && it[1] == "J")
        } == true
    }
}

internal val ShortsDisableSeekbarThumbnailsFeatureFlagFingerprint = methods("ShortsDisableSeekbarThumbnailsFeatureFlagFingerprint") {
    literals(45787901L)
}

internal val ShortsDisableSeekbarThumbnailsFeatureFlagFingerprintMatch0 = ShortsDisableSeekbarThumbnailsFeatureFlagFingerprint.points {
    literal(45787901L)
}

internal val CustomSeekbarThumbOnDrawFingerprint = method("CustomSeekbarThumbOnDrawFingerprint") {
    inClass(seekbarClass)
    name("onDraw")
    calls { owner("Ljava/lang/Math;"); name("round"); params("F"); returns("I") }
    opcodeSequence(Opcode.INVOKE_STATIC, Opcode.MOVE_RESULT)
    calls { name("drawCircle") }
}

// Morphe matched the last drawCircle call of the method (MatchAfterLast), the last of these points.
internal val CustomSeekbarThumbOnDrawFingerprintMatch2 = CustomSeekbarThumbOnDrawFingerprint.points {
    invoke { name("drawCircle") }
}

// Resolved against the class of playerButtonsResourcesFingerprint.
internal val PlayerButtonsVisibilityFingerprint = method("PlayerButtonsVisibilityFingerprint") {
    inClass(classTarget("playerButtonsResourcesFingerprint class") { playerButtonsResourcesFingerprint.method.classDef })
    returns("V")
    params("Z", "Z")
    opcodeSequence(Opcode.IGET_OBJECT, Opcode.IGET_OBJECT, Opcode.INVOKE_INTERFACE)
}

// The setAnimation(LottieComposition) overload of LottieAnimationView.
internal fun lottieSetAnimationCompositionFingerprint(compositionType: String) =
    method("lottieSetAnimationCompositionFingerprint") {
        inClass(klass(LOTTIE_ANIMATION_VIEW_CLASS_TYPE))
        returns("V")
        params(compositionType)
        firstInAppOrder()
    }

