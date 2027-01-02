/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 * https://github.com/MorpheApp/morphe-patches/pull/4890
 * https://github.com/MorpheApp/morphe-patches/pull/4909
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.general.downloads.native

import app.morphe.extension.shared.patches.bindings.BaseInAppDownloadsPatch
import app.morphe.extension.shared.spoof.bindings.SpoofVideoStreamsPatch
import app.morphe.extension.youtube.patches.bindings.InAppDownloadsBridge
import app.morphe.extension.youtube.patches.bindings.InAppDownloadsPatch
import app.morphe.extension.youtube.sponsorblock.bindings.SponsorBlockOfflineStorage
import app.morphe.patches.shared.FormatStreamModelToStringFingerprint
import app.morphe.patches.shared.FormatStreamModelToStringFingerprintMatch5
import app.morphe.patches.shared.addInMorpheOrder
import app.morphe.patches.shared.mapping.resourceMappingPatch
import app.morphe.patches.shared.misc.fix.proto.ProtobufClassParseByteArrayWithRegistryFingerprint
import app.morphe.patches.shared.misc.fix.proto.fixProtoLibraryPatch
import app.morphe.patches.shared.morpheOrderPatch
import app.morphe.patches.youtube.utils.commandrouter.commandRouterHookPatch
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.fix.streamingdata.spoofStreamingDataPatch
import app.morphe.patches.youtube.utils.playservice.is_20_21_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_26_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.proto.elementProtoParserHookPatch
import app.morphe.patches.youtube.utils.proto.hookElement
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.video.format.videoFormatPatch
import app.morphe.patches.shared.methodFromToString
import app.reseam.patch.ClassTarget
import app.reseam.patch.CodeScope
import app.reseam.patch.MethodTarget
import app.reseam.patch.ValueRef
import app.reseam.patch.addMethod
import app.reseam.patch.after
import app.reseam.patch.points
import app.reseam.patch.alwaysReturn
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.isSet
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.stringValue
import app.reseam.patch.dex.typeRef
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.replace

/**
 * A proto message of [messageType] parsed from [bytes] with the generated extension registry, since
 * the endpoints of the commands are extensions that are lost if parsed without it.
 */
private fun CodeScope.parseProto(messageType: String, bytes: ValueRef): ValueRef {
    // The default instance field of a proto message, which the message is parsed with.
    val defaultInstance = klass(messageType).method("<clinit>").point {
        opcode(Opcode.SPUT_OBJECT)
        field { owner(messageType); type(messageType) }
    }.field("$messageType default instance")
    val registry = callStatic(
        "Lcom/google/protobuf/ExtensionRegistryLite;",
        "getGeneratedRegistry",
        "()Lcom/google/protobuf/ExtensionRegistryLite;",
    )
    return call(ProtobufClassParseByteArrayWithRegistryFingerprint, staticField(defaultInstance), bytes, registry)
}

/** Replaces [value] with the message parsed from [bytes], when [bytes] is not null. */
private fun CodeScope.replaceWithProto(value: ValueRef, messageType: String, bytes: ValueRef) =
    whenNotNull(bytes) { value.assign(parseProto(messageType, bytes).cast(messageType)) }

/**
 * Makes the class implement [interfaceType] with a method [name] of [proto] that calls [target],
 * casting the parameters of the interface method to those of [target].
 */
private fun ClassTarget.addPatchInterface(interfaceType: String, name: String, proto: String, target: MethodTarget) {
    classDef.addInterface(interfaceType)
    addMethod(name, proto) {
        val args = target.parameterTypes.mapIndexed { index, type ->
            if (type.startsWith("L") || type.startsWith("[")) param(index).cast(type) else param(index)
        }.toTypedArray()
        val isStatic = AccessFlags.STATIC.isSet(target.method.info.accessFlags.toInt())
        returnValue(if (isStatic) call(target, *args) else thisObject.call(target, *args))
    }
}

