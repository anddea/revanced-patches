/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 * - Hoàng Gia Bảo (https://github.com/YT-Advanced)
 * - inotia00 (https://github.com/inotia00)
 * - rufusin (https://github.com/rufusin)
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

package app.morphe.patches.shared

import app.reseam.patch.FieldRefMatch
import app.reseam.patch.FieldTarget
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
import app.reseam.patch.dex.stringValue
import app.reseam.patch.dex.typeRef
import app.reseam.patch.method
import app.reseam.patch.methodTarget
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.types.MethodRef

const val ANDROID_AUTOMOTIVE_STRING = "Android Automotive"
const val CLIENT_INFO_CLASS_DESCRIPTOR =
    "Lcom/google/protos/youtube/api/innertube/InnertubeContext\$ClientInfo;"

// YouTube Music 9.15 has two listeners; both call the same message lite builder getter.
/** Calls a getter of a message lite builder: an object from a call that takes nothing. */
private fun Method.callsMessageLiteBuilder() = instructions.any {
    it.opcode == Opcode.INVOKE_VIRTUAL &&
        it.methodRef?.let { ref -> ref.parameterTypes.isEmpty() && ref.returnType.startsWith("L") } == true
}

internal val authenticationChangeListenerFingerprint = methods("authenticationChangeListenerFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    strings("Authentication changed while request was being made")
    custom { callsMessageLiteBuilder() }
}

// YouTube 21.39+ and YouTube Music 9.40+ dropped the string.
internal val stringlessAuthenticationChangeListenerFingerprint =
    methods("stringlessAuthenticationChangeListenerFingerprint") {
        returns("V")
        exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
        paramCount(1)
        calls { owner("Ljava/util/Set;"); name("iterator") }
        custom {
            callsMessageLiteBuilder() && instructions.any {
                it.opcode == Opcode.CHECK_CAST &&
                    it.typeRef == "Lcom/google/protos/youtube/api/innertube/InnertubeContext\$InnerTubeContext;"
            }
        }
    }

val autoMotiveFingerprint = method("autoMotiveFingerprint") {
    opcodeSequence(
        Opcode.GOTO,
        Opcode.INVOKE_STATIC,
        Opcode.MOVE_RESULT,
        Opcode.IF_EQZ
    )
    stringsContaining(ANDROID_AUTOMOTIVE_STRING)
    custom { !owner.startsWith("Lapp/") }
}

internal val buildRequestParentFingerprint = method("buildRequestParentFingerprint") {
    returns("Ljava/util/Map;")
    stringsContaining("If-Modified-Since")
}

private const val CRONET_ENGINE = "Lorg/chromium/net/CronetEngine;"

internal val buildRequestFingerprint = method("buildRequestFingerprint") {
    calls { owner(CRONET_ENGINE); name("newUrlRequestBuilder") }
    custom {
        instructions.any {
            it.opcode == Opcode.INVOKE_VIRTUAL && it.methodRef?.descriptor ==
                    "Lorg/chromium/net/CronetEngine;->newUrlRequestBuilder(Ljava/lang/String;Lorg/chromium/net/UrlRequest\$Callback;Ljava/util/concurrent/Executor;)Lorg/chromium/net/UrlRequest\$Builder;"
        } &&
                // Earlier targets
                (instructions.any {
                    it.opcode == Opcode.INVOKE_INTERFACE && it.methodRef?.descriptor == "Ljava/util/Map;->entrySet()Ljava/util/Set;"
                } ||
                        // Later targets
                        parameterTypes.getOrNull(1) == "Ljava/util/Map;")
    }
}

const val BOLD_ICONS_FEATURE_FLAG = 45685201L

val boldIconsFeatureFlagMethodFingerprint = method("boldIconsFeatureFlagMethodFingerprint") {
    returns("Z")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    literals(BOLD_ICONS_FEATURE_FLAG)
}

internal val CurrentAudioVideoFormatToStringFingerprint = method("CurrentAudioVideoFormatToStringFingerprint") {
    name("toString")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Ljava/lang/String;")
    params()
    stringsContaining("currentVideoFormat=")
}

val clientTypeFingerprint = method("clientTypeFingerprint") {
    opcodeSequence(
        Opcode.IGET,
        Opcode.IPUT, // Sets ClientInfo.clientId.
    )
    stringsContaining("10.29")
    accesses { type(CLIENT_INFO_CLASS_DESCRIPTOR) }
    custom {
        instructions.any { it.opcode == Opcode.IPUT_OBJECT && it.fieldRef?.fieldType == CLIENT_INFO_CLASS_DESCRIPTOR }
    }
}

private val clientTypeClientInfoWrite = clientTypeFingerprint.point {
    opcode(Opcode.IPUT_OBJECT)
    field { type(CLIENT_INFO_CLASS_DESCRIPTOR) }
}

internal val clientInfoField = clientTypeClientInfoWrite.field("clientInfoField")

internal val messageLiteBuilderField = clientTypeClientInfoWrite.previous {
    opcode(Opcode.IGET_OBJECT)
    field { name("instance") }
}.field("messageLiteBuilderField")

/** The getter the authentication change listener calls for the message lite builder that owns [builderField]. */
fun messageLiteBuilderGetter(debugName: String, builderField: FieldTarget) = methodTarget(debugName) {
    listOf(authenticationChangeListenerFingerprint, stringlessAuthenticationChangeListenerFingerprint)
        .flatMap { listener -> listener.points { invokeVirtual { params(); returns(builderField.owner) } }.all }
        .map { it.callee() }.distinctBy { it.descriptor }.single().method
}

internal val messageLiteBuilderMethod = messageLiteBuilderGetter("messageLiteBuilderMethod", messageLiteBuilderField)

val clientTypeFingerprintStringMatch0 = clientTypeFingerprint.point {
    opcode(Opcode.CONST_STRING, Opcode.CONST_STRING_JUMBO)
    stringContains("10.29")
}

internal val conversionContextFingerprintToString2 = method("conversionContextFingerprintToString2") {
    params()
    // YTM 6.20: "ConversionContext{container="
    // Others:   "ConversionContext{containerInternal="
    stringsContaining("ConversionContext{container", ", identifierProperty=")
    name("toString")
}

internal val conversionContextFingerprintToString2StringMatch0 = conversionContextFingerprintToString2.point {
    opcode(Opcode.CONST_STRING, Opcode.CONST_STRING_JUMBO)
    stringContains("ConversionContext{container")
}

private fun FieldRefMatch.buildField(owner: String, name: String, type: String) {
    owner(owner)
    name(name)
    type(type)
}

val createPlayerRequestBodyWithModelFingerprint = method("createPlayerRequestBodyWithModelFingerprint") {
    returnsLike("L")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    opcode(Opcode.OR_INT_LIT16)
    accesses { buildField("Landroid/os/Build;", "BRAND", "Ljava/lang/String;") }
    accesses { buildField("Landroid/os/Build;", "MANUFACTURER", "Ljava/lang/String;") }
    accesses { buildField("Landroid/os/Build;", "MODEL", "Ljava/lang/String;") }
    accesses { buildField("Landroid/os/Build\$VERSION;", "RELEASE", "Ljava/lang/String;") }
    accesses { buildField("Landroid/os/Build\$VERSION;", "SDK_INT", "I") }
}

internal val createPlayerRequestBodyFingerprint = method("createPlayerRequestBodyFingerprint") {
    returns("V")
    paramsLike("L")
    opcodeSequence(
        Opcode.CHECK_CAST,
        Opcode.IGET,
        Opcode.AND_INT_LIT16,
    )
    stringsContaining("ms")
}

internal val createPlayerRequestBodyFingerprintMatch0 = createPlayerRequestBodyFingerprint.point {
    opcode(Opcode.CHECK_CAST)
    then { opcode(Opcode.IGET) }
    then { opcode(Opcode.AND_INT_LIT16) }
}.previous { opcode(Opcode.CHECK_CAST) }

/**
 * On YouTube, this class is 'Lcom/google/android/libraries/youtube/innertube/model/media/FormatStreamModel;'
 * On YouTube Music, class names are obfuscated.
 *
 * Literal checks remain predicates so instructionMatches still starts with the opcode sequence.
 */
internal val formatStreamModelConstructorFingerprint = method("formatStreamModelConstructorFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    opcodeSequence(
        Opcode.IGET_WIDE,
        Opcode.IPUT_WIDE,
    )
    // YouTube 21.51 replaced feature flag 45374643 with 45900669.
    custom { instructions.any { it.literal == 45374643L || it.literal == 45900669L } }
}

internal val formatStreamModelConstructorFingerprintMatch0 = formatStreamModelConstructorFingerprint.point {
    opcode(Opcode.IGET_WIDE)
    then { opcode(Opcode.IPUT_WIDE) }
}.previous { opcode(Opcode.IGET_WIDE) }

internal const val IS_DEFAULT_AUDIO_TRACK_STRING =
    "isDefaultAudioTrack="
internal const val AUDIO_TRACK_DISPLAY_NAME_STRING =
    "audioTrackDisplayName="
internal const val AUDIO_TRACK_ID_STRING =
    "audioTrackId="

/**
 * On YouTube, this class is 'Lcom/google/android/libraries/youtube/innertube/model/media/FormatStreamModel;'
 * On YouTube Music, class names are obfuscated.
 */
val formatStreamModelToStringFingerprint = method("formatStreamModelToStringFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Ljava/lang/String;")
    stringsContaining(
        IS_DEFAULT_AUDIO_TRACK_STRING,
        AUDIO_TRACK_DISPLAY_NAME_STRING,
        AUDIO_TRACK_ID_STRING
    )
    name("toString")
}

val mdxPlayerDirectorSetVideoStageFingerprint = method("mdxPlayerDirectorSetVideoStageFingerprint") {
    stringsContaining("MdxDirector setVideoStage ad should be null when videoStage is not an Ad state ")
}

internal val spannableStringBuilderFingerprint = method("spannableStringBuilderFingerprint") {
    returns("Ljava/lang/CharSequence;")
    stringsStartingWith("Failed to set PB Style Run Extension in TextComponentSpec.")
    calls(SPANNABLE_STRING_VALUE_OF)
    custom {
        instructions.any {
            it.opcode == Opcode.CONST_STRING &&
                    it.stringValue?.startsWith("Failed to set PB Style Run Extension in TextComponentSpec.") == true
        } &&
                instructions.any {
                    it.opcode == Opcode.INVOKE_STATIC && it.methodRef?.descriptor == SPANNABLE_STRING_REFERENCE
                }
    }
}

const val SPANNABLE_STRING_REFERENCE =
    "Landroid/text/SpannableString;->valueOf(Ljava/lang/CharSequence;)Landroid/text/SpannableString;"

private val SPANNABLE_STRING_VALUE_OF = MethodRef(
    "Landroid/text/SpannableString;",
    "valueOf",
    "(Ljava/lang/CharSequence;)Landroid/text/SpannableString;",
)

val startVideoInformerFingerprint = method("startVideoInformerFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    opcodeSequence(
        Opcode.INVOKE_INTERFACE,
        Opcode.RETURN_VOID
    )
    // Exactly "pc": a substring also matches loggers such as "ppc." and "rpc_r".
    strings("pc")
    custom { instructions.count { it.opcode == Opcode.CONST_STRING } == 1 }
}

