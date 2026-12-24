package app.morphe.patches.youtube.utils.playlist

import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Method
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.method

internal val editPlaylistConstructorFingerprint = method("editPlaylistConstructorFingerprint") {
    returns("V")
    stringsContaining("browse/edit_playlist")
}

// The patch resolves this against the class of editPlaylistConstructorFingerprint.
internal val editPlaylistFingerprint = method("editPlaylistFingerprint") {
    inClass(classTarget("editPlaylistConstructorFingerprint class") { editPlaylistConstructorFingerprint.method.classDef })
    returns("V")
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Ljava/util/List;")
    opcodeSequence(
        Opcode.CHECK_CAST,
        Opcode.IGET_OBJECT,
    )
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}

internal val playlistEndpointFingerprint = method("playlistEndpointFingerprint") {
    paramCount(2)
    param(1, "Ljava/lang/String;")
    accesses { name("playlistEditEndpoint") }
    custom {
        returnType.startsWith("L") &&
                parameterTypes[0].startsWith("L") &&
                instructions.any { it.opcode == Opcode.SGET_OBJECT && it.fieldRef?.name == "playlistEditEndpoint" } &&
                indexOfSetVideoIdInstruction(this) >= 0
    }
}

internal fun indexOfSetVideoIdInstruction(method: Method) =
    method.indexOfFirstInstruction {
        opcode == Opcode.IPUT_OBJECT &&
                fieldRef?.fieldType == "Ljava/lang/String;"
    } ?: -1
