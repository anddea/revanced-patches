/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.shared.misc.media

import app.reseam.patch.method
import app.reseam.patch.point

val MediaSessionSetMetadataFingerprint = method("MediaSessionSetMetadataFingerprint") {
    calls {
        owner("Landroid/media/session/MediaSession;")
        name("setMetadata")
        params("Landroid/media/MediaMetadata;")
    }
}

val MediaSessionSetMetadataFingerprintMatch0 = MediaSessionSetMetadataFingerprint.point {
    invoke {
        owner("Landroid/media/session/MediaSession;")
        name("setMetadata")
        params("Landroid/media/MediaMetadata;")
    }
}

val MediaSessionSetPlaybackStateFingerprint = method("MediaSessionSetPlaybackStateFingerprint") {
    calls {
        owner("Landroid/media/session/MediaSession;")
        name("setPlaybackState")
        params("Landroid/media/session/PlaybackState;")
    }
}

val MediaSessionSetPlaybackStateFingerprintMatch0 = MediaSessionSetPlaybackStateFingerprint.point {
    invoke {
        owner("Landroid/media/session/MediaSession;")
        name("setPlaybackState")
        params("Landroid/media/session/PlaybackState;")
    }
}
