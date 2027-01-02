/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 *
 * Modified by lavinhoque33, 2026-10-21.
 */

package app.morphe.patches.shared.misc.spoof

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.reseam.patch.MethodTarget
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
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
import app.reseam.patch.types.Instruction

private const val STREAMING_DATA_OUTER_CLASS =
    $$"Lcom/google/protos/youtube/api/innertube/StreamingDataOuterClass$StreamingData;"

internal val CuepointListFingerprint = method("CuepointListFingerprint") {
    inClass(klass($$"Lcom/google/android/apps/youtube/proto/streaming/CuepointListOuterClass$CuepointList;"))
    name("<clinit>")
    calls { name("registerDefaultInstance") }
}

val BuildInnerTubeProtoRequestUriFingerprint = methods("BuildInnerTubeProtoRequestUriFingerprint") {
    params()
    // YouTube 21.51 omits the "key" query parameter literal here while keeping "youtubei/v1" and "asig".
    strings("youtubei/v1", "asig")
    calls {
        owner($$"Landroid/net/Uri$Builder;")
        name("appendQueryParameter")
        params("Ljava/lang/String;", "Ljava/lang/String;")
        returns($$"Landroid/net/Uri$Builder;")
    }
    custom {
        instructions.any { it.opcode == Opcode.CHECK_CAST && it.typeRef == "Ljava/lang/String;" } &&
            instructions.any {
                // YT 21.20, YTM 9.18
                it.methodRef?.let { ref ->
                    ref.definingClass == $$"Landroid/net/Uri$Builder;" && ref.name == "build" && ref.proto == "()Landroid/net/Uri;"
                } == true ||
                    // YT 21.21+, YTM 9.19+
                    it.opcode == Opcode.RETURN_OBJECT
            }
    }
}

/**
 * Native check of whether the Onesie response of a video, which the app fetches with its own player request,
 * can be used with the streams of the player response.
 */
internal val OnesieResponseCompatibilityFingerprint = methods("OnesieResponseCompatibilityFingerprint") {
    custom { owner == $$"Lcom/google/android/libraries/youtube/media/interfaces/OnesieResponseSelector$CppProxy;" }
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Z")
    params(
        "Ljava/lang/String;",
        "Lcom/google/android/libraries/youtube/media/interfaces/PlayerResponseCompatibilityRequirements;"
    )
}

private val CreateStreamingDataParentFingerprint = method("CreateStreamingDataParentFingerprint") {
    strings("Invalid playback type; streaming data is not playable")
}

private val createStreamingDataParentClass = classTarget("CreateStreamingDataParentFingerprint class") {
    CreateStreamingDataParentFingerprint.method.classDef
}

val CreateStreamingDataFingerprint = method("CreateStreamingDataFingerprint") {
    inClass(createStreamingDataParentClass)
    name("<init>")
    paramsLike("L")
    accesses { type(STREAMING_DATA_OUTER_CLASS) }
    opcodeSequence(
        Opcode.IPUT_OBJECT,
        Opcode.IGET_OBJECT,
        Opcode.IF_NEZ,
        Opcode.SGET_OBJECT,
        Opcode.IPUT_OBJECT,
    )
    opcode(Opcode.AND_INT_LIT8)
    custom {
        instructions.any {
            it.opcode == Opcode.IPUT_OBJECT &&
                it.fieldRef?.let { field -> field.definingClass == owner && field.fieldType == STREAMING_DATA_OUTER_CLASS } == true
        }
    }
}

val CreateStreamingDataFingerprintMatch5 = CreateStreamingDataFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    field { type(STREAMING_DATA_OUTER_CLASS) }
    then(within = 8) {
        opcode(Opcode.IPUT_OBJECT)
        field { owner(CreateStreamingDataFingerprint.owner); type(STREAMING_DATA_OUTER_CLASS) }
    }
    then { opcode(Opcode.IGET_OBJECT) }
    then { opcode(Opcode.IF_NEZ) }
    then { opcode(Opcode.SGET_OBJECT) }
    then {
        opcode(Opcode.IPUT_OBJECT)
        field { owner(CreateStreamingDataFingerprint.owner) }
    }
}

