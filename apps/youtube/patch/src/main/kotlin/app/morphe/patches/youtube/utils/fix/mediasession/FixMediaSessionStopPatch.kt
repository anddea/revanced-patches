/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.utils.fix.mediasession

import app.morphe.extension.youtube.patches.bindings.FixMediaSessionStopPatch
import app.morphe.patches.shared.insertLiteralOverride
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.playservice.is_21_42_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.reseam.patch.ExtMethod
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.buildInstructions
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.regB
import app.reseam.patch.dex.returnType
import app.reseam.patch.patch
import app.reseam.patch.point

/**
 * Fixes https://github.com/MorpheApp/morphe-patches/issues/4762.
 *
 * All players share one media session and one background playback. A player that did not start
 * the session can stop them, for example the player of the comment replies panel when the panel is closed.
 * The media notification goes away, and the background player service is stopped. When the app goes
 * to the background, the service is started again from the background, and Android mutes the audio
 * of a service started from the background (seen on Android 17), while the video keeps playing.
 *
 * The player that starts the session is its owner, and a session stop or a background playback stop
 * from another player is ignored. 21.42+ has an A/B flag that does the same for the session stop only.
 */
val fixMediaSessionStopPatch = patch {
    dependsOn(
        sharedExtensionPatch,
        versionCheckPatch,
    )

    execute {
        val sessionClass = MediaSessionStartFingerprint.owner
        val startMethodName = MediaSessionStartFingerprint.name
        val playerClass = playerMediaSessionStartFingerprint(sessionClass, startMethodName).owner

        /**
         * Calls [hook] with the player that calls the method, right before the player reads the object
         * of the method from its field (the register of the player can be reused for the object).
         * Calls that are not made by a player are not changed.
         */
        fun hookPlayerCalls(
            definingClass: String,
            methodName: String,
            parameters: List<String>,
            hook: ExtMethod
        ) {
            methodCallFingerprint(definingClass, methodName, parameters).forEach {
                val code = method
                code.instructions.indices.filter { index ->
                    code.instructions[index].methodRef?.let { call ->
                        call.definingClass == definingClass && call.name == methodName &&
                                call.parameterTypes == parameters && call.returnType == "V"
                    } == true
                }.mapNotNull { callIndex ->
                    // Several calls can use the object read once.
                    code.indexOfFirstInstructionReversed(callIndex) {
                        opcode == Opcode.IGET_OBJECT && fieldRef?.let { field ->
                            field.definingClass == playerClass && field.fieldType == definingClass
                        } == true
                    }
                }.distinct().sortedDescending().forEach { fieldIndex ->
                    // The field read can be a jump target, so the call takes its place and the read follows.
                    val fieldRead = code.instructions[fieldIndex]
                    code.replaceInstruction(
                        fieldIndex,
                        buildInstructions {
                            invokeRange(Opcode.INVOKE_STATIC_RANGE, hook.ref, requireNotNull(fieldRead.regB), 1)
                        }.single()
                    )
                    code.insertInstructions(fieldIndex + 1, listOf(fieldRead))
                }
            }
        }

        hookPlayerCalls(sessionClass, startMethodName, listOf(), FixMediaSessionStopPatch.setMediaSessionOwner)

        hookPlayerCalls(
            BackgroundPlaybackStopFingerprint.owner,
            BackgroundPlaybackStopFingerprint.name,
            listOf(),
            FixMediaSessionStopPatch.setBackgroundPlaybackStoppingPlayer
        )
        BackgroundPlaybackStopFingerprint.before {
            whenFalse(FixMediaSessionStopPatch.isBackgroundPlaybackStopAllowed()) { returnVoid() }
        }

        if (is_21_42_or_greater) {
            MediaSessionOwnerFeatureFlagFingerprint.point { literal(MEDIA_SESSION_OWNER_FEATURE_FLAG) }
                .insertLiteralOverride(true)
            return@execute
        }

        hookPlayerCalls(
            sessionClass,
            MediaSessionStopFingerprint.name,
            listOf("Z"),
            FixMediaSessionStopPatch.setMediaSessionStoppingPlayer
        )
        MediaSessionStopFingerprint.before {
            whenFalse(FixMediaSessionStopPatch.isMediaSessionStopAllowed(param(0))) { returnVoid() }
        }
    }
}
