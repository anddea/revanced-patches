/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 §7(b) and §7(c) terms that apply to Morphe contributions.
 *
 * Modified by lavinhoque33, 2026-10-21.
 * Compatibility adaptations from lavinhoque33; modified for Reseam, 2026-12-03.
 */

package app.morphe.patches.youtube.interaction.reload

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point

internal val MiniAppOpenYtContentCommandEndpointFingerprint = methods("MiniAppOpenYtContentCommandEndpointFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike("L")
    strings(
        "no error message",
        "InvalidProtocolBufferException while decoding MiniAppMetadata for MiniAppOpenYTContentCommand: "
    )
    opcode(Opcode.IF_EQZ)
    calls { params(); returns("V") }
}

internal val MiniAppOpenYtContentCommandEndpointFingerprintMatch2 = MiniAppOpenYtContentCommandEndpointFingerprint.single().point {
    string("no error message")
    then(within = ANYWHERE) { opcode(Opcode.IF_EQZ) }
    then(within = ANYWHERE) { invoke(Opcode.INVOKE_VIRTUAL) { params(); returns("V") } }
}

// YouTube 21.39: the endpoint handler became a synthetic bridge `b(Request, Map)V` and the
// dismiss player call moved to the end: `iget-boolean; if-eqz; iget-object; invoke-interface;
// move-result-object; check-cast; invoke-virtual {}, dismissPlayer()V`.
internal val MiniAppOpenYtContentCommandEndpointFingerprint2139 = method("MiniAppOpenYtContentCommandEndpointFingerprint2139") {
    returns("V")
    paramsLike("L", "Ljava/util/Map;")
    strings(
        "no error message",
        "InvalidProtocolBufferException while decoding MiniAppWebToNativeParams for MiniAppOpenYTContentCommand: "
    )
    opcode(
        Opcode.IGET_BOOLEAN,
        Opcode.IF_EQZ,
        Opcode.IGET_OBJECT,
        Opcode.INVOKE_INTERFACE,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.CHECK_CAST
    )
    calls { params(); returns("V") }
}

internal val MiniAppOpenYtContentCommandEndpointFingerprint2139Match8 = MiniAppOpenYtContentCommandEndpointFingerprint2139.point {
    string("no error message")
    then(within = ANYWHERE) {
        string("InvalidProtocolBufferException while decoding MiniAppWebToNativeParams for MiniAppOpenYTContentCommand: ")
    }
    then(within = ANYWHERE) { opcode(Opcode.IGET_BOOLEAN) }
    then(within = ANYWHERE) { opcode(Opcode.IF_EQZ) }
    then(within = ANYWHERE) { opcode(Opcode.IGET_OBJECT) }
    then(within = ANYWHERE) { opcode(Opcode.INVOKE_INTERFACE) }
    then(within = ANYWHERE) { opcode(Opcode.MOVE_RESULT_OBJECT) }
    then(within = ANYWHERE) { opcode(Opcode.CHECK_CAST) }
    then(within = ANYWHERE) { invoke(Opcode.INVOKE_VIRTUAL) { params(); returns("V") } }
}

// Lavin's 21.45 port follows the descriptor policy instead of the inverted synthetic branch.
private val AppWatchDescriptorToStringFingerprint = method("AppWatchDescriptorToStringFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Ljava/lang/String;")
    params()
    strings("AppWatchDescriptor{watchDescriptor=")
}

internal val BackButtonFinishActivityOnNewVideoIntentFingerprint = method("BackButtonFinishActivityOnNewVideoIntentFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike("L")
    // YouTube 21.51 writes the flag through a boolean setter `(Z)V` instead of a direct `iput-boolean`.
    custom {
        parameterTypes == listOf(AppWatchDescriptorToStringFingerprint.owner) &&
            instructions.windowed(4).any {
                it[0].opcode == Opcode.IGET_OBJECT &&
                    it[1].opcode == Opcode.INVOKE_VIRTUAL &&
                    it[1].methodRef?.parameterTypes?.isEmpty() == true &&
                    it[1].methodRef?.returnType == "Z" &&
                    it[2].opcode == Opcode.MOVE_RESULT &&
                    (it[3].opcode == Opcode.IPUT_BOOLEAN ||
                        (it[3].opcode == Opcode.INVOKE_VIRTUAL &&
                            it[3].methodRef?.parameterTypes == listOf("Z") &&
                            it[3].methodRef?.returnType == "V"))
            }
    }
}
