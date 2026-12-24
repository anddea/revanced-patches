package app.morphe.patches.shared.spoof.browse

import app.morphe.patches.shared.exactFlags
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.point

internal val browseEndpointFingerprint = method("browseEndpointFingerprint") {
    returns("Ljava/lang/String;")
    params()
    strings("browseId", "musicBrowseRequestDeepLinkUrl")
}

internal val browseEndpointRequestBodyFingerprint = method("browseEndpointRequestBodyFingerprint") {
    inClass(classTarget("browseEndpointFingerprint class") { browseEndpointFingerprint.method.classDef })
    returns("V")
    exactFlags(AccessFlags.PROTECTED or AccessFlags.FINAL)
    params()
    accesses { type("Ljava/lang/String;") }
    opcode(Opcode.IGET_OBJECT)
}

internal val browseEndpointRequestBodyFingerprintMatch0 = browseEndpointRequestBodyFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    field { type("Ljava/lang/String;") }
    then(within = 4) {
        opcode(Opcode.IGET_OBJECT)
        field { type("Ljava/lang/String;") }
    }
}.previous {
    opcode(Opcode.IGET_OBJECT)
    field { type("Ljava/lang/String;") }
}
