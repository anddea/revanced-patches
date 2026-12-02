package app.morphe.patches.youtube.utils.fix.shortsplayback

import app.reseam.patch.methods

internal const val SHORTS_PLAYBACK_PRIMARY_FEATURE_FLAG = 45387052L

internal val shortsPlaybackPrimaryFingerprint = methods("shortsPlaybackPrimaryFingerprint") {
    returns("Z")
    literals(SHORTS_PLAYBACK_PRIMARY_FEATURE_FLAG)
}

internal const val SHORTS_PLAYBACK_SECONDARY_FEATURE_FLAG = 45378771L

internal val shortsPlaybackSecondaryFingerprint = methods("shortsPlaybackSecondaryFingerprint") {
    literals(SHORTS_PLAYBACK_SECONDARY_FEATURE_FLAG)
    custom { returnType.startsWith("L") }
}
