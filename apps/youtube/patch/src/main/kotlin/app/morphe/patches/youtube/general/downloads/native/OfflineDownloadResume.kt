/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/4600
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.general.downloads.native

import app.morphe.extension.youtube.patches.bindings.InAppDownloadsPatch
import app.morphe.extension.youtube.patches.bindings.OfflineDownloadResume
import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.youtube.utils.playservice.is_21_46_or_greater
import app.reseam.patch.PatchRuntime
import app.reseam.patch.addMethod
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.methodRef
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.types.NewField

/**
 * Starts a saved video played from Downloads at the position saved in Downloads.
 *
 * This works around a YouTube bug that also happens without patches, including with Premium
 * downloads (https://github.com/MorpheApp/morphe-patches/issues/4568).
 *
 * YouTube saves the position of a saved video in its Downloads entry, and separately in its own
 * playback position record. The two can differ, and the play command of a Downloads card keeps
 * the position from when the card was built. Saved videos can then start at 0:00 or at an older
 * position. For example, watch a saved video from Downloads to 6:00, close it, open it again from
 * the same card and watch to 9:00, then close it and open it again: it starts at 6:00, not 9:00.
 *
 * How it works:
 * 1. When the offline worker has loaded the saved player response of a video played from
 *    Downloads, the position is read from the Downloads entry and converted to a start time with
 *    the same calculation a Downloads card uses. It's kept in a field added to the descriptor.
 * 2. When LocalDirector loads the video, the start time is set after YouTube has chosen its own
 *    start time and right before playback starts.
 *
 * Future notes:
 * - If YouTube fixes this, this hook is no longer needed. It's harmless if it stays, since it
 *   only sets the start time that YouTube intends to use. To check, patch without this hook
 *   (remove the [hookOfflineDownloadResume] call) and repeat the steps above. If the saved video
 *   then starts at the newest position in every supported version, remove this file, its
 *   fingerprints in Fingerprints.kt, InAppDownloadsPatch.setDownloadStartTime() and
 *   applyDownloadStartTime(), and OfflineDownloadResume.kt in the extension.
 * - If only newer versions are fixed, keep the hook and skip it for those versions with
 *   versionCheckPatch.
 * - If a fingerprint here stops matching in a new version, first check whether the bug is still
 *   there before fixing the fingerprint.
 */
internal fun PatchRuntime.hookOfflineDownloadResume() {
    val playerResponseModelType = OfflinePlayerResponseFingerprint.returnType
    val playerResponseModelClass = playerResponseModelFromBytesFingerprint(playerResponseModelType).owner
    val descriptorType = PlaybackStartDescriptorIdsFingerprint.owner
    val videoIdGetter = PlaybackStartDescriptorIdsFingerprintMatch1.instruction.methodRef!!
    val playlistIdGetter = PlaybackStartDescriptorIdsFingerprintMatch3.instruction.methodRef!!

    // The start time in milliseconds for the descriptor, or null to keep the start time chosen by YouTube.
    val startTimeMsField = field(descriptorType, "patch_downloadStartTimeMs", "Ljava/lang/Long;")
    bytecode.findClass(descriptorType)!!.addField(
        NewField(startTimeMsField.name, startTimeMsField.type, (AccessFlags.PUBLIC or AccessFlags.VOLATILE).toUInt())
    )

    val worker = if (is_21_46_or_greater) {
        offlinePlaybackWorkerRunnableFingerprint(descriptorType)
    } else {
        offlinePlaybackWorkerLegacyFingerprint(descriptorType)
    }
    // The object that holds the Downloads entries: the worker of the Runnable, or the legacy worker itself.
    val entryGetter = if (is_21_46_or_greater) {
        offlinePlaybackWorkerRunnableFingerprintMatch1(worker, descriptorType).callee("entryGetter")
    } else {
        offlinePlaybackEntryLegacyFingerprint(worker.owner)
    }
    val entryOwner = klass(entryGetter.owner)
    val entryType = entryGetter.returnType
    // The legacy getter is private, so the extension reaches it through a method of its class.
    val downloadEntry = entryOwner.addMethod("patch_getDownloadEntry", "(Ljava/lang/String;)$entryType") {
        returnValue(thisObject.call(entryGetter, param(0)))
    }

    val savedPositionSeconds = offlineDownloadPositionCopyFingerprintMatch2(
        offlineDownloadPositionCopyFingerprint(entryType), entryType
    ).field("savedPositionSeconds")
    val calculateStartTimeSeconds = OfflineDownloadCardCommandFingerprintMatch0.callee("calculateStartTimeSeconds")
    val durationSecondsGetter = offlineDownloadDurationFingerprintMatch1(
        offlineDownloadDurationFingerprint(playerResponseModelClass), playerResponseModelClass
    ).instruction.methodRef!!

    OfflineDownloadResume.playlistId.implement {
        returnValue(param(0).cast(descriptorType).callVirtual(descriptorType, playlistIdGetter.name, playlistIdGetter.proto))
    }
    OfflineDownloadResume.videoId.implement {
        returnValue(param(0).cast(descriptorType).callVirtual(descriptorType, videoIdGetter.name, videoIdGetter.proto))
    }
    OfflineDownloadResume.savedPositionSeconds.implement {
        val entry = param(0).cast(entryOwner.descriptor).call(downloadEntry, param(1))
        whenNull(entry) { returnValue(long(-1)) }
        returnValue(entry.field(savedPositionSeconds))
    }
    OfflineDownloadResume.durationSeconds.implement {
        returnValue(
            param(0).cast(playerResponseModelType)
                .callInterface(playerResponseModelType, durationSecondsGetter.name, durationSecondsGetter.proto)
        )
    }
    OfflineDownloadResume.startTimeSeconds.implement {
        returnValue(call(calculateStartTimeSeconds, param(0), param(1)))
    }
    OfflineDownloadResume.downloadStartTimeMs.implement {
        returnValue(param(0).cast(descriptorType).field(startTimeMsField))
    }
    OfflineDownloadResume.setDownloadStartTimeMs.implement {
        param(0).cast(descriptorType).set(startTimeMsField, param(1))
        returnVoid()
    }

    // Read the Downloads entry when the worker has loaded the saved player response.
    if (is_21_46_or_greater) {
        val descriptorField = offlinePlaybackWorkerRunnableFingerprintMatch0(worker, descriptorType).field("descriptorField")
        val workerField = worker.point {
            opcode(Opcode.IGET_OBJECT)
            field { owner(worker.owner); type(entryOwner.descriptor) }
        }.field("workerField")
        offlinePlaybackWorkerRunnableFingerprintMatch2(worker, descriptorType).captureArgumentAs("playerResponse", 2).before {
            InAppDownloadsPatch.setDownloadStartTime(
                thisObject.field(workerField), thisObject.field(descriptorField), capture("playerResponse")
            )
        }
    } else {
        offlinePlaybackWorkerLegacyFingerprintMatch0(worker).captureArgumentAs("playerResponse", 2).before {
            InAppDownloadsPatch.setDownloadStartTime(thisObject, param(0), capture("playerResponse"))
        }
    }

    applyDownloadStartTime(playerResponseModelType, descriptorType)
}

