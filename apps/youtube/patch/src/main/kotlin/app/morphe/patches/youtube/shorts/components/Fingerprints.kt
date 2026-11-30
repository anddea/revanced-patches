package app.morphe.patches.youtube.shorts.components

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.returnsLike
import app.morphe.patches.youtube.utils.resourceid.reelDynRemix
import app.morphe.patches.youtube.utils.resourceid.reelDynShare
import app.morphe.patches.youtube.utils.resourceid.reelFeedbackLike
import app.morphe.patches.youtube.utils.resourceid.reelFeedbackPause
import app.morphe.patches.youtube.utils.resourceid.reelFeedbackPlay
import app.morphe.patches.youtube.utils.resourceid.reelForcedMuteButton
import app.morphe.patches.youtube.utils.resourceid.reelPlayerFooter
import app.morphe.patches.youtube.utils.resourceid.reelRightDislikeIcon
import app.morphe.patches.youtube.utils.resourceid.reelRightLikeIcon
import app.morphe.patches.youtube.utils.resourceid.rightComment
import app.morphe.patches.youtube.utils.videoIdFingerprintShorts
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Method
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.dex.stringValue
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points

internal val bottomSheetMenuDismissFingerprint = method("bottomSheetMenuDismissFingerprint") {
    inClass(classTarget("bottomSheetMenuListBuilderFingerprint class") { bottomSheetMenuListBuilderFingerprint.method.classDef })
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    custom { indexOfDismissInstruction(this) >= 0 }
}

fun indexOfDismissInstruction(method: Method) =
    method.indexOfFirstInstruction {
        val reference = methodRef
        reference?.name == "dismiss" &&
                reference.returnType == "V" &&
                reference.parameterTypes.isEmpty()
    } ?: -1

internal val bottomSheetMenuItemClickFingerprint = method("bottomSheetMenuItemClickFingerprint") {
    inClass(classTarget("bottomSheetMenuListBuilderFingerprint class") { bottomSheetMenuListBuilderFingerprint.method.classDef })
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("Landroid/widget/AdapterView;", "Landroid/view/View;", "I", "J")
    name("onItemClick")
}

internal val bottomSheetMenuListBuilderFingerprint = method("bottomSheetMenuListBuilderFingerprint") {
    returnsLike("L")
    exactFlags(AccessFlags.PROTECTED or AccessFlags.FINAL)
    params()
    opcodeSequence(
        Opcode.IGET_OBJECT,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT,
        Opcode.IF_EQZ,
    )
    stringsContaining("Bottom Sheet Menu is empty. No menu items were supported.")
}

internal val liveHeaderElementsContainerFingerprint = methods("liveHeaderElementsContainerFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("Landroid/view/ViewGroup;", "L")
    calls { name("addView") }
    stringsContaining("Header container is null, header cannot be presented.")
    custom { indexOfAddLiveHeaderElementsContainerInstruction(this) >= 0 }
}

// YouTube 21.39 inlined the live header `c(ViewGroup, renderer)` method into LiveHeaderController.t(Z)V,
// which also contains unrelated addView calls. Search for addView only after the
// "Header renderer is null" string (the elements container is filled right after that check).
fun indexOfAddLiveHeaderElementsContainerInstruction(method: Method): Int {
    val rendererNullStringIndex = method.indexOfFirstInstruction {
        stringValue == "Header renderer is null, header cannot be presented."
    } ?: -1
    return method.indexOfFirstInstruction(maxOf(rendererNullStringIndex, 0)) {
        methodRef?.name == "addView"
    } ?: -1
}

// YouTube 21.39: the "Header container is null" string is gone and the method is now t(Z)V.
internal val liveHeaderElementsContainerFingerprint2139 = methods("liveHeaderElementsContainerFingerprint2139") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Z")
    calls { name("addView") }
    stringsContaining("Header renderer is null, header cannot be presented.")
    custom { indexOfAddLiveHeaderElementsContainerInstruction(this) >= 0 }
}

