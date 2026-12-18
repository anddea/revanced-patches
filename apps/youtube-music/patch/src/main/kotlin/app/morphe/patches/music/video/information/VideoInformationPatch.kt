/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 * - inotia00 (https://github.com/inotia00)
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
package app.morphe.patches.music.video.information

import app.morphe.extension.music.patches.bindings.ChangeMiniplayerColorPatch
import app.morphe.extension.music.patches.downloads.bindings.SmartDownloads
import app.morphe.extension.music.patches.misc.bindings.AlbumMusicVideoPatch
import app.morphe.extension.music.patches.utils.bindings.ReturnYouTubeDislikePatch
import app.morphe.extension.music.shared.bindings.PlayerSeek
import app.morphe.extension.music.shared.bindings.VideoInformation
import app.morphe.extension.music.sponsorblock.bindings.SegmentPlaybackController
import app.morphe.patches.music.utils.playbackSpeedFingerprint
import app.morphe.patches.music.utils.playbackSpeedFingerprintMatch2
import app.morphe.patches.music.utils.playservice.is_8_51_or_greater
import app.morphe.patches.music.video.playerresponse.Hook
import app.morphe.patches.music.video.playerresponse.addPlayerResponseMethodHook
import app.morphe.patches.music.video.playerresponse.playerResponseMethodHookPatch
import app.morphe.patches.shared.inMorpheOrder
import app.morphe.patches.shared.mdxPlayerDirectorSetVideoStageFingerprint
import app.morphe.patches.shared.videoLengthFingerprintLegacy
import app.reseam.patch.ClassTarget
import app.reseam.patch.ExtMethod
import app.reseam.patch.FieldTarget
import app.reseam.patch.MethodTarget
import app.reseam.patch.PointTarget
import app.reseam.patch.RunList
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.enumConstant
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methodTarget
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points

private val onCreateHooks = RunList<ExtMethod>()
private val videoTimeHooks = RunList<ExtMethod>()
private val videoIdHooks = RunList<ExtMethod>()

// VideoInformation's id and length come first, which the others read; Morphe's legacy hook sets the
// length before the id.
private val videoIdHookOrder = listOf(
    SmartDownloads.onSongPlayed,
    AlbumMusicVideoPatch.newVideoLoaded,
    ChangeMiniplayerColorPatch.newVideoLoaded,
    ReturnYouTubeDislikePatch.newVideoLoaded,
    SegmentPlaybackController.setVideoId,
)

val videoInformationPatch = patch {
    dependsOn(playerResponseMethodHookPatch)

    execute {
        val seekMethod = seekMethod()
        val seekSourceUnknown = klass(seekMethod.parameterTypes[1]).enumConstant("SEEK_SOURCE_UNKNOWN")

        PlayerSeek.seekPlayer.implement {
            returnValue(param(0).cast(seekMethod.owner).call(seekMethod, param(1), staticField(seekSourceUnknown)))
        }
        if (is_8_51_or_greater) {
            playerClass().constructorInit().after { setStatic(VideoInformation.videoInformationClass, thisObject) }
        } else {
            playerClass().keepInstances(VideoInformation.videoInformationClass)
            mdxClass.keepInstances(VideoInformation.videoInformationMDXClass)
            mdxClass.constructorInit().after { VideoInformation.initializeMdx() }

            PlayerSeek.seekMdxPlayer.implement {
                val director = param(0).cast(mdxClass.descriptor)
                returnValue(
                    director.callVirtual(
                        mdxClass.descriptor,
                        seekMethod.name,
                        seekMethod.proto,
                        param(1),
                        staticField(seekSourceUnknown),
                    )
                )
            }
        }
        videoTimeHook(VideoInformation.setVideoTime)

        if (!is_8_51_or_greater) {
            addPlayerResponseMethodHook(Hook.VideoId(VideoInformation.setPlayerResponseVideoId))
            // Call before any other video id hooks,
            // so they can use VideoInformation and check if the video id is for a Short.
            addPlayerResponseMethodHook(Hook.ProtoBufferParameterBeforeVideoId(VideoInformation.newPlayerResponseParameter))
        }

        playbackSpeedSetterCall().callee().points { opcode(Opcode.RETURN_VOID) }.all.last()
            .before { VideoInformation.setPlaybackSpeed(param(0)) }
    }

    afterDependents {
        // Morphe's legacy player hooks set up VideoInformation after the others, its modern ones first.
        playerClass().constructorInit().after {
            if (is_8_51_or_greater) VideoInformation.initialize()
            onCreateHooks.values.forEach { call(it) }
            if (!is_8_51_or_greater) VideoInformation.initialize()
        }

        if (is_8_51_or_greater) {
            val videoTimeMethod = ModernPlayerControllerSetTimeReferenceFingerprint
            val videoTime = videoTimeMethod.parameterTypes.withIndex().filter { it.value == Type.Long }[1].index
            videoTimeMethod.before { videoTimeHooks.values.forEach { call(it, param(videoTime)) } }
        } else {
            playerControllerSetTimeReferenceFingerprintMatch0.callee()
                .before { videoTimeHooks.values.forEach { call(it, param(0)) } }
        }

        val videoIdMethod = if (is_8_51_or_greater) ModernVideoIdFingerprint else videoIdFingerprint
        val videoIdCall = videoIdMethod.point { invokeInterface { returns(Type.String); params() } }
        val getVideoId = videoIdCall.callee()
        val playerResponseModel = getVideoId.owner
        val getVideoLength = if (is_8_51_or_greater) {
            methodTarget("player response model video length") {
                bytecode.findClass(playerResponseModel)!!.methods
                    .first { it.returnType == Type.Long && it.parameterTypes.isEmpty() }
            }
        } else {
            videoLengthFingerprintLegacy.point { invokeInterface { owner(playerResponseModel); returns(Type.Long) } }.callee()
        }
        videoIdCall.next { resultOf() }.after {
            val model = param(0).cast(playerResponseModel)
            val videoId = model.call(getVideoId)
            if (is_8_51_or_greater) VideoInformation.setVideoId(videoId)
            VideoInformation.setVideoLength(model.call(getVideoLength))
            if (!is_8_51_or_greater) VideoInformation.setVideoId(videoId)
            videoIdHooks.values.inMorpheOrder(videoIdHookOrder).forEach { call(it, videoId) }
        }
    }
}

/** The player's seek method; its class is the player controller, and MDX player directors share it. */
private fun seekMethod(): MethodTarget = if (is_8_51_or_greater) ModernVideoEndFingerprint else videoEndFingerprint

private fun playerClass() = classTarget("player controller") { seekMethod().method.classDef }

private val mdxClass = classTarget("MDX player director") { mdxPlayerDirectorSetVideoStageFingerprint.method.classDef }

/** The superclass constructor call in the class's constructor. */
private fun ClassTarget.constructorInit(): PointTarget =
    method("<init>").point { invoke(Opcode.INVOKE_DIRECT) { name("<init>") } }

/** Every constructor of this class stores its instance in [field]. */
private fun ClassTarget.keepInstances(field: FieldTarget) =
    methods("$this constructors") { name("<init>") }.forEach {
        point { invoke(Opcode.INVOKE_DIRECT) { name("<init>") } }.after { setStatic(field, thisObject) }
    }

/**
 * The playback speed setter call. YouTube Music 9.40 hoisted `const/high16 1.0f` out of the
 * check-cast..invoke-virtual window, so 8.51+ falls back to [ModernPlaybackSpeedFingerprint].
 */
internal fun playbackSpeedSetterCall(): PointTarget =
    if (!is_8_51_or_greater || playbackSpeedFingerprint.all.isNotEmpty()) {
        playbackSpeedFingerprintMatch2
    } else {
        ModernPlaybackSpeedFingerprint.point { invokeVirtual { returns(Type.Void); params(Type.Float) } }
    }

/**
 * Hook the player controller.  Called when a video is opened or the current video is changed.
 *
 * Note: This hook is called very early and is called before the video id, video time, video length,
 * and many other data fields are set.
 */
fun onCreateHook(hook: ExtMethod) {
    require(hook.isStatic && hook.proto == "()V") { "An onCreate hook must be static () -> Unit: $hook" }
    onCreateHooks.add(hook)
}

fun videoIdHook(hook: ExtMethod) {
    require(hook.isStatic && hook.proto == "(Ljava/lang/String;)V") {
        "A video id hook must be static (String) -> Unit: $hook"
    }
    videoIdHooks.add(hook)
}

/**
 * Hook the video time.
 * The hook is usually called once per second.
 */
fun videoTimeHook(hook: ExtMethod) {
    require(hook.isStatic && hook.proto == "(J)V") { "A video time hook must be static (long) -> Unit: $hook" }
    videoTimeHooks.add(hook)
}
