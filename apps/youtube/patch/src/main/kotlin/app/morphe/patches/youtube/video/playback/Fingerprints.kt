/*
 * Portions of this file are ported from Morphe:
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 * Compatibility adaptations from lavinhoque33; modified for Reseam, 2026-12-03.
 */

package app.morphe.patches.youtube.video.playback

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.mapping.ResourceType.STRING
import app.morphe.patches.shared.mapping.getResourceId
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.returnsLike
import app.morphe.patches.youtube.video.information.VideoQualityChangedFingerprint
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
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

/**
 * The sizes the hardware video decoder supports. The stream selection drops the streams outside of them.
 */
internal val DeviceDimensionsModelToStringFingerprint = klass("DeviceDimensionsModelToStringFingerprint") {
    strings("minh.", ";maxh.")
    custom {
        methods.any {
            it.returnType.startsWith("L") &&
                    it.indexOfFirstString("minh.") != null &&
                    it.indexOfFirstString(";maxh.") != null
        }
    }
}

internal val DeviceDimensionsModelConstructorFingerprint = method("DeviceDimensionsModelConstructorFingerprint") {
    inClass(DeviceDimensionsModelToStringFingerprint)
    name("<init>")
    returns("V")
    params(
        "I", // Min height.
        "I", // Max height.
        "I", // Min width.
        "I"  // Max width.
    )
}

private val PLAYBACK_SPEED_CHANGED_OPCODES = arrayOf(
    Opcode.INVOKE_INTERFACE,
    Opcode.MOVE_RESULT_OBJECT,
    Opcode.IGET,
    Opcode.INVOKE_VIRTUAL
)

internal val PlaybackSpeedChangedFromRecyclerViewFingerprint = method("PlaybackSpeedChangedFromRecyclerViewFingerprint") {
    inClass(classTarget("QualityChangedFromRecyclerViewFingerprint class") { QualityChangedFromRecyclerViewFingerprint.method.classDef })
    returnsLike("L")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("L")
    opcodeSequence(*PLAYBACK_SPEED_CHANGED_OPCODES)
    custom { instructions.any { it.opcode == Opcode.IGET && it.fieldRef?.fieldType == "F" } }
}

internal val ModernPlaybackSpeedChangedFromRecyclerViewFingerprint = method("ModernPlaybackSpeedChangedFromRecyclerViewFingerprint") {
    inClass(classTarget("VideoQualityChangedFingerprint class") { VideoQualityChangedFingerprint.method.classDef })
    returnsLike("L")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("L")
    opcodeSequence(*PLAYBACK_SPEED_CHANGED_OPCODES)
    custom { instructions.any { it.opcode == Opcode.IGET && it.fieldRef?.fieldType == "F" } }
}

// Fingerprint for the METHOD that returns PlayerConfigModel
private const val PCM_GETTER_FIELD_TYPE = "Lcom/google/android/libraries/youtube/innertube/model/media/PlayerConfigModel;"
private val pcmGetterMethod = method("PcmGetterMethodFingerprint method") {
    returns(PCM_GETTER_FIELD_TYPE)
    params()
    opcodeSequence(Opcode.IGET_OBJECT, Opcode.RETURN_OBJECT)
    custom { instructions.size == 2 && instructions[0].fieldRef?.fieldType == PCM_GETTER_FIELD_TYPE }
}

internal val PcmGetterMethodFingerprint = classTarget("PcmGetterMethodFingerprint") {
    pcmGetterMethod.method.classDef
}

internal val LoadVideoParamsFingerprint = method("LoadVideoParamsFingerprint") {
    inClass(LoadVideoParamsParentFingerprint)
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    paramsLike("L")
    opcodeSequence(
        Opcode.INVOKE_INTERFACE,
        Opcode.MOVE_RESULT,
        Opcode.IPUT,
        Opcode.INVOKE_INTERFACE,
    )
}

internal val LoadVideoParamsFingerprintMatch3 = LoadVideoParamsFingerprint.point {
    opcode(Opcode.INVOKE_INTERFACE)
    then { opcode(Opcode.MOVE_RESULT) }
    then { opcode(Opcode.IPUT) }
    then { opcode(Opcode.INVOKE_INTERFACE) }
}