val CreateStreamingDataFingerprintMatch2 =
    CreateStreamingDataFingerprintMatch5.previous { opcode(Opcode.IGET_OBJECT) }

val CreateStreamingDataFingerprintMatch1 =
    CreateStreamingDataFingerprintMatch5.previous { opcode(Opcode.IPUT_OBJECT) }

internal val CreateStreamingDataFingerprintMatch0 = CreateStreamingDataFingerprintMatch1.previous {
    opcode(Opcode.IGET_OBJECT)
    field { type(STREAMING_DATA_OUTER_CLASS) }
}

internal val CreateStreamingDataFingerprintMatch7 = CreateStreamingDataFingerprintMatch5.next {
    opcode(Opcode.AND_INT_LIT8)
    then(within = 6) { opcode(Opcode.IGET_OBJECT) }
}

internal fun abrStateDataFingerprint(playerConfigClass: String) = method("abrStateDataFingerprint") {
    // YouTube 21.51 returns DataSpec (an object) instead of a long.
    custom { returnType == "J" || returnType.startsWith("L") }
    accesses { type(playerConfigClass) }
    accesses { owner(playerConfigClass) }
    strings("/videoplayback", "AbrStateDataSpec: Unexpected http body.")
}

internal fun abrStateDataFingerprintMatch1(fingerprint: MethodTarget, playerConfigClass: String) =
    fingerprint.point {
        opcode(Opcode.IGET_OBJECT)
        field { type(playerConfigClass) }
        then {
            opcode(Opcode.IGET_OBJECT)
            field { owner(playerConfigClass) }
        }
    }

internal fun abrStateDataFingerprintMatch2(fingerprint: MethodTarget, playerConfigClass: String) =
    fingerprint.point {
        opcode(Opcode.IGET_OBJECT)
        field { type(playerConfigClass) }
        then {
            opcode(Opcode.IGET_OBJECT)
            field { owner(playerConfigClass) }
        }
        then(within = 6) { opcode(Opcode.IGET_OBJECT) }
    }

private const val EXTENSION_REGISTRY_LITE = "Lcom/google/protobuf/ExtensionRegistryLite;"

internal val PlayerConfigBuilderFingerprint = method("PlayerConfigBuilderFingerprint") {
    returns("Lcom/google/protobuf/MessageLite;")
    strings("com.google.android.libraries.youtube.innertube.pref.player_config_supplier")
    calls { name("decode"); returns("[B") }
    calls { name("createBuilder"); params() }
    calls { owner(EXTENSION_REGISTRY_LITE); name("getGeneratedRegistry"); params(); returns(EXTENSION_REGISTRY_LITE) }
    calls { name("mergeFrom"); params("[B", EXTENSION_REGISTRY_LITE) }
    calls { name("build"); params() }
    opcode(Opcode.CHECK_CAST)
}

internal val PlayerConfigBuilderFingerprintMatch6 = PlayerConfigBuilderFingerprint.point {
    string("com.google.android.libraries.youtube.innertube.pref.player_config_supplier")
    then(within = ANYWHERE) { invoke(Opcode.INVOKE_STATIC) { name("decode"); returns("[B") } }
    then(within = 6) { invoke(Opcode.INVOKE_VIRTUAL) { name("createBuilder"); params() } }
    then(within = 6) {
        invoke(Opcode.INVOKE_STATIC) {
            owner(EXTENSION_REGISTRY_LITE)
            name("getGeneratedRegistry")
            params()
            returns(EXTENSION_REGISTRY_LITE)
        }
    }
    then(within = 6) { invoke(Opcode.INVOKE_VIRTUAL) { name("mergeFrom"); params("[B", EXTENSION_REGISTRY_LITE) } }
    then(within = 4) { opcode(Opcode.CHECK_CAST) }
    then(within = 4) { invoke(Opcode.INVOKE_VIRTUAL) { name("build"); params() } }
}

internal val PlayerConfigBuilderFingerprintMatch5 =
    PlayerConfigBuilderFingerprintMatch6.previous { opcode(Opcode.CHECK_CAST) }

internal val PlayerConfigBuilderFingerprintMatch4 = PlayerConfigBuilderFingerprintMatch5.previous {
    invoke(Opcode.INVOKE_VIRTUAL) { name("mergeFrom"); params("[B", EXTENSION_REGISTRY_LITE) }
}

