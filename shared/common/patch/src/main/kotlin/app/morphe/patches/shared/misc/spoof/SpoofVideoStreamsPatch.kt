/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * Portions of this file are modified by anddea:
 * Copyright (C) 2026 anddea
 * https://github.com/anddea/revanced-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 *
 * Modified by lavinhoque33, 2026-10-21.
 */

package app.morphe.patches.shared.misc.spoof

import app.morphe.extension.shared.spoof.bindings.WebViewCheck
import app.morphe.extension.shared.patches.bindings.PatchStatus
import app.morphe.extension.shared.spoof.bindings.SpoofVideoStreamsPatch
import app.morphe.extension.shared.spoof.bindings.StreamingDataFields
import app.morphe.patches.shared.addInMorpheOrder
import app.morphe.patches.shared.makePublic
import app.morphe.patches.shared.VideoStreamingDataConstructorFingerprintMatch1
import app.morphe.patches.shared.VideoStreamingDataToStringFingerprint
import app.morphe.patches.shared.copyResources
import app.morphe.patches.shared.insertLiteralOverride
import app.morphe.patches.shared.misc.fix.proto.ProtobufClassParseByteArrayFingerprint
import app.morphe.patches.shared.misc.fix.proto.fixProtoLibraryPatch
import app.morphe.patches.shared.misc.request.buildRequestPatch
import app.morphe.patches.shared.misc.request.hookBuildRequest
import app.morphe.patches.shared.misc.request.hookMediaRequest
import app.morphe.patches.shared.misc.request.hookMediaResponseChunk
import app.morphe.patches.shared.misc.request.mediaRequestPatch
import app.reseam.patch.ExtMethod
import app.reseam.patch.MethodTarget
import app.reseam.patch.PatchBuilder
import app.reseam.patch.PatchRuntime
import app.reseam.patch.addMethod
import app.reseam.patch.after
import app.reseam.patch.alwaysReturn
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.isSet
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.ref
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.typeRef
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.StringRef
import app.reseam.patch.types.FieldRef

private const val EXTENSION_REGISTRY_LITE = "Lcom/google/protobuf/ExtensionRegistryLite;"

/**
 * Status of the server error a stream response fails with, when it is a SABR error.
 */
private const val HTTP_STATUS_SERVICE_UNAVAILABLE = 503

fun addMediaSessionOverride(hook: ExtMethod) =
    MediaSessionFeatureFlagFingerprintMatch0.forEach { insertLiteralOverride(hook) }

internal val spoofVideoStreamsResourcePatch = patch {
    execute {
        resources.copyResources(
            "spoof",
            "raw",
            "astring-1.9.0.min.js",
            "meriyah-6.1.4.min.js",
            "polyfill.js",
            "yt.solver.core.js",
            "yt.solver.wrapper.js",
            "po_token.html",
        )
    }
}

