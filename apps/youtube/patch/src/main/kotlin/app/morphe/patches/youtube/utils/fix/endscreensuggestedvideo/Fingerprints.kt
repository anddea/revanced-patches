package app.morphe.patches.youtube.utils.fix.endscreensuggestedvideo

import app.morphe.patches.shared.exactFlags
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.descriptor
import app.reseam.patch.dex.methodRef
import app.reseam.patch.method
import app.reseam.patch.point

internal val autoNavConstructorFingerprint = method("autoNavConstructorFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    stringsContaining("main_app_autonav")
}

// The patch resolves this against the class of autoNavConstructorFingerprint.
internal val autoNavStatusFingerprint = method("autoNavStatusFingerprint") {
    inClass(classTarget("autoNavConstructorFingerprint class") { autoNavConstructorFingerprint.method.classDef })
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Z")
    params()
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}

/**
 * This fingerprint is also compatible with very old YouTube versions.
 * Tested on YouTube v16.40.36, v18.29.38, v19.16.39.
 */
internal val removeOnLayoutChangeListenerFingerprint = method("removeOnLayoutChangeListenerFingerprint") {
    returns("V")
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    opcodeSequence(
        Opcode.IPUT,
        Opcode.INVOKE_VIRTUAL
    )
    // This is the only reference present in the entire smali.
    calls { name("removeOnLayoutChangeListener") }
    custom {
        info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) &&
                instructions.any {
                    it.methodRef?.descriptor
                        ?.endsWith("YouTubePlayerOverlaysLayout;->removeOnLayoutChangeListener(Landroid/view/View${'$'}OnLayoutChangeListener;)V") == true
                }
    }
}

internal val removeOnLayoutChangeListenerFingerprintMatch1 = removeOnLayoutChangeListenerFingerprint.point {
    opcode(Opcode.IPUT)
    then { opcode(Opcode.INVOKE_VIRTUAL) }
}