/** Morphe native offline downloads and its playback, quality and settings fixes. */
internal val nativeDownloadsPatch = patch {
    dependsOn(
        morpheOrderPatch,
        sharedExtensionPatch, settingsPatch, videoFormatPatch, resourceMappingPatch, spoofStreamingDataPatch,
        fixProtoLibraryPatch, elementProtoParserHookPatch, commandRouterHookPatch, versionCheckPatch,
    )
    execute {
        if (!is_20_21_or_greater) {
            log.warn("Native downloads require YouTube 20.21 or later; using the configured downloader.")
            return@execute
        }
        InAppDownloadsPatch.isPatchIncluded.target.alwaysReturn(true)

        // Add the Download button to the playlist page headers, which only Premium accounts get.
        hookElement(InAppDownloadsPatch.addPlaylistDownloadButton)

        // region In-app downloads.

        // Save the video instead of asking the server for the download action, which answers with the Premium upsell.
        val commandType = ResolveCommandFingerprint.parameterTypes.first()
        addInMorpheOrder(ResolveCommandFingerprint, InAppDownloadsPatch.replaceDownloadActionCommand) {
            ResolveCommandFingerprint.before {
                replaceWithProto(param(0), commandType, InAppDownloadsPatch.replaceDownloadActionCommand(param(0)))
            }
        }

        // Unlock the qualities of the video, and save the video instead of showing the Premium upsell.
        val saveOfflineVideo = SaveOfflineVideoCallFingerprintMatch0.callee("saveOfflineVideo")
        val offlineabilityType = saveOfflineVideo.parameterTypes[1]
        saveOfflineVideo.before {
            replaceWithProto(param(1), offlineabilityType, InAppDownloadsPatch.unlockOfflineability(param(1)))
        }

        // Save the video instead of showing the Premium upsell of the offline upsell endpoint.
        val responseType = OfflineUpsellResponseFingerprintMatch0.instruction.typeRef!!
        val commandField = OfflineUpsellResponseFingerprintMatch2.field("commandField")
        OfflineUpsellResponseFingerprint.before {
            val bytes = BaseInAppDownloadsPatch.replaceOfflineUpsell(thisObject.field(commandField), param(0))
            whenNotNull(bytes) { param(0).assign(parseProto(responseType, bytes)) }
        }

        // Save the video with streams of another client, if the server declines to save the video.
        val playerResponseModelType = OfflinePlayerResponseFingerprint.returnType
        val fromBytes = playerResponseModelFromBytesFingerprint(playerResponseModelType)
        val playerResponseType = playerResponseModelFromBytesFingerprintMatch1(fromBytes).instruction.typeRef!!
        val playerResponseGetter = playerResponseGetterFingerprint(fromBytes.owner, playerResponseType)

        // Replace the player response before it is cached and returned.
        val replaceOfflinePlayerResponse: app.reseam.patch.CodeScope.(app.reseam.patch.ValueRef) -> Unit = { playerResponseModel ->
            whenNotNull(playerResponseModel) {
                val playerResponse = playerResponseModel.cast(playerResponseModelType)
                    .callInterface(playerResponseModelType, playerResponseGetter.name, playerResponseGetter.proto)
                val bytes = BaseInAppDownloadsPatch.replaceDeclinedOfflinePlayerResponse(playerResponse)
                whenNotNull(bytes) {
                    // The playback stream override would replace the streams that can be saved.
                    SpoofVideoStreamsPatch.setKeepStreamsOnThread(bool(true))
                    // The response time, used for the expiration of the stream urls.
                    val responseTime = callStatic("Ljava/lang/System;", "currentTimeMillis", "()J")
                    val replaced = call(fromBytes, bytes, responseTime)
                    BaseInAppDownloadsPatch.onOfflinePlayerResponseReplaced(replaced)
                    whenNotNull(replaced) { playerResponseModel.assign(replaced) }
                }
            }
        }
        val usesLegacyCacheString = OfflinePlayerResponseFingerprint.method.instructions.any {
            it.stringValue == "Some error occurred when reading from the cache player response"
        }
        if (usesLegacyCacheString) {
            OfflinePlayerResponseFingerprintMatch1.captureArgumentAs("playerResponseModel", 2).before {
                replaceOfflinePlayerResponse(capture("playerResponseModel"))
            }
        } else {
            // YouTube 21.51 may Deflater-compress the response before caching it, so hook the
            // PlayerResponseModel returned by the network fetch in both branches prior to compression.
            OfflinePlayerResponseFingerprint.points {
                invokeVirtual {
                    returns(playerResponseModelType)
                    paramCount(1)
                }
            }.all.forEach { call ->
                call.next { resultOf() }.captureAs("playerResponseModel").after {
                    replaceOfflinePlayerResponse(capture("playerResponseModel"))
                }
            }
        }

        // Start saved videos played from Downloads at the position saved in Downloads.
        if (is_20_26_or_greater) {
            hookOfflineDownloadResume()
        }

        // Keep saved videos playable, if the server disables them when they are refreshed.
        UpdateOfflineVideoPolicyFingerprint.forEach {
            val offlineStateType = parameterTypes[2]
            before {
                replaceWithProto(param(2), offlineStateType, BaseInAppDownloadsPatch.replaceDisabledOfflineState(param(2)))
            }
        }

        // Show the download settings in YouTube Settings > Background & downloads.
        // Without the offline setting category, the settings are hidden until a video is saved.
        val offlineSettingCategoryType = OfflineSettingCategoryToStringFingerprint.owner
        val offlineSettingCategoryFromProto = offlineSettingCategoryFromProtoFingerprint(offlineSettingCategoryType)
        InAppDownloadsBridge.isOfflineSettingCategory.implement {
            whenInstanceOf(param(0), offlineSettingCategoryType) { returnTrue() }
            returnFalse()
        }
        InAppDownloadsBridge.newOfflineSettingCategory.implement {
            // Category with the settings of the server all off.
            val protoType = offlineSettingCategoryFromProto.parameterTypes.first()
            val defaultInstance = klass(protoType).method("<clinit>").point {
                opcode(Opcode.SPUT_OBJECT)
                field { owner(protoType); type(protoType) }
            }.field("$protoType default instance")
            returnValue(call(offlineSettingCategoryFromProto, staticField(defaultInstance)))
        }
        SettingCategoriesFingerprintMatch4.captureArgumentAs("settingCategories", 0).before {
            capture("settingCategories").assign(InAppDownloadsPatch.addOfflineSettingCategory(capture("settingCategories")))
        }

        // Offer up to 2160p on every screen. The app offers only the qualities up to the
        // shorter side of the screen, and the server offers up to 1080p.
        val copyImmutableList = OfflineSettingsConstructorFingerprintMatch0.callee("copyImmutableList")
        OfflineSettingsConstructorFingerprint.before {
            param(2).assign(InAppDownloadsPatch.getMaxDownloadQualityHeight(param(2)))
        }

        // The download quality setting lists the same qualities as the quality picker.
        OfflineSettingCategoryConstructorFingerprint.before {
            // Full HD format option is available, which adds 1080p to the download quality formats.
            param(0).assign(InAppDownloadsPatch.isFullHdFormatOptionAvailable(param(0)))
            // Download quality is enabled.
            param(2).assign(InAppDownloadsPatch.unlockOfflineSetting(param(2)))
            // Download quality formats.
            param(4).assign(call(copyImmutableList, InAppDownloadsPatch.getDownloadQualityFormatTypes(param(4), param(6))))
        }

        // Labels of the qualities above 1080p in the download quality setting.
        FormatTypeLabelFingerprint.before {
            val label = InAppDownloadsPatch.getDownloadQualityLabel(param(0))
            whenTrue(label) { returnValue(label) }
        }

        // Open the quality picker of a download fully expanded, since the qualities above
        // 1080p push the lowest qualities below the collapsed sheet.
        val skipCollapsedField = ShowActionSheetCommandFingerprintMatch2.field("skipCollapsedField")
        val bitField = DownloadQualityPickerCommandFingerprintMatch1.field("bitField")
        check(bitField.owner == skipCollapsedField.owner) { "Unexpected command class: ${bitField.owner}" }
        InAppDownloadsBridge.setSkipCollapsed.implement {
            param(0).cast(bitField.owner).set(skipCollapsedField, param(1))
            returnVoid()
        }
        InAppDownloadsBridge.presenceBits.implement { returnValue(param(0).cast(bitField.owner).field(bitField)) }
        InAppDownloadsBridge.setPresenceBits.implement {
            param(0).cast(bitField.owner).set(bitField, param(1))
            returnVoid()
        }
        DownloadQualityPickerCommandFingerprintMatch1.captureArgumentAs("command", 0).after {
            InAppDownloadsPatch.expandDownloadQualityPicker(capture("command"))
        }

        // Log the download qualities that are dropped or not available, and optionally save 1440p
        // and 2160p even if the device or server checks of the app rule out their streams.
        val formatStreamsField = StreamingDataFormatStreamsFingerprintMatch0.field("formatStreamsField")
        classTarget("StreamingDataFormatStreamsFingerprint class") { StreamingDataFormatStreamsFingerprint.method.classDef }.apply {
            classDef.addInterface(InAppDownloadsPatch.StreamingDataInterface.descriptor)
            addMethod("patch_getFormatStreams", "()Ljava/util/List;") { returnValue(thisObject.field(formatStreamsField)) }
        }
        val formatField = FormatStreamModelToStringFingerprintMatch5.field("formatField")
        classTarget("FormatStreamModelToStringFingerprint class") { FormatStreamModelToStringFingerprint.method.classDef }.apply {
            classDef.addInterface(InAppDownloadsPatch.FormatStreamInterface.descriptor)
            val xtags = FormatStreamModelToStringFingerprint.methodFromToString("xtags=")
            addMethod("patch_getXtags", "()Ljava/lang/String;") { returnValue(thisObject.call(xtags)) }
            addMethod("patch_getFormat", "()Ljava/lang/Object;") { returnValue(thisObject.field(formatField)) }
        }

        val selectorClass = classTarget("DownloadStreamSelectorFingerprint class") { DownloadStreamSelectorFingerprint.method.classDef }
        DownloadStreamSelectorFingerprint.method.clone("patch_originalSelectStream")
        selectorClass.addPatchInterface(
            InAppDownloadsPatch.DownloadStreamSelector.descriptor,
            "patch_selectStream",
            "(IIILjava/lang/Object;ZLjava/lang/Object;)Ljava/lang/Object;",
            selectorClass.method("patch_originalSelectStream"),
        )
        selectorClass.addPatchInterface(
            InAppDownloadsPatch.DownloadStreamSelector.descriptor,
            "patch_fetchContentLength",
            "(Ljava/lang/Object;)Ljava/lang/Object;",
            FetchContentLengthFingerprint,
        )
        val selectedStreamType = DownloadStreamSelectorFingerprint.returnType
        DownloadStreamSelectorFingerprint.replace {
            val stream = InAppDownloadsPatch.selectDownloadStream(
                thisObject, param(0), param(1), param(2), param(3), param(4), param(5),
            )
            returnValue(stream.cast(selectedStreamType))
        }

        val videoStreamType = DownloadTransferStreamsFingerprintMatch2.instruction.let { it.methodRef!!.parameterTypes.first() }
        DownloadTransferStreamsFingerprintMatch2.captureArgumentAs("videoStream", 1).captureArgumentAs("audioStream", 2).before {
            // The height of the quality and the streaming data.
            val videoStream = InAppDownloadsPatch.selectDownloadVideoStream(capture("videoStream"), param(0), param(4))
            capture("videoStream").assign(videoStream.cast(videoStreamType))

            val audioStream = InAppDownloadsPatch.selectTransferAudio(
                capture("audioStream"), capture("videoStream"), param(4), param(3),
            )
            capture("audioStream").assign(audioStream.cast(videoStreamType))
        }

        // Commands run by the extension have no interaction logger, which saving a video
        // can use without checking it is set. The logger interface has a logger that logs nothing.
        // Everything reading the logger from a context uses the same type, so any match will do.
        val interactionLoggerType = InteractionLoggerContextFingerprintMatch1.all.first().instruction.typeRef!!
        val noOpInteractionLogger = bytecode.findClass(interactionLoggerType)!!.staticFields
            .single { it.fieldType == interactionLoggerType }
        InAppDownloadsPatch.getNoOpInteractionLogger.target.replace {
            returnValue(staticField(field(interactionLoggerType, noOpInteractionLogger.name, interactionLoggerType)))
        }

        addInMorpheOrder(YouTubeOfflineVideoEndpointFingerprint, SponsorBlockOfflineStorage.offlineVideoAction) {
            YouTubeOfflineVideoEndpointFingerprint.before {
                SponsorBlockOfflineStorage.offlineVideoAction(param(2), param(3))
            }
        }

        // endregion
    }
}
