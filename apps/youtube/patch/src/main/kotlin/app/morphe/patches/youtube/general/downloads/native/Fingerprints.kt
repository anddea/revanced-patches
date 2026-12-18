/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.general.downloads.native

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.VideoStreamingDataToStringFingerprint
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.returnsLike
import app.morphe.patches.shared.typeMatches
import app.morphe.patches.youtube.video.information.ModernChannelInformationFingerprint
import app.reseam.patch.MethodTarget
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.literal
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.dex.stringValue
import app.reseam.patch.dex.typeRef
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.types.MethodRef

internal val YouTubeOfflineVideoEndpointFingerprint = method("YouTubeOfflineVideoEndpointFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike(
        "Ljava/util/Map;",
        "L",
        "Ljava/lang/String", // Video ID
        "L",
    )
    stringsStartingWith("Unsupported Offline Video Action: ")
    custom {
        instructions.any {
            it.stringValue == "Unsupported Offline Video Action: " || // 21.14 and lower
                    it.stringValue == "Unsupported Offline Video Action: %s" // 21.15+
        }
    }
}

/**
 * Playlist ID of the Downloads list, which a saved video played from Downloads is started with.
 */
internal const val DOWNLOADS_PLAYLIST_ID = "PPSV"

/**
 * Builds the play command of a Downloads card, which starts at the position saved in Downloads.
 */
internal val OfflineDownloadCardCommandFingerprint = method("OfflineDownloadCardCommandFingerprint") {
    // Calculates the start time in seconds from the length and the saved position.
    calls { params("J", "J"); returns("F") }
    opcode(Opcode.MOVE_RESULT)
    strings(DOWNLOADS_PLAYLIST_ID)
    calls { params("Ljava/lang/String;", "Ljava/lang/String;", "I", "F") }
}

internal val OfflineDownloadCardCommandFingerprintMatch0 = OfflineDownloadCardCommandFingerprint.point {
    invoke(Opcode.INVOKE_STATIC) { params("J", "J"); returns("F") }
    then { opcode(Opcode.MOVE_RESULT) }
    then { string(DOWNLOADS_PLAYLIST_ID) }
    then(within = 6) { invoke(Opcode.INVOKE_STATIC) { params("Ljava/lang/String;", "Ljava/lang/String;", "I", "F") } }
}.previous { invoke(Opcode.INVOKE_STATIC) { params("J", "J"); returns("F") } }

/**
 * The PlaybackStartDescriptor toString(), which logs the video ID and then the playlist ID.
 */
internal val PlaybackStartDescriptorIdsFingerprint = method("PlaybackStartDescriptorIdsFingerprint") {
    name("toString")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Ljava/lang/String;")
    calls(MethodRef("Ljava/util/Locale;", "getDefault", "()Ljava/util/Locale;"))
    calls { returns("Ljava/lang/String;"); params() } // Video ID and playlist ID.
    opcode(Opcode.MOVE_RESULT_OBJECT)
    stringsStartingWith("PlaybackStartDescriptor:")
}

internal val PlaybackStartDescriptorIdsFingerprintMatch3 = PlaybackStartDescriptorIdsFingerprint.point {
    invoke { owner("Ljava/util/Locale;"); name("getDefault"); params(); returns("Ljava/util/Locale;") }
    then(within = ANYWHERE) { invoke { returns("Ljava/lang/String;"); params() } } // Video ID.
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
    then { invoke { returns("Ljava/lang/String;"); params() } } // Playlist ID.
}

internal val PlaybackStartDescriptorIdsFingerprintMatch1 = PlaybackStartDescriptorIdsFingerprintMatch3
    .previous { opcode(Opcode.MOVE_RESULT_OBJECT) }
    .previous { invoke { returns("Ljava/lang/String;"); params() } }

/**
 * 21.46+
 *
 * Runnable of the worker that loads the saved player response of a saved video
 * and returns it to the callback.
 */