fun spoofVideoStreamsPatch(
    name: StringRef,
    description: StringRef,
    setClientOrderToUse: ExtMethod,
    mainActivityOnCreateFingerprint: MethodTarget,
    applicationInitFingerprint: MethodTarget?,
    fixParsePlaybackResponseFeatureFlag: () -> Boolean,
    fixMediaSessionFeatureFlag: () -> Boolean,
    fixReelItemWatchResponseFeatureFlag: () -> Boolean,
    hookAccountIdentity: () -> Boolean = { false },
    restoreMissingCuepointMethod: () -> Boolean = { false },
    block: PatchBuilder.() -> Unit,
    executeBlock: PatchRuntime.() -> Unit = {},
) = patch(name) {
    description(description)

    block()

    dependsOn(
        fixProtoLibraryPatch,
        spoofVideoStreamsResourcePatch,
        buildRequestPatch,
        mediaRequestPatch
    )

    execute {
        addInMorpheOrder(mainActivityOnCreateFingerprint, setClientOrderToUse) {
            mainActivityOnCreateFingerprint.before {
                call(setClientOrderToUse)
                WebViewCheck.showDialogIfNeeded(thisObject)
            }
        }

        // Also set the client order on Application init (Morphe a60a3b6),
        // so playback started without the main activity (widgets, etc.) uses the right clients.
        applicationInitFingerprint?.before { call(setClientOrderToUse) }

        PatchStatus.MobileWebMediaRequest.target.alwaysReturn(true)
        SpoofVideoStreamsPatch.isPatchIncluded.target.alwaysReturn(true)

        // region Fetch streaming data.
        // The requests of the app are not changed. The streams are fetched when the app requests a video,
        // and also when the app builds the streams of a video it loaded with a request that was not seen.

        hookBuildRequest(SpoofVideoStreamsPatch.fetchStreams, includeBody = true)

        // When a media response asks for the player response again, the app loads the video again,
        // which can be with requests that are not seen. The streams fetched before are not given again.
        ReloadPlayerResponseFingerprint.before { SpoofVideoStreamsPatch.onReloadPlayerResponse() }

        // The Onesie response of the app cannot be used with replaced SABR streams,
        // and its native check reports an error for each video. YouTube Music may not have it.
        if (OnesieResponseCompatibilityFingerprint.all.isNotEmpty()) {
            OnesieResponseCompatibilityFingerprint.single().before {
                whenTrue(SpoofVideoStreamsPatch.skipOnesieCompatibilityCheck(param(0))) { returnFalse() }
            }
        }

        // Make the media requests of the streams of TV clients name the TV client.
        hookMediaRequest(SpoofVideoStreamsPatch.onMediaRequest, replacesRequest = true)
        hookMediaResponseChunk(SpoofVideoStreamsPatch.onMediaResponseChunk)

        setStreamingData()

        BuildMediaDataSourceFingerprint.apply {
            // YouTube 21.39: constructor has an extra String parameter, fields are now
            // a (uri), d (http method), e (post data). Older: a, c, d.
            val isNewShape = parameterTypes.size == 11
            val uriField = field(owner, "a", "Landroid/net/Uri;")
            val httpMethodField = field(owner, if (isNewShape) "d" else "c", "I")
            val postDataField = field(owner, if (isNewShape) "e" else "d", "[B")

            after {
                thisObject.set(
                    postDataField,
                    SpoofVideoStreamsPatch.removeVideoPlaybackPostBody(
                        thisObject.field(uriField),
                        thisObject.field(httpMethodField),
                        thisObject.field(postDataField),
                    ),
                )
            }
        }

        NerdsStatsVideoFormatBuilderFingerprint.after { returnValue(SpoofVideoStreamsPatch.appendSpoofedClient(result)) }

        HlsCurrentTimeFingerprintMatch0.insertLiteralOverride(SpoofVideoStreamsPatch.fixHLSCurrentTime)

        disableSabr()

        // region Request plain streams of other clients as GET requests with a short range.
        // Streams of other clients are plain urls, which the server rejects or sends slowly if they are
        // requested like the streams of the app, with a POST body. Saving a video also requests a large
        // range, which the server sends at about playback speed.

        if (CronetUrlRequestBuildFingerprints.all.isNotEmpty()) {
            limitPlainStreamRequests()
        }

        // endregion

        if (hookAccountIdentity()) {
            accountIdentityFingerprint.before { SpoofVideoStreamsPatch.setAccountIdentity(param(2), param(3)) }
        }

        // YouTube Music 9.40 removed feature flag 45665455 entirely; the fingerprint is only that
        // literal, so no match means the flag is gone and there is nothing to override.
        if (fixParsePlaybackResponseFeatureFlag() && PlaybackStartDescriptorFeatureFlagFingerprint.all.isNotEmpty()) {
            PlaybackStartDescriptorFeatureFlagFingerprintMatch0.insertLiteralOverride(
                SpoofVideoStreamsPatch.usePlaybackStartFeatureFlag
            )
        }

        if (fixMediaSessionFeatureFlag()) {
            addMediaSessionOverride(SpoofVideoStreamsPatch.useMediaSessionFeatureFlag)
        }

        if (fixReelItemWatchResponseFeatureFlag()) {
            ReelItemWatchResponseFeatureFlagFingerprintMatch0.forEach {
                insertLiteralOverride(SpoofVideoStreamsPatch.useReelItemWatchResponseFeatureFlag)
            }
        }

        // Restore missing method sometimes called by
        // com.google.android.libraries.youtube.media.interfaces.NetFetchCallbacks$CppProxy
        // Method is present in YT 21.13+ but not older targets.
        if (restoreMissingCuepointMethod()) {
            restoreCuepointListParseFrom()
        }

        executeBlock()
    }
}

