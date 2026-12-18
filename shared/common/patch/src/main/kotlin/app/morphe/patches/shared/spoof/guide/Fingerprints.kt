package app.morphe.patches.shared.spoof.guide

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.CLIENT_INFO_CLASS_DESCRIPTOR
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.returnsLike
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.point

internal val GuideEndpointConstructorFingerprint = method("GuideEndpointConstructorFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    strings("guide")
}

internal val GuideEndpointRequestBodyFingerprint = method("GuideEndpointRequestBodyFingerprint") {
    inClass(classTarget("GuideEndpointConstructorFingerprint class") { GuideEndpointConstructorFingerprint.method.classDef })
    returns("V")
    exactFlags(AccessFlags.PROTECTED or AccessFlags.FINAL)
    params()
    opcode(Opcode.RETURN_VOID)
}

private val BuildClientContextBodyConstructorFingerprint = method("BuildClientContextBodyConstructorFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    strings("Android Wear", "Android Automotive", "Android")
    opcode(Opcode.IF_EQZ, Opcode.IPUT_OBJECT)
}

internal val BuildClientContextBodyFingerprint = method("BuildClientContextBodyFingerprint") {
    inClass(
        classTarget("BuildClientContextBodyConstructorFingerprint class") {
            BuildClientContextBodyConstructorFingerprint.method.classDef
        }
    )
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returnsLike("L")
    params()
    accesses { name("SDK_INT") }
    accesses { owner(CLIENT_INFO_CLASS_DESCRIPTOR); type("Ljava/lang/String;") }
    opcode(Opcode.SGET, Opcode.IPUT_OBJECT, Opcode.OR_INT_LIT16)
}

val BuildClientContextBodyFingerprintMatch1 = BuildClientContextBodyFingerprint.point {
    opcode(Opcode.SGET)
    field { name("SDK_INT") }
    then(within = ANYWHERE) {
        opcode(Opcode.IPUT_OBJECT)
        field { owner(CLIENT_INFO_CLASS_DESCRIPTOR); type("Ljava/lang/String;") }
    }
}
