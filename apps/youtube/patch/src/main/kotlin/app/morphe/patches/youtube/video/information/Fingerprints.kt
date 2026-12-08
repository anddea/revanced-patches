/*
 * Copyright (C) 2026 anddea
 * https://github.com/anddea/revanced-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 *
 * Modified by lavinhoque33, 2026-10-21.
 * Compatibility adaptations from lavinhoque33; modified for Reseam, 2026-12-03.
 */

package app.morphe.patches.youtube.video.information

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.returnsLike
import app.morphe.patches.youtube.utils.PLAYER_RESPONSE_MODEL_CLASS_DESCRIPTOR
import app.morphe.patches.youtube.utils.YOUTUBE_FORMAT_STREAM_MODEL_CLASS_TYPE
import app.morphe.patches.youtube.utils.YOUTUBE_VIDEO_QUALITY_CLASS_TYPE
import app.morphe.patches.youtube.utils.resourceid.notificationBigPictureIconWidth
import app.morphe.patches.youtube.utils.resourceid.qualityAuto
import app.morphe.patches.youtube.utils.videoEndFingerprint
import app.reseam.patch.MethodTarget
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Method
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.literal
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.dex.stringValue
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point

internal val VideoQualityChangedFingerprint = method("VideoQualityChangedFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returnsLike("L")
    paramsLike("L")
    calls(ModernVideoQualityFingerprint)
    opcode(Opcode.IGET_OBJECT, Opcode.CHECK_CAST)
    custom {
        instructions.size > 3 &&
                instructions[0].let { it.opcode == Opcode.IGET && it.fieldRef?.fieldType == "I" } &&
                instructions[1].literal == 2L &&
                instructions[2].opcode == Opcode.IF_NE &&
                instructions[3].opcode == Opcode.NEW_INSTANCE // Obfuscated VideoQuality
    }
}

internal val VideoQualityChangedFingerprintMatch6 = VideoQualityChangedFingerprint.point {
    opcode(Opcode.IGET)
    field { type("I") }
    then { literal(2L) }
    then { opcode(Opcode.IF_NE) }
    then { opcode(Opcode.NEW_INSTANCE) } // Obfuscated VideoQuality
    then(within = 7) { opcode(Opcode.IGET_OBJECT) }
    then(within = ANYWHERE) { opcode(Opcode.CHECK_CAST) }
    then { // Video resolution (human-readable).
        opcode(Opcode.IGET)
        field { type("I") }
    }
}

internal val CreateVideoPlayerSeekbarFingerprint = klass("CreateVideoPlayerSeekbarFingerprint") {
    strings("timed_markers_width")
    custom {
        methods.any { it.returnType == "V" && it.indexOfFirstString("timed_markers_width") != null }
    }
}

internal val InitializePlaybackSpeedValuesFingerprint = method("InitializePlaybackSpeedValuesFingerprint") {
    paramsLike("[L", "I")
    strings("menu_item_playback_speed")
}

private val onPlaybackSpeedItemClickParentMethod = method("OnPlaybackSpeedItemClickParentFingerprint method") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    returnsLike("L")
    paramsLike("L", "Ljava/lang/String;")
    calls { name("getSupportFragmentManager") }
    custom {
        instructions.size > 5 &&
                instructions[0].methodRef?.name == "getSupportFragmentManager" &&
                instructions[1].opcode == Opcode.MOVE_RESULT_OBJECT &&
                instructions[2].methodRef?.let {
                    it.returnType.startsWith("L") && it.parameterTypes == listOf("Ljava/lang/String;")
                } == true &&
                instructions[3].opcode == Opcode.MOVE_RESULT_OBJECT &&
                instructions[4].opcode == Opcode.IF_EQZ &&
                instructions[5].opcode == Opcode.CHECK_CAST &&
                classDef.methods.size == 8
    }
}

internal val OnPlaybackSpeedItemClickParentFingerprint = classTarget("OnPlaybackSpeedItemClickParentFingerprint") {
    onPlaybackSpeedItemClickParentMethod.method.classDef
}

