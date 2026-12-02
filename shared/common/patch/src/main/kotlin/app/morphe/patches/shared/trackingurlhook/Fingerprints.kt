package app.morphe.patches.shared.trackingurlhook

import app.morphe.patches.shared.exactFlags
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method

internal val trackingUrlModelFingerprint = method("trackingUrlModelFingerprint") {
    inClass(classTarget("trackingUrlModelToStringFingerprint class") { trackingUrlModelToStringFingerprint.method.classDef })
    returns("Landroid/net/Uri;")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    opcodeSequence(
        Opcode.IGET_OBJECT,
        Opcode.INVOKE_STATIC,
        Opcode.MOVE_RESULT_OBJECT,
    )
}

/**
 * On YouTube, this class is 'Lcom/google/android/libraries/youtube/innertube/model/player/TrackingUrlModel;'
 * On YouTube Music, class names are obfuscated.
 */
internal val trackingUrlModelToStringFingerprint = method("trackingUrlModelToStringFingerprint") {
    returns("Ljava/lang/String;")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    strings("baseUrl->", "params->", "headers->")
}
