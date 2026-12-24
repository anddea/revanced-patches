/* Compatibility adaptations from lavinhoque33; modified for Reseam, 2026-12-03. */

package app.morphe.patches.youtube.video.videoid

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.returnsLike
import app.morphe.patches.youtube.utils.PLAYER_RESPONSE_MODEL_CLASS_DESCRIPTOR
import app.morphe.patches.youtube.utils.playservice.is_21_04_or_greater
import app.reseam.patch.points
import app.reseam.patch.PointTarget
import app.morphe.patches.youtube.utils.playservice.is_21_45_or_greater
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.descriptor
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.method
import app.reseam.patch.methodTarget
import app.reseam.patch.methods
import app.reseam.patch.point

private const val MAP_PUT = "Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"

internal val LegacyVideoIdFingerprint = method("LegacyVideoIdFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike("L")
    opcode(Opcode.INVOKE_INTERFACE, Opcode.MOVE_RESULT_OBJECT)
    calls { owner("Ljava/util/Map;"); name("put"); params("Ljava/lang/Object;", "Ljava/lang/Object;"); returns("Ljava/lang/Object;") }
    calls { owner(PLAYER_RESPONSE_MODEL_CLASS_DESCRIPTOR); params(); returns("Ljava/lang/String;") }
    custom {
        classDef.fields.any {
            it.fieldType == "Lcom/google/android/libraries/youtube/player/subtitles/model/SubtitleTrack;"
        } &&
                instructions.size >= 25 &&
                instructions[instructions.size - 2].methodRef?.descriptor == MAP_PUT &&
                instructions.any {
                    val methodReference = it.methodRef
                    it.opcode == Opcode.INVOKE_INTERFACE &&
                            methodReference?.returnType == "Ljava/lang/String;" &&
                            methodReference.parameterTypes.isEmpty() &&
                            methodReference.definingClass == PLAYER_RESPONSE_MODEL_CLASS_DESCRIPTOR
                }
    }
}