internal val PlayerInitFingerprint = klass("PlayerInitFingerprint") {
    strings("playVideo called on player response with no videoStreamingData.")
}

/**
 * Matched using class found in [PlayerInitFingerprint].
 */
internal val SeekFingerprint = method("SeekFingerprint") {
    inClass(PlayerInitFingerprint)
    custom {
        instructions.any {
            // 20.xx
            it.stringValue == "Attempting to seek during an ad" ||
                    // 21.02+
                    it.stringValue == "currentPositionMs."
        }
    }
}

internal val VideoLengthFingerprint = methods("VideoLengthFingerprint") {
    inClass(CreateVideoPlayerSeekbarFingerprint)
    opcodeSequence(
        Opcode.MOVE_RESULT_WIDE,
        Opcode.CMP_LONG,
        Opcode.IF_LEZ,
        Opcode.IGET_OBJECT,
        Opcode.CHECK_CAST,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_WIDE,
        Opcode.GOTO,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_WIDE,
        Opcode.CONST_4,
        Opcode.INVOKE_VIRTUAL,
    )
}

internal val VideoLengthFingerprintMatch11 = VideoLengthFingerprint.single().point {
    opcode(Opcode.MOVE_RESULT_WIDE)
    then { opcode(Opcode.CMP_LONG) }
    then { opcode(Opcode.IF_LEZ) }
    then { opcode(Opcode.IGET_OBJECT) }
    then { opcode(Opcode.CHECK_CAST) }
    then { opcode(Opcode.INVOKE_VIRTUAL) }
    then { opcode(Opcode.MOVE_RESULT_WIDE) }
    then { opcode(Opcode.GOTO) }
    then { opcode(Opcode.INVOKE_VIRTUAL) }
    then { opcode(Opcode.MOVE_RESULT_WIDE) }
    then { opcode(Opcode.CONST_4) }
    then { opcode(Opcode.INVOKE_VIRTUAL) }
}

// 21.39: an extra `iget-boolean/if-nez` guard was added before the first duration getter, and the
// trailing `const/4` moved after a `()Z` call. Ends at the `move-result` of that call.
internal val VideoLengthFingerprint21_39 = method("VideoLengthFingerprint21_39") {
    inClass(CreateVideoPlayerSeekbarFingerprint)
    opcodeSequence(
        Opcode.MOVE_RESULT_WIDE,
        Opcode.CMP_LONG,
        Opcode.IF_LEZ,
        Opcode.IGET_OBJECT,
        Opcode.CHECK_CAST,
        Opcode.IGET_BOOLEAN,
        Opcode.IF_NEZ,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_WIDE,
        Opcode.GOTO,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_WIDE,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT,
    )
}

internal val VideoLengthFingerprint21_39Match13 = VideoLengthFingerprint21_39.point {
    opcode(Opcode.MOVE_RESULT_WIDE)
    then { opcode(Opcode.CMP_LONG) }
    then { opcode(Opcode.IF_LEZ) }
    then { opcode(Opcode.IGET_OBJECT) }
    then { opcode(Opcode.CHECK_CAST) }
    then { opcode(Opcode.IGET_BOOLEAN) }
    then { opcode(Opcode.IF_NEZ) }
    then { opcode(Opcode.INVOKE_VIRTUAL) }
    then { opcode(Opcode.MOVE_RESULT_WIDE) }
    then { opcode(Opcode.GOTO) }
    then { opcode(Opcode.INVOKE_VIRTUAL) }
    then { opcode(Opcode.MOVE_RESULT_WIDE) }
    then { opcode(Opcode.INVOKE_VIRTUAL) }
    then { opcode(Opcode.MOVE_RESULT) }
}

/**
 * Matches using class found in [PlayerInitFingerprint].
 */
internal val ModernSeekRelativeFingerprint = method("ModernSeekRelativeFingerprint") {
    inClass(PlayerInitFingerprint)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    // Return type is boolean up to 19.39, and void with 19.39+.
    paramsLike("J", "L")
    opcodeSequence(
        Opcode.ADD_LONG_2ADDR,
        Opcode.INVOKE_VIRTUAL,
    )
}