private fun PatchRuntime.setStreamingData() {
    val playerResponseClass = CreateStreamingDataFingerprint.parameterTypes.first()
    val streamingDataHolderClass = CreateStreamingDataFingerprint.owner
    val videoDetailsField = CreateStreamingDataFingerprintMatch5.field()
    val getStreamingDataField = CreateStreamingDataFingerprintMatch0.field()
    val setStreamingDataField = CreateStreamingDataFingerprintMatch1.field()
    val playerConfigField = CreateStreamingDataFingerprintMatch7.field()
    val playerConfigClass = playerConfigField.type
    val abrStateData = abrStateDataFingerprint(playerConfigClass)
    val mediaCommonConfigField = abrStateDataFingerprintMatch1(abrStateData, playerConfigClass).field()
    val mediaUstreamerRequestConfigField = abrStateDataFingerprintMatch2(abrStateData, playerConfigClass).field()
    val videoIdField = field(videoDetailsField.type, "c", "Ljava/lang/String;")
    val playerResponseDefaultInstance = field(playerResponseClass, "a", playerResponseClass)
    val playerConfigDefaultInstance = field(playerConfigClass, "a", playerConfigClass)
    // The extension reads and writes these from its own package.
    makePublic(
        videoIdField, playerResponseDefaultInstance, playerConfigDefaultInstance, getStreamingDataField,
        setStreamingDataField, playerConfigField, mediaCommonConfigField, mediaUstreamerRequestConfigField,
    )

    StreamingDataFields.videoId.implement {
        returnValue(param(0).cast(videoDetailsField.type).field(videoIdField))
    }
    StreamingDataFields.parsePlayerResponse.implement {
        val defaultInstance = staticField(playerResponseDefaultInstance)
        returnValue(call(ProtobufClassParseByteArrayFingerprint, defaultInstance, param(0)).cast(playerResponseClass))
    }
    StreamingDataFields.streamingData.implement {
        returnValue(param(0).cast(playerResponseClass).field(getStreamingDataField))
    }
    StreamingDataFields.setStreamingData.implement {
        param(0).cast(streamingDataHolderClass).set(setStreamingDataField, param(1).cast(setStreamingDataField.type))
        returnVoid()
    }
    StreamingDataFields.playerConfig.implement {
        returnValue(param(0).cast(playerResponseClass).field(playerConfigField))
    }
    StreamingDataFields.setPlayerConfig.implement {
        param(0).cast(playerResponseClass).set(playerConfigField, param(1).cast(playerConfigClass))
        returnVoid()
    }
    StreamingDataFields.playerConfigBytes.implement {
        returnValue(param(0).cast(playerConfigClass).callVirtual(playerConfigClass, "toByteArray", "()[B"))
    }
    StreamingDataFields.parsePlayerConfig.implement {
        val createBuilder = PlayerConfigBuilderFingerprintMatch2.instruction.methodRef!!
        val mergeFrom = PlayerConfigBuilderFingerprintMatch4.instruction.methodRef!!
        val builderClass = PlayerConfigBuilderFingerprintMatch5.instruction.typeRef!!
        val build = PlayerConfigBuilderFingerprintMatch6.instruction.methodRef!!

        val builder = staticField(playerConfigDefaultInstance)
            .callVirtual(createBuilder.definingClass, createBuilder.name, createBuilder.proto)
            .cast(builderClass)
        val registry = callStatic(EXTENSION_REGISTRY_LITE, "getGeneratedRegistry", "()$EXTENSION_REGISTRY_LITE")
        val merged = builder.callVirtual(mergeFrom.definingClass, mergeFrom.name, mergeFrom.proto, param(0), registry)
            .cast(builderClass)
        returnValue(merged.callVirtual(build.definingClass, build.name, build.proto).cast(playerConfigClass))
    }
    StreamingDataFields.mediaCommonConfig.implement {
        returnValue(param(0).cast(playerConfigClass).field(mediaCommonConfigField))
    }
    StreamingDataFields.mediaUstreamerRequestConfig.implement {
        returnValue(param(0).cast(mediaCommonConfigField.type).field(mediaUstreamerRequestConfigField))
    }
    StreamingDataFields.setMediaUstreamerRequestConfig.implement {
        param(0).cast(mediaCommonConfigField.type)
            .set(mediaUstreamerRequestConfigField, param(1).cast(mediaUstreamerRequestConfigField.type))
        returnVoid()
    }

    CreateStreamingDataFingerprintMatch5.after {
        SpoofVideoStreamsPatch.setStreamingData(thisObject, thisObject.field(videoDetailsField), param(0))
    }
}