private val VideoIdParentFingerprint = method("VideoIdParentFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returnsLike("[L")
    paramsLike("L")
    literals(524288L)
}

private val videoIdParentClass = classTarget("VideoIdParentFingerprint class") {
    VideoIdParentFingerprint.method.classDef
}

internal val VideoIdFingerprint = methods("VideoIdFingerprint") {
    inClass(videoIdParentClass)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike("L")
    calls { returns("Ljava/lang/String;") }
    calls { owner("Ljava/util/Map;"); name("put"); params("Ljava/lang/Object;", "Ljava/lang/Object;"); returns("Ljava/lang/Object;") }
    opcode(Opcode.MOVE_RESULT_OBJECT, Opcode.RETURN_VOID)
    custom {
        instructions.any {
            it.opcode == Opcode.INVOKE_INTERFACE && it.methodRef?.returnType == "Ljava/lang/String;"
        }
    }
}

internal val LegacyVideoIdFingerprintMatch1 = LegacyVideoIdFingerprint.point {
    invoke(Opcode.INVOKE_INTERFACE) {
        owner(PLAYER_RESPONSE_MODEL_CLASS_DESCRIPTOR)
        params()
        returns("Ljava/lang/String;")
    }
}.next { opcode(Opcode.MOVE_RESULT_OBJECT) }

internal val VideoIdFingerprintMatch1 = VideoIdFingerprint.single().point {
    invokeInterface { owner("Ljava/util/Map;"); name("put") }
}.writer(1)

/**
 * YouTube 21.39 moved the `Map.put(videoId, …)` into a helper of the same class
 * (`q(Ljava/lang/String;L…;)V`), so the video id is now followed by one more
 * interface call and the call to that helper.
 *
 * Added by lavinhoque33 (2026-10-04) for experimental YouTube 21.39 support.
 */
internal val VideoIdHelperPutFingerprint = method("VideoIdHelperPutFingerprint") {
    inClass(videoIdParentClass)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike("L")
    calls { params(); returns("Ljava/lang/String;") }
    calls { owner(videoIdParentClass.descriptor); returns("V"); paramCount(2); hasParam("Ljava/lang/String;") }
}

internal val VideoIdHelperPutFingerprintMatch1 = VideoIdHelperPutFingerprint.point {
    invokeVirtual { owner(VideoIdHelperPutFingerprint.owner); returns("V"); hasParam("Ljava/lang/String;") }
}.writer(1)

/** Where the video id the main video id hook reads is produced; data flow keeps it stable when hooks are inserted. */
internal val videoIdRead: PointTarget
    get() = when {
        !is_21_04_or_greater -> LegacyVideoIdFingerprintMatch1
        VideoIdFingerprint.all.isNotEmpty() -> VideoIdFingerprintMatch1
        else -> VideoIdHelperPutFingerprintMatch1
    }

/** The player response's video id getter, shared by the main and the background play path. */
private val videoIdGetter = methodTarget("videoIdGetter") {
    videoIdRead.previous { invokeInterface { params(); returns("Ljava/lang/String;") } }.callee().method
}

/** Holds the background player's video id; its id setter reads it through [videoIdGetter]. */
private val videoIdBackgroundPlayClass = classTarget("VideoIdBackgroundPlay class") {
    method("VideoIdBackgroundPlayGetterCaller") {
        calls(videoIdGetter)
        exactFlags(AccessFlags.DECLARED_SYNCHRONIZED or AccessFlags.FINAL or AccessFlags.PUBLIC)
        returns("V")
        paramsLike("L")
        opcodeSequence(Opcode.MOVE_RESULT_OBJECT, Opcode.IPUT_OBJECT, Opcode.MONITOR_EXIT, Opcode.RETURN_VOID)
    }.method.classDef
}

// The class has several id setters; the hook goes on the first that reads a String, stores it and returns on two paths.
internal val VideoIdBackgroundPlayFingerprint = methodTarget("VideoIdBackgroundPlayFingerprint") {
    if (is_21_45_or_greater) return@methodTarget ModernVideoIdBackgroundPlayFingerprint.method
    methods("VideoIdBackgroundPlay candidates") {
        inClass(videoIdBackgroundPlayClass)
        exactFlags(AccessFlags.DECLARED_SYNCHRONIZED or AccessFlags.FINAL or AccessFlags.PUBLIC)
        returns("V")
        paramsLike("L")
        calls { returns("Ljava/lang/String;") }
        firstInAppOrder()
    }.points {
        invoke { returns("Ljava/lang/String;") }
        then(within = ANYWHERE) { opcode(Opcode.MOVE_RESULT_OBJECT) }
        then(within = ANYWHERE) { opcode(Opcode.IPUT_OBJECT) }
        then(within = ANYWHERE) { opcode(Opcode.MONITOR_EXIT) }
        then(within = ANYWHERE) { opcode(Opcode.RETURN_VOID) }
        then(within = ANYWHERE) { opcode(Opcode.MONITOR_EXIT) }
        then(within = ANYWHERE) { opcode(Opcode.RETURN_VOID) }
    }.all.first().method.method
}

internal val VideoIdBackgroundPlayFingerprintMatch0 = VideoIdBackgroundPlayFingerprint.point { invoke { returns("Ljava/lang/String;") } }

// 21.45 merges the synchronized return paths. Match the native id store and monitor exit.
private val ModernVideoIdBackgroundPlayFingerprint = method("ModernVideoIdBackgroundPlayFingerprint") {
    exactFlags(AccessFlags.DECLARED_SYNCHRONIZED or AccessFlags.FINAL or AccessFlags.PUBLIC)
    returns("V"); paramsLike("L")
    custom {
        classDef.methods.size in 16..17 && instructions.windowed(3).any { (call, result, store) ->
            call.opcode == Opcode.INVOKE_INTERFACE && call.methodRef?.returnType == "Ljava/lang/String;" &&
                result.opcode == Opcode.MOVE_RESULT_OBJECT && store.opcode == Opcode.IPUT_OBJECT &&
                store.fieldRef?.fieldType == "Ljava/lang/String;"
        }
    }
    calls { params(); returns("Ljava/lang/String;") }
    opcodeSequence(Opcode.MOVE_RESULT_OBJECT, Opcode.IPUT_OBJECT)
    opcode(Opcode.MONITOR_EXIT, Opcode.RETURN_VOID)
}