internal fun offlinePlaybackWorkerRunnableFingerprint(descriptorType: String) =
    method("offlinePlaybackWorkerRunnableFingerprint") {
        name("run")
        returns("V")
        params()
        accesses { type(descriptorType) }
        // Returns the Downloads entry of a video ID from the store of the current account.
        callsMethod { parameterTypes == listOf("Ljava/lang/String;") && typeMatches(returnType, "L") }
        // Callback with the player response, after which the method returns.
        calls { params("Ljava/lang/Object;", "Ljava/lang/Object;"); returns("V") }
        opcode(Opcode.RETURN_VOID)
        strings("Unplayable Video")
        custom {
            instructions.any {
                it.opcode == Opcode.IGET_OBJECT &&
                        it.fieldRef?.let { field -> field.definingClass == owner && field.fieldType == descriptorType } == true
            }
        }
    }

internal fun offlinePlaybackWorkerRunnableFingerprintMatch0(fingerprint: MethodTarget, descriptorType: String) =
    fingerprint.point {
        opcode(Opcode.IGET_OBJECT)
        field { owner(fingerprint.owner); type(descriptorType) }
    }

internal fun offlinePlaybackWorkerRunnableFingerprintMatch1(fingerprint: MethodTarget, descriptorType: String) =
    fingerprint.point {
        opcode(Opcode.IGET_OBJECT)
        field { owner(fingerprint.owner); type(descriptorType) }
        then(within = ANYWHERE) {
            invoke { params("Ljava/lang/String;") }
            where { methodRef?.let { typeMatches(it.returnType, "L") } == true }
        }
    }

internal fun offlinePlaybackWorkerRunnableFingerprintMatch2(fingerprint: MethodTarget, descriptorType: String) =
    fingerprint.point {
        opcode(Opcode.IGET_OBJECT)
        field { owner(fingerprint.owner); type(descriptorType) }
        then(within = ANYWHERE) {
            invoke { params("Ljava/lang/String;") }
            where { methodRef?.let { typeMatches(it.returnType, "L") } == true }
        }
        then(within = ANYWHERE) {
            invoke(Opcode.INVOKE_INTERFACE) { params("Ljava/lang/Object;", "Ljava/lang/Object;"); returns("V") }
        }
        then { opcode(Opcode.RETURN_VOID) }
    }.previous { invoke(Opcode.INVOKE_INTERFACE) { params("Ljava/lang/Object;", "Ljava/lang/Object;"); returns("V") } }

/**
 * 21.45 and older.
 *
 * Loads the saved player response of a saved video and returns it to the callback.
 */
internal fun offlinePlaybackWorkerLegacyFingerprint(descriptorType: String) =
    method("offlinePlaybackWorkerLegacyFingerprint") {
        exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
        returns("V")
        paramsLike(descriptorType, "L")
        // Callback with the player response, after which the method returns.
        calls { params("Ljava/lang/Object;", "Ljava/lang/Object;"); returns("V") }
        opcode(Opcode.RETURN_VOID)
        strings("Unplayable Video")
    }

internal fun offlinePlaybackWorkerLegacyFingerprintMatch0(fingerprint: MethodTarget) = fingerprint.point {
    invoke(Opcode.INVOKE_INTERFACE) { params("Ljava/lang/Object;", "Ljava/lang/Object;"); returns("V") }
    then { opcode(Opcode.RETURN_VOID) }
}.previous { invoke(Opcode.INVOKE_INTERFACE) { params("Ljava/lang/Object;", "Ljava/lang/Object;"); returns("V") } }

/**
 * 21.45 and older.
 *
 * Returns the Downloads entry of a video ID from the store of the current account.
 */
internal fun offlinePlaybackEntryLegacyFingerprint(workerType: String) =
    method("offlinePlaybackEntryLegacyFingerprint") {
        inClass(klass(workerType))
        exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
        returnsLike("L")
        params("Ljava/lang/String;")
        calls(
            MethodRef(
                "Lcom/google/common/util/concurrent/ListenableFuture;",
                "get",
                "(JLjava/util/concurrent/TimeUnit;)Ljava/lang/Object;"
            )
        )
    }

/**
 * Copies the position of a Downloads entry to the playback position record (entity type 76).
 */