/**
 * YouTube can replace the start time of the play command while it loads the player response,
 * so the Downloads start time is set after YouTube sets its own and before playback starts.
 */
private fun applyDownloadStartTime(playerResponseModelType: String, descriptorType: String) {
    val loadMethod = localDirectorLoadFingerprintMatch0(
        localDirectorLoadFingerprint(playerResponseModelType, descriptorType), descriptorType
    ).callee("loadMethod")
    val loadTargetType = loadMethod.parameterTypes.first()
    val playerField = loadMethod.point {
        opcode(Opcode.IGET_OBJECT)
        field { owner(loadTargetType) }
        then { invoke(Opcode.INVOKE_INTERFACE) { returns(playerResponseModelType); params() } }
    }.previous {
        opcode(Opcode.IGET_OBJECT)
        field { owner(loadTargetType) }
    }.field("playerField")
    val playerType = playerField.type
    val staticStartTimeSetters = loadMethod.points {
        invoke(Opcode.INVOKE_STATIC) { params(playerType, "J"); returns("V") }
    }.all

    if (staticStartTimeSetters.isNotEmpty()) {
        val startTimeSetter = staticStartTimeSetters.first().callee("startTimeSetter")

        OfflineDownloadResume.setStartTime.implement {
            call(startTimeSetter, param(0).cast(loadTargetType).field(playerField), param(1))
            returnVoid()
        }

        loadMethod.point {
            invoke(Opcode.INVOKE_STATIC) { params(playerType, "J"); returns("V") }
            then(within = ANYWHERE) { invoke { owner(loadMethod.owner); params("Z", "I", playerType); returns("V") } }
        }.before { InAppDownloadsPatch.applyDownloadStartTime(param(0), param(1)) }
    } else {
        // YouTube 21.51 inlines the start-time setter as `player.getState().startTimeMs = value`.
        val startTimeFieldPoint = loadMethod.points {
            invoke(Opcode.INVOKE_INTERFACE) { owner(playerType); params() }
            then { opcode(Opcode.MOVE_RESULT_OBJECT) }
            then {
                opcode(Opcode.IPUT_WIDE)
                field { type("J") }
            }
        }.all.first()
        val startTimeField = startTimeFieldPoint.field("startTimeField")
        val getStateMethod = startTimeFieldPoint
            .previous { opcode(Opcode.MOVE_RESULT_OBJECT) }
            .previous { invoke(Opcode.INVOKE_INTERFACE) { owner(playerType); params() } }
            .callee("getStateMethod")

        OfflineDownloadResume.setStartTime.implement {
            param(0).cast(loadTargetType).field(playerField)
                .callInterface(playerType, getStateMethod.name, getStateMethod.proto)
                .set(startTimeField, param(1))
            returnVoid()
        }

        loadMethod.point {
            invoke { owner(loadMethod.owner); params("Z", "I", playerType); returns("V") }
        }.before { InAppDownloadsPatch.applyDownloadStartTime(param(0), param(1)) }
    }
}
