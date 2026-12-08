/* Compatibility adaptations from lavinhoque33; modified for Reseam, 2026-12-03. */

package app.morphe.patches.youtube.shorts.components

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.youtube.utils.navigation.YOUTUBE_MAIN_ACTIVITY_CLASS_TYPE
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.descriptor
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.types.MethodRef

internal val ReelEnumConstructorFingerprint = method("ReelEnumConstructorFingerprint") {
    exactFlags(AccessFlags.STATIC or AccessFlags.CONSTRUCTOR)
    strings(
        "REEL_LOOP_BEHAVIOR_UNKNOWN",
        "REEL_LOOP_BEHAVIOR_SINGLE_PLAY",
        "REEL_LOOP_BEHAVIOR_REPEAT",
        "REEL_LOOP_BEHAVIOR_END_SCREEN",
    )
    opcode(Opcode.RETURN_VOID)
}

internal val ReelEnumConstructorFingerprintMatch4 = ReelEnumConstructorFingerprint.point {
    string("REEL_LOOP_BEHAVIOR_UNKNOWN")
    then(within = ANYWHERE) { string("REEL_LOOP_BEHAVIOR_SINGLE_PLAY") }
    then(within = ANYWHERE) { string("REEL_LOOP_BEHAVIOR_REPEAT") }
    then(within = ANYWHERE) { string("REEL_LOOP_BEHAVIOR_END_SCREEN") }
    then(within = ANYWHERE) { opcode(Opcode.RETURN_VOID) }
}

private val ReelPlaybackRepeatParentFingerprint = klass("ReelPlaybackRepeatParentFingerprint") {
    strings("r_tr")
    custom {
        methods.any { method ->
            method.returnType == "V" &&
                    method.indexOfFirstString("r_tr") != null &&
                    method.instructions.any { it.methodRef?.descriptor == "Lj$/time/Instant;->toEpochMilli()J" }
        }
    }
}

internal val ReelPlaybackRepeatFingerprint = method("ReelPlaybackRepeatFingerprint") {
    inClass(ReelPlaybackRepeatParentFingerprint)
    returns("V")
    paramsLike("L")
    calls { returns(ReelEnumConstructorFingerprint.owner) }
    custom {
        instructions.any {
            val call = it.methodRef?.descriptor
            call == "Lcom/google/common/util/concurrent/ListenableFuture;->isDone()Z" ||
                    call == "Lj$/util/Optional;->ofNullable(Ljava/lang/Object;)Lj$/util/Optional;" // 21.17+
        }
    }
}

private fun MethodRef.isUserActionInit() =
    name == "<init>" &&
            parameterTypes.size in 3..4 &&
            parameterTypes[0] == "I" &&
            parameterTypes[1].startsWith("L") &&
            parameterTypes[2].startsWith("L") &&
            (parameterTypes.size == 3 || parameterTypes[3] == "Z")

internal val ReelPlaybackFingerprint = method("ReelPlaybackFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("J")
    accesses { owner("Ljava/util/concurrent/TimeUnit;"); name("MILLISECONDS") }
    custom {
        instructions.any { it.methodRef?.isUserActionInit() == true } &&
                instructions.any {
                    it.opcode == Opcode.INVOKE_VIRTUAL && it.methodRef?.let { call ->
                        call.parameterTypes.size == 1 &&
                                call.parameterTypes[0].startsWith("L") &&
                                call.returnType == "I"
                    } == true
                }
    }
}

internal val ReelPlaybackFingerprintMatch2 = ReelPlaybackFingerprint.point {
    field { owner("Ljava/util/concurrent/TimeUnit;"); name("MILLISECONDS") }
    then(within = 16) { where { methodRef?.isUserActionInit() == true } }
    then(within = 6) {
        opcode(Opcode.INVOKE_VIRTUAL)
        where {
            methodRef?.let { call ->
                call.parameterTypes.size == 1 &&
                        call.parameterTypes[0].startsWith("L") &&
                        call.returnType == "I"
            } == true
        }
    }
}

internal val ReelPlaybackFingerprintMatch1 = ReelPlaybackFingerprintMatch2.previous {
    where { methodRef?.isUserActionInit() == true }
}

internal val YouTubeActivityOnCreateFingerprint = method("YouTubeActivityOnCreateFingerprint") {
    inClass(klass(YOUTUBE_MAIN_ACTIVITY_CLASS_TYPE))
    name("onCreate")
    returns("V")
    params("Landroid/os/Bundle;")
}