internal val reelEnumConstructorFingerprint = method("reelEnumConstructorFingerprint") {
    returns("V")
    stringsContaining(
        "REEL_LOOP_BEHAVIOR_UNKNOWN",
        "REEL_LOOP_BEHAVIOR_SINGLE_PLAY",
        "REEL_LOOP_BEHAVIOR_REPEAT",
        "REEL_LOOP_BEHAVIOR_END_SCREEN"
    )
}

internal val reelEnumStaticFingerprint = method("reelEnumStaticFingerprint") {
    inClass(classTarget("reelEnumConstructorFingerprint class") { reelEnumConstructorFingerprint.method.classDef })
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    params("I")
    returnsLike("L")
}

/**
 * YouTube 18.49.36 ~
 */
internal val reelPlaybackRepeatFingerprint = method("reelPlaybackRepeatFingerprint") {
    returns("V")
    paramsLike("L")
    stringsContaining("YoutubePlayerState is in throwing an Error.")
}

/**
 * YouTube 20.16+
 */
internal val reelPlaybackFingerprint = method("reelPlaybackFingerprint") {
    inClass(classTarget("videoIdFingerprintShorts class") { videoIdFingerprintShorts.method.classDef })
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("J")
    returns("V")
    accesses { name("MILLISECONDS") }
    custom {
        indexOfMilliSecondsInstruction(this) >= 0 &&
                indexOfInitializationInstruction(this) >= 0
    }
}

private fun indexOfMilliSecondsInstruction(method: Method) =
    method.indexOfFirstInstruction {
        fieldRef?.name == "MILLISECONDS"
    } ?: -1

internal fun indexOfInitializationInstruction(method: Method) =
    method.indexOfFirstInstruction {
        val reference = methodRef
        opcode == Opcode.INVOKE_DIRECT &&
                reference?.name == "<init>" &&
                reference.parameterTypes.size == 3 &&
                reference.parameterTypes.firstOrNull() == "I"
    } ?: -1

internal const val SHORTS_HUD_FEATURE_FLAG = 45644023L

/**
 * Fix [HUD is hidden](https://github.com/ReVanced/revanced-patches/issues/4426)
 */
internal val shortsHUDFeatureFingerprint = method("shortsHUDFeatureFingerprint") {
    returns("Z")
    params()
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    literals(SHORTS_HUD_FEATURE_FLAG)
}

// From 21.13 a re-inflate method looks the views up again; Morphe hooked the constructor.
internal val reelFeedbackFingerprint = method("reelFeedbackFingerprint") {
    name("<init>")
    returns("V")
    literals(reelFeedbackLike, reelFeedbackPause, reelFeedbackPlay)
}

internal val shortsButtonFingerprint = method("shortsButtonFingerprint") {
    returns("V")
    params("Z", "Z", "Landroid/view/ViewGroup;")
    literals(
        reelDynRemix,
        reelDynShare,
        reelRightDislikeIcon,
        reelRightLikeIcon,
        rightComment
    )
}

internal val shortsPausedHeaderFingerprint = methods("shortsPausedHeaderFingerprint") {
    returns("Landroid/view/View;")
    opcodeSequence(
        Opcode.IF_NEZ,
        Opcode.IGET_OBJECT,
        Opcode.CONST,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_OBJECT
    )
    stringsContaining("r_pfcv")
}

internal val shortsPausedHeaderPoints = shortsPausedHeaderFingerprint.points {
    opcode(Opcode.IF_NEZ)
    then { opcode(Opcode.IGET_OBJECT) }
    then { opcode(Opcode.CONST) }
    then { opcode(Opcode.INVOKE_VIRTUAL) }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
}

internal val shortsPivotLegacyFingerprint = methods("shortsPivotLegacyFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    paramsLike("Z", "Z", "L")
    literals(reelForcedMuteButton)
}

