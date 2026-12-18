package app.morphe.patches.youtube.utils

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.youtube.utils.resourceid.fadeDurationFast
import app.morphe.patches.youtube.utils.resourceid.inlineTimeBarColorizedBarPlayedColorDark
import app.morphe.patches.youtube.utils.resourceid.inlineTimeBarPlayedNotHighlightedColor
import app.morphe.patches.youtube.utils.resourceid.insetOverlayViewLayout
import app.morphe.patches.youtube.utils.resourceid.menuItemView
import app.morphe.patches.youtube.utils.resourceid.playerControlNextButtonTouchArea
import app.morphe.patches.youtube.utils.resourceid.playerControlPreviousButtonTouchArea
import app.morphe.patches.youtube.utils.resourceid.scrimOverlay
import app.morphe.patches.youtube.utils.resourceid.seekUndoEduOverlayStub
import app.morphe.patches.youtube.utils.resourceid.settingsFragment
import app.morphe.patches.youtube.utils.resourceid.settingsFragmentCairo
import app.morphe.patches.youtube.utils.resourceid.totalTime
import app.morphe.patches.youtube.utils.resourceid.varispeedUnavailableTitle
import app.morphe.patches.youtube.utils.resourceid.videoQualityBottomSheet
import app.morphe.patches.youtube.utils.resourceid.youTubeControlsButtonGroupLayoutStub
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Method
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.descriptor
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.method

internal const val YOUTUBE_FORMAT_STREAM_MODEL_CLASS_TYPE =
    "Lcom/google/android/libraries/youtube/innertube/model/media/FormatStreamModel;"

internal const val YOUTUBE_PIVOT_BAR_CLASS_TYPE =
    "Lcom/google/android/libraries/youtube/rendering/ui/pivotbar/PivotBar;"

internal const val YOUTUBE_VIDEO_QUALITY_CLASS_TYPE =
    "Lcom/google/android/libraries/youtube/innertube/model/media/VideoQuality;"

// DEX code holds at most 65535 code units, so this window spans the rest of any method.

internal val bottomSheetMenuItemBuilderFingerprint = method("bottomSheetMenuItemBuilderFingerprint") {
    strings("Text missing for BottomSheetMenuItem.")
    paramCount(1)
    opcodeSequence(Opcode.IGET, Opcode.AND_INT_LIT16, Opcode.IF_EQZ)
    custom {
        returnType.startsWith("L") &&
                parameterTypes[0].startsWith("L") &&
                indexOfSpannedCharSequenceInstruction(this) >= 0
    }
}

fun indexOfSpannedCharSequenceInstruction(method: Method) =
    method.indexOfFirstInstruction {
        val reference = methodRef
        opcode == Opcode.INVOKE_STATIC &&
                reference?.parameterTypes?.size == 1 &&
                reference.returnType == "Ljava/lang/CharSequence;"
    } ?: -1

/**
 * Added in YouTube v19.04.38
 *
 * When this value is TRUE, Cairo Fragment is used.
 * In this case, some of patches may be broken, so set this value to FALSE.
 */
internal const val CAIRO_FRAGMENT_FEATURE_FLAG = 45532100L

internal val cairoFragmentConfigFingerprint = method("cairoFragmentConfigFingerprint") {
    returns("Z")
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    literals(CAIRO_FRAGMENT_FEATURE_FLAG)
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}

internal val layoutConstructorFingerprint = method("layoutConstructorFingerprint") {
    returns("V")
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    literals(playerControlPreviousButtonTouchArea, playerControlNextButtonTouchArea)
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}

internal val inflateControlsGroupLayoutStubFingerprint = method("inflateControlsGroupLayoutStubFingerprint") {
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    returns("V")
    literals(youTubeControlsButtonGroupLayoutStub)
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}

internal val playbackRateBottomSheetBuilderFingerprint = method("playbackRateBottomSheetBuilderFingerprint") {
    returns("V")
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    literals(varispeedUnavailableTitle)
    opcodeSequence(Opcode.IGET_BOOLEAN, Opcode.IF_EQZ)
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}

internal val playerButtonsResourcesFingerprint = method("playerButtonsResourcesFingerprint") {
    returns("I")
    params("Landroid/content/res/Resources;")
    literals(17694721L)
}

internal val playerButtonsVisibilityFingerprint = method("playerButtonsVisibilityFingerprint") {
    returns("V")
    params("Z", "Z")
    opcodeSequence(Opcode.IGET_OBJECT, Opcode.IGET_OBJECT, Opcode.INVOKE_INTERFACE)
}

internal val playerSeekbarColorFingerprint = method("playerSeekbarColorFingerprint") {
    flags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    literals(inlineTimeBarColorizedBarPlayedColorDark, inlineTimeBarPlayedNotHighlightedColor)
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR) }
}

internal val qualityMenuViewInflateFingerprint = method("qualityMenuViewInflateFingerprint") {
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramCount(3)
    literals(videoQualityBottomSheet)
    custom {
        info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) &&
                returnType.startsWith("L") &&
                parameterTypes.all { it.startsWith("L") } &&
                indexOfAddHeaderViewInstruction(this) >= 0 &&
                instructions.firstOrNull()?.opcode == Opcode.INVOKE_SUPER
    }
}

internal fun indexOfAddHeaderViewInstruction(method: Method) =
    method.indexOfFirstInstruction {
        opcode == Opcode.INVOKE_VIRTUAL &&
                methodRef?.name == "addHeaderView"
    } ?: -1

