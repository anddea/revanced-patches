/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.music.interaction.downloads

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.returnsLike
import app.morphe.patches.shared.typeMatches
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.dex.stringValue
import app.reseam.patch.dex.typeRef
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.types.MethodRef

private fun MethodRef.isSaveOfflineCall(vararg parameters: String) =
    returnType == "V" &&
            parameterTypes.size == parameters.size &&
            parameterTypes.zip(parameters).all { (actual, declared) -> typeMatches(actual, declared) }

internal val MusicOfflineVideoEndpointFingerprint = method("MusicOfflineVideoEndpointFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike("L", "Ljava/util/Map;")
    strings("Object is not an offlineable video: %s")
    callsMethod { isSaveOfflineCall("Ljava/lang/String;", "L", "L", "L") }
}

internal val MusicOfflineVideoEndpointFingerprintMatch0 = MusicOfflineVideoEndpointFingerprint.point {
    invoke(Opcode.INVOKE_INTERFACE, Opcode.INVOKE_VIRTUAL)
    where { methodRef?.isSaveOfflineCall("Ljava/lang/String;", "L", "L", "L") == true }
}

internal val MusicOfflinePlaylistEndpointFingerprint = method("MusicOfflinePlaylistEndpointFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike("L", "Ljava/util/Map;")
    strings("Object is not an offlineable playlist: %s")
}

internal val SaveOfflinePlaylistCallFingerprint = method("SaveOfflinePlaylistCallFingerprint") {
    inClass(
        classTarget("MusicOfflinePlaylistEndpointFingerprint class") {
            MusicOfflinePlaylistEndpointFingerprint.method.classDef
        }
    )
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike("L", "Ljava/util/Map;", "L")
    callsMethod { isSaveOfflineCall("Ljava/lang/String;", "L", "L", "L", "L") }
}

internal val SaveOfflinePlaylistCallFingerprintMatch0 = SaveOfflinePlaylistCallFingerprint.point {
    invoke(Opcode.INVOKE_INTERFACE_RANGE, Opcode.INVOKE_VIRTUAL_RANGE)
    where { methodRef?.isSaveOfflineCall("Ljava/lang/String;", "L", "L", "L", "L") == true }
}

private const val INTERACTION_LOGGER = "com.google.android.libraries.youtube.logging.interaction_logger"

internal val MusicOfflineUpsellResponseFingerprint = method("MusicOfflineUpsellResponseFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("Ljava/lang/Object;")
    opcode(Opcode.CHECK_CAST, Opcode.IGET_OBJECT)
    literals(131899791L) // Upsell renderer of the response.
    strings(INTERACTION_LOGGER)
    custom {
        instructions.any { it.opcode == Opcode.IGET_OBJECT && it.fieldRef?.definingClass == owner } // Endpoint command.
    }
}

// Response.
internal val MusicOfflineUpsellResponseFingerprintMatch0 = MusicOfflineUpsellResponseFingerprint.point {
    opcode(Opcode.CHECK_CAST)
    where { typeRef?.startsWith("L") == true }
}

internal val MusicOfflineUpsellResponseFingerprintMatch2 = MusicOfflineUpsellResponseFingerprint.point {
    opcode(Opcode.CHECK_CAST)
    where { typeRef?.startsWith("L") == true }
    then(within = ANYWHERE) { literal(131899791L) }
    then(within = ANYWHERE) {
        opcode(Opcode.IGET_OBJECT)
        field { owner(MusicOfflineUpsellResponseFingerprint.owner) }
    }
}

private fun MethodRef.isObjectToObjectCall() =
    parameterTypes.size == 1 && parameterTypes[0].startsWith("L") && returnType.startsWith("L")

internal val MusicOfflinePlayerResponseFingerprint = method("MusicOfflinePlayerResponseFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returnsLike("L")
    paramsLike("L")
    strings("Some error occurred when reading from the cache player response")
    opcodeSequence(Opcode.INVOKE_VIRTUAL, Opcode.MOVE_RESULT_OBJECT)
    callsMethod { isObjectToObjectCall() }
}


internal val ResolveCommandFingerprint = method("ResolveCommandFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike("L", "Ljava/util/Map;")
    stringsStartingWith("Unknown command not resolved")
    custom {
        instructions.any {
            it.stringValue == "Unknown command not resolved" || // 20.x
                    it.stringValue == "Unknown command not resolved %s" // 21.x
        }
    }
}


internal val UpdateOfflineVideoPolicyFingerprint = methods("UpdateOfflineVideoPolicyFingerprint") {
    returns("V")
    paramsLike(
        "L",
        "J", // Time of the refresh.
        "L", // Offline state.
        "L" // Video policy.
    )
    stringsStartingWith("[Offline] UpdateVideoPolicy failed for video ")
    custom {
        instructions.any {
            it.stringValue == "[Offline] UpdateVideoPolicy failed for video " || // 20.x
                    it.stringValue == "[Offline] UpdateVideoPolicy failed for video %s" // 21.x
        }
    }
}


internal fun playerResponseModelFromBytesFingerprint(playerResponseModel: String) = method("playerResponseModelFromBytesFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    returns(playerResponseModel)
    params("[B", "J")
    calls { params("[B", "Lcom/google/protobuf/MessageLite;"); returns("Lcom/google/protobuf/MessageLite;") }
    // Player response. YT Music 9.45+ has another method with these parameters,
    // which parses with a fallback and casts another object much later.
    custom {
        val insns = instructions
        insns.indices.any { index ->
            insns[index].methodRef?.let { reference ->
                reference.parameterTypes == listOf("[B", "Lcom/google/protobuf/MessageLite;") &&
                        reference.returnType == "Lcom/google/protobuf/MessageLite;"
            } == true && insns.drop(index + 1).take(3).any { it.opcode == Opcode.CHECK_CAST }
        }
    }
}

internal fun playerResponseModelFromBytesFingerprintMatch1(playerResponseModel: String) =
    playerResponseModelFromBytesFingerprint(playerResponseModel).point {
        invoke { params("[B", "Lcom/google/protobuf/MessageLite;"); returns("Lcom/google/protobuf/MessageLite;") }
        then(within = 3) { opcode(Opcode.CHECK_CAST) }
    }

internal fun playerResponseGetterFingerprint(playerResponseModelClass: String, playerResponse: String) =
    method("playerResponseGetterFingerprint") {
        inClass(klass(playerResponseModelClass))
        exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
        returns(playerResponse)
        params()
    }