// Class name is un-obfuscated in targets before 21.01
internal val ModernVideoQualityFingerprint = method("ModernVideoQualityFingerprint") {
    inClass(classTarget("ModernVideoQualitySetterFingerprint quality class") {
        bytecode.findClass(ModernVideoQualitySetterFingerprint.parameterTypes.first().removePrefix("["))!!
    })
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    paramsLike(
        "I", // Resolution.
        "L",
        "Ljava/lang/String;", // Human readable resolution: "480p", "1080p Premium", etc
        "Z",
        "L"
    )
}

internal val ModernVideoQualitySetterFingerprint = method("ModernVideoQualitySetterFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike("[L", "I", "Z")
    opcodeSequence(
        Opcode.IF_EQZ,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.INVOKE_VIRTUAL,
        Opcode.IPUT_BOOLEAN,
    )
    strings("menu_item_video_quality")
}

internal val channelIdFingerprint = method("channelIdFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Ljava/lang/Object;")
    strings("com.google.android.apps.youtube.mdx.watch.LAST_MEALBAR_PROMOTED_LIVE_FEED_CHANNELS")
}

internal val channelNameFingerprint = method("channelNameFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("L")
    strings(
        "setMetadata may only be called once",
        "Person",
    )
}

internal val channelNameFingerprintStringMatch0 = channelNameFingerprint.point {
    string("setMetadata may only be called once")
}

internal val onPlaybackSpeedItemClickFingerprint = method("onPlaybackSpeedItemClickFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("Landroid/widget/AdapterView;", "Landroid/view/View;", "I", "J")
    name("onItemClick")
    accesses { type(PLAYER_RESPONSE_MODEL_CLASS_DESCRIPTOR) }
    custom {
        instructions.any {
            it.opcode == Opcode.IGET_OBJECT && it.fieldRef?.fieldType == PLAYER_RESPONSE_MODEL_CLASS_DESCRIPTOR
        }
    }
}

internal val playbackInitializationFingerprint = method("playbackInitializationFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    strings("play() called when the player wasn\'t loaded.")
    custom { indexOfPlayerResponseModelDirectInstruction(this) >= 0 }
}

internal fun indexOfPlayerResponseModelDirectInstruction(method: Method) =
    method.indexOfFirstInstruction {
        opcode == Opcode.INVOKE_DIRECT &&
                methodRef?.returnType == PLAYER_RESPONSE_MODEL_CLASS_DESCRIPTOR
    } ?: -1

internal val playbackSpeedClassFingerprint = method("playbackSpeedClassFingerprint") {
    returnsLike("L")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    paramsLike("L")
    opcode(Opcode.RETURN_OBJECT)
    strings("PLAYBACK_RATE_MENU_BOTTOM_SHEET_FRAGMENT")
}

// 21.45 routes the event through either playback session after constructing it.
internal val playerControllerSetTimeReferenceFingerprint = method("playerControllerSetTimeReferenceFingerprint") {
    calls { name("<init>"); params("J", "J", "J", "J", "J", "J", "J", "Z", "Ljava/lang/String;") }
    stringsStartingWith("Media progress reported outside media playback: ")
}
internal val playerControllerSetTimeReferenceFingerprintMatch0 = playerControllerSetTimeReferenceFingerprint.point {
    invoke(Opcode.INVOKE_DIRECT_RANGE) {
        name("<init>"); params("J", "J", "J", "J", "J", "J", "J", "Z", "Ljava/lang/String;")
    }
}

internal val seekRelativeFingerprint = method("seekRelativeFingerprint") {
    inClass(classTarget("videoEndFingerprint class") { videoEndFingerprint.method.classDef })
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    // returnType = "Z", ~ YouTube 19.39.39
    // returnType = "V", YouTube 19.40.xx ~
    paramsLike("J", "L")
    opcodeSequence(
        Opcode.ADD_LONG_2ADDR,
        Opcode.INVOKE_VIRTUAL,
    )
}