internal val PlayerConfigBuilderFingerprintMatch2 = PlayerConfigBuilderFingerprintMatch4.previous {
    invoke(Opcode.INVOKE_VIRTUAL) { name("createBuilder"); params() }
}

// YouTube 21.39 inserted a String parameter after the position (Uri, J, String, I, [B, ...)
// and renamed the fields. Both shapes are accepted.
private val BUILD_MEDIA_DATA_SOURCE_PARAMETERS_LEGACY = listOf(
    "Landroid/net/Uri;", "J", "I", "[B", "Ljava/util/Map;",
    "J", "J", "Ljava/lang/String;", "I", "Ljava/lang/Object;",
)

private val BUILD_MEDIA_DATA_SOURCE_PARAMETERS_21_39 = listOf(
    "Landroid/net/Uri;", "J", "Ljava/lang/String;", "I", "[B", "Ljava/util/Map;",
    "J", "J", "Ljava/lang/String;", "I", "Ljava/lang/Object;",
)

internal val BuildMediaDataSourceFingerprint = method("BuildMediaDataSourceFingerprint") {
    hasParam("Landroid/net/Uri;")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    returns("V")
    custom {
        parameterTypes == BUILD_MEDIA_DATA_SOURCE_PARAMETERS_LEGACY ||
                parameterTypes == BUILD_MEDIA_DATA_SOURCE_PARAMETERS_21_39
    }
}

internal val HlsCurrentTimeFingerprint = method("HlsCurrentTimeFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("Z", "L")
    literals(45355374L)
}

internal val HlsCurrentTimeFingerprintMatch0 = HlsCurrentTimeFingerprint.point { literal(45355374L) }

internal val MediaFetchEnumConstructorFingerprint = method("MediaFetchEnumConstructorFingerprint") {
    returns("V")
    strings(
        "ENABLED",
        "DISABLED_FOR_PLAYBACK",
        "DISABLED_BY_SABR_STREAMING_URI"
    )
}

internal val MediaFetchEnumConstructorFingerprintStringMatch2 =
    MediaFetchEnumConstructorFingerprint.point { string("DISABLED_BY_SABR_STREAMING_URI") }

internal val NerdsStatsVideoFormatBuilderFingerprint = method("NerdsStatsVideoFormatBuilderFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    returns("Ljava/lang/String;")
    paramsLike("L")
    strings("codecs=\"")
    // YouTube 21.39: a codec-parsing helper (String -> String) also contains "codecs=\""
    // and matches the generic "L" parameter. The target takes a format object, not a String.
    custom { parameterTypes.firstOrNull() != "Ljava/lang/String;" }
}

val accountIdentityFingerprint = method("accountIdentityFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    strings(
        "Null getId",
        "Null getAccountName",
        "Null getPageId",
        "Null getDataSyncId",
        "Null getGaiaDelegationType",
        "Null getDelegationContext"
    )
    custom {
        parameterTypes.size > 4 && parameterTypes[2] == "Ljava/lang/String;" && parameterTypes[3] == "Z"
    }
}

internal val PlaybackStartDescriptorFeatureFlagFingerprint = methods("PlaybackStartDescriptorFeatureFlagFingerprint") {
    literals(45665455L)
}

internal val PlaybackStartDescriptorFeatureFlagFingerprintMatch0 =
    PlaybackStartDescriptorFeatureFlagFingerprint.single().point { literal(45665455L) }

internal val MediaSessionFeatureFlagFingerprint = methods("MediaSessionFeatureFlagFingerprint") {
    params()
    returns("Z")
    literals(45640404L)
    opcode(Opcode.MOVE_RESULT, Opcode.RETURN)
}

internal val MediaSessionFeatureFlagFingerprintMatch0 = MediaSessionFeatureFlagFingerprint.points {
    literal(45640404L)
}

// Feature flag that causes Shorts content to freeze and fail to load when scrolling.
// Flag does not seem to affect Shorts if spoofing is off.
internal val ReelItemWatchResponseFeatureFlagFingerprint = methods("ReelItemWatchResponseFeatureFlagFingerprint") {
    literals(45638126L)
}

