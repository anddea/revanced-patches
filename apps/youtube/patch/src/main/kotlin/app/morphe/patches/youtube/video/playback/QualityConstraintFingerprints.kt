/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.video.playback

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.reseam.patch.MethodTarget
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.descriptor
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.typeRef
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points

/**
 * 'Video quality preferences' setting of YouTube settings
 * (Auto, Higher picture quality, Data saver or Advanced).
 */
internal val VideoQualitySettingEnumFingerprint = method("VideoQualitySettingEnumFingerprint") {
    name("<clinit>")
    strings("VIDEO_QUALITY_SETTING_ADVANCED_MENU")
    custom {
        instructions.any { it.opcode == Opcode.SPUT_OBJECT && it.fieldRef?.definingClass == owner }
    }
}

internal val VideoQualitySettingEnumFingerprintMatch1 = VideoQualitySettingEnumFingerprint.point {
    string("VIDEO_QUALITY_SETTING_ADVANCED_MENU")
    then(within = 6) { // VIDEO_QUALITY_SETTING_ADVANCED_MENU enum value.
        opcode(Opcode.SPUT_OBJECT)
        field { owner(VideoQualitySettingEnumFingerprint.owner) }
    }
}

/**
 * Video quality setting used for a video ID, sent with the SABR requests.
 */
internal fun getVideoQualitySettingFingerprint(
    videoQualitySettingType: String
) = method("getVideoQualitySettingFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns(videoQualitySettingType)
    params("Ljava/lang/String;")
    calls { owner("Ljava/util/Map;"); name("get") }
    custom { instructions.any { it.opcode == Opcode.CHECK_CAST && it.typeRef == videoQualitySettingType } }
}

internal const val CLIENT_ABR_STATE_CLASS =
    "Lcom/google/android/apps/youtube/proto/ClientAbrStateOuterClass\$ClientAbrState;"

/**
 * Client ABR state of the SABR requests sent while the video plays.
 */
internal val ClientAbrStateFingerprint = method("ClientAbrStateFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns(CLIENT_ABR_STATE_CLASS)
    accesses {
        owner(CLIENT_ABR_STATE_CLASS)
        type("Lcom/google/android/apps/youtube/proto/streaming/MediaCapabilitiesOuterClass\$MediaCapabilities;")
    }
    custom {
        instructions.any {
            it.opcode == Opcode.IPUT_OBJECT && it.fieldRef?.let { field ->
                field.definingClass == CLIENT_ABR_STATE_CLASS &&
                        field.fieldType == "Lcom/google/android/apps/youtube/proto/streaming/MediaCapabilitiesOuterClass\$MediaCapabilities;"
            } == true
        }
    }
}

/**
 * Quality last selected in the quality menu, kept by YouTube for the next videos.
 * The player uses it as a fixed quality, and it is sent with the SABR requests.
 * The direction is how the selected quality compares to the quality playing when it was selected.
 */
internal val LastSelectedVideoQualityConstructorFingerprint = method("LastSelectedVideoQualityConstructorFingerprint") {
    name("<init>")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    paramsLike("L", "I", "L")
    strings("last_playback_start_timestamp")
    custom {
        fun writesOwnField(opcode: Opcode, type: String) = instructions.any {
            it.opcode == opcode && it.fieldRef?.let { field -> field.definingClass == owner && field.fieldType == type } == true
        }
        writesOwnField(Opcode.IPUT_WIDE, "J") &&
                writesOwnField(Opcode.IPUT_OBJECT, "Ljava/lang/String;") &&
                writesOwnField(Opcode.IPUT, "I")
    }
}

// Time the quality was selected.
internal val LastSelectedVideoQualityConstructorFingerprintMatch0 = LastSelectedVideoQualityConstructorFingerprint.point {
    opcode(Opcode.IPUT_WIDE)
    field { owner(LastSelectedVideoQualityConstructorFingerprint.owner); type("J") }
}

// Video ID the quality was selected for.
internal val LastSelectedVideoQualityConstructorFingerprintMatch1 = LastSelectedVideoQualityConstructorFingerprintMatch0.next {
    opcode(Opcode.IPUT_OBJECT)
    field { owner(LastSelectedVideoQualityConstructorFingerprint.owner); type("Ljava/lang/String;") }
}