internal fun offlineDownloadPositionCopyFingerprint(entryType: String) =
    method("offlineDownloadPositionCopyFingerprint") {
        returns("Lj$/util/Optional;")
        params(entryType)
        literals(76L)
        calls { params("Ljava/lang/String;"); returns("V") }
        // Saved position in seconds.
        accesses { owner(entryType) }
        calls(MethodRef("Ljava/lang/Long;", "valueOf", "(J)Ljava/lang/Long;"))
    }

internal fun offlineDownloadPositionCopyFingerprintMatch2(fingerprint: MethodTarget, entryType: String) =
    fingerprint.point {
        literal(76L)
        then(within = ANYWHERE) { invoke(Opcode.INVOKE_VIRTUAL) { params("Ljava/lang/String;"); returns("V") } }
        then {
            opcode(Opcode.IGET_WIDE)
            field { owner(entryType) }
        }
    }

/**
 * Length of the video in milliseconds, from the length in seconds.
 */
internal fun offlineDownloadDurationFingerprint(playerResponseModelClass: String) =
    method("offlineDownloadDurationFingerprint") {
        inClass(klass(playerResponseModelClass))
        returns("J")
        params()
        accesses { owner("Ljava/util/concurrent/TimeUnit;"); name("SECONDS") }
        calls { owner(playerResponseModelClass); returns("I"); params() } // Length in seconds.
        opcodeSequence(Opcode.MOVE_RESULT, Opcode.INT_TO_LONG)
        calls(MethodRef("Ljava/util/concurrent/TimeUnit;", "toMillis", "(J)J"))
    }

internal fun offlineDownloadDurationFingerprintMatch1(fingerprint: MethodTarget, playerResponseModelClass: String) =
    fingerprint.point {
        opcode(Opcode.SGET_OBJECT)
        field { owner("Ljava/util/concurrent/TimeUnit;"); name("SECONDS") }
        then { invoke(Opcode.INVOKE_VIRTUAL) { owner(playerResponseModelClass); returns("I"); params() } }
    }

private val localDirectorClass = classTarget("ModernChannelInformationFingerprint class") {
    ModernChannelInformationFingerprint.all.map { it.method.classDef }.distinct().single()
}

/**
 * LocalDirector loadVideo(), which calls the method that loads the player response.
 */
internal fun localDirectorLoadFingerprint(playerResponseModelType: String, descriptorType: String) =
    method("localDirectorLoadFingerprint") {
        inClass(localDirectorClass)
        returns("V")
        params(playerResponseModelType, descriptorType)
        strings("loadVideo() called on LocalDirector in wrong state")
        custom {
            instructions.any {
                it.methodRef?.let { ref ->
                    ref.definingClass == owner &&
                            ref.returnType == "V" &&
                            ref.parameterTypes.size == 2 &&
                            typeMatches(ref.parameterTypes[0], "L") &&
                            ref.parameterTypes[1] == descriptorType
                } == true
            }
        }
    }

internal fun localDirectorLoadFingerprintMatch0(fingerprint: MethodTarget, descriptorType: String) =
    fingerprint.point {
        invoke { owner(fingerprint.owner); paramCount(2); returns("V") }
        where {
            methodRef?.parameterTypes?.let { typeMatches(it[0], "L") && it[1] == descriptorType } == true
        }
    }

/**
 * Saves or removes a playlist, such as from the Download button of a playlist page header.
 */
internal val YouTubeOfflinePlaylistEndpointFingerprint = method("YouTubeOfflinePlaylistEndpointFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike(
        "L",
        "Ljava/util/Map;",
        "Ljava/lang/String;", // Playlist ID
        "L", // Action
    )
    stringsStartingWith("Unsupported Offline Playlist Action: ")
    custom {
        instructions.any {
            it.stringValue == "Unsupported Offline Playlist Action: " || // 20.x
                    it.stringValue == "Unsupported Offline Playlist Action: %d" // 21.x
        }
    }
}

