package app.morphe.patches.youtube.video.videoid

import app.morphe.extension.youtube.patches.bindings.CaptionTracks
import app.morphe.extension.youtube.patches.bindings.CaptionViewportPatch
import app.morphe.extension.youtube.patches.bindings.ChaptersHookPatch
import app.morphe.extension.youtube.patches.bindings.UngroupNotificationsPatch
import app.morphe.extension.youtube.patches.originaltitles.bindings.RestoreOriginalTitlesPatch
import app.morphe.extension.youtube.patches.utils.bindings.FeedVideoCards
import app.morphe.extension.youtube.patches.utils.bindings.ReturnYouTubeDislikePatch
import app.morphe.extension.youtube.patches.voiceovertranslation.bindings.GoogleVoiceOverTranslationPatch
import app.morphe.extension.youtube.patches.voiceovertranslation.bindings.TranslationPlaybackController
import app.morphe.extension.youtube.shared.bindings.VideoInformation
import app.morphe.patches.shared.inMorpheOrder
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.playertype.playerTypeHookPatch
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.video.playerresponse.Hook
import app.morphe.patches.youtube.video.playerresponse.addPlayerResponseMethodHook
import app.morphe.patches.youtube.video.playerresponse.playerResponseMethodHookPatch
import app.reseam.patch.ExtMethod
import app.reseam.patch.MethodTarget
import app.reseam.patch.RunList
import app.reseam.patch.after
import app.reseam.patch.patch

// Collected and inserted once, so no hook finds code another hook has already changed.
private val videoIdHooks = RunList<ExtMethod>()
private val backgroundPlayCalls = RunList<MethodTarget>()
private val backgroundPlayVideoIdHooks = RunList<ExtMethod>()

val videoIdPatch = patch {
    dependsOn(
        sharedExtensionPatch,
        playerResponseMethodHookPatch,
        versionCheckPatch,
    )

    afterDependents {
        videoIdRead.captureAs("videoId").after {
            videoIdHooks.values.inMorpheOrder(videoIdHookOrder).forEach { call(it, capture("videoId")) }
        }
        VideoIdBackgroundPlayFingerprintMatch0.next { resultOf() }.captureAs("videoId").after {
            backgroundPlayCalls.values.forEach { call(it) }
            backgroundPlayVideoIdHooks.values.inMorpheOrder(videoIdHookOrder).forEach { call(it, capture("videoId")) }
        }
    }
}

/**
 * Alternate hook that supports regular videos while playing in the background.
 */
internal fun hookBackgroundPlayVideoId(hook: ExtMethod) = backgroundPlayVideoIdHooks.add(hook)

/**
 * Hooks a no-argument callback into the background player path.
 */
internal fun hookBackgroundPlayVideoIdNoArgs(hook: MethodTarget) = backgroundPlayCalls.add(hook)

/**
 * Hooks the new video id when the video changes.
 *
 * Supports all videos (regular videos and Shorts).
 *
 * _Does not function if playing in the background with no video visible_.
 *
 * Be aware, this can be called multiple times for the same video id.
 *
 * @param hook which method to call. Params have to be `Ljava/lang/String;`
 */
internal fun hookVideoId(hook: ExtMethod) = videoIdHooks.add(hook)

// VideoInformation's id comes first, which the others read.
private val videoIdHookOrder = listOf(
    VideoInformation.setVideoId,
    CaptionTracks.onVideoId,
    CaptionViewportPatch.onVideoId,
    RestoreOriginalTitlesPatch.newVideoLoaded,
    FeedVideoCards.onVideoLoaded,
    ReturnYouTubeDislikePatch.newVideoLoaded,
    ChaptersHookPatch.newVideoLoaded,
    UngroupNotificationsPatch.onVideoLoaded,
    TranslationPlaybackController.newVideoLoaded,
    GoogleVoiceOverTranslationPatch.newVideoLoaded,
)

/**
 * Hooks the video id of every video when loaded.
 * Supports all videos and functions in all situations.
 *
 * First parameter is the video id.
 * Second parameter is if the video is a Short AND it is being opened or is currently playing.
 *
 * Hook is always called off the main thread.
 *
 * This hook is called as soon as the player response is parsed,
 * and called before many other hooks are updated such as [playerTypeHookPatch].
 *
 * Note: The video id returned here may not be the current video that's being played.
 * It's common for multiple Shorts to load at once in preparation
 * for the user swiping to the next Short.
 *
 * For most use cases, you probably want to use [hookVideoId] instead.
 *
 * Be aware, this can be called multiple times for the same video id.
 *
 * @param hook which method to call. Params must be `Ljava/lang/String;Z`
 */
internal fun hookPlayerResponseVideoId(hook: ExtMethod) = addPlayerResponseMethodHook(Hook.VideoId(hook))
