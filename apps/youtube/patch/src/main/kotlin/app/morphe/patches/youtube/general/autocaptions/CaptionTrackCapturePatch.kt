/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/4213
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.general.autocaptions

import app.morphe.extension.youtube.patches.bindings.CaptionTracks
import app.morphe.patches.youtube.utils.playservice.is_21_15_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.video.videoid.hookVideoId
import app.morphe.patches.youtube.video.videoid.videoIdPatch
import app.reseam.patch.addMethod
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.typeRef
import app.reseam.patch.methodTarget
import app.reseam.patch.patch
import app.reseam.patch.replace

/**
 * Observes the selected caption track and its loaded results, including cached results.
 * Uses the native loader to also load the uploaded tracks of the output languages.
 */
internal val captionTrackCapturePatch = patch {
    dependsOn(versionCheckPatch, translatedCaptionPensPatch, videoIdPatch)

    execute {
        // The track handler has the methods that are hooked since 21.15.
        if (!is_21_15_or_greater) return@execute

        val requestTrack = CaptionFileParserFingerprintMatch1.field("captionRequestTrackField")
        // Before 21.20 the track field of the request is an Object, cast to the track after it is read.
        val trackType = if (requestTrack.type == "Ljava/lang/Object;") {
            CaptionFileParserFingerprintMatch1.next { opcode(Opcode.CHECK_CAST) }.instruction.typeRef!!
        } else {
            requestTrack.type
        }
        val subtitleManagerType = SubtitleManagerFingerprint.owner

        val handlerSelect = CaptionTrackHandlerSelectFingerprint(requestTrack.ref, trackType, subtitleManagerType)
        val loaderField = CaptionTrackHandlerSelectFingerprintMatch0(handlerSelect, requestTrack.ref, trackType).field()
        val loaderRequest = CaptionTrackHandlerSelectFingerprintMatch2(handlerSelect, requestTrack.ref, trackType)
            .instruction.methodRef!!
        val callbackType = loaderRequest.parameterTypes[1]
        val subtitleManagerField = CaptionTrackHandlerSelectFingerprintMatch3(
            handlerSelect, requestTrack.ref, trackType, subtitleManagerType
        ).field()

        val selectedTrackField = SubtitleManagerSelectedTrackFingerprintMatch2(
            SubtitleManagerSelectedTrackFingerprint(trackType), trackType
        ).field()

        val handlerResult = CaptionTrackHandlerResultFingerprint(requestTrack.ref)

        // Make the extension callback a native request callback.
        val callback = CaptionTracks.UploadedCaptionCallback
        callback.target.apply {
            classDef.addInterface(callbackType)

            addMethod(handlerResult.name, "(Ljava/lang/Object;Ljava/lang/Object;)V") {
                thisObject.call(callback.onResult, param(1))
                returnVoid()
            }

            addMethod(CaptionTrackHandlerErrorFingerprint.name, "(Ljava/lang/Object;Ljava/lang/Exception;)V") {
                thisObject.call(callback.onError, param(1))
                returnVoid()
            }
        }

        captionTrackHandlerClass.apply {
            classDef.addInterface(CaptionTracks.CaptionTrackHandlerInterface.descriptor)

            addMethod("patch_fetchCaption", "(Ljava/lang/Object;${callback.descriptor})V") {
                val request = newInstance(requestTrack.owner, "($trackType)V", param(0).cast(trackType))
                thisObject.field(loaderField).callInterface(
                    loaderRequest.definingClass,
                    loaderRequest.name,
                    loaderRequest.proto,
                    request,
                    param(1).cast(callbackType),
                )
                returnVoid()
            }

            addMethod("patch_reloadCaption", "()V") {
                thisObject.call(handlerSelect, thisObject.field(subtitleManagerField).field(selectedTrackField))
                returnVoid()
            }

            addMethod("patch_updateCaption", "(JF)V") {
                thisObject.call(CaptionTrackHandlerTimeFingerprint, param(0), param(1))
                returnVoid()
            }
        }

        handlerSelect.before {
            CaptionTracks.onSelectedTrack(param(0))
            CaptionTracks.fetchUploadedTracks(thisObject, param(0))
        }

        // The original code reuses the parameter registers. Call a copy of it,
        // so the request and the installed result are available afterwards.
        val applyResult = handlerResult.method.clone("patch_applyCaptionResult")
        val applyResultTarget = methodTarget("patch_applyCaptionResult") { applyResult }
        handlerResult.replace {
            CaptionTracks.onNativeResult(param(0), param(1))
            param(1).assign(CaptionTracks.mergeUploadedTracks(param(1)))
            thisObject.call(applyResultTarget, param(0), param(1))
            CaptionTracks.onNativeResultReady(thisObject, param(0), param(1))
            returnVoid()
        }

        hookVideoId(CaptionTracks.onVideoId)
    }
}