private val saveOfflineVideoParameters = listOf(
    "Ljava/lang/String;", // Video ID
    "L", // Offlineability renderer
    "L",
    "L",
    "L",
    "I"
)

/**
 * Matches the offline video endpoint method, to find the call that saves a video with its offlineability renderer.
 * The quality picker and the Premium upsell of the video are both shown by the called method.
 */
internal val SaveOfflineVideoCallFingerprint = method("SaveOfflineVideoCallFingerprint") {
    inClass(classTarget("YouTubeOfflineVideoEndpointFingerprint class") {
        YouTubeOfflineVideoEndpointFingerprint.method.classDef
    })
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike(
        "Ljava/util/Map;",
        "L",
        "Ljava/lang/String",
        "L",
    )
    callsMethod {
        returnType == "V" &&
                parameterTypes.size == saveOfflineVideoParameters.size &&
                parameterTypes.zip(saveOfflineVideoParameters).all { (actual, declared) -> typeMatches(actual, declared) }
    }
}

internal val SaveOfflineVideoCallFingerprintMatch0 = SaveOfflineVideoCallFingerprint.point {
    invoke { returns("V"); paramCount(saveOfflineVideoParameters.size) }
    where {
        methodRef?.parameterTypes?.zip(saveOfflineVideoParameters)
            ?.all { (actual, declared) -> typeMatches(actual, declared) } == true
    }
}

/**
 * Resolves a command with the first command mapping that supports it.
 */
internal val ResolveCommandFingerprint = method("ResolveCommandFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike("L", "Ljava/util/Map;")
    stringsStartingWith("Unknown command not resolved")
    custom {
        instructions.any {
            it.stringValue == "Unknown command not resolved" || // 20.x
                    it.stringValue == "Unknown command not resolved %s" // 21.x
        }
    }
}

/**
 * Response callback of the 'ypc/get_offline_upsell' endpoint.
 */
internal val OfflineUpsellResponseFingerprint = method("OfflineUpsellResponseFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("Ljava/lang/Object;")
    opcode(Opcode.CHECK_CAST) // Response.
    literals(131899791L) // Upsell renderer of the response.
    strings("YpcGetOfflineUpsellResponse_videoIdKey")
    custom {
        // Endpoint command.
        instructions.any { it.opcode == Opcode.IGET_OBJECT && it.fieldRef?.definingClass == owner }
    }
}

internal val OfflineUpsellResponseFingerprintMatch0 = OfflineUpsellResponseFingerprint.point {
    opcode(Opcode.CHECK_CAST)
    where { typeRef?.let { typeMatches(it, "L") } == true }
}

internal val OfflineUpsellResponseFingerprintMatch2 = OfflineUpsellResponseFingerprint.point {
    opcode(Opcode.CHECK_CAST)
    where { typeRef?.let { typeMatches(it, "L") } == true }
    then(within = ANYWHERE) { literal(131899791L) }
    then(within = ANYWHERE) {
        opcode(Opcode.IGET_OBJECT)
        field { owner(OfflineUpsellResponseFingerprint.owner) }
    }
}

/**
 * Fetches the player response a video is saved with, and puts it into the cache.
 */
internal val OfflinePlayerResponseFingerprint = method("OfflinePlayerResponseFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returnsLike("L")
    paramsLike("L")
    strings("Some error occurred when reading from the cache player response")
    calls {
        params("Ljava/lang/Object;", "Ljava/lang/Object;")
        returns("Lcom/google/common/util/concurrent/ListenableFuture;")
    }
}

internal val OfflinePlayerResponseFingerprintMatch1 = OfflinePlayerResponseFingerprint.point {
    string("Some error occurred when reading from the cache player response")
    then(within = ANYWHERE) {
        invoke {
            params("Ljava/lang/Object;", "Ljava/lang/Object;")
            returns("Lcom/google/common/util/concurrent/ListenableFuture;")
        }
    }
}

/**
 * Updates the offline state of a saved video with the state of the 'player/refresh' response.
 * Matches two methods, one for each of the two ways the app refreshes saved videos.
 */