internal val shortsSubscriptionsTabletFingerprint = method("shortsSubscriptionsTabletFingerprint") {
    inClass(classTarget("shortsSubscriptionsTabletParentFingerprint class") { shortsSubscriptionsTabletParentFingerprint.method.classDef })
    returns("V")
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    paramsLike("L", "L", "Z")
    opcodeSequence(
        Opcode.INVOKE_STATIC,
        Opcode.IGET,
        Opcode.IF_EQZ
    )
}

internal val shortsSubscriptionsTabletParentFingerprint = method("shortsSubscriptionsTabletParentFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    literals(reelPlayerFooter)
}

// Used to show timestamps in Shorts.
internal const val TIME_STAMP_PRIMARY_FEATURE_FLAG = 45627350L
internal const val TIME_STAMP_SECONDARY_FEATURE_FLAG = 45638282L
internal const val TIME_STAMP_TERTIARY_FEATURE_FLAG = 45638187L
internal const val TIME_STAMP_QUATERNARY_FEATURE_FLAG = 45643039L

// Used to make Shorts played on a channel show timestamp.
internal const val TIME_STAMP_RELATIVE_INDEX_LITERAL = 10002L

// If this feature flag is not disabled, clear mode will be forcibly enabled after passing to the previous Shorts.
internal const val TIME_STAMP_CLEAR_DISPLAY_FEATURE_FLAG = 45649743L

// Prerequisites: Enable Shorts timestamp.
internal const val CLEAR_MODE_FEATURE_FLAG = 45643040L

internal val shortsTimeStampPrimarySecondaryFingerprint = method("shortsTimeStampPrimarySecondaryFingerprint") {
    returns("I")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("I")
    literals(
        TIME_STAMP_PRIMARY_FEATURE_FLAG,
        TIME_STAMP_SECONDARY_FEATURE_FLAG,
        TIME_STAMP_RELATIVE_INDEX_LITERAL,
    )
}

internal val shortsTimeStampTertiaryFingerprint = method("shortsTimeStampTertiaryFingerprint") {
    returns("Z")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    literals(TIME_STAMP_TERTIARY_FEATURE_FLAG)
}

internal val shortsTimeStampQuaternaryFingerprint = method("shortsTimeStampQuaternaryFingerprint") {
    returns("Z")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    literals(TIME_STAMP_QUATERNARY_FEATURE_FLAG)
}

internal val shortsTimeStampClearDisplayFingerprint = method("shortsTimeStampClearDisplayFingerprint") {
    returns("Z")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    literals(TIME_STAMP_CLEAR_DISPLAY_FEATURE_FLAG)
}

internal val shortsClearModeFingerprint = method("shortsClearModeFingerprint") {
    returns("Z")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    literals(CLEAR_MODE_FEATURE_FLAG)
}

internal val shortsToolBarFingerprint = method("shortsToolBarFingerprint") {
    returns("V")
    opcode(Opcode.IPUT_BOOLEAN)
    stringsContaining("Null topBarButtons")
    custom { parameterTypes.firstOrNull() == "Z" }
}

internal val shortsToolBarFingerprintMatch0 = shortsToolBarFingerprint.point {
    opcode(Opcode.IPUT_BOOLEAN)
}

internal const val FULLSCREEN_FEATURE_FLAG = 45398938L

internal val shortsFullscreenFeatureFingerprint = method("shortsFullscreenFeatureFingerprint") {
    returns("Z")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    literals(FULLSCREEN_FEATURE_FLAG)
}

internal val shortsExperimentalPlayerFeatureFlagFingerprint = method("shortsExperimentalPlayerFeatureFlagFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Z")
    params()
    literals(45677719L)
}

internal val renderNextUIFeatureFlagFingerprint = method("renderNextUIFeatureFlagFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Z")
    params()
    literals(45649743L)
}