// Several videos are set up at once, such as the next track of the queue,
// so the choice is made from the streams of the video the decision is for.
private fun PatchRuntime.disableSabr() {
    val mediaFetchEnumClass = MediaFetchEnumConstructorFingerprint.owner
    val sabrField = MediaFetchEnumConstructorFingerprintStringMatch2.next {
        opcode(Opcode.SPUT_OBJECT)
        field { type(mediaFetchEnumClass) }
    }.field()
    val videoStreamingDataType = VideoStreamingDataToStringFingerprint.owner
    val videoIdField = VideoStreamingDataConstructorFingerprintMatch1.field()

    method("mediaFetchDecisionFingerprint") {
        returns(mediaFetchEnumClass)
        // Older apps also pass the video ID and format before the streaming data.
        hasParam(videoStreamingDataType)
        opcodeSequence(Opcode.SGET_OBJECT, Opcode.RETURN_OBJECT)
    }.before {
        whenTrue(SpoofVideoStreamsPatch.disableSABR(paramOfType(videoStreamingDataType).field(videoIdField))) {
            returnValue(staticField(sabrField))
        }
    }
}

private fun PatchRuntime.limitPlainStreamRequests() {
    val requestBuilderFields = CronetUrlRequestBuildFingerprint.method.classDef.fields
    val urlField = requestBuilderFields.first {
        it.fieldType == "Ljava/lang/String;" && AccessFlags.FINAL.isSet(it.accessFlags)
    }.ref
    val uploadField = requestBuilderFields.first { it.fieldType == "Lorg/chromium/net/UploadDataProvider;" }.ref
    val httpMethodField = CronetUrlRequestSetHttpMethodFingerprintMatch0.field()

    CronetUrlRequestBuildFingerprintMatch0.captureArgumentAs("url", 1).before {
        capture("url").assign(SpoofVideoStreamsPatch.limitPlainStreamRange(capture("url")))
    }

    CronetUrlRequestBuildFingerprint.before {
        whenTrue(SpoofVideoStreamsPatch.isPlainStreamRequest(thisObject.field(urlField))) {
            thisObject.set(httpMethodField, string("GET"))
            thisObject.set(uploadField, nullObject)
        }
    }

    // Only the ranges of saved videos are shortened. A saved video is transferred through a priority
    // data source, which continues from the last byte it got after the transfer is paused. Playback
    // takes the pause as an error of the stream.
    priorityDataSourceOpenFingerprintMatch1.before { SpoofVideoStreamsPatch.onPriorityDataSourceOpen() }

    // A response with a shortened range ends before the requested range does. The app takes that
    // as the end of the stream, and a saved video would end there. Instead, the transfer is paused
    // like for a task of a higher priority, and the saved video continues from the last byte it got.
    // The response ends when its remaining byte count is zero, or when it is finished.
    //
    // The server can also answer a range with only a SABR error and no media. The app finds no media
    // and requests the same range again right away, over and over, until the server sends it, which
    // freezes playback for seconds or minutes. Instead, the response fails like a response with a
    // server error status, and the app requests the range from a fallback host.
    if (CronetDataSourceReadFingerprints.all.isEmpty() || InvalidResponseCodeExceptionFingerprints.all.isEmpty()) return

    val dataSourceClass = CronetDataSourceReadFingerprint.owner
    val remainingBytesField = CronetDataSourceReadFingerprintMatch4.field()
    val dataSpecType = CronetDataSourceReadFingerprintMatch1.instruction.methodRef!!.parameterTypes[1]
    val dataSpecField = CronetDataSourceReadFingerprint.method.classDef.fields.first { it.fieldType == dataSpecType }
        .let { field(dataSourceClass, it.name, it.fieldType) }
    val serverErrorException = InvalidResponseCodeExceptionFingerprint
    val pauseExceptionType = PriorityTooLowExceptionFingerprint.owner
    makePublic(remainingBytesField, dataSpecField)

    StreamingDataFields.remainingBytes.implement {
        returnValue(param(0).cast(dataSourceClass).field(remainingBytesField))
    }
    StreamingDataFields.serverErrorException.implement {
        returnValue(
            newInstance(
                serverErrorException.owner,
                serverErrorException.proto,
                int(HTTP_STATUS_SERVICE_UNAVAILABLE),
                nullObject,
                callStatic("Ljava/util/Collections;", "emptyMap", "()Ljava/util/Map;"),
                param(0).cast(dataSourceClass).field(dataSpecField),
            ).cast("Ljava/io/IOException;")
        )
    }
    StreamingDataFields.priorityTooLowException.implement {
        returnValue(newInstance(pauseExceptionType, "(II)V", int(0), int(0)).cast("Ljava/io/IOException;"))
    }

    // The response is read into a byte array or a buffer.
    listOf(
        CronetDataSourceReadBufferFingerprintMatch3 to CronetDataSourceReadBufferFingerprintMatch0,
        CronetDataSourceReadFingerprintMatch4 to CronetDataSourceReadFingerprintMatch1,
    ).forEach { (remainingBytesCleared, read) ->
        remainingBytesCleared.after { SpoofVideoStreamsPatch.checkStreamResponse(thisObject) }

        read.captureArgumentAs("buffer", 1).apply {
            before { SpoofVideoStreamsPatch.onStreamResponseReadStart(capture("buffer")) }
            after { SpoofVideoStreamsPatch.onStreamResponseRead(capture("buffer")) }
        }

        read.method.before { SpoofVideoStreamsPatch.checkStreamResponse(thisObject) }
    }
}

