package app.morphe.patches.music.misc.album

import app.morphe.patches.music.player.components.AUDIO_VIDEO_SWITCHER_TOGGLE_VIEW
import app.morphe.patches.music.utils.resourceid.musicSnackbarActionColor
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.descriptor
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.types.MethodRef

private const val AUDIO_VIDEO_SWITCH_SET_ON_CLICK_LISTENER =
    "/AudioVideoSwitcherToggleView;->setOnClickListener(Landroid/view/View${'$'}OnClickListener;)V"

internal val audioVideoSwitchToggleConstructorFingerprint = method("audioVideoSwitchToggleConstructorFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    returns("V")
    opcodeSequence(Opcode.INVOKE_DIRECT)
    calls(MethodRef(AUDIO_VIDEO_SWITCHER_TOGGLE_VIEW, "setOnClickListener", "(Landroid/view/View${'$'}OnClickListener;)V"))
}

internal val audioVideoSwitchSetOnClickListener = audioVideoSwitchToggleConstructorFingerprint.point {
    where {
        opcode == Opcode.INVOKE_VIRTUAL &&
                methodRef?.descriptor?.endsWith(AUDIO_VIDEO_SWITCH_SET_ON_CLICK_LISTENER) == true
    }
}

internal val snackBarAttributeFingerprint = method("snackBarAttributeFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    paramsLike("L", "Z", "I")
    literals(musicSnackbarActionColor)
}

internal val snackBarFingerprint = method("snackBarFingerprint") {
    inClass(classTarget("snackBarAttributeFingerprint class") { snackBarAttributeFingerprint.method.classDef })
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike("L")
    custom {
        instructions.any {
            it.opcode == Opcode.INVOKE_VIRTUAL && it.methodRef?.name == "addOnAttachStateChangeListener"
        }
    }
}