internal val startVideoInformerFingerprintMatch0 = startVideoInformerFingerprint.point {
    opcode(Opcode.INVOKE_INTERFACE)
    then { opcode(Opcode.RETURN_VOID) }
}.previous { opcode(Opcode.INVOKE_INTERFACE) }

val videoLengthFingerprintLegacy = method("videoLengthFingerprintLegacy") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    stringsContaining("Gaplessly transitioning away from an Ad before it ends.")
}

val videoLengthFingerprint = method("videoLengthFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("J", "J")
    returns("V")
    // strings = listOf("Gaplessly transitioning away from an Ad before it ends.")
    literals(45633940L, 1000L)
    name("a")
}

val dislikeFingerprint = method("dislikeFingerprint") {
    returns("V")
    stringsContaining("like/dislike")
}

val likeFingerprint = method("likeFingerprint") {
    returns("V")
    stringsContaining("like/like")
}

val removeLikeFingerprint = method("removeLikeFingerprint") {
    returns("V")
    stringsContaining("like/removelike")
}

val playbackStartParametersConstructorFingerprint = method("playbackStartParametersConstructorFingerprint") {
    inClass(
        classTarget("playbackStartParametersToStringFingerprint class") {
            playbackStartParametersToStringFingerprint.method.classDef
        }
    )
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    opcode(Opcode.IPUT_OBJECT)
}

const val FIXED_RESOLUTION_STRING = ", initialPlaybackVideoQualityFixedResolution="
const val WATCH_NEXT_RESPONSE_PROCESSING_DELAY_STRING =
    ", watchNextResponseProcessingDelay="

val playbackStartParametersToStringFingerprint = method("playbackStartParametersToStringFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Ljava/lang/String;")
    stringsContaining(
        FIXED_RESOLUTION_STRING,
        WATCH_NEXT_RESPONSE_PROCESSING_DELAY_STRING
    )
    name("toString")
}
