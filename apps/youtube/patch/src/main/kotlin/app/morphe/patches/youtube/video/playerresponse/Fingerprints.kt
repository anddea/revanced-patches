package app.morphe.patches.youtube.video.playerresponse

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.returnsLike
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.method
import app.reseam.patch.methods

/**
 * For targets 20.46 and later.
 */
internal val PlayerParameterBuilder2046Fingerprint = method("PlayerParameterBuilder2046Fingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returnsLike("L")
    paramsLike(
        "Ljava/lang/String;", // VideoId.
        "[B",
        "Ljava/lang/String;", // Player parameters proto buffer.
        "Ljava/lang/String;", // PlaylistId.
        "I",
        "Z",
        "I",
        "L",
        "Ljava/util/Set;",
        "Ljava/lang/String;",
        "Ljava/lang/String;",
        "L",
        "Z", // Appears to indicate if the video id is being opened or is currently playing.
        "Z",
        "Z",
        "Lj$/time/Duration;",
    )
    hasParam("[B")
}

/**
 * For targets 20.26 and later.
 */
internal val PlayerParameterBuilder2026Fingerprint = method("PlayerParameterBuilder2026Fingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returnsLike("L")
    paramsLike(
        "Ljava/lang/String;", // VideoId.
        "[B",
        "Ljava/lang/String;", // Player parameters proto buffer.
        "Ljava/lang/String;", // PlaylistId.
        "I",
        "Z",
        "I",
        "L",
        "Ljava/util/Set;",
        "Ljava/lang/String;",
        "Ljava/lang/String;",
        "L",
        "Z", // Appears to indicate if the video id is being opened or is currently playing.
        "Z",
        "Z",
        "Lj$/time/Duration;",
    )
    strings("psps")
}

/**
 * For targets 20.10 through 20.25.
 */
internal val PlayerParameterBuilder2010Fingerprint = methods("PlayerParameterBuilder2010Fingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returnsLike("L")
    paramsLike(
        "Ljava/lang/String;", // VideoId.
        "[B",
        "Ljava/lang/String;", // Player parameters proto buffer.
        "Ljava/lang/String;", // PlaylistId.
        "I",
        "Z",
        "I",
        "L",
        "Ljava/util/Set;",
        "Ljava/lang/String;",
        "Ljava/lang/String;",
        "L",
        "Z", // Appears to indicate if the video id is being opened or is currently playing.
        "Z",
        "Z",
    )
    strings("psps")
}

/**
 * For targets 19.23 through 20.09.
 */
internal val PlayerParameterBuilder1923Fingerprint = methods("PlayerParameterBuilder1923Fingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returnsLike("L")
    paramsLike(
        "Ljava/lang/String;", // VideoId.
        "[B",
        "Ljava/lang/String;", // Player parameters proto buffer.
        "Ljava/lang/String;", // PlaylistId.
        "I",
        "I",
        "L",
        "Ljava/util/Set;",
        "Ljava/lang/String;",
        "Ljava/lang/String;",
        "L",
        "Z", // Appears to indicate if the video id is being opened or is currently playing.
        "Z",
        "Z",
        "Z",
    )
    strings("psps")
}

/**
 * For targets 19.22 and earlier.
 */
internal val PlayerParameterBuilderLegacyFingerprint = methods("PlayerParameterBuilderLegacyFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returnsLike("L")
    paramsLike(
        "Ljava/lang/String;", // VideoId.
        "[B",
        "Ljava/lang/String;", // Player parameters proto buffer.
        "Ljava/lang/String;", // PlaylistId.
        "I",
        "I",
        "Ljava/util/Set;",
        "Ljava/lang/String;",
        "Ljava/lang/String;",
        "L",
        "Z", // Appears to indicate if the video id is being opened or is currently playing.
        "Z",
        "Z",
    )
    hasParam("[B")
}

/**
 * Fallback for unexpected older targets that still use the "psps" marker.
 */
internal val PlayerParameterBuilderFallbackFingerprint = methods("PlayerParameterBuilderFallbackFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returnsLike("L")
    strings("psps")
    custom {
        parameterTypes.size >= 13 && parameterTypes.take(5) == listOf(
            "Ljava/lang/String;", // VideoId.
            "[B",
            "Ljava/lang/String;", // Player parameters proto buffer.
            "Ljava/lang/String;", // PlaylistId.
            "I",
        )
    }
}
