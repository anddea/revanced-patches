package app.morphe.patches.youtube.utils.dismiss

import app.morphe.extension.youtube.utils.bindings.VideoUtils
import app.morphe.extension.youtube.utils.bindings.VideoUtilsActions
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.playservice.is_20_30_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.reseam.patch.ExtMethod
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.field
import app.reseam.patch.methodTarget
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points

private val dismissPlayerCall
    get() = if (is_20_30_or_greater) {
        dismissPlayerOnClickListener2031Fingerprint.point { literal(DISMISS_PLAYER_2031_LITERAL) }
    } else {
        dismissPlayerOnClickListenerFingerprint.point { literal(DISMISS_PLAYER_LITERAL) }
    }.next { invoke(Opcode.INVOKE_VIRTUAL) { returns("V"); params() } }

private val dismissMethod
    get() = dismissPlayerCall.callee()
        .points { invoke(Opcode.INVOKE_VIRTUAL) { returns("V") } }.all.last().callee()
        .points {
            where {
                opcode == Opcode.INVOKE_VIRTUAL &&
                        methodRef?.let { it.returnType == "V" && it.parameterTypes.firstOrNull() == "I" } == true
            }
        }.all.last().callee()

val dismissPlayerHookPatch = patch {
    dependsOn(
        sharedExtensionPatch,
        versionCheckPatch,
    )

    execute {
        val dismissPlayer = dismissPlayerCall.instruction.methodRef!!
        val dismissPlayerClass = dismissPlayer.definingClass

        val dismissPlayerField = dismissPlayerCall.previous {
            opcode(Opcode.IGET_OBJECT)
            where { fieldRef?.fieldType == dismissPlayerClass }
        }.field("dismissPlayerField")

        methodTarget("dismissPlayerFieldOwnerConstructor") {
            bytecode.findClass(dismissPlayerField.owner)!!.directMethods.first { it.name == "<init>" }
        }.point {
            opcode(Opcode.IPUT_OBJECT)
            field { owner(dismissPlayerField.owner); name(dismissPlayerField.name); type(dismissPlayerField.type) }
        }.captureAs("dismissPlayer", dismissPlayerClass).before { VideoUtils.setDismissPlayerClass(capture("dismissPlayer")) }

        VideoUtilsActions.dismissPlayer.implement {
            param(0).cast(dismissPlayerClass).callVirtual(dismissPlayerClass, dismissPlayer.name, dismissPlayer.proto)
            returnVoid()
        }

        dismissMethod.method
    }
}

/**
 * This method is called when the video is closed.
 */
internal fun hookDismissObserver(hook: ExtMethod) =
    dismissMethod.before { call(hook, param(0)) }
