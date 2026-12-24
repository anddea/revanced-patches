package app.morphe.patches.youtube.video.playerresponse

import app.morphe.extension.youtube.patches.components.bindings.ShortsCustomActionsFilter
import app.morphe.extension.youtube.patches.player.bindings.ActionButtonsPatch
import app.morphe.extension.youtube.patches.utils.bindings.ReturnYouTubeDislikePatch
import app.morphe.extension.youtube.patches.video.bindings.PlaybackSpeedPatch
import app.morphe.extension.youtube.shared.bindings.VideoInformation
import app.morphe.patches.shared.inMorpheOrder
import app.morphe.patches.youtube.utils.playservice.is_20_26_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_46_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.reseam.patch.ExtMethod
import app.reseam.patch.RunList
import app.reseam.patch.before
import app.reseam.patch.patch

private val hooks = RunList<Hook>()

fun addPlayerResponseMethodHook(hook: Hook) = hooks.add(hook)

// Parameter indexes of the patched method.
private const val PARAMETER_VIDEO_ID = 0
private const val PARAMETER_PLAYER_PARAMETER = 2
private const val PARAMETER_PLAYLIST_ID = 3

private val playerParameterBuilder
    get() = when {
        is_20_46_or_greater -> PlayerParameterBuilder2046Fingerprint
        is_20_26_or_greater -> PlayerParameterBuilder2026Fingerprint
        else -> listOf(
            PlayerParameterBuilder2010Fingerprint,
            PlayerParameterBuilder1923Fingerprint,
            PlayerParameterBuilderFallbackFingerprint,
        ).firstOrNull { it.all.isNotEmpty() }?.single() ?: PlayerParameterBuilderLegacyFingerprint.single()
    }

val playerResponseMethodHookPatch = patch {
    dependsOn(versionCheckPatch)

    afterDependents {
        val playerResponseMethod = playerParameterBuilder
        val parameterTypes = playerResponseMethod.parameterTypes
        val setIndex = parameterTypes.indexOf("Ljava/util/Set;")

        // YouTube 18.29 ~ 19.22 : p11
        // YouTube 19.23 ~ 20.09 : p12
        // YouTube 20.10 ~ : p13
        val parameterIsShortAndOpeningOrPlaying =
            setIndex + parameterTypes.subList(setIndex, parameterTypes.size - 1).indexOf("Z")

        val beforeVideoIdHooks = hooks.values.filterIsInstance<Hook.ProtoBufferParameterBeforeVideoId>()
        val videoIdHooks = hooks.values.filterIsInstance<Hook.VideoId>().inMorpheOrder(videoIdHookOrder) { it.method }

        playerResponseMethod.before {
            val isShortAndOpeningOrPlaying = param(parameterIsShortAndOpeningOrPlaying)
            beforeVideoIdHooks.forEach {
                param(PARAMETER_PLAYER_PARAMETER).assign(
                    call(
                        it.method,
                        param(PARAMETER_VIDEO_ID),
                        param(PARAMETER_PLAYER_PARAMETER),
                        param(PARAMETER_PLAYLIST_ID),
                        isShortAndOpeningOrPlaying,
                    )
                )
            }
            videoIdHooks.forEach { call(it.method, param(PARAMETER_VIDEO_ID), isShortAndOpeningOrPlaying) }
        }
    }
}

private val videoIdHookOrder = listOf(
    VideoInformation.setPlayerResponseVideoId,
    ShortsCustomActionsFilter.newPlayerResponseVideoId,
    ActionButtonsPatch.fetchRequest,
    ReturnYouTubeDislikePatch.preloadVideoId,
    PlaybackSpeedPatch.fetchRequest,
)

sealed class Hook(val method: ExtMethod) {
    class VideoId(method: ExtMethod) : Hook(method)

    class ProtoBufferParameterBeforeVideoId(method: ExtMethod) : Hook(method)
}
