package app.morphe.patches.youtube.layout.livering

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.youtube.utils.navigation.YOUTUBE_MAIN_ACTIVITY_CLASS_TYPE
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point

internal val clientSettingEndpointFingerprint = method("clientSettingEndpointFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("L", "Ljava/util/Map;")
    callsMethod { parameterTypes.isEmpty() && returnType.startsWith("L") }
    strings(
        "PLAYBACK_START_DESCRIPTOR_MUTATOR",
        "force_fullscreen",
        "VideoPresenterConstants.VIDEO_THUMBNAIL_BITMAP_KEY"
    )
}

// The built playback start descriptor, found from the mutator that receives it: two patches add code
// right after it, so its position relative to the string does not survive the first of them.
internal val clientSettingEndpointFingerprintMatch1 = clientSettingEndpointFingerprint.point {
    string("PLAYBACK_START_DESCRIPTOR_MUTATOR")
}.next { invokeInterface { paramCount(1); returns("V") } }.writer(1)

internal val YouTubeActivityOnCreateFingerprint = method("YouTubeActivityOnCreateFingerprint") {
    inClass(klass(YOUTUBE_MAIN_ACTIVITY_CLASS_TYPE))
    name("onCreate")
    returns("V")
    params("Landroid/os/Bundle;")
}

// 21.20+
internal val ShortsPlaybackIntentFingerprint = method("ShortsPlaybackIntentFingerprint") {
    exactFlags(AccessFlags.PROTECTED or AccessFlags.FINAL)
    returns("V")
    paramsLike(
        "L",
        "Ljava/util/Map;",
        "J",
        "Ljava/lang/String;"
    )
    // None of these strings are unique.
    strings(
        "PLAYBACK_START_DESCRIPTOR_MUTATOR",
        "com.google.android.apps.youtube.app.endpoint.flags",
        "com.google.android.libraries.youtube.rendering.elements.sender_view"
    )
}

// 21.19 and lower
internal val ShortsPlaybackIntentFingerprintLegacy = method("ShortsPlaybackIntentFingerprintLegacy") {
    exactFlags(AccessFlags.PROTECTED or AccessFlags.FINAL)
    returns("V")
    paramsLike(
        "L",
        "Ljava/util/Map;",
        "J",
        "Ljava/lang/String;"
    )
    // None of these strings are unique.
    strings(
        "com.google.android.apps.youtube.app.endpoint.flags",
        "ReelWatchFragmentArgs",
        "reels_fragment_descriptor"
    )
}
