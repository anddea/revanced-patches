/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.utils.fix.mediasession

import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.method
import app.reseam.patch.methods

internal const val MEDIA_SESSION_OWNER_FEATURE_FLAG = 45857115L

/**
 * 21.42+
 *
 * A/B flag: a player stops the media session only if the session was started by that player.
 */
internal val MediaSessionOwnerFeatureFlagFingerprint = method("MediaSessionOwnerFeatureFlagFingerprint") {
    returns("Z")
    params()
    literals(MEDIA_SESSION_OWNER_FEATURE_FLAG)
}

/**
 * Starts the media session shared by all players.
 */
internal val MediaSessionStartFingerprint = method("MediaSessionStartFingerprint") {
    returns("V")
    params()
    strings("MediaSession setActive(true)")
}

/**
 * Stops the media session shared by all players (the parameter is true if the playback is destroyed).
 */
internal val MediaSessionStopFingerprint = method("MediaSessionStopFingerprint") {
    returns("V")
    params("Z")
    strings("MediaSession setActive(false)")
}

/**
 * Stops the background playback: removes the media notification and stops the background player service.
 */
internal val BackgroundPlaybackStopFingerprint = method("BackgroundPlaybackStopFingerprint") {
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params()
    // 21.04+ starts with "%s: ".
    stringsContaining("About to stop background service while in a pending state.")
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}

/**
 * Method of the player that starts the media session.
 */
internal fun playerMediaSessionStartFingerprint(sessionClass: String, startMethodName: String) =
    method("playerMediaSessionStartFingerprint") {
        returns("V")
        params()
        calls {
            owner(sessionClass)
            name(startMethodName)
            params()
            returns("V")
        }
    }

/**
 * Every method that calls a method of the media session or of the background playback.
 */
internal fun methodCallFingerprint(
    definingClass: String,
    methodName: String,
    parameters: List<String>
) = methods("methodCallFingerprint") {
    calls {
        owner(definingClass)
        name(methodName)
        params(*parameters.toTypedArray())
        returns("V")
    }
}