internal val videoIdFingerprint = method("videoIdFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    strings("Failed to download video (IllegalStateException): %s")
}

internal val videoTitleFingerprint = method("videoTitleFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    literals(notificationBigPictureIconWidth)
}

internal val videoQualityFingerprint = method("videoQualityFingerprint") {
    inClass(klass(YOUTUBE_VIDEO_QUALITY_CLASS_TYPE))
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    opcodeSequence(
        Opcode.IPUT_BOOLEAN,
        Opcode.IPUT_OBJECT,
        Opcode.RETURN_VOID,
    )
    custom {
        parameterTypes.size > 3 &&
                indexOfVideoQualityNameFieldInstruction(this) >= 0 &&
                indexOfVideoQualityResolutionFieldInstruction(this) >= 0
    }
}

fun indexOfVideoQualityNameFieldInstruction(method: Method) =
    method.indexOfFirstInstruction {
        val reference = fieldRef
        opcode == Opcode.IPUT_OBJECT &&
                reference?.fieldType == "Ljava/lang/String;" &&
                reference.definingClass == YOUTUBE_VIDEO_QUALITY_CLASS_TYPE
    } ?: -1

fun indexOfVideoQualityResolutionFieldInstruction(method: Method) =
    method.indexOfFirstInstruction {
        val reference = fieldRef
        opcode == Opcode.IPUT &&
                reference?.fieldType == "I" &&
                reference.definingClass == YOUTUBE_VIDEO_QUALITY_CLASS_TYPE
    } ?: -1

internal val videoQualitySetterFingerprint = method("videoQualitySetterFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("[L", "I", "Z")
    opcodeSequence(
        Opcode.IF_GE,
        Opcode.AGET_OBJECT,
        Opcode.IGET_OBJECT,
    )
    strings("menu_item_video_quality")
}

internal val videoQualitySetterFingerprintMatch2 = videoQualitySetterFingerprint.point {
    opcode(Opcode.IF_GE)
    then { opcode(Opcode.AGET_OBJECT) }
    then { opcode(Opcode.IGET_OBJECT) }
}

/**
 * Match the quality update call directly. quality_auto precedes it in v20.05,
 * so the resource check must not depend on the instruction filter order.
 */
internal val videoQualityListFingerprint = method("videoQualityListFingerprint") {
    returns("V")
    paramsLike("L")
    calls { params("[$YOUTUBE_VIDEO_QUALITY_CLASS_TYPE", "I", "Z"); returns("V") }
    opcode(Opcode.RETURN_VOID)
    literals(qualityAuto)
}

internal val videoQualityListFingerprintMatch0 = videoQualityListFingerprint.point {
    invoke(Opcode.INVOKE_INTERFACE) { params("[$YOUTUBE_VIDEO_QUALITY_CLASS_TYPE", "I", "Z"); returns("V") }
    then { opcode(Opcode.RETURN_VOID) }
}.previous {
    invoke(Opcode.INVOKE_INTERFACE) { params("[$YOUTUBE_VIDEO_QUALITY_CLASS_TYPE", "I", "Z"); returns("V") }
}

internal val formatStreamModelBuilderFingerprint = klass("formatStreamModelBuilderFingerprint") {
    strings("vprng")
    custom {
        methods.any {
            it.info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) &&
                    it.returnType.startsWith("L") &&
                    it.indexOfFirstString("vprng") != null
        }
    }
}

internal val availableVideoFormatsFingerprint = method("availableVideoFormatsFingerprint") {
    inClass(formatStreamModelBuilderFingerprint)
    returns("V")
    exactFlags(AccessFlags.PRIVATE or AccessFlags.STATIC)
    params("Ljava/util/List;", "I")
    opcodeSequence(
        Opcode.CHECK_CAST,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT
    )
}