internal val UpdateOfflineVideoPolicyFingerprint = methods("UpdateOfflineVideoPolicyFingerprint") {
    returns("V")
    paramsLike(
        "L",
        "J", // Time of the refresh.
        "L", // Offline state.
        "L" // Video policy.
    )
    stringsStartingWith("[Offline] UpdateVideoPolicy failed for video ")
    custom {
        instructions.any {
            it.stringValue == "[Offline] UpdateVideoPolicy failed for video " || // 20.x
                    it.stringValue == "[Offline] UpdateVideoPolicy failed for video %s" // 21.x
        }
    }
}

/**
 * The offline setting category of YouTube Settings > Background & downloads.
 */
internal val OfflineSettingCategoryToStringFingerprint = method("OfflineSettingCategoryToStringFingerprint") {
    name("toString")
    returns("Ljava/lang/String;")
    params()
    strings("OfflineSettingCategory{isFullHdFormatOptionAvailable=")
}

/**
 * Parameters are in the order of the fields in [OfflineSettingCategoryToStringFingerprint].
 */
internal val OfflineSettingCategoryConstructorFingerprint = method("OfflineSettingCategoryConstructorFingerprint") {
    inClass(classTarget("OfflineSettingCategoryToStringFingerprint class") {
        OfflineSettingCategoryToStringFingerprint.method.classDef
    })
    name("<init>")
    paramsLike(
        "Z", // Full HD format option is available.
        "Z", // Recommendations are enabled.
        "Z", // Download quality is enabled.
        "Z", // Smart downloads are displayed.
        "L",
        "L",
        "L"
    )
}

internal val OfflineSettingsFingerprint = klass("OfflineSettingsFingerprint") {
    strings("[Offline] Failed to set hasTransfersForOffline.")
}

/**
 * The offline settings keep only the download qualities up to the height of the screen,
 * which the picker of the download quality and the download quality setting show.
 */
internal val OfflineSettingsConstructorFingerprint = method("OfflineSettingsConstructorFingerprint") {
    inClass(OfflineSettingsFingerprint)
    name("<init>")
    paramsLike(
        "Landroid/content/SharedPreferences;",
        "L",
        "I", // Height of the highest download quality.
        "L",
        "L"
    )
    // Copies the format types into an immutable list.
    calls { params("Ljava/util/Collection;") }
}

internal val OfflineSettingsConstructorFingerprintMatch0 = OfflineSettingsConstructorFingerprint.point {
    invoke(Opcode.INVOKE_STATIC) { params("Ljava/util/Collection;") }
}

/**
 * Maps the format types to their heights and to the labels of the quality settings.
 */
internal val FormatTypeMapsFingerprint = method("FormatTypeMapsFingerprint") {
    name("<clinit>")
    literals(getResourceId(ResourceType.STRING, "offline_video_quality_1080p"))
}

/**
 * Label of a format type in the quality settings, or -1 if it has none.
 */
internal val FormatTypeLabelFingerprint = method("FormatTypeLabelFingerprint") {
    inClass(classTarget("FormatTypeMapsFingerprint class") { FormatTypeMapsFingerprint.method.classDef })
    returns("I")
    paramsLike("L")
}

/**
 * Shows the bottom sheet of a ShowActionSheetCommand. If bit 512 of the command is set,
 * the field read after it tells the sheet to skip the collapsed state and open fully expanded.
 */
internal val ShowActionSheetCommandFingerprint = method("ShowActionSheetCommandFingerprint") {
    returns("V")
    strings("ShowActionSheetCommand needs to provided.")
    literals(512L)
    opcode(Opcode.AND_INT_LIT16, Opcode.IGET_BOOLEAN)
    custom { instructions.any { it.opcode == Opcode.AND_INT_LIT16 && it.literal == 512L } }
}

internal val ShowActionSheetCommandFingerprintMatch2 = ShowActionSheetCommandFingerprint.point {
    string("ShowActionSheetCommand needs to provided.")
    then(within = ANYWHERE) {
        opcode(Opcode.AND_INT_LIT16)
        literal(512L)
    }
    then(within = ANYWHERE) { opcode(Opcode.IGET_BOOLEAN) }
}