internal val ReelItemWatchResponseFeatureFlagFingerprintMatch0 = ReelItemWatchResponseFeatureFlagFingerprint.points {
    literal(45638126L)
}

/**
 * Called by native code when a media response asks the player to load the player response again.
 * Older app versions also have a native implementation of the callbacks.
 */
internal val ReloadPlayerResponseFingerprint = method("ReloadPlayerResponseFingerprint") {
    returns("V")
    params(
        $$"Lcom/google/android/apps/youtube/proto/streaming/ReloadPlayerResponseOuterClass$ReloadPlayerResponse;"
    )
    custom {
        classDef.superclass == "Lcom/google/android/libraries/youtube/media/interfaces/PlaybackControllerCallbacks;" &&
            !owner.endsWith($$"$CppProxy;")
    }
}

/**
 * Builds a Cronet url request, which every network request of the app is made with.
 */
internal val CronetUrlRequestBuildFingerprints = methods("CronetUrlRequestBuildFingerprint") {
    name("build")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Lorg/chromium/net/ExperimentalUrlRequest;")
    params()
    // Creates the request with the url and the other values of the builder.
    calls { returns("Lorg/chromium/net/ExperimentalUrlRequest;") }
    custom { classDef.superclass == "Lorg/chromium/net/ExperimentalUrlRequest\$Builder;" }
}

internal val CronetUrlRequestBuildFingerprint = CronetUrlRequestBuildFingerprints.single()

internal val CronetUrlRequestBuildFingerprintMatch0 = CronetUrlRequestBuildFingerprint.point {
    invoke { returns("Lorg/chromium/net/ExperimentalUrlRequest;") }
}

private val cronetUrlRequestBuildClass = classTarget("CronetUrlRequestBuildFingerprint class") {
    CronetUrlRequestBuildFingerprint.method.classDef
}

internal val CronetUrlRequestSetHttpMethodFingerprint = method("CronetUrlRequestSetHttpMethodFingerprint") {
    inClass(cronetUrlRequestBuildClass)
    name("setHttpMethod")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Lorg/chromium/net/ExperimentalUrlRequest\$Builder;")
    params("Ljava/lang/String;")
    custom {
        instructions.any {
            it.opcode == Opcode.IPUT_OBJECT &&
                it.fieldRef?.let { field -> field.definingClass == owner && field.fieldType == "Ljava/lang/String;" } == true
        }
    }
}

internal val CronetUrlRequestSetHttpMethodFingerprintMatch0 = CronetUrlRequestSetHttpMethodFingerprint.point {
    opcode(Opcode.IPUT_OBJECT)
    field { owner(CronetUrlRequestSetHttpMethodFingerprint.owner); type("Ljava/lang/String;") }
}

// Reads the next part of the response.
private fun Instruction.readsResponsePart(owner: String) = methodRef?.let {
    it.definingClass == owner &&
        it.returnType == "V" &&
        it.parameterTypes.size == 2 &&
        it.parameterTypes[0] == "Ljava/nio/ByteBuffer;" &&
        it.parameterTypes[1].startsWith("L")
} == true

/**
 * Reads the response of a Cronet data source.
 * If the response is finished, the remaining byte count is cleared and the end of the data is returned.
 */
internal val CronetDataSourceReadFingerprints = methods("CronetDataSourceReadFingerprint") {
    returns("I")
    params("[B", "I", "I")
    calls { owner("Ljava/nio/ByteBuffer;"); name("clear") }
    opcodeSequence(Opcode.IGET_BOOLEAN, Opcode.IF_EQZ, Opcode.IPUT_WIDE)
    custom { instructions.any { it.readsResponsePart(owner) } }
}

internal val CronetDataSourceReadFingerprint = CronetDataSourceReadFingerprints.single()