internal val availableVideoFormatsFingerprintMatch0 = availableVideoFormatsFingerprint.point {
    opcode(Opcode.CHECK_CAST)
    then { opcode(Opcode.INVOKE_VIRTUAL) }
    then { opcode(Opcode.MOVE_RESULT) }
}.previous { opcode(Opcode.INVOKE_VIRTUAL) }
    .previous { opcode(Opcode.CHECK_CAST) }

internal val formatStreamingModelQualityLabelBuilderFingerprint = method("formatStreamingModelQualityLabelBuilderFingerprint") {
    returns("Ljava/lang/String;")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    strings("60")
}

internal val formatStreamingModelQualityLabelBuilderFingerprintStringMatch0 =
    formatStreamingModelQualityLabelBuilderFingerprint.point { string("60") }

internal val initFormatStreamParentFingerprint = method("initFormatStreamParentFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    returns("V")
    strings("noopytm")
}

internal val initFormatStreamFingerprint = method("initFormatStreamFingerprint") {
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    returns("V")
    accesses { type(YOUTUBE_FORMAT_STREAM_MODEL_CLASS_TYPE) }
    custom { indexOfPreferredFormatStreamInstruction(this) >= 0 }
}

internal fun indexOfPreferredFormatStreamInstruction(method: Method) =
    method.indexOfFirstInstruction {
        opcode == Opcode.IGET_OBJECT &&
                fieldRef?.fieldType == YOUTUBE_FORMAT_STREAM_MODEL_CLASS_TYPE
    } ?: -1

internal val videoQualityArrayFingerprint = method("videoQualityArrayFingerprint") {
    inClass(formatStreamModelBuilderFingerprint)
    returns("Ljava/util/List;")
    exactFlags(AccessFlags.PRIVATE or AccessFlags.STATIC or AccessFlags.FINAL)
    paramsLike("Ljava/util/List;", "L")
    opcode(Opcode.RETURN_OBJECT)
}

internal val videoQualityArrayFingerprintMatch0 = videoQualityArrayFingerprint.point {
    opcode(Opcode.RETURN_OBJECT)
}

/**
 * Matches method {androidx.media3.exoplayer.ExoPlayerImpl.setPlaybackParameters(PlaybackParameters p1)}
 *
 * @param playbackParametersType The PlaybackParameters type, obtained from [PlaybackParametersToStringFingerprint].
 */
internal fun getPlaybackParametersSetterFingerprint(playbackParametersType: String) =
    method("getPlaybackParametersSetterFingerprint") {
        exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
        returns("V")
        params(playbackParametersType)
        custom {
            instructionCount > 0 && classDef.interfaces.contains("Landroidx/media3/exoplayer/ExoPlayer;")
        }
    }

/**
 * Matches method {androidx.media3.common.PlaybackParameters}.toString()
 */
internal val PlaybackParametersToStringFingerprint = method("PlaybackParametersToStringFingerprint") {
    name("toString")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Ljava/lang/String;")
    params()
    strings("PlaybackParameters(speed=%.2f, pitch=%.2f)")
    custom {
        instructions.any {
            it.opcode == Opcode.IGET && it.fieldRef?.let { field -> field.definingClass == owner && field.fieldType == "F" } == true
        }
    }
}

internal val PlaybackParametersToStringFingerprintMatch0 = PlaybackParametersToStringFingerprint.point {
    opcode(Opcode.IGET)
    field { owner(PlaybackParametersToStringFingerprint.owner); type("F") }
}

internal val ModernChannelInformationFingerprint = methods("ModernChannelInformationFingerprint") {
    inClass(PlayerInitFingerprint)
    strings("loadVideo() called on LocalDirector in wrong state")
}

internal fun getModernChannelIdFingerprint(playerResponseType: String) = method("getModernChannelIdFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("Ljava/lang/Object;")
    calls { owner(playerResponseType); returns("Ljava/lang/String;") }
    strings("com.google.android.apps.youtube.mdx.watch.LAST_MEALBAR_PROMOTED_LIVE_FEED_CHANNELS")
}