/**
 * Creates the ShowActionSheetCommand of the quality picker of a download.
 */
internal val DownloadQualityPickerCommandFingerprint = method("DownloadQualityPickerCommandFingerprint") {
    returns("Ljava/lang/Object;")
    literals(getResourceId(ResourceType.RAW, "download_options_picker_footer_element_android"))
    // Sets the bit of the footer of the command.
    accesses { type("I") }
    opcode(Opcode.IPUT)
}

internal val DownloadQualityPickerCommandFingerprintMatch1 = DownloadQualityPickerCommandFingerprint.point {
    literal(getResourceId(ResourceType.RAW, "download_options_picker_footer_element_android"))
    then(within = ANYWHERE) {
        opcode(Opcode.IPUT)
        field { type("I") }
    }
}

/**
 * Creates the offline setting category from the setting category of the server.
 */
internal fun offlineSettingCategoryFromProtoFingerprint(offlineSettingCategoryType: String) =
    method("offlineSettingCategoryFromProtoFingerprint") {
        exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
        returns(offlineSettingCategoryType)
        paramsLike("L")
    }

/**
 * Creates the setting categories of YouTube Settings from the settings of the server,
 * for both kinds of settings the settings response has.
 */
internal val SettingCategoriesFingerprint = method("SettingCategoriesFingerprint") {
    exactFlags(AccessFlags.PRIVATE or AccessFlags.STATIC or AccessFlags.FINAL)
    returns("Ljava/util/List;")
    paramsLike("[Ljava/lang/Object;", "L")
    opcode(Opcode.ARRAY_LENGTH, Opcode.RETURN_OBJECT)
    // Setting categories of a setting.
    calls { params("Ljava/lang/Object;"); returns("Ljava/lang/Object;") }
    calls(MethodRef("Ljava/util/List;", "addAll", "(Ljava/util/Collection;)Z"))
    custom {
        instructions.any { it.opcode == Opcode.CHECK_CAST && it.typeRef == "Ljava/util/Collection;" }
    }
}

internal val SettingCategoriesFingerprintMatch4 = SettingCategoriesFingerprint.point {
    opcode(Opcode.ARRAY_LENGTH)
    then(within = ANYWHERE) {
        invoke(Opcode.INVOKE_INTERFACE) { params("Ljava/lang/Object;"); returns("Ljava/lang/Object;") }
    }
    then(within = 4) { checkCast("Ljava/util/Collection;") }
    then { invoke { owner("Ljava/util/List;"); name("addAll"); params("Ljava/util/Collection;"); returns("Z") } }
    then(within = ANYWHERE) { opcode(Opcode.RETURN_OBJECT) }
}

/**
 * Creates a player response model from the bytes of a player response.
 */
internal fun playerResponseModelFromBytesFingerprint(playerResponseModel: String) =
    method("playerResponseModelFromBytesFingerprint") {
        exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
        returns(playerResponseModel)
        params("[B", "J")
        calls {
            params("[B", "Lcom/google/protobuf/MessageLite;")
            returns("Lcom/google/protobuf/MessageLite;")
        }
        // Player response. YT Music 9.45+ has another method with these parameters,
        // which parses with a fallback and casts another object much later.
        opcode(Opcode.CHECK_CAST)
    }

internal fun playerResponseModelFromBytesFingerprintMatch1(fingerprint: MethodTarget) = fingerprint.point {
    invoke {
        params("[B", "Lcom/google/protobuf/MessageLite;")
        returns("Lcom/google/protobuf/MessageLite;")
    }
    then(within = 3) { opcode(Opcode.CHECK_CAST) }
}

internal fun playerResponseGetterFingerprint(playerResponseModelClass: String, playerResponse: String) =
    method("playerResponseGetterFingerprint") {
        inClass(klass(playerResponseModelClass))
        exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
        returns(playerResponse)
        params()
    }

/**
 * Reads the interaction logger from the context of a command, as the interaction logger interface.
 */
