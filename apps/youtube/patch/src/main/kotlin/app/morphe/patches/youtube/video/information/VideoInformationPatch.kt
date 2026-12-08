/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 * - COOLak (https://github.com/COOLak)
 * - inotia00 (https://github.com/inotia00)
 * - Jav1x (https://github.com/Jav1x)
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

package app.morphe.patches.youtube.video.information

import app.morphe.extension.shared.patches.bindings.AutoCaptionsPatch
import app.morphe.extension.youtube.ambientlight.bindings.AmbientLightController
import app.morphe.extension.youtube.patches.bindings.PreferredCaptionLanguagePatch
import app.morphe.extension.youtube.patches.components.bindings.ShortsCustomActionsFilter
import app.morphe.extension.youtube.patches.misc.bindings.BackgroundPlaybackPatch
import app.morphe.extension.youtube.patches.overlaybutton.bindings.LoopSegmentButton
import app.morphe.extension.youtube.patches.playback.livestreams.bindings.RememberLivestreamPositionPatch
import app.morphe.extension.youtube.patches.player.bindings.OpenVideosFullscreenHookPatch
import app.morphe.extension.youtube.patches.player.bindings.PlayerPatch
import app.morphe.extension.youtube.patches.utils.bindings.ReturnYouTubeChannelNamePatch
import app.morphe.extension.youtube.patches.video.bindings.PlaybackSpeedPatch
import app.morphe.extension.youtube.patches.video.bindings.VideoQualityPatch
import app.morphe.extension.youtube.patches.voiceovertranslation.bindings.GoogleVoiceOverTranslationPatch
import app.morphe.extension.youtube.patches.voiceovertranslation.bindings.TranslationPlaybackController
import app.morphe.extension.youtube.patches.voiceovertranslation.bindings.VoiceOverTranslationPatch
import app.morphe.extension.youtube.shared.bindings.VideoInformation
import app.morphe.extension.youtube.shared.bindings.VideoInformationActions
import app.morphe.extension.youtube.sponsorblock.bindings.SegmentPlaybackController
import app.morphe.patches.shared.FIXED_RESOLUTION_STRING
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.addInMorpheOrder
import app.morphe.patches.shared.fieldFromToString
import app.morphe.patches.shared.inMorpheOrder
import app.morphe.patches.shared.methodFromToString
import app.morphe.patches.shared.formatStreamModelToStringFingerprint
import app.morphe.patches.shared.mdxPlayerDirectorSetVideoStageFingerprint
import app.morphe.patches.shared.morpheOrderPatch
import app.morphe.patches.shared.playbackStartParametersToStringFingerprint
import app.morphe.patches.shared.videoLengthFingerprint
import app.morphe.patches.youtube.utils.PLAYER_RESPONSE_MODEL_CLASS_DESCRIPTOR
import app.morphe.patches.youtube.utils.YOUTUBE_FORMAT_STREAM_MODEL_CLASS_TYPE
import app.morphe.patches.youtube.utils.YOUTUBE_VIDEO_QUALITY_CLASS_TYPE
import app.morphe.patches.youtube.utils.extension.Constants.SHARED_PATH
import app.morphe.patches.youtube.utils.extension.Constants.VIDEO_PATH
import app.morphe.patches.youtube.utils.playertype.playerTypeHookPatch
import app.morphe.patches.youtube.utils.playservice.is_20_49_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_04_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_13_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_29_or_greater
import app.morphe.patches.youtube.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.youtube.utils.videoEndFingerprint
import app.morphe.patches.youtube.utils.videoIdFingerprintShorts
import app.morphe.patches.youtube.video.playerresponse.Hook
import app.morphe.patches.youtube.video.playerresponse.addPlayerResponseMethodHook
import app.morphe.patches.youtube.video.playerresponse.playerResponseMethodHookPatch
import app.morphe.patches.youtube.video.quality.getPlaybackStartParametersConstructorFingerprintMatch0
import app.morphe.patches.youtube.video.videoid.VideoIdBackgroundPlayFingerprint
import app.morphe.patches.youtube.video.videoid.hookBackgroundPlayVideoIdNoArgs
import app.morphe.patches.youtube.video.videoid.videoIdRead
import app.morphe.patches.youtube.video.videoid.hookPlayerResponseVideoId
import app.morphe.patches.youtube.video.videoid.hookVideoId
import app.morphe.patches.youtube.video.videoid.videoIdPatch
import app.reseam.patch.ClassTarget
import app.reseam.patch.CodeScope
import app.reseam.patch.ExtMethod
import app.reseam.patch.FieldTarget
import app.reseam.patch.MethodTarget
import app.reseam.patch.RunList
import app.reseam.patch.ValueRef
import app.reseam.patch.addMethod
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.field
import app.reseam.patch.fieldOfType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methodTarget
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.reserveLocal
import app.reseam.patch.point
import app.reseam.patch.types.MethodRef
import app.reseam.patch.types.NewField

private const val EXO_PLAYER_TYPE = "Landroidx/media3/exoplayer/ExoPlayer;"

internal const val EXTENSION_EXOPLAYERIMPL_INTERFACE =
    $$"$$SHARED_PATH/VideoInformation$ExoPlayerImpl;"

internal const val EXTENSION_PLAYBACK_SPEED_MENU_INTERFACE =
    $$"$$SHARED_PATH/VideoInformation$PlaybackSpeedMenuInterface;"

private const val EXTENSION_VIDEO_QUALITY_INTERFACE =
    $$"$$VIDEO_PATH/VideoQualityPatch$VideoQualityInterface;"

private const val EXTENSION_VIDEO_QUALITY_MENU_INTERFACE =
    $$"$$VIDEO_PATH/VideoQualityPatch$VideoQualityMenuInterface;"

private const val STRING = "Ljava/lang/String;"
private const val VIDEO_INFORMATION_PROTO = "($STRING$STRING$STRING${STRING}JZ)V"

private val videoInformationHooks = RunList<ExtMethod>()
private val backgroundVideoInformationHooks = RunList<ExtMethod>()
private val shortsVideoInformationHooks = RunList<ExtMethod>()

private val videoEndClass = classTarget("videoEndFingerprint class") { videoEndFingerprint.method.classDef }
private val mdxPlayerClass = classTarget("mdxPlayerDirectorSetVideoStageFingerprint class") {
    mdxPlayerDirectorSetVideoStageFingerprint.method.classDef
}
private val playerResponseClass = classTarget("playbackInitializationFingerprint class") {
    playbackInitializationFingerprint.method.classDef
}
private val backgroundPlayerResponseClass = classTarget("VideoIdBackgroundPlayFingerprint class") {
    VideoIdBackgroundPlayFingerprint.method.classDef
}
private val shortsPlayerResponseClass = classTarget("videoIdFingerprintShorts class") {
    videoIdFingerprintShorts.method.classDef
}

private val playerClass
    get() = if (is_21_04_or_greater) PlayerInitFingerprint else videoEndClass

private val seekMethod
    get() = if (is_21_04_or_greater) SeekFingerprint else videoEndFingerprint

private val seekRelativeMethod
    get() = if (is_21_04_or_greater) ModernSeekRelativeFingerprint else seekRelativeFingerprint

private fun ClassTarget.superInitialized() = method("<init>").point { invokeDirect { name("<init>") } }

/** Hands [store] every instance of this class once its constructor initialized it. */
private fun ClassTarget.onConstructed(store: CodeScope.(instance: ValueRef) -> Unit) =
    methods("$this constructors") { name("<init>") }.forEach {
        point { invokeDirect { name("<init>") } }.captureArgumentAs("instance", 0).after { store(capture("instance")) }
    }

private val videoTimeConstructor
    get() = playerControllerSetTimeReferenceFingerprintMatch0.callee().point { invokeDirect { name("<init>") } }

// Used by other patches.
internal val speedSelectionInsertMethod
    get() = if (is_21_04_or_greater) ModernPlaybackSpeedOnItemClickFingerprint else onPlaybackSpeedItemClickFingerprint

private val speedSelectionValue
    get() = speedSelectionInsertMethod.point { opcode(Opcode.IGET) }

private val setPlaybackSpeedCall
    get() = speedSelectionValue.next { where { methodRef?.parameterTypes == listOf("F") } }

internal val playerStatusMethod: MethodTarget
    get() = PlayerStatusFingerprint

/** The method called when the video ends, before YouTube 21.13. */
internal val videoEndMethod: MethodTarget
    get() = seekMethod.point { literal(45368273L) }.previous {
        invoke(Opcode.INVOKE_VIRTUAL, Opcode.INVOKE_VIRTUAL_RANGE) { owner(seekMethod.owner); params(); returns("V") }
    }.callee("videoEndMethod")

private val playWhenReadyMethod: MethodTarget
    get() {
        val setPlayWhenReady = method("setPlayWhenReady") {
            inClass(klass(klass(EXO_PLAYER_TYPE).classDef.interfaces.first()))
            returns("V")
            params("Z")
        }
        return exoPlayerClass.method(setPlayWhenReady.name) { params("Z"); returns("V") }
    }

private val setPlaybackParametersMethod
    get() = getPlaybackParametersSetterFingerprint(PlaybackParametersToStringFingerprint.owner)

private val exoPlayerClass
    get() = classTarget("ExoPlayerImpl") { setPlaybackParametersMethod.method.classDef }

val videoInformationPatch = patch {
    dependsOn(
        morpheOrderPatch,
        playerResponseMethodHookPatch,
        playerTypeHookPatch,
        sharedResourceIdPatch,
        videoIdPatch
    )

    execute {
        playerClass.onConstructed { setStatic(VideoInformation.videoInformationClass, it) }
        mdxPlayerClass.onConstructed { setStatic(VideoInformation.videoInformationMDXClass, it) }

        // hook the player controller for use through extension
        onCreateHook(VideoInformation.initialize)
        // hook the MDX director for use through extension
        onCreateHookMdx(VideoInformation.initializeMdx)

        // Since both classes are inherited from the same class,
        // the player and the MDX director always have the same seek source type and seek method names.
        val seekSourceType = seekMethod.parameterTypes[1]
        // The first enum constant (field a) is SEEK_SOURCE_UNKNOWN.
        val seekSourceUnknown = field(seekSourceType, "a", seekSourceType)
        val seekProto = "(J$seekSourceType)"

        fun ExtMethod.implementSeek(owner: String, name: String, returnType: String) = implement {
            val result = param(0).cast(owner)
                .callVirtual(owner, name, seekProto + returnType, param(1), staticField(seekSourceUnknown))
            // Since YouTube 19.40 the relative seek returns nothing.
            if (returnType == "Z") returnValue(result) else returnTrue()
        }

        val seekRelativeReturnType = seekRelativeMethod.returnType
        VideoInformationActions.seekTo.implementSeek(playerClass.descriptor, seekMethod.name, "Z")
        VideoInformationActions.seekToRelative.implementSeek(
            playerClass.descriptor,
            seekRelativeMethod.name,
            seekRelativeReturnType,
        )
        VideoInformationActions.seekMdxTo.implementSeek(mdxPlayerClass.descriptor, seekMethod.name, "Z")
        VideoInformationActions.seekMdxToRelative.implementSeek(
            mdxPlayerClass.descriptor,
            seekRelativeMethod.name,
            mdxPlayerClass.classDef.method(seekRelativeMethod.name)?.returnType ?: seekRelativeReturnType,
        )

        val nativePause = NativePauseVideoFingerprint.all.singleOrNull()
        val stopFacade = MedialibStopVideoFingerprint.all.singleOrNull()
        val pauseBackend = if (nativePause != null && stopFacade != null) {
            methods("medialib pause facade") {
                exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
                returns("V")
                params("I")
                custom { owner == stopFacade.owner }
                calls { name(nativePause.name); params("I"); returns("V") }
            }.all.singleOrNull()
        } else null
        val pauseController = pauseBackend?.let { backend ->
            playerClass.methods("native pause controller") {
                exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
                returns("V")
                params("I")
                calls { owner(backend.owner); name(backend.name); params("I"); returns("V") }
            }.all.singleOrNull()
        }
        VideoInformationActions.isPauseVideoSupported.implement {
            if (pauseController != null) returnTrue() else returnFalse()
        }
        VideoInformationActions.pauseVideo.implement {
            if (pauseController != null) {
                param(0).cast(playerClass.descriptor).call(pauseController, int(1))
                returnTrue()
            } else returnFalse()
        }
        if (pauseController == null) {
            log.warn("Yellow repeat is unavailable: native pause controller was not found.")
        }

        if (is_21_13_or_greater) playerStatusMethod.method else videoEndMethod.method

        if (is_21_04_or_greater) {
            val channelInformationMethods = ModernChannelInformationFingerprint.all
            check(channelInformationMethods.size in 2..3) {
                "Expected 2 to 3 channel information methods, found ${channelInformationMethods.size}"
            }
            val playerResponseType = channelInformationMethods.first().parameterTypes.first()
            val channelIdCall = getModernChannelIdFingerprintMatch0(
                getModernChannelIdFingerprint(playerResponseType),
                playerResponseType,
            ).instruction.methodRef!!
            val channelNameCall = getModernChannelNameFingerprintMatch1(
                getModernChannelNameFingerprint(playerResponseType),
                playerResponseType,
            ).instruction.methodRef!!
            // The helper this resolves through only exists in later targets, and the title is
            // only used by the minimal miniplayer, which is only rebuilt for those.
            val videoTitleCall = if (is_21_29_or_greater) {
                getVideoTitleFingerprintMatch0(
                    getVideoTitleFingerprint(playerResponseType),
                    playerResponseType,
                ).instruction.methodRef!!
            } else null

            val responseIdCall = videoIdRead.previous {
                invokeInterface { params(); returns(STRING) }
            }.instruction.methodRef!!.takeIf { it.definingClass == playerResponseType }

            channelInformationMethods.forEach { method ->
                addInMorpheOrder(method, VideoInformation.setChannelId) {
                    method.before {
                        val playerResponse = param(0)
                        val channelId = playerResponse.invoke(channelIdCall)
                        val channelName = playerResponse.invoke(channelNameCall)
                        VideoInformation.setChannelId(channelId)
                        val id = responseIdCall?.let { playerResponse.invoke(it) } ?: string("")
                        val title = videoTitleCall?.let { playerResponse.invoke(it) } ?: string("")
                        VideoInformation.setDisplayMetadata(id, title, channelName)
                    }
                }
            }

            // Shorts can construct and reuse response models without passing LocalDirector's
            // load/store helpers. Observe the actual response backing-field writes instead.
            val responseModel = klass("player-response model implementation") {
                implements(playerResponseType)
            }
            val channelNameGetter = methodTarget("response channel-name getter") {
                responseModel.classDef.methods.single {
                    it.name == channelNameCall.name && it.proto == channelNameCall.proto
                }
            }
            val responseData = channelNameGetter.point {
                opcode(Opcode.IGET_OBJECT)
                field { owner(responseModel.descriptor) }
            }.instruction.fieldRef!!
            val responseUpdates = methods("player-response model data updates") {
                inClass(responseModel)
                custom {
                    instructions.any { it.opcode == Opcode.IPUT_OBJECT && it.fieldRef == responseData }
                }
            }.all
            check(responseUpdates.isNotEmpty()) { "No player-response data initialization found" }
            responseUpdates.forEach { update ->
                update.after {
                    ReturnYouTubeChannelNamePatch.onChannelMetadataLoaded(
                        thisObject.invoke(channelIdCall), thisObject.invoke(channelNameCall),
                    )
                }
            }

            addModernVideoInformationMethods()

            // 21.39 changed the method shape; use the 21.39 fingerprint when the old one no longer matches.
            val isVideoLengthLegacy = VideoLengthFingerprint.all.isNotEmpty()
            val videoLength = (if (isVideoLengthLegacy) VideoLengthFingerprintMatch11 else VideoLengthFingerprint21_39Match13)
                .previous { opcode(Opcode.MOVE_RESULT_WIDE) }
            val savedLength = videoLength.method.reserveLocal("video length", "J")
            videoLength.captureAs("videoLength").after {
                local(savedLength).assign(capture("videoLength"))
            }
            val dispatchVideoInformation = playerClass.addedMethod(DISPATCH_VIDEO_INFORMATION)
            val setVideoLength: CodeScope.() -> Unit = {
                VideoInformation.setVideoLength(local(savedLength))
                call(dispatchVideoInformation)
            }
            // Old: before the last invoke. 21.39: after the trailing move-result.
            if (isVideoLengthLegacy) {
                videoLength.next { opcode(Opcode.INVOKE_VIRTUAL) }.before(setVideoLength)
            } else {
                videoLength.next { opcode(Opcode.MOVE_RESULT) }.after(setVideoLength)
            }

            // General video-information callbacks are shared by regular videos and Shorts. The
            // dispatcher retains the old Shorts-only scope through modern video-ID state.
            hookBackgroundPlayVideoIdNoArgs(playerClass.addedMethod(BACKGROUND_VIDEO_INFORMATION))
        } else {
            hookVideoInformation(VideoInformation.setVideoInformation)
            addLegacyVideoInformationMethods()

            playbackInitializationFingerprint.point {
                invokeDirect { returns(PLAYER_RESPONSE_MODEL_CLASS_DESCRIPTOR) }
            }.next { resultOf() }.captureAs("playerResponse").after {
                thisObject.call(playerResponseClass.addedMethod(LEGACY_VIDEO_INFORMATION), capture("playerResponse"))
            }

            mapOf(
                VideoIdBackgroundPlayFingerprint to backgroundPlayerResponseClass,
                videoIdFingerprintShorts to shortsPlayerResponseClass,
            ).forEach { (method, owner) ->
                method.point { invoke(Opcode.INVOKE_INTERFACE) { owner(PLAYER_RESPONSE_MODEL_CLASS_DESCRIPTOR) } }
                    .captureArgumentAs("playerResponse", 0)
                    .before { thisObject.call(owner.addedMethod(LEGACY_VIDEO_INFORMATION), capture("playerResponse")) }
            }
        }

        /**
         * Set current video time
         */
        videoTimeHook(VideoInformation.setVideoTime)

        /**
         * Set current video id
         */
        hookVideoId(VideoInformation.setVideoId)
        hookPlayerResponseVideoId(VideoInformation.setPlayerResponseVideoId)
        // Call before any other video id hooks,
        // so they can use VideoInformation and check if the video id is for a Short.
        addPlayerResponseMethodHook(Hook.ProtoBufferParameterBeforeVideoId(VideoInformation.newPlayerResponseParameter))

        /**
         * Hook current playback speed
         */
        val setPlaybackSpeed = setPlaybackSpeedCall.instruction.methodRef!!
        val containerField = speedSelectionInsertMethod.point { opcode(Opcode.IF_EQZ) }
            .previous { where { fieldRef != null } }
            .field("setPlaybackSpeedContainerClassField")
        val containerClass = classTarget("setPlaybackSpeedContainerClass") {
            if (is_20_49_or_greater) {
                bytecode.classesImplementing(containerField.type).single()
            } else {
                bytecode.findClass(containerField.type)!!
            }
        }
        val setPlaybackSpeedClassField = speedSelectionValue
            .next { where { fieldRef?.fieldType?.startsWith("L") == true } }
            .field("setPlaybackSpeedClassField")

        VideoInformationActions.overridePlaybackSpeed.implement {
            val container = param(0).cast(speedSelectionInsertMethod.owner).field(containerField)
            // For some reason, in YouTube 19.44.39 this value is sometimes null.
            whenNotNull(container) {
                container.cast(containerClass.descriptor).field(setPlaybackSpeedClassField).invoke(setPlaybackSpeed, param(1))
            }
            returnVoid()
        }

        // set current playback speed
        setPlaybackSpeedCall.callee().after { VideoInformation.setPlaybackSpeed(param(0)) }

        if (is_21_04_or_greater) {
            val playbackSpeedMenu = classTarget("InitializePlaybackSpeedValuesFingerprint class") {
                InitializePlaybackSpeedValuesFingerprint.method.classDef
            }
            // Add interface and helper methods to allow extension code to call obfuscated methods.
            playbackSpeedMenu.classDef.addInterface(EXTENSION_PLAYBACK_SPEED_MENU_INTERFACE)

            // Player controller field does not exist in YouTube 20.x, add the field.
            val playerControllerClass = setPlaybackSpeed.definingClass
            playbackSpeedMenu.classDef.addField(
                NewField("patch_playerController", playerControllerClass, (AccessFlags.PRIVATE or AccessFlags.FINAL).toUInt())
            )
            val playerControllerField = field(playbackSpeedMenu.descriptor, "patch_playerController", playerControllerClass)
            playbackSpeedMenu.superInitialized().after {
                VideoInformation.setPlaybackSpeedMenu(thisObject.cast(EXTENSION_PLAYBACK_SPEED_MENU_INTERFACE))
                thisObject.set(playerControllerField, paramOfType(playerControllerClass))
            }
            playbackSpeedMenu.addMethod("patch_setSpeed", "(F)V") {
                val playerController = thisObject.field(playerControllerField)
                whenNotNull(playerController) { playerController.invoke(setPlaybackSpeed, param(0)) }
                returnVoid()
            }

            // Capture the fragment delivering the playback event. A controller
            // captured globally from constructors can belong to another player instance.
            videoIdFingerprintShorts.before { setStatic(VideoInformation.playbackSpeedShortsClass, thisObject) }
        } else {
            shortsPlayerResponseClass.onConstructed { setStatic(VideoInformation.playbackSpeedShortsClass, it) }

            // set playback speed class
            playbackSpeedClassFingerprint.point { opcode(Opcode.RETURN_OBJECT) }
                .captureAs("playbackSpeedClass", playbackSpeedClassFingerprint.returnType)
                .before { setStatic(VideoInformation.playbackSpeedClass, capture("playbackSpeedClass")) }

            hookBackgroundPlayVideoInformation(VideoInformation.newVideoStarted)
        }

        val shortsPlaybackSpeedClassField = shortsPlayerResponseClass.fieldOfType(setPlaybackSpeed.definingClass)
        VideoInformationActions.overrideShortsPlaybackSpeed.implement {
            val playbackSpeedClass = param(0).cast(shortsPlayerResponseClass.descriptor).field(shortsPlaybackSpeedClassField)
            // For some reason, in YouTube 19.44.39 this value is sometimes null.
            whenNotNull(playbackSpeedClass) { playbackSpeedClass.invoke(setPlaybackSpeed, param(1)) }
            returnVoid()
        }

        // region ExoPlayerImpl.

        val playbackParametersType = PlaybackParametersToStringFingerprint.owner
        // The toString() method reads the speed field before the pitch field.
        val playbackParametersSpeedField = PlaybackParametersToStringFingerprintMatch0.field("playbackParametersSpeed")

        // Pitch is obtained from this Extension and force set.
        // Need to construct new PlaybackParameters instance as it has final fields.
        setPlaybackParametersMethod.before {
            param(0).assign(
                newInstance(
                    playbackParametersType,
                    "(FF)V",
                    param(0).field(playbackParametersSpeedField),
                    VideoInformation.getPlaybackAudioPitch(),
                )
            )
        }

        // Capture the ExoPlayerImpl reference once it is constructed.
        // Extension is initialized (Application.onCreate) before starting to play any video.
        exoPlayerClass.methods("ExoPlayerImpl constructors") { name("<init>") }.forEach {
            after { VideoInformation.initializeExoPlayerImpl(thisObject.cast(EXTENSION_EXOPLAYERIMPL_INTERFACE)) }
        }

        // BasePlayer.isPlaying checks STATE_READY (3), playWhenReady and suppression.
        val isPlayingMethod = method("isPlaying") {
            inClass(klass(exoPlayerClass.classDef.superclass!!))
            returns("Z")
            params()
            literals(3L)
        }
        val setPlayWhenReady = playWhenReadyMethod

        // Add interface and helper methods to allow extension code to directly control ExoPlayer playback.
        exoPlayerClass.classDef.addInterface(EXTENSION_EXOPLAYERIMPL_INTERFACE)
        exoPlayerClass.addMethod("patch_setPlaybackParameters", "(FF)V") {
            thisObject.call(setPlaybackParametersMethod, newInstance(playbackParametersType, "(FF)V", param(0), param(1)))
            returnVoid()
        }
        exoPlayerClass.addMethod("patch_isPlaying", "()Z") {
            returnValue(thisObject.call(isPlayingMethod))
        }
        exoPlayerClass.addMethod("patch_setPlayWhenReady", "(Z)V") {
            thisObject.call(setPlayWhenReady, param(0))
            returnVoid()
        }

        // endregion.

        onCreateHook(VideoQualityPatch.newVideoStarted)

        if (is_21_04_or_greater) {
            val modernVideoQualityClass = classTarget("ModernVideoQualityFingerprint class") { ModernVideoQualityFingerprint.method.classDef }

            // Fix bad data used by YouTube.
            ModernVideoQualityFingerprint.before {
                param(0).assign(VideoQualityPatch.fixVideoQualityResolution(param(2), param(0)))
            }
            modernVideoQualityClass.implementVideoQualityInterface(
                ModernVideoQualityFingerprint.point {
                    opcode(Opcode.IPUT_OBJECT)
                    field { owner(ModernVideoQualityFingerprint.owner); type(STRING) }
                }.field("qualityName"),
                ModernVideoQualityFingerprint.point {
                    opcode(Opcode.IPUT)
                    field { owner(ModernVideoQualityFingerprint.owner); type("I") }
                }.field("resolution"),
            )

            val onQualityItemClickField = ModernSetVideoQualityFingerprintMatch0.field("onQualityItemClick")
            val setQualityField = ModernSetVideoQualityFingerprintMatch1.field("setQuality")
            classTarget("setQuality class") { bytecode.findClass(setQualityField.type)!! }
                .implementVideoQualityMenuInterface(modernVideoQualityClass.descriptor)

            ModernVideoQualitySetterFingerprint.before {
                param(1).assign(
                    VideoQualityPatch.setVideoQuality(
                        param(0).cast("[$EXTENSION_VIDEO_QUALITY_INTERFACE"),
                        thisObject.field(onQualityItemClickField).field(setQualityField)
                            .cast(EXTENSION_VIDEO_QUALITY_MENU_INTERFACE),
                        param(1),
                    )
                )
            }
        } else {
            /**
             * Hook current video quality for versions before YouTube 21.04.
             */
            // Fix bad data used by YouTube.
            videoQualityFingerprint.before {
                paramOfType("I").assign(VideoQualityPatch.fixVideoQualityResolution(paramOfType(STRING), paramOfType("I")))
            }
            // The legacy quality array keeps its concrete descriptor at the injection point.
            // Expose its elements through the stable extension interface after the call.
            klass(YOUTUBE_VIDEO_QUALITY_CLASS_TYPE).implementVideoQualityInterface(
                videoQualityFingerprint.point {
                    opcode(Opcode.IPUT_OBJECT)
                    field { owner(YOUTUBE_VIDEO_QUALITY_CLASS_TYPE); type(STRING) }
                }.field("qualityName"),
                videoQualityFingerprint.point {
                    opcode(Opcode.IPUT)
                    field { owner(YOUTUBE_VIDEO_QUALITY_CLASS_TYPE); type("I") }
                }.field("resolution"),
            )

            val formatStreamFps = formatStreamingModelQualityLabelBuilderFingerprintStringMatch0.previous {
                invokeVirtual { owner(YOUTUBE_FORMAT_STREAM_MODEL_CLASS_TYPE); params(); returns("I") }
            }.instruction.methodRef!!
            val formatStreamITag = formatStreamModelToStringFingerprint.methodFromToString("FormatStream(itag=").ref
            val formatStreamResolution = availableVideoFormatsFingerprintMatch0
                .next { opcode(Opcode.INVOKE_VIRTUAL) }
                .instruction.methodRef!!

            val formatStreamModel = klass(YOUTUBE_FORMAT_STREAM_MODEL_CLASS_TYPE)
            mapOf(
                formatStreamFps to "patch_getFps",
                formatStreamITag to "patch_getITag",
                formatStreamResolution to "patch_getResolution",
                formatStreamingModelQualityLabelBuilderFingerprint.ref to "patch_getQualityName",
            ).forEach { (reference, methodName) ->
                formatStreamModel.addMethod(methodName, "()${reference.returnType}") {
                    returnValue(thisObject.invoke(reference))
                }
            }

            val initialResolutionField = playbackStartParametersToStringFingerprint.fieldFromToString(FIXED_RESOLUTION_STRING)
            getPlaybackStartParametersConstructorFingerprintMatch0(initialResolutionField)
                .captureArgumentAs("initialVideoQuality", 1)
                .before {
                    capture("initialVideoQuality")
                        .assign(VideoQualityPatch.getInitialVideoQuality(capture("initialVideoQuality")))
                }

            videoQualityArrayFingerprintMatch0.captureAs("videoQualities").before {
                capture("videoQualities").assign(VideoQualityPatch.removeLowFpsVideoQualities(capture("videoQualities")))
            }

            classTarget("videoQualityListFingerprint class") { videoQualityListFingerprint.method.classDef }
                .implementVideoQualityMenuInterface(YOUTUBE_VIDEO_QUALITY_CLASS_TYPE)
            videoQualityListFingerprintMatch0
                .captureArgumentAs("qualities", 1)
                .captureArgumentAs("qualityIndex", 2)
                .before {
                    capture("qualityIndex").assign(
                        VideoQualityPatch.setLegacyVideoQuality(
                            capture("qualities"),
                            thisObject.cast(EXTENSION_VIDEO_QUALITY_MENU_INTERFACE),
                            capture("qualityIndex"),
                        )
                    )
                }

            videoQualitySetterFingerprintMatch2.captureAs("qualityName").after {
                VideoQualityPatch.updateQualityString(capture("qualityName"))
            }
        }
    }

    afterDependents {
        if (is_21_04_or_greater) addModernVideoInformationMethods() else addLegacyVideoInformationMethods()
        videoTimeConstructor.after {
            VideoInformation.setTimeUpdateReceiver(thisObject)
            videoTimeHooks.values.inMorpheOrder(videoTimeHookOrder).forEach { call(it, param(0)) }
        }
        playerClass.superInitialized().after {
            playerHooks.values.inMorpheOrder(playerHookOrder) { it.hook }.forEach {
                if (it.withPlayer) call(it.hook, thisObject) else call(it.hook)
            }
        }
    }
}

private const val REGULAR_VIDEO_INFORMATION = "patch_setVideoInformation"
private const val SHORTS_VIDEO_INFORMATION = "patch_setShortsVideoInformation"
private const val BACKGROUND_VIDEO_INFORMATION = "patch_setBackgroundVideoInformation"
private const val DISPATCH_VIDEO_INFORMATION = "patch_dispatchVideoInformation"
private const val LEGACY_VIDEO_INFORMATION = "setVideoInformation"

private val legacyVideoInformationProto
    get() = "($PLAYER_RESPONSE_MODEL_CLASS_DESCRIPTOR)V"

/** A method this patch added to the class, by its unique name. */
private fun ClassTarget.addedMethod(name: String) =
    methodTarget("$this.$name") { classDef.methods.single { it.name == name } }

/** The app method [reference] called on this value, as an interface call when its owner is an interface. */
private fun ValueRef.invoke(reference: MethodRef, vararg args: ValueRef) =
    if (klass(reference.definingClass).classDef.isInterface)
        callInterface(reference.definingClass, reference.name, reference.proto, *args)
    else callVirtual(reference.definingClass, reference.name, reference.proto, *args)

private val videoInformationHookOrder = listOf(
    VideoInformation.setVideoInformation,
    VideoInformation.newVideoStarted,
    OpenVideosFullscreenHookPatch.enterFullscreen,
    ShortsCustomActionsFilter.newShortsVideoStarted,
    ReturnYouTubeChannelNamePatch.newShortsVideoStarted,
    LoopSegmentButton.newVideoStarted,
    PlayerPatch.disableAutoSwitchMixPlaylists,
    SegmentPlaybackController.newVideoStarted,
    PlaybackSpeedPatch.newVideoStarted,
    VoiceOverTranslationPatch.newVideoStarted,
)

private fun CodeScope.callAll(hooks: List<ExtMethod>, values: List<ValueRef>) =
    hooks.forEach { call(it, *values.toTypedArray()) }

/**
 * The video information methods read the current values from the extension, which the 21.04
 * player-response path keeps up to date, and pass them to every hook. Emitted again once every
 * dependent added its hooks.
 */
private fun addModernVideoInformationMethods() {
    val playerClass = playerClass
    mapOf(
        REGULAR_VIDEO_INFORMATION to videoInformationHooks,
        SHORTS_VIDEO_INFORMATION to shortsVideoInformationHooks,
        BACKGROUND_VIDEO_INFORMATION to backgroundVideoInformationHooks,
    ).forEach { (name, hooks) ->
        playerClass.addMethod(name, "()V", AccessFlags.PUBLIC or AccessFlags.STATIC or AccessFlags.FINAL) {
            val values = listOf(
                VideoInformation.getChannelId(),
                VideoInformation.getChannelName(),
                VideoInformation.getVideoId(),
                VideoInformation.getVideoTitle(),
                VideoInformation.getVideoLength(),
                VideoInformation.getLiveStreamState(),
            )
            callAll(listOf(VideoInformation.setVideoInformation) + hooks.values.inMorpheOrder(videoInformationHookOrder), values)
            returnVoid()
        }
    }
    val regular = playerClass.addedMethod(REGULAR_VIDEO_INFORMATION)
    val shorts = playerClass.addedMethod(SHORTS_VIDEO_INFORMATION)
    playerClass.addMethod(DISPATCH_VIDEO_INFORMATION, "()V", AccessFlags.PUBLIC or AccessFlags.STATIC or AccessFlags.FINAL) {
        whenTrue(VideoInformation.lastVideoIdIsShort()) { call(shorts) }
        call(regular)
        returnVoid()
    }
}

/**
 * The video information methods read the values from the player response and pass them to every
 * hook. Emitted again once every dependent added its hooks.
 */
private fun addLegacyVideoInformationMethods() {
    fun MethodTarget.playerResponseCall(returnType: String) = point {
        invoke(Opcode.INVOKE_INTERFACE, Opcode.INVOKE_INTERFACE_RANGE) {
            owner(PLAYER_RESPONSE_MODEL_CLASS_DESCRIPTOR)
            returns(returnType)
        }
    }

    val calls = listOf(
        channelIdFingerprint.playerResponseCall(STRING),
        channelNameFingerprintStringMatch0.next {
            invoke(Opcode.INVOKE_INTERFACE, Opcode.INVOKE_INTERFACE_RANGE) {
                owner(PLAYER_RESPONSE_MODEL_CLASS_DESCRIPTOR)
                returns(STRING)
            }
        },
        videoIdFingerprint.playerResponseCall(STRING),
        videoTitleFingerprint.playerResponseCall(STRING),
        videoLengthFingerprint.playerResponseCall("J"),
        channelIdFingerprint.playerResponseCall("Z"),
    ).map { it.instruction.methodRef!! }

    mapOf(
        playerResponseClass to videoInformationHooks,
        backgroundPlayerResponseClass to backgroundVideoInformationHooks,
        shortsPlayerResponseClass to shortsVideoInformationHooks,
    ).forEach { (owner, hooks) ->
        owner.addMethod(LEGACY_VIDEO_INFORMATION, legacyVideoInformationProto) {
            val playerResponse = param(0)
            callAll(
                hooks.values.inMorpheOrder(videoInformationHookOrder),
                calls.map { playerResponse.callInterface(it.definingClass, it.name, it.proto) },
            )
            returnVoid()
        }
    }
}

private fun ClassTarget.implementVideoQualityInterface(qualityName: FieldTarget, resolution: FieldTarget) {
    classDef.addInterface(EXTENSION_VIDEO_QUALITY_INTERFACE)
    addMethod("patch_getQualityName", "()$STRING") { returnValue(thisObject.field(qualityName)) }
    addMethod("patch_getResolution", "()I") { returnValue(thisObject.field(resolution)) }
}

private fun ClassTarget.implementVideoQualityMenuInterface(qualityType: String) {
    val setQualityMenuIndex = methodTarget("$this setQualityMenuIndex") {
        classDef.methods.single { it.parameterTypes.firstOrNull() == qualityType }
    }
    classDef.addInterface(EXTENSION_VIDEO_QUALITY_MENU_INTERFACE)
    addMethod("patch_setQuality", "($EXTENSION_VIDEO_QUALITY_INTERFACE)V") {
        thisObject.call(setQualityMenuIndex, param(0).cast(qualityType))
        returnVoid()
    }
}

/**
 * Hook the player controller.  Called when a video is opened or the current video is changed.
 *
 * Note: This hook is called very early and is called before the video id, video time, video length,
 * and many other data fields are set.
 *
 * @param hook The static method to invoke when the player controller is created.
 */
internal fun onCreateHook(hook: ExtMethod) = playerHooks.add(PlayerHook(hook, withPlayer = false))

/** Hook the same constructor with the controller instance for callback ownership. */
internal fun onCreateHookWithPlayer(hook: ExtMethod) = playerHooks.add(PlayerHook(hook, withPlayer = true))

private class PlayerHook(val hook: ExtMethod, val withPlayer: Boolean)

private val playerHooks = RunList<PlayerHook>()

// The hooks reset and read per-video state of each other, such as the caption guard, so they run in Morphe's order.
private val playerHookOrder = listOf(
    VideoQualityPatch.newVideoStarted,
    PreferredCaptionLanguagePatch.newVideoStarted,
    AutoCaptionsPatch.newVideoStarted,
    OpenVideosFullscreenHookPatch.initialize,
    RememberLivestreamPositionPatch.newVideoStarted,
    BackgroundPlaybackPatch.initialize,
    SegmentPlaybackController.initialize,
    PlaybackSpeedPatch.newPlayerStarted,
    TranslationPlaybackController.initialize,
    VoiceOverTranslationPatch.initialize,
    VideoInformation.initialize,
)

/**
 * Hook the MDX player director. Called when playing videos while casting to a big screen device.
 *
 * @param hook The static method to invoke when the MDX director is created.
 */
internal fun onCreateHookMdx(hook: ExtMethod) = mdxPlayerClass.superInitialized().after { call(hook) }

/**
 * Hook the video time.
 * The hook is usually called once per second.
 *
 * @param hook The static method to invoke with the video time.
 */
internal fun videoTimeHook(hook: ExtMethod) = videoTimeHooks.add(hook)

private val videoTimeHooks = RunList<ExtMethod>()

private val videoTimeHookOrder = listOf(
    VideoInformation.setVideoTime,
    AmbientLightController.setVideoTime,
    LoopSegmentButton.videoTimeChanged,
    RememberLivestreamPositionPatch.videoTimeChanged,
    SegmentPlaybackController.setVideoTime,
    VoiceOverTranslationPatch.setVideoTime,
    GoogleVoiceOverTranslationPatch.videoTimeChanged,
)

/**
 * This method is invoked on both regular videos and Shorts.
 */
internal fun hookVideoInformation(hook: ExtMethod) = videoInformationHooks.add(hook)

/**
 * This method is invoked only in regular videos.
 */
internal fun hookBackgroundPlayVideoInformation(hook: ExtMethod) = backgroundVideoInformationHooks.add(hook)

/**
 * This method is invoked only in shorts videos.
 */
internal fun hookShortsVideoInformation(hook: ExtMethod) = shortsVideoInformationHooks.add(hook)

/** Calls [hook] with the new player status, from YouTube 21.13. */
fun playerStatusHook(hook: ExtMethod) =
    playerStatusMethod.point { opcode(Opcode.SGET_OBJECT) }.after { call(hook, param(0)) }

/** Filters local playback before ExoPlayer begins rendering. */
internal fun hookPlayWhenReady(hook: ExtMethod) =
    playWhenReadyMethod.before { param(0).assign(call(hook, thisObject, param(0))) }
