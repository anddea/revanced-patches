package app.morphe.patches.youtube.utils.fullscreen

import app.morphe.extension.youtube.utils.bindings.VideoUtils
import app.morphe.extension.youtube.utils.bindings.VideoUtilsActions
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.playservice.is_20_02_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.reseam.patch.ExtMethod
import app.reseam.patch.after
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.dex.typeRef
import app.reseam.patch.field
import app.reseam.patch.methodTarget
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.types.MethodRef

val fullscreenButtonHookPatch = patch {
    dependsOn(
        sharedExtensionPatch,
        versionCheckPatch,
    )

    execute {
        val animatorListenerCall = nextGenWatchLayoutFullscreenModeFingerprint.points {
            where { opcode == Opcode.INVOKE_DIRECT && methodRef?.parameterTypes?.size == 2 }
        }.all.last()
        val fullscreenActionClass = animatorListenerCall.previous { opcode(Opcode.IGET_OBJECT) }.field().type

        val animatorListenerMethod = if (is_20_02_or_greater) {
            val animatorListenerAdapterClass = animatorListenerCall.next { opcode(Opcode.INVOKE_VIRTUAL) }.callee()
                .point { where { opcode == Opcode.INVOKE_VIRTUAL && methodRef?.name == "addListener" } }
                .previous { opcode(Opcode.NEW_INSTANCE) }
                .instruction.typeRef!!
            methodTarget("animatorListenerAdapterMethod") {
                bytecode.findClass(animatorListenerAdapterClass)!!.methods.first { it.parameterTypes.isEmpty() }
            }
        } else {
            val animatorListenerClass = animatorListenerCall.instruction.methodRef!!.definingClass
            methodTarget("animatorListenerMethod") {
                bytecode.findClass(animatorListenerClass)!!.methods.first { it.parameterTypes == listOf("I") }
            }
        }

        val fullscreenActions = animatorListenerMethod.points {
            where {
                methodRef?.let {
                    it.returnType == "V" && it.definingClass == fullscreenActionClass && it.parameterTypes.isEmpty()
                } == true
            }
        }.all
        val enterFullscreen = fullscreenActions.first().instruction
        val exitFullscreen = fullscreenActions.last().instruction

        fun ExtMethod.implementFullscreenAction(action: MethodRef) = implement {
            val fullscreenAction = param(0).cast(fullscreenActionClass)
            if (enterFullscreen.opcode == Opcode.INVOKE_INTERFACE) {
                fullscreenAction.callInterface(fullscreenActionClass, action.name, action.proto)
            } else {
                fullscreenAction.callVirtual(fullscreenActionClass, action.name, action.proto)
            }
            returnVoid()
        }

        nextGenWatchLayoutConstructorFingerprint.points { checkCast(fullscreenActionClass) }.all.last()
            .captureAs("fullscreenAction")
            .after { VideoUtils.setFullscreenActionClass(capture("fullscreenAction")) }

        VideoUtilsActions.enterFullscreenMode.implementFullscreenAction(enterFullscreen.methodRef!!)
        VideoUtilsActions.exitFullscreenMode.implementFullscreenAction(exitFullscreen.methodRef!!)
    }
}
