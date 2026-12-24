/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3899
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.music.utils.gms

import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.typeMatches
import app.reseam.patch.classTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.types.Instruction
import app.reseam.patch.types.MethodRef

/**
 * MusicActivity listener for account state changes. If the account cannot cast to audio only
 * devices (first call) and the current cast session is on one, then the session is disconnected.
 */
internal val AudioCastAccountStateChangedFingerprint = method("AudioCastAccountStateChangedFingerprint") {
    inClass(klass("Lcom/google/android/apps/youtube/music/activities/MusicActivity;"))
    returns("V")
    paramsLike("L")
    opcodeSequence(Opcode.INVOKE_VIRTUAL, Opcode.MOVE_RESULT, Opcode.IF_NEZ)
    opcodeSequence(Opcode.INVOKE_INTERFACE, Opcode.MOVE_RESULT, Opcode.IF_EQZ, Opcode.INVOKE_INTERFACE)
    calls { params(); returns("Z") }
    calls { params(); returns("V") }
    custom {
        val accountCheck = instructions.indices.firstOrNull { i ->
            instructions.isCallSequence(i, Opcode.INVOKE_VIRTUAL, "Z", Opcode.MOVE_RESULT, Opcode.IF_NEZ)
        } ?: return@custom false
        (accountCheck + 3 until instructions.size).any { i ->
            instructions.isCallSequence(i, Opcode.INVOKE_INTERFACE, "Z", Opcode.MOVE_RESULT, Opcode.IF_EQZ) &&
                    instructions.getOrNull(i + 3)?.isNoArgCall(Opcode.INVOKE_INTERFACE, "V") == true
        }
    }
}

private fun Instruction.isNoArgCall(opcode: Opcode, returnType: String) =
    this.opcode == opcode && methodRef?.let { it.parameterTypes.isEmpty() && it.returnType == returnType } == true

private fun List<Instruction>.isCallSequence(index: Int, call: Opcode, returnType: String, vararg next: Opcode) =
    getOrNull(index)?.isNoArgCall(call, returnType) == true &&
            next.withIndex().all { (offset, opcode) -> getOrNull(index + 1 + offset)?.opcode == opcode }

internal val AudioCastAccountStateChangedFingerprintMatch0 = AudioCastAccountStateChangedFingerprint.point {
    invoke(Opcode.INVOKE_VIRTUAL) { params(); returns("Z") }
    then { opcode(Opcode.MOVE_RESULT) }
    then { opcode(Opcode.IF_NEZ) }
}.previous { opcode(Opcode.MOVE_RESULT) }.previous { invoke(Opcode.INVOKE_VIRTUAL) { params(); returns("Z") } }

private const val LISTENABLE_FUTURE = "Lcom/google/common/util/concurrent/ListenableFuture;"

private fun MethodRef.isFuturesTransform() =
    returnType == LISTENABLE_FUTURE &&
            parameterTypes.size == 3 &&
            parameterTypes.zip(listOf(LISTENABLE_FUTURE, "L", "Ljava/util/concurrent/Executor;"))
                .all { (actual, declared) -> typeMatches(actual, declared) }

/**
 * Device files search, which queries the Play Services app search index and returns the
 * content uris of the matching songs, albums or artists.
 */
internal val DeviceFilesSearchFingerprint = method("DeviceFilesSearchFingerprint") {
    returns(LISTENABLE_FUTURE)
    params("Ljava/lang/String;", "[Ljava/lang/String;")
    strings("thing_proto")
    // The search executor. Its type is Object in app versions that merge this class with others.
    opcode(Opcode.IGET_OBJECT)
    custom { instructions.any { it.opcode == Opcode.IGET_OBJECT && it.fieldRef?.definingClass == owner } }
    // Futures.transform(), that turns the index results into content uris on the executor.
    opcodeSequence(Opcode.IGET_OBJECT, Opcode.INVOKE_STATIC)
    callsMethod { isFuturesTransform() }
}

internal val DeviceFilesSearchFingerprintMatch1 = DeviceFilesSearchFingerprint.point {
    string("thing_proto")
}.next {
    opcode(Opcode.IGET_OBJECT)
    field { owner(DeviceFilesSearchFingerprint.owner) }
    then {
        opcode(Opcode.INVOKE_STATIC)
        where { methodRef?.isFuturesTransform() == true }
    }
}.previous {
    opcode(Opcode.IGET_OBJECT)
    field { owner(DeviceFilesSearchFingerprint.owner) }
}

/**
 * Guava Futures.getDone().
 */
internal val FuturesGetDoneFingerprint = method("FuturesGetDoneFingerprint") {
    returns("Ljava/lang/Object;")
    params("Ljava/util/concurrent/Future;")
    strings("Future was expected to be done: %s")
}

/**
 * Guava Futures.submit(Callable, Executor).
 */
internal val FuturesSubmitFingerprint = method("FuturesSubmitFingerprint") {
    inClass(classTarget("FuturesGetDoneFingerprint class") { FuturesGetDoneFingerprint.method.classDef })
    returns(LISTENABLE_FUTURE)
    params("Ljava/util/concurrent/Callable;", "Ljava/util/concurrent/Executor;")
    // Old Guava builds use a task factory, newer ones a constructor.
    // The enclosing Futures class and exact signature disambiguate both from extension Guava.
    calls { owner("Ljava/util/concurrent/Executor;"); name("execute") }
}
