/*
 * Portions of this file are ported from Morphe:
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2524
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 *
 * Modified by lavinhoque33, 2026-10-13.
 */

package app.morphe.patches.youtube.video.playback

import app.morphe.extension.youtube.patches.player.bindings.PlayerPatch
import app.morphe.extension.youtube.patches.utils.bindings.PatchStatus
import app.morphe.extension.youtube.patches.video.bindings.AdvancedVideoQualityMenuPatch
import app.morphe.extension.youtube.patches.video.bindings.CustomPlaybackSpeedPatch
import app.morphe.extension.youtube.patches.video.bindings.PlaybackSpeedPatch
import app.morphe.extension.youtube.patches.video.bindings.SpoofDeviceDimensionsPatch
import app.morphe.extension.youtube.patches.video.bindings.VP9CodecPatch
import app.morphe.extension.youtube.patches.video.bindings.VideoQualityPatch
import app.morphe.patches.shared.addInMorpheOrder
import app.morphe.patches.shared.copyResources
import app.morphe.patches.shared.customspeed.customPlaybackSpeedPatch
import app.morphe.patches.shared.drc.drcAudioPatch
import app.morphe.patches.shared.insertLiteralOverride
import app.morphe.patches.shared.litho.addLithoFilter
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.morphe.patches.shared.misc.fix.proto.ProtobufClassParseByteArrayFingerprint
import app.morphe.patches.shared.misc.fix.proto.fixProtoLibraryPatch
import app.morphe.patches.shared.morpheOrderPatch
import app.morphe.patches.shared.opus.baseOpusCodecsPatch
import app.morphe.patches.youtube.layout.livering.ShortsPlaybackIntentFingerprint
import app.morphe.patches.youtube.layout.livering.ShortsPlaybackIntentFingerprintLegacy
import app.morphe.patches.youtube.layout.livering.clientSettingEndpointFingerprintMatch1
import app.morphe.patches.youtube.utils.auth.authHookPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.extension.Constants.COMPONENTS_PATH
import app.morphe.patches.youtube.utils.extension.Constants.VIDEO_PATH
import app.morphe.patches.youtube.utils.fix.litho.lithoLayoutPatch
import app.morphe.patches.youtube.utils.fix.shortsplayback.shortsPlaybackPatch
import app.morphe.patches.youtube.utils.flyoutmenu.flyoutMenuHookPatch
import app.morphe.patches.youtube.utils.litho.lithoFilterPatch
import app.morphe.patches.youtube.utils.patch.PatchList.VIDEO_PLAYBACK
import app.morphe.patches.youtube.utils.playertype.playerTypeHookPatch
import app.morphe.patches.youtube.utils.playservice.is_19_30_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_14_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_21_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_40_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_04_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_11_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_17_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_20_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.recyclerview.recyclerViewTreeObserverHook
import app.morphe.patches.youtube.utils.recyclerview.recyclerViewTreeObserverPatch
import app.morphe.patches.youtube.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.morphe.patches.youtube.utils.videoIdFingerprintShorts
import app.morphe.patches.youtube.video.information.InitializePlaybackSpeedValuesFingerprint
import app.morphe.patches.youtube.video.information.VideoQualityChangedFingerprintMatch6
import app.morphe.patches.youtube.video.information.hookBackgroundPlayVideoInformation
import app.morphe.patches.youtube.video.information.hookVideoInformation
import app.morphe.patches.youtube.video.information.onCreateHook
import app.morphe.patches.youtube.video.information.speedSelectionInsertMethod
import app.morphe.patches.youtube.video.information.videoInformationPatch
import app.morphe.patches.youtube.video.playbackstart.playbackStartDescriptorPatch
import app.morphe.patches.youtube.video.playbackstart.playbackStartVideoIdReference
import app.morphe.patches.youtube.video.quality.prioritizeVideoQualityPatch
import app.morphe.patches.youtube.video.videoid.hookPlayerResponseVideoId
import app.morphe.patches.youtube.video.videoid.videoIdPatch
import app.reseam.patch.CodeScope
import app.reseam.patch.ValueRef
import app.reseam.patch.addMethod
import app.reseam.patch.after
import app.reseam.patch.alwaysReturn
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.descriptor
import app.reseam.patch.field
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points