// Every patch resolves this against the class of rollingNumberTextViewFingerprint.
internal val rollingNumberTextViewAnimationUpdateFingerprint = method("rollingNumberTextViewAnimationUpdateFingerprint") {
    inClass(classTarget("rollingNumberTextViewFingerprint class") { rollingNumberTextViewFingerprint.method.classDef })
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("Landroid/graphics/Bitmap;")
    calls { owner("Landroid/text/SpannableString;"); name("setSpan") }
}

/**
 * This fingerprint is compatible with YouTube v18.32.39+
 */
internal val rollingNumberTextViewFingerprint = method("rollingNumberTextViewFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike("L", "F", "F")
    calls { name("setText"); params("Ljava/lang/CharSequence;") }
    custom {
        classDef.superclass == "Landroid/support/v7/widget/AppCompatTextView;" ||
            classDef.superclass == "Lcom/google/android/libraries/youtube/rendering/ui/spec/typography/YouTubeAppCompatTextView;"
    }
}

internal val scrollTopParentFingerprint = method("scrollTopParentFingerprint") {
    flags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    hasParam("Lcom/google/android/libraries/youtube/rendering/ui/tabs/DefaultTabsBar;")
    opcodeSequence(
        Opcode.IPUT_OBJECT,
        Opcode.IPUT_OBJECT,
        Opcode.IPUT_OBJECT,
        Opcode.IPUT_OBJECT,
        Opcode.CONST_16,
        Opcode.INVOKE_VIRTUAL,
        Opcode.NEW_INSTANCE,
        Opcode.INVOKE_DIRECT,
        Opcode.IPUT_OBJECT,
        Opcode.RETURN_VOID
    )
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR) }
}

internal val seekbarFingerprint = method("seekbarFingerprint") {
    returns("V")
    strings("timed_markers_width")
}

// Every patch resolves this against the class of seekbarFingerprint.
internal val seekbarOnDrawFingerprint = method("seekbarOnDrawFingerprint") {
    inClass(classTarget("seekbarFingerprint class") { seekbarFingerprint.method.classDef })
    name("onDraw")
}

internal fun indexOfGetDrawableInstruction(method: Method) =
    method.indexOfFirstInstruction {
        opcode == Opcode.INVOKE_VIRTUAL &&
                methodRef?.descriptor == "Landroid/content/res/Resources;->getDrawable(I)Landroid/graphics/drawable/Drawable;"
    } ?: -1

internal val settingsFragmentSyntheticFingerprint = method("settingsFragmentSyntheticFingerprint") {
    returns("V")
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    opcode(Opcode.INVOKE_VIRTUAL_RANGE)
    literals(settingsFragment, settingsFragmentCairo)
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}

internal val toolBarButtonFingerprint = method("toolBarButtonFingerprint") {
    returns("V")
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    param(0, "Landroid/view/MenuItem;")
    literals(menuItemView)
    custom {
        info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) &&
                (parameterTypes.size == 1 ||
                        (parameterTypes.size == 2 && parameterTypes[1] == "Landroid/content/Context;")) &&
                indexOfGetDrawableInstruction(this) >= 0
    }
}

internal val totalTimeFingerprint = method("totalTimeFingerprint") {
    returns("V")
    literals(totalTime)
}

internal val videoEndFingerprint = method("videoEndFingerprint") {
    strings("Attempting to seek during an ad")
    literals(45368273L)
}

/**
 * This fingerprint is compatible with all versions of YouTube starting from v18.29.38 to supported versions.
 * This method is invoked only in Shorts.
 * Accurate video information is invoked even when the user moves Shorts upward or downward.
 */
private val reelSequenceControllerFingerprint = method("reelSequenceControllerFingerprint") {
    strings("\$ReelSequenceControllerStateKey")
}

internal val videoIdFingerprintShorts = method("videoIdFingerprintShorts") {
    inClass(classTarget("reelSequenceControllerFingerprint class") { reelSequenceControllerFingerprint.method.classDef })
    returns("V")
    // PlayerResponseModel is an obfuscated interface from 21.04 onward.
    paramCount(1)
    calls { owner("Ljava/nio/ByteBuffer;"); name("wrap"); params("[B") }
}

/**
 * Several instructions are added to this method by different patches.
 * Therefore, patches using this fingerprint should not use the [Opcode] pattern,
 * and must access the index through the resourceId.
 *
 * The patches and resourceIds that use this fingerprint are as follows:
 * - [app.morphe.patches.youtube.player.components.playerComponentsPatch] uses [fadeDurationFast], [scrimOverlay] and [seekUndoEduOverlayStub].
 * - [app.morphe.patches.youtube.utils.sponsorblock.sponsorBlockBytecodePatch] uses [insetOverlayViewLayout].
 */
internal val youtubeControlsOverlayFingerprint = method("youtubeControlsOverlayFingerprint") {
    literals(
        // Removed in YouTube 20.09.40+
        // eduOverlayStub,
        // fadeDurationFast,
        insetOverlayViewLayout,
        scrimOverlay,
        // Removed in YouTube 20.02.38+
        // seekUndoEduOverlayStub
    )
    custom { indexOfFocusableInTouchModeInstruction(this) >= 0 }
}

internal fun indexOfFocusableInTouchModeInstruction(method: Method) =
    method.indexOfFirstInstruction {
        opcode == Opcode.INVOKE_VIRTUAL &&
                methodRef?.name == "setFocusableInTouchMode"
    } ?: -1

const val PLAYER_RESPONSE_MODEL_CLASS_DESCRIPTOR =
    "Lcom/google/android/libraries/youtube/innertube/model/player/PlayerResponseModel;"
