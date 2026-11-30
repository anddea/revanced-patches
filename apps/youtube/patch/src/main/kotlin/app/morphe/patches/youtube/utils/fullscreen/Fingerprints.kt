package app.morphe.patches.youtube.utils.fullscreen

import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method

private const val NEXT_GEN_WATCH_LAYOUT_CLASS_DESCRIPTOR =
    "Lcom/google/android/apps/youtube/app/watch/nextgenwatch/ui/NextGenWatchLayout;"

internal val nextGenWatchLayoutConstructorFingerprint = method("nextGenWatchLayoutConstructorFingerprint") {
    inClass(klass(NEXT_GEN_WATCH_LAYOUT_CLASS_DESCRIPTOR))
    flags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    params("Landroid/content/Context;", "Landroid/util/AttributeSet;", "I")
    opcode(Opcode.CHECK_CAST)
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR) }
}

internal val nextGenWatchLayoutFullscreenModeFingerprint = method("nextGenWatchLayoutFullscreenModeFingerprint") {
    inClass(klass(NEXT_GEN_WATCH_LAYOUT_CLASS_DESCRIPTOR))
    returns("V")
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("I")
    opcode(Opcode.INVOKE_DIRECT)
    literals(32)
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}