internal fun getModernChannelIdFingerprintMatch0(fingerprint: MethodTarget, playerResponseType: String) =
    fingerprint.point {
        invoke { owner(playerResponseType); returns("Ljava/lang/String;") }
        then(within = 21) {
            string("com.google.android.apps.youtube.mdx.watch.LAST_MEALBAR_PROMOTED_LIVE_FEED_CHANNELS")
        }
    }.previous { invoke { owner(playerResponseType); returns("Ljava/lang/String;") } }

/**
 * The channel name is read for the "Person" metadata of the app indexing.
 * Some targets, such as 21.09, have the "setMetadata may only be called once" check in another place.
 */
internal fun getModernChannelNameFingerprint(playerResponseType: String) = method("getModernChannelNameFingerprint") {
    strings("Person")
    calls { owner(playerResponseType); returns("Ljava/lang/String;") }
}

internal fun getModernChannelNameFingerprintMatch1(fingerprint: MethodTarget, playerResponseType: String) =
    fingerprint.point {
        string("Person")
        then(within = 6) { invoke { owner(playerResponseType); returns("Ljava/lang/String;") } }
    }

internal fun getVideoTitleFingerprint(playerResponseType: String) = method("getVideoTitleFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    returns("Ljava/lang/String;")
    params(playerResponseType)
    calls { owner(playerResponseType); returns("Ljava/lang/String;") }
    opcode(Opcode.MOVE_RESULT_OBJECT, Opcode.IF_NEZ)
    strings("")
}

internal fun getVideoTitleFingerprintMatch0(fingerprint: MethodTarget, playerResponseType: String) =
    fingerprint.point {
        invoke { owner(playerResponseType); returns("Ljava/lang/String;") }
        then { opcode(Opcode.MOVE_RESULT_OBJECT) }
        then { opcode(Opcode.IF_NEZ) }
        then { string("") }
    }.previous { opcode(Opcode.IF_NEZ) }
        .previous { opcode(Opcode.MOVE_RESULT_OBJECT) }
        .previous { invoke { owner(playerResponseType); returns("Ljava/lang/String;") } }

internal val ModernPlaybackSpeedOnItemClickFingerprint = method("ModernPlaybackSpeedOnItemClickFingerprint") {
    inClass(OnPlaybackSpeedItemClickParentFingerprint)
    name("onItemClick")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike("L", "L", "I", "J")
    accesses { type("F") }
    calls { params("F"); returns("V") }
    custom {
        instructions.any { it.opcode == Opcode.IGET && it.fieldRef?.fieldType == "F" } &&
                instructions.any {
                    it.opcode == Opcode.INVOKE_VIRTUAL && it.methodRef?.let { call ->
                        call.parameterTypes == listOf("F") && call.returnType == "V"
                    } == true
                }
    }
}

internal val ModernSetVideoQualityFingerprint = method("ModernSetVideoQualityFingerprint") {
    inClass(classTarget("ModernVideoQualitySetterFingerprint class") { ModernVideoQualitySetterFingerprint.method.classDef })
    returns("V")
    paramsLike("L")
    custom {
        instructions.size > 2 &&
                instructions[0].let { it.opcode == Opcode.IGET_OBJECT && it.fieldRef?.definingClass == owner } &&
                instructions[1].let { it.opcode == Opcode.IPUT_OBJECT && it.fieldRef != null } &&
                instructions[2].let { it.opcode == Opcode.IGET_OBJECT && it.fieldRef?.definingClass == owner }
    }
}

internal val ModernSetVideoQualityFingerprintMatch0 = ModernSetVideoQualityFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    field { owner(ModernSetVideoQualityFingerprint.owner) }
}

internal val ModernSetVideoQualityFingerprintMatch1 = ModernSetVideoQualityFingerprintMatch0.next {
    opcode(Opcode.IPUT_OBJECT)
}

internal val NativePauseVideoFingerprint = methods("native pause video") {
    returns("V")
    params("I")
    strings("pauseVideo.")
}

internal val MedialibStopVideoFingerprint = methods("medialib stop video") {
    returns("V")
    params("I")
    strings("MedialibPlayer.stopVideo(), %s")
}