internal val InteractionLoggerContextFingerprint = methods("InteractionLoggerContextFingerprint") {
    strings("com.google.android.libraries.youtube.logging.interaction_logger")
    opcode(Opcode.CONST_CLASS)
}

internal val InteractionLoggerContextFingerprintMatch1 = InteractionLoggerContextFingerprint.points {
    string("com.google.android.libraries.youtube.logging.interaction_logger")
    then { opcode(Opcode.CONST_CLASS) }
}

/**
 * Extension method, that returns the interaction logger that logs nothing.
 */
internal val FetchContentLengthFingerprint = method("FetchContentLengthFingerprint") {
    returnsLike("L")
    strings("fetchContentLengthIfNecessary failed")
}

/**
 * Picks the stream of a download quality, either the video stream or the audio stream.
 * Used by the quality picker and when the download starts.
 */
internal val DownloadStreamSelectorFingerprint = method("DownloadStreamSelectorFingerprint") {
    inClass(classTarget("FetchContentLengthFingerprint class") { FetchContentLengthFingerprint.method.classDef })
    returnsLike("L")
    paramsLike(
        "I", // Height of the quality.
        "I", // Max height.
        "I", // Audio quality.
        "L", // Streaming data.
        "Z", // Audio stream.
        "L"  // Player config.
    )
}

/**
 * Constructor of the streaming data, which first sets the list of every stream of the video.
 */
internal val StreamingDataFormatStreamsFingerprint = method("StreamingDataFormatStreamsFingerprint") {
    inClass(classTarget("VideoStreamingDataToStringFingerprint class") {
        VideoStreamingDataToStringFingerprint.method.classDef
    })
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    returns("V")
    accesses { type("Ljava/util/List;") }
    custom {
        instructions.any {
            it.opcode == Opcode.IPUT_OBJECT &&
                    it.fieldRef?.let { field -> field.definingClass == owner && field.fieldType == "Ljava/util/List;" } == true
        }
    }
}

internal val StreamingDataFormatStreamsFingerprintMatch0 = StreamingDataFormatStreamsFingerprint.point {
    opcode(Opcode.IPUT_OBJECT)
    field { owner(StreamingDataFormatStreamsFingerprint.owner); type("Ljava/util/List;") }
}

/**
 * Picks the video and audio streams when a download starts, and pairs them.
 */
internal val DownloadTransferStreamsFingerprint = method("DownloadTransferStreamsFingerprint") {
    returnsLike("L")
    paramsLike(
        "I", // Height of the quality.
        "I", // Audio quality.
        "Ljava/lang/String;", // Audio track.
        "Ljava/lang/String;", // Video ID.
        "L", // Streaming data.
        "L", // Player config.
        "L",
        "Z"
    )
    // Picks the streams.
    callsMethod { parameterTypes.size == 3 && parameterTypes.all { typeMatches(it, "L") } }
    opcode(Opcode.MOVE_RESULT_OBJECT)
    // Pairs the video stream with the audio stream.
    callsMethod { name == "<init>" && parameterTypes.size == 2 && parameterTypes.all { typeMatches(it, "L") } }
    strings("Stream pair could not be found.")
}

internal val DownloadTransferStreamsFingerprintMatch0 = DownloadTransferStreamsFingerprint.point {
    invoke(Opcode.INVOKE_INTERFACE) { paramCount(3) }
    where { methodRef?.parameterTypes?.all { typeMatches(it, "L") } == true }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
}.previous {
    invoke(Opcode.INVOKE_INTERFACE) { paramCount(3) }
    where { methodRef?.parameterTypes?.all { typeMatches(it, "L") } == true }
}

internal val DownloadTransferStreamsFingerprintMatch2 = DownloadTransferStreamsFingerprint.point {
    invoke(Opcode.INVOKE_INTERFACE) { paramCount(3) }
    where { methodRef?.parameterTypes?.all { typeMatches(it, "L") } == true }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
    then(within = 31) {
        invoke(Opcode.INVOKE_DIRECT) { name("<init>"); paramCount(2) }
        where { methodRef?.parameterTypes?.all { typeMatches(it, "L") } == true }
    }
}
