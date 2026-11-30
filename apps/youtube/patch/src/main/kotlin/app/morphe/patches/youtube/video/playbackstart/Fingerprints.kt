package app.morphe.patches.youtube.video.playbackstart

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.method
import app.reseam.patch.point

const val PLAYBACK_START_DESCRIPTOR_CLASS_DESCRIPTOR =
    "Lcom/google/android/libraries/youtube/player/model/PlaybackStartDescriptor;"

/**
 * Purpose of this method is not clear, and it's only used to identify
 * the obfuscated name of the videoId() method in PlaybackStartDescriptor.
 */
internal val playbackStartFeatureFlagFingerprint = method("playbackStartFeatureFlagFingerprint") {
    returns("Z")
    params(PLAYBACK_START_DESCRIPTOR_CLASS_DESCRIPTOR)
    literals(45380134L)
}

internal val shortsPlaybackStartIntentFingerprint = method("shortsPlaybackStartIntentFingerprint") {
    exactFlags(AccessFlags.PROTECTED or AccessFlags.FINAL)
    returns("V")
    params(
        "Lcom/google/android/libraries/youtube/player/model/PlaybackStartDescriptor;",
        "Ljava/util/Map;",
        "J",
        "Ljava/lang/String;"
    )
    stringsContaining(
        // None of these strings are unique.
        "com.google.android.apps.youtube.app.endpoint.flags",
        "ReelWatchFragmentArgs",
        "reels_fragment_descriptor"
    )
}

// Pre 19.25
internal val shortsPlaybackStartIntentLegacyFingerprint = method("shortsPlaybackStartIntentLegacyFingerprint") {
    returns("V")
    paramsLike(
        "L",
        "Ljava/util/Map;",
        "J",
        "Ljava/lang/String;",
        "Z",
        "Ljava/util/Map;"
    )
    stringsContaining(
        // None of these strings are unique.
        "com.google.android.apps.youtube.app.endpoint.flags",
        "ReelWatchFragmentArgs",
        "reels_fragment_descriptor"
    )
}

internal val PlaybackStartDescriptorToStringFingerprint = method("PlaybackStartDescriptorToStringFingerprint") {
    name("toString")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Ljava/lang/String;")
    calls { owner("Ljava/util/Locale;"); name("getDefault"); params(); returns("Ljava/util/Locale;") }
    calls { returns("Ljava/lang/String;"); params() }
    stringsStartingWith("PlaybackStartDescriptor:")
}

internal val PlaybackStartDescriptorToStringFingerprintMatch1 = PlaybackStartDescriptorToStringFingerprint.point {
    invoke { owner("Ljava/util/Locale;"); name("getDefault"); params(); returns("Ljava/util/Locale;") }
    then(within = ANYWHERE) { invoke { returns("Ljava/lang/String;"); params() } }
}

internal val ModernShortsPlaybackStartIntentFingerprint = method("ModernShortsPlaybackStartIntentFingerprint") {
    exactFlags(AccessFlags.PROTECTED or AccessFlags.FINAL)
    returns("V")
    paramsLike("L", "Ljava/util/Map;", "J", "Ljava/lang/String;")
    strings(
        "com.google.android.apps.youtube.app.endpoint.flags",
        "ReelWatchFragmentArgs",
        "reels_fragment_descriptor",
    )
}