private const val PLAYBACK_SPEED_MENU_FILTER_CLASS_DESCRIPTOR =
    "$COMPONENTS_PATH/PlaybackSpeedMenuFilter;"
private const val VIDEO_QUALITY_MENU_FILTER_CLASS_DESCRIPTOR =
    "$COMPONENTS_PATH/VideoQualityMenuFilter;"
private const val EXTENSION_SHORTS_QUALITY_MENU_INTERFACE =
    $$"$$VIDEO_PATH/AdvancedVideoQualityMenuPatch$ShortsQualityMenuInterface;"

internal val opusCodecsPatch = baseOpusCodecsPatch()

internal val customPlaybackSpeedHookPatch = customPlaybackSpeedPatch(
    CustomPlaybackSpeedPatch.getLength,
    CustomPlaybackSpeedPatch.getSize,
    CustomPlaybackSpeedPatch.getArray,
    8.0f
)

internal val drcAudioHookPatch = drcAudioPatch { is_19_30_or_greater }

private val rows = SettingsRows()

@Suppress("unused")
val videoPlaybackPatch = patch(VIDEO_PLAYBACK.title) {
    description(VIDEO_PLAYBACK.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        morpheOrderPatch,
        settingsPatch,
        versionCheckPatch,
        customPlaybackSpeedHookPatch,
        authHookPatch,
        opusCodecsPatch,
        drcAudioHookPatch,
        flyoutMenuHookPatch,
        lithoFilterPatch,
        lithoLayoutPatch,
        disableHdrPatch,
        playerTypeHookPatch,
        recyclerViewTreeObserverPatch,
        shortsPlaybackPatch,
        videoIdPatch,
        videoInformationPatch,
        sharedResourceIdPatch,
        prioritizeVideoQualityPatch,
        fixProtoLibraryPatch,
        playbackStartDescriptorPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {
        // 19.28 delegates to the framework MediaPlayer factory without a Media3 selection branch.
        if (is_19_30_or_greater) installOfflineWatchProgressiveExo()
        resources.copyResources(
            "youtube/speed",
            "drawable",
            "revanced_ic_music_note.xml",
            "revanced_ic_slow_motion_video.xml",
            "revanced_ic_sync.xml",
            "revanced_ic_sync_off.xml",
        )

        // region patch for custom playback speed

        recyclerViewTreeObserverHook(CustomPlaybackSpeedPatch.onFlyoutMenuCreate)
        addLithoFilter(PLAYBACK_SPEED_MENU_FILTER_CLASS_DESCRIPTOR)

        // endregion

        // region patch for default playback speed

        onCreateHook(PlaybackSpeedPatch.newPlayerStarted)

        listOf(
            if (is_21_04_or_greater) {
                ModernPlaybackSpeedChangedFromRecyclerViewFingerprint
            } else {
                PlaybackSpeedChangedFromRecyclerViewFingerprint
            },
            speedSelectionInsertMethod,
        ).forEach {
            it.point { opcode(Opcode.IGET) }.captureAs("playbackSpeed").after {
                PlaybackSpeedPatch.userSelectedPlaybackSpeed(capture("playbackSpeed"))
            }
        }

        // The faster speed of a held Short is not replaced with the Shorts speed.
        // A held Short plays at the tap and hold speed, the same as the regular player, instead of 2.0x.
        if (is_21_11_or_greater) {
            // The text above the player shows the speed.
            val speedIndicatorText = getResourceId(ResourceType.STRING, "reel_speedmaster_indicator_text")
            SpeedmasterStartFingerprint.points { literal(speedIndicatorText) }.all.firstOrNull()
                ?.next { opcode(Opcode.MOVE_RESULT_OBJECT) }
                ?.captureAs("text")
                ?.after { capture("text").assign(PlayerPatch.getShortsTapAndHoldText(capture("text"))) }

            SpeedmasterStartFingerprintMatch1.captureAs("speed", "F").after {
                capture("speed").assign(PlayerPatch.speedOverlayValue(capture("speed")))
            }
        }

        if (is_21_04_or_greater) {
            // Supply the rate when the media player loads the Short, before a speed menu or
            // metadata callback is needed. Hook both returns for the player-settings flag.
            ModernLoadPlaybackSpeedFingerprint.after { returnValue(PlaybackSpeedPatch.getShortsPlaybackSpeed(result)) }

            // The load parameters only seed the rate. The player then takes it from the playback
            // rate settings store, so the default is also written through the Shorts speed setter
            // once the Shorts player has the player response.
            videoIdFingerprintShorts.before { PlaybackSpeedPatch.onShortsPlayerResponse() }
        } else if (is_20_14_or_greater) {
            PcmGetterMethodFingerprint.methods("playback speed getter") {
                name("playbackSpeed")
                returns("F")
                params()
            }.all.singleOrNull()?.after { returnValue(PlaybackSpeedPatch.getPlaybackSpeed(result)) }
        } else {
            val loadVideoParams = LoadVideoParamsFingerprintMatch3.callee()
            LoadVideoParamsParentFingerprint.method(loadVideoParams.name) { params(*loadVideoParams.parameterTypes.toTypedArray()) }
                .after { returnValue(PlaybackSpeedPatch.getPlaybackSpeed(result)) }
        }

        // The menu implements the extension's speed setter from 21.04, the only releases whose extension path uses it.
        InitializePlaybackSpeedValuesFingerprint.before {
            PlaybackSpeedPatch.setDefaultPlaybackSpeed(if (is_21_04_or_greater) thisObject else nullObject)
        }

        hookBackgroundPlayVideoInformation(PlaybackSpeedPatch.newVideoStarted)
        hookVideoInformation(PlaybackSpeedPatch.newVideoStarted)
        hookPlayerResponseVideoId(PlaybackSpeedPatch.fetchRequest)

        val videoQualitySettingMethod = getVideoQualitySettingFingerprint(VideoQualitySettingEnumFingerprint.owner)
        val advancedMenuField = VideoQualitySettingEnumFingerprintMatch1.field("advancedMenu")
        videoQualitySettingMethod.before {
            whenTrue(VideoQualityPatch.useAdvancedVideoQualitySetting()) { returnValue(staticField(advancedMenuField)) }
        }

        // The server chooses the quality of SABR streams from the client ABR state sent with each request.
        // The first request of a video sends the initial video quality as the sticky resolution,
        // but the requests sent while the video plays have none, so the server can switch to another quality.
        // The quality is sent as if the user just selected it, in every request.
        if (is_20_21_or_greater) {
            ClientAbrStateFingerprint.after {
                val clientAbrState = VideoQualityPatch.overrideClientAbrState(result)
                whenNotNull(clientAbrState) {
                    val defaultInstance = callStatic(CLIENT_ABR_STATE_CLASS, "getDefaultInstance", "()$CLIENT_ABR_STATE_CLASS")
                    returnValue(
                        call(ProtobufClassParseByteArrayFingerprint, defaultInstance, clientAbrState).cast(CLIENT_ABR_STATE_CLASS)
                    )
                }
            }
        }

        // The initial video quality is only used when the video starts. While the video plays,
        // the player and the SABR requests use the quality last selected in the quality menu,
        // and without one the quality is chosen automatically, such as 720p for the size of the player.
        // The default quality is used as the quality last selected, as if the user just selected it.
        val selectedTimeField = LastSelectedVideoQualityConstructorFingerprintMatch0.field("selectedTime")
        val videoIdField = LastSelectedVideoQualityConstructorFingerprintMatch1.field("videoId")
        val playbackStartTimeField = LastSelectedVideoQualityConstructorFingerprintMatch3.field("playbackStartTime")
        val resolutionField = LastSelectedVideoQualityConstructorFingerprintMatch4.field("resolution")
        val directionField = LastSelectedVideoQualityConstructorFingerprintMatch5.field("direction")

        LastSelectedVideoQualityConstructorFingerprint.points { opcode(Opcode.RETURN_VOID) }.all.last().before {
            val resolution = VideoQualityPatch.getLastSelectedVideoQuality()
            whenTrue(VideoQualityPatch.isLastSelectedVideoQuality(resolution)) {
                thisObject.set(resolutionField, resolution)
                // The video starts with the default quality, so the direction is the one
                // saved when the user selects the quality that is playing (no change).
                thisObject.set(directionField, int(0))

                val now = callStatic("Ljava/lang/System;", "currentTimeMillis", "()J")
                thisObject.set(selectedTimeField, now)
                thisObject.set(playbackStartTimeField, now)

                // Without a video ID, YouTube saves the quality as the quality last selected.
                whenNull(thisObject.field(videoIdField)) { thisObject.set(videoIdField, string("")) }
            }
        }

        // With some accounts, the quality selected in the quality menu is used only for the video
        // it was selected for, and the player of other videos chooses the quality automatically.
        // The default quality is used as if the user selected it for the current video.
        val lastSelectedVideoQualityType = LastSelectedVideoQualityConstructorFingerprint.owner
        getVideoQualityConstraintFingerprintMatch0(
            getVideoQualityConstraintFingerprint(lastSelectedVideoQualityType, videoQualitySettingMethod.descriptor),
            lastSelectedVideoQualityType,
        ).next { resultOf() }.captureAs("lastSelected").after {
            whenTrue(VideoQualityPatch.isLastSelectedVideoQuality(VideoQualityPatch.getLastSelectedVideoQuality())) {
                capture("lastSelected").set(videoIdField, param(2))
            }
        }

        // A quality selected by the user is used again if YouTube reloads the video,
        // until another video is opened. Reuse the existing playback-start descriptor hooks.
        val playbackStartVideoId = playbackStartVideoIdReference
        fun CodeScope.restoreSelectedQuality(playbackStartDescriptor: ValueRef, map: ValueRef) {
            val videoId = playbackStartDescriptor.callVirtual(
                playbackStartVideoId.definingClass,
                playbackStartVideoId.name,
                playbackStartVideoId.proto,
            )
            whenTrue(VideoQualityPatch.onVideoIntentLoaded(map, videoId)) { returnVoid() }
        }

        clientSettingEndpointFingerprintMatch1.captureAs("playbackStartDescriptor").after {
            restoreSelectedQuality(capture("playbackStartDescriptor"), param(1))
        }

        // Clear the previous video selection before the Shorts player starts.
        val shortsPlaybackIntent =
            if (is_21_20_or_greater) ShortsPlaybackIntentFingerprint else ShortsPlaybackIntentFingerprintLegacy
        addInMorpheOrder(shortsPlaybackIntent, VideoQualityPatch.onVideoIntentLoaded) {
            shortsPlaybackIntent.before { restoreSelectedQuality(param(0), param(1)) }
        }

        PatchStatus.VideoPlayback.target.alwaysReturn(true)

        // endregion

        // region patch for default video quality

        if (is_21_04_or_greater) {
            VideoQualityChangedFingerprintMatch6
        } else {
            QualityChangedFromRecyclerViewFingerprint.point {
                newInstance("Lcom/google/android/libraries/youtube/innertube/model/media/VideoQuality;")
            }.next {
                opcode(Opcode.IGET)
                field { type("I") }
            }
        }.captureAs("resolution").after { VideoQualityPatch.userChangedQualityInNewFlyout(capture("resolution")) }

        VideoQualityItemOnClickFingerprint.before { VideoQualityPatch.userChangedQualityInOldFlyout(param(2)) }

        // If either observer is enabled, Shorts restart whenever quality changes.
        mapOf(
            ShortsQualityChangeObserverPrimaryFeatureFlagFingerprint to 45387052L,
            ShortsQualityChangeObserverSecondaryFeatureFlagFingerprint to 45399743L,
        ).forEach { (fingerprint, flag) ->
            fingerprint.forEach { point { literal(flag) }.insertLiteralOverride(false) }
        }

        // The player plays another quality of the same resolution if this flag is off,
        // such as 720p after selecting a 480p quality that YouTube gives the resolution 720.
        // Without a quality selected in the Shorts quality menu, the player has no formats to use.
        QualityFormatsFeatureFlagFingerprintMatch0.insertLiteralOverride(true)

        // When the quality changes, the player keeps playing the video already buffered,
        // so the buffered video is cleared when the quality selected by the user is set.
        if (is_21_17_or_greater) {
            PlaybackControllerSetVideoFormatsFingerprint.before {
                param(0).assign(VideoQualityPatch.clearVideoBufferOnQualityChange(param(0)))
            }
            AsyncMediaFetchControllerSetVideoFormatsFingerprint.before {
                param(1).assign(VideoQualityPatch.clearVideoBufferOnQualityChange(param(1)))
            }
        }

        // endregion

        // region patch for show advanced video quality menu

        if (is_20_40_or_greater) {
            // Flag breaks opening advanced quality menu.
            // Alternatively can be fixed by using a delay when simulating the UI click.
            NewFlyoutMenuFeatureFlagFingerprint.forEach { point { literal(45712556L) }.insertLiteralOverride(false) }
        }

        ShowVideoQualityQuickMenuFingerprint.forEach {
            point {
                opcode(Opcode.MOVE_RESULT)
                then(within = 4) { opcode(Opcode.IF_NEZ) }
                then(within = 4) { invoke(Opcode.INVOKE_VIRTUAL) { name("getSupportFragmentManager") } }
            }.before {
                whenTrue(AdvancedVideoQualityMenuPatch.showShortsQualityMenu()) { returnVoid() }
            }
        }

        val shortsQualityMenu = classTarget("ShortsQualityConstructorFingerprint class") {
            ShortsQualityConstructorFingerprint.method.classDef
        }
        shortsQualityMenu.classDef.addInterface(EXTENSION_SHORTS_QUALITY_MENU_INTERFACE)
        shortsQualityMenu.addMethod("patch_showShortsQualityMenu", "()V") {
            thisObject.call(ShortsQualityMenuFingerprint, bool(true))
            returnVoid()
        }
        ShortsQualityConstructorFingerprintMatch0.before {
            AdvancedVideoQualityMenuPatch.initialize(thisObject.cast(EXTENSION_SHORTS_QUALITY_MENU_INTERFACE))
        }

        recyclerViewTreeObserverHook(AdvancedVideoQualityMenuPatch.onFlyoutMenuCreate)
        addLithoFilter(VIDEO_QUALITY_MENU_FILTER_CLASS_DESCRIPTOR)

        // endregion

        // region patch for spoof device dimensions

        DeviceDimensionsModelConstructorFingerprint.point { invokeDirect { name("<init>") } }.after {
            param(0).assign(SpoofDeviceDimensionsPatch.getMinHeightOrWidth(param(0))) // min height
            param(1).assign(SpoofDeviceDimensionsPatch.getMaxHeightOrWidth(param(1))) // max height
            param(2).assign(SpoofDeviceDimensionsPatch.getMinHeightOrWidth(param(2))) // min width
            param(3).assign(SpoofDeviceDimensionsPatch.getMaxHeightOrWidth(param(3))) // max width
        }

        // endregion

        // region video codec selection

        Vp9CapabilityFingerprint.before {
            whenFalse(VP9CodecPatch.disableVP9Codec()) { returnFalse() }
        }

        // The second declared parameter is the MIME type (Morphe's p2 on this instance method).
        CodecSupportCheckFingerprint.before {
            whenFalse(VP9CodecPatch.allowCodec(param(1))) { returnFalse() }
        }

        // endregion

        // region Disable audio offload if audio pitch controls are enabled.

        // With audio offload, the device hardware decodes the audio
        // and usually does not support changing the pitch, so the selected pitch is ignored.
        (if (AudioOffloadEnabledFingerprint.all.isNotEmpty()) AudioOffloadEnabledFingerprint.single() else LegacyAudioOffloadEnabledFingerprint)
            .after { returnValue(CustomPlaybackSpeedPatch.disableAudioOffload(result)) }

        // endregion

        // region add settings

        rows.addPreference(arrayOf("PREFERENCE_SCREEN: VIDEO"))
        VIDEO_PLAYBACK.markIncluded()

        // endregion
    }
}