internal val LoadVideoParamsParentFingerprint = klass("LoadVideoParamsParentFingerprint") {
    strings("LoadVideoParams.playerListener = null")
    custom {
        methods.any {
            it.returnType == "Z" &&
                    it.parameterTypes == listOf("J") &&
                    it.indexOfFirstString("LoadVideoParams.playerListener = null") != null
        }
    }
}

internal val QualityChangedFromRecyclerViewFingerprint = method("QualityChangedFromRecyclerViewFingerprint") {
    returnsLike("L")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("L")
    calls { owner("Lcom/google/android/libraries/youtube/innertube/model/media/VideoQuality;"); name("<init>") }
    opcode(Opcode.NEW_INSTANCE, Opcode.CONST_4)
    custom {
        instructions.any { insn ->
            insn.opcode == Opcode.NEW_INSTANCE &&
                    insn.typeRef == "Lcom/google/android/libraries/youtube/innertube/model/media/VideoQuality;"
        } &&
                instructions.any { insn ->
                    insn.opcode == Opcode.CONST_4 && insn.literal == 2L
                }
    }
}

internal val NewFlyoutMenuFeatureFlagFingerprint = methods("NewFlyoutMenuFeatureFlagFingerprint") {
    literals(45712556L)
}

internal val NewFlyoutMenuFeatureFlagFingerprintMatch0 = NewFlyoutMenuFeatureFlagFingerprint.points {
    literal(45712556L)
}

internal val ShowVideoQualityQuickMenuFingerprint = methods("ShowVideoQualityQuickMenuFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    strings("VIDEO_QUALITIES_QUICK_MENU_BOTTOM_SHEET_FRAGMENT")
    opcode(Opcode.MOVE_RESULT, Opcode.IF_NEZ)
    calls { name("getSupportFragmentManager") }
    custom {
        instructions.any {
            it.opcode == Opcode.INVOKE_VIRTUAL && it.methodRef?.name == "getSupportFragmentManager"
        } && instructions.any {
            it.opcode == Opcode.INVOKE_VIRTUAL && it.methodRef?.let { call ->
                call.returnType == "V" &&
                        call.parameterTypes.size == 2 &&
                        call.parameterTypes[0].startsWith("L") &&
                        call.parameterTypes[1] == "Ljava/lang/String;"
            } == true
        }
    }
}

internal val ShowVideoQualityQuickMenuFingerprintMatch2 = ShowVideoQualityQuickMenuFingerprint.points {
    opcode(Opcode.MOVE_RESULT)
    then(within = 4) { opcode(Opcode.IF_NEZ) }
    then(within = 4) { invoke(Opcode.INVOKE_VIRTUAL) { name("getSupportFragmentManager") } }
}

internal val ShortsQualityMenuFingerprint = method("ShortsQualityMenuFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Z")
    returns("V")
    literals(getResourceId(STRING, "video_quality_unavailable_announcement"))
}

internal val ShortsQualityConstructorFingerprint = method("ShortsQualityConstructorFingerprint") {
    inClass(classTarget("ShortsQualityMenuFingerprint class") { ShortsQualityMenuFingerprint.method.classDef })
    name("<init>")
    opcode(Opcode.IPUT_OBJECT)
    custom {
        instructions.any { it.opcode == Opcode.IPUT_OBJECT && it.fieldRef?.definingClass == owner }
    }
}

internal val ShortsQualityConstructorFingerprintMatch0 = ShortsQualityConstructorFingerprint.point {
    opcode(Opcode.IPUT_OBJECT)
    field { owner(ShortsQualityConstructorFingerprint.owner) }
}

internal val ShortsQualityChangeObserverPrimaryFeatureFlagFingerprint = methods("ShortsQualityChangeObserverPrimaryFeatureFlagFingerprint") {
    literals(45387052L)
}

internal val ShortsQualityChangeObserverPrimaryFeatureFlagFingerprintMatch0 =
    ShortsQualityChangeObserverPrimaryFeatureFlagFingerprint.points { literal(45387052L) }