internal val CronetDataSourceReadFingerprintMatch4 = CronetDataSourceReadFingerprint.point {
    invoke { owner("Ljava/nio/ByteBuffer;"); name("clear") }
    then(within = ANYWHERE) { where { readsResponsePart(CronetDataSourceReadFingerprint.owner) } }
    // If the response is finished.
    then {
        opcode(Opcode.IGET_BOOLEAN)
        field { owner(CronetDataSourceReadFingerprint.owner); type("Z") }
    }
    then { opcode(Opcode.IF_EQZ) }
    // Remaining byte count of the request.
    then {
        opcode(Opcode.IPUT_WIDE)
        field { owner(CronetDataSourceReadFingerprint.owner); type("J") }
    }
}

internal val CronetDataSourceReadFingerprintMatch1 = CronetDataSourceReadFingerprintMatch4.previous {
    where { readsResponsePart(CronetDataSourceReadFingerprint.owner) }
}

private val cronetDataSourceReadClass = classTarget("CronetDataSourceReadFingerprint class") {
    CronetDataSourceReadFingerprint.method.classDef
}

/**
 * Reads the response of a Cronet data source into a buffer.
 * If the response is finished, the remaining byte count is cleared and the end of the data is returned.
 */
internal val CronetDataSourceReadBufferFingerprint = method("CronetDataSourceReadBufferFingerprint") {
    inClass(cronetDataSourceReadClass)
    returns("I")
    params("Ljava/nio/ByteBuffer;")
    opcodeSequence(Opcode.IGET_BOOLEAN, Opcode.IF_EQZ, Opcode.IPUT_WIDE)
    custom { instructions.any { it.readsResponsePart(owner) } }
}

internal val CronetDataSourceReadBufferFingerprintMatch3 = CronetDataSourceReadBufferFingerprint.point {
    where { readsResponsePart(CronetDataSourceReadBufferFingerprint.owner) }
    // If the response is finished.
    then {
        opcode(Opcode.IGET_BOOLEAN)
        field { owner(CronetDataSourceReadBufferFingerprint.owner); type("Z") }
    }
    then { opcode(Opcode.IF_EQZ) }
    // Remaining byte count of the request.
    then {
        opcode(Opcode.IPUT_WIDE)
        field { owner(CronetDataSourceReadBufferFingerprint.owner); type("J") }
    }
}

internal val CronetDataSourceReadBufferFingerprintMatch0 = CronetDataSourceReadBufferFingerprintMatch3.previous {
    where { readsResponsePart(CronetDataSourceReadBufferFingerprint.owner) }
}

/**
 * Exception of a response with an HTTP error status. For a server error, the app requests
 * the stream again from a fallback host.
 */
internal val InvalidResponseCodeExceptionFingerprints = methods("InvalidResponseCodeExceptionFingerprint") {
    name("<init>")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    returns("V")
    paramsLike("I", "Ljava/io/IOException;", "Ljava/util/Map;", "L")
    strings("Response code: ")
}

internal val InvalidResponseCodeExceptionFingerprint = InvalidResponseCodeExceptionFingerprints.single()

/**
 * Exception that pauses a transfer for a task of a higher priority.
 * A saved video continues from the last byte it got, after it is paused.
 */
internal val PriorityTooLowExceptionFingerprint = method("PriorityTooLowExceptionFingerprint") {
    name("<init>")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    returns("V")
    params("I", "I")
    strings("Priority too low [priority=")
    custom { classDef.superclass == "Ljava/io/IOException;" }
}

/**
 * Throws the exception of [PriorityTooLowExceptionFingerprint] if a task of a higher priority is running.
 */
internal val priorityTaskManagerProceedOrThrowFingerprint = method("priorityTaskManagerProceedOrThrowFingerprint") {
    returns("V")
    params("I")
    calls(PriorityTooLowExceptionFingerprint)
}

/**
 * Opens the data source a priority data source wraps, after it checks the priority of its task.
 * Only saved videos are transferred through a priority data source.
 */
internal val priorityDataSourceOpenFingerprint = method("priorityDataSourceOpenFingerprint") {
    returns("J")
    paramsLike("L")
    calls(priorityTaskManagerProceedOrThrowFingerprint)
    calls { returns("J") }
}

internal val priorityDataSourceOpenFingerprintMatch1 = priorityDataSourceOpenFingerprint.point {
    calls(priorityTaskManagerProceedOrThrowFingerprint)
    then(within = 4) { invoke(Opcode.INVOKE_INTERFACE) { returns("J") } }
}