// Time the last playback started.
internal val LastSelectedVideoQualityConstructorFingerprintMatch3 = LastSelectedVideoQualityConstructorFingerprintMatch1.next {
    string("last_playback_start_timestamp")
    then(within = ANYWHERE) {
        opcode(Opcode.IPUT_WIDE)
        field { owner(LastSelectedVideoQualityConstructorFingerprint.owner); type("J") }
    }
}

// Resolution of the quality.
internal val LastSelectedVideoQualityConstructorFingerprintMatch4 = LastSelectedVideoQualityConstructorFingerprintMatch3.next {
    opcode(Opcode.IPUT)
    field { owner(LastSelectedVideoQualityConstructorFingerprint.owner); type("I") }
}

// Direction of the quality change.
internal val LastSelectedVideoQualityConstructorFingerprintMatch5 = LastSelectedVideoQualityConstructorFingerprintMatch4.next {
    opcode(Opcode.IPUT)
    field { owner(LastSelectedVideoQualityConstructorFingerprint.owner); type("I") }
}

/**
 * Chooses the qualities allowed by the player, when the video starts and again while it plays:
 * the quality last selected in the quality menu, or an automatic quality.
 */
internal fun getVideoQualityConstraintFingerprint(
    lastSelectedVideoQualityType: String,
    videoQualitySettingMethod: String
) = method("getVideoQualityConstraintFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("Z", "L", "Ljava/lang/String;", "L")
    calls { returns(lastSelectedVideoQualityType) }
    callsMethod { descriptor == videoQualitySettingMethod }
}

internal fun getVideoQualityConstraintFingerprintMatch0(
    fingerprint: MethodTarget,
    lastSelectedVideoQualityType: String
) = fingerprint.point {
    invoke { returns(lastSelectedVideoQualityType) }
}

/**
 * If this flag is off, the qualities of the quality menu have no formats, and the player ignores
 * the formats of the quality last selected and finds the quality only by its resolution.
 */
internal val QualityFormatsFeatureFlagFingerprint = method("QualityFormatsFeatureFlagFingerprint") {
    literals(45400072L)
}

internal val QualityFormatsFeatureFlagFingerprintMatch0 = QualityFormatsFeatureFlagFingerprint.point {
    literal(45400072L)
}

private const val PLAYBACK_CONTROLLER = "Lcom/google/android/libraries/youtube/media/interfaces/PlaybackController;"

private val PlaybackControllerTrackChangeFingerprint = method("PlaybackControllerTrackChangeFingerprint") {
    exactFlags(AccessFlags.FINAL)
    returns("Z")
    params("Z")
    accesses { type(PLAYBACK_CONTROLLER) }
    strings("track_change")
}

private val PlaybackControllerWrapperClass = classTarget("PlaybackControllerWrapper class") {
    bytecode.findClass("Lcom/google/android/libraries/youtube/media/player/exo2/platypus/PlaybackControllerWrapper;")
        ?: PlaybackControllerTrackChangeFingerprint.method.classDef
}

private val PlaybackControllerWrapperBooleanSetters = methods("PlaybackControllerWrapperBooleanSetters") {
    inClass(PlaybackControllerWrapperClass)
    exactFlags(AccessFlags.FINAL)
    returns("Z")
    params("Z")
    accesses { type(PLAYBACK_CONTROLLER) }
}

/**
 * The method of the player that sets the video formats to play, and clears the buffered video
 * if the parameter is true. Its siblings read the same controller; only this one tests the parameter
 * right before the video track type.
 */
internal val PlaybackControllerSetVideoFormatsFingerprint = PlaybackControllerWrapperBooleanSetters.points {
    opcode(Opcode.IGET_OBJECT)
    field { type(PLAYBACK_CONTROLLER) }
    then { opcode(Opcode.IF_NEZ) }
    // The parameter, if the buffered video is cleared.
    then(within = 4) { opcode(Opcode.IF_EQZ) }
    // Video track type.
    then { opcode(Opcode.SGET_OBJECT) }
}.single().method

/**
 * The method of the async media fetch controller that sets the video formats to play.
 * If the flag is on, the method sets the formats itself instead of calling
 * [PlaybackControllerSetVideoFormatsFingerprint], and clears the buffered video
 * if the boolean parameter is true.
 */
internal val AsyncMediaFetchControllerSetVideoFormatsFingerprint = method("AsyncMediaFetchControllerSetVideoFormatsFingerprint") {
    returns("V")
    paramsLike("L", "Z")
    literals(45779716L)
}