internal val ShortsQualityChangeObserverSecondaryFeatureFlagFingerprint = methods("ShortsQualityChangeObserverSecondaryFeatureFlagFingerprint") {
    literals(45399743L)
}

internal val ShortsQualityChangeObserverSecondaryFeatureFlagFingerprintMatch0 =
    ShortsQualityChangeObserverSecondaryFeatureFlagFingerprint.points { literal(45399743L) }

internal val VideoQualityItemOnClickParentFingerprint = klass("VideoQualityItemOnClickParentFingerprint") {
    strings("VIDEO_QUALITIES_MENU_BOTTOM_SHEET_FRAGMENT")
    custom {
        methods.any {
            it.returnType == "V" && it.indexOfFirstString("VIDEO_QUALITIES_MENU_BOTTOM_SHEET_FRAGMENT") != null
        }
    }
}

internal val VideoQualityItemOnClickFingerprint = method("VideoQualityItemOnClickFingerprint") {
    inClass(VideoQualityItemOnClickParentFingerprint)
    returns("V")
    params(
        "Landroid/widget/AdapterView;",
        "Landroid/view/View;",
        "I",
        "J"
    )
    name("onItemClick")
}

internal val Vp9CapabilityFingerprint = method("Vp9CapabilityFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Z")
    strings(
        "vp9_supported",
        "video/x-vnd.on2.vp9"
    )
}

/**
 * The 21.04+ load parameters override the legacy rate getter for the new player settings model.
 * Both feature-flag branches must be hooked: one reads the legacy field, the other the rate model.
 */
internal val ModernLoadPlaybackSpeedFingerprint = method("ModernLoadPlaybackSpeedFingerprint") {
    returns("F")
    params()
    strings(
        "null cannot be cast to non-null type com.google.android.libraries.youtube.player.settings.control.models.PlayerSettingModel.PlaybackRateSettingModel"
    )
}

/**
 * Checks if the audio offload supports changing the playback speed.
 */
internal val AudioOffloadVariableRateSupportedFingerprint = klass("AudioOffloadVariableRateSupportedFingerprint") {
    strings("offloadVariableRateSupported")
    custom {
        methods.any {
            it.info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) &&
                    it.returnType == "Z" &&
                    it.parameterTypes.isEmpty() &&
                    it.indexOfFirstString("offloadVariableRateSupported") != null
        }
    }
}

/**
 * Checks if the audio offload is enabled.
 */
internal val AudioOffloadEnabledFingerprint = methods("AudioOffloadEnabledFingerprint") {
    inClass(AudioOffloadVariableRateSupportedFingerprint)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Z")
    params()
    opcodeSequence(
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.IGET_BOOLEAN,
        Opcode.CONST_4,
        Opcode.IF_NEZ,
        Opcode.IGET_BOOLEAN,
        Opcode.CONST_4,
        Opcode.IF_NEZ,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.IGET_BOOLEAN,
        Opcode.IF_NEZ,
        Opcode.RETURN,
        Opcode.RETURN,
        Opcode.RETURN
    )
}

/**
 * Older audio offload checks merge the false result before returning instead of using three returns.
 */
internal val LegacyAudioOffloadEnabledFingerprint = method("audio offload variable-rate check") {
        inClass(AudioOffloadVariableRateSupportedFingerprint)
        returns("Z"); params(); strings("offloadVariableRateSupported")
    }.point { invokeVirtual { params(); returns("Z") } }.callee()

// Ported from Morphe's Disable video codecs patch (Copyright 2026 Morphe).
// See NOTICE for GPLv3 Section 7 terms.
internal val CodecSupportCheckFingerprint = method("CodecSupportCheckFingerprint") {
    inClass(classTarget("VP9 capability class") { Vp9CapabilityFingerprint.method.classDef })
    returns("Z")
    param(0, "Ljava/lang/String;")
    param(1, "Ljava/lang/String;")
    param(2, "Z")
    param(3, "Ljava/util/Set;")
    param(4, "Ljava/util/Set;")
    custom {
        // Older YouTube versions omit the codec capability object before the final flags.
        val types = parameterTypes
        (types.size == 6 && types[5] == "I") ||
            (types.size == 7 && types[5].startsWith("L") && types[6] == "I")
    }
}