private fun PatchRuntime.restoreCuepointListParseFrom() {
    val cuepointListClass = CuepointListFingerprint.method.classDef
    val byteBufferParameters = "(Ljava/nio/ByteBuffer;$EXTENSION_REGISTRY_LITE)"
    if (cuepointListClass.methods.any { it.name == "parseFrom" && it.parameterTypes.firstOrNull() == "Ljava/nio/ByteBuffer;" }) {
        return
    }

    val cuepointListType = cuepointListClass.descriptor
    val defaultInstanceField: FieldRef = cuepointListClass.fields.single { it.fieldType == cuepointListType }.ref
    val superClass = cuepointListClass.superclass!!
    val superParseFrom = "(${superClass}Ljava/nio/ByteBuffer;$EXTENSION_REGISTRY_LITE)$superClass"
    checkNotNull(bytecode.findClass(superClass)?.method("parseFrom", superParseFrom)) {
        "$superClass has no parseFrom$superParseFrom"
    }

    klass(cuepointListType).addMethod(
        "parseFrom",
        "$byteBufferParameters$cuepointListType",
        AccessFlags.PUBLIC or AccessFlags.STATIC,
    ) {
        returnValue(
            callStatic(superClass, "parseFrom", superParseFrom, staticField(defaultInstanceField), param(0), param(1))
                .cast(cuepointListType)
        )
    }
}
