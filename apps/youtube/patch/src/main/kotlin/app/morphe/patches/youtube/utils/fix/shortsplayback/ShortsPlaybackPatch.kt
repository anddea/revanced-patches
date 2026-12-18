package app.morphe.patches.youtube.utils.fix.shortsplayback

import app.morphe.patches.shared.overrideFeatureFlag
import app.reseam.patch.patch

val shortsPlaybackPatch = patch {

    execute {
        /**
         * This issue only affects some versions of YouTube.
         * Therefore, this patch only applies to versions that can resolve this fingerprint.
         *
         * RVX applies default video quality to Shorts as well, so this patch is required.
         */
        mapOf(
            shortsPlaybackPrimaryFingerprint to SHORTS_PLAYBACK_PRIMARY_FEATURE_FLAG,
            shortsPlaybackSecondaryFingerprint to SHORTS_PLAYBACK_SECONDARY_FEATURE_FLAG
        ).forEach { (fingerprint, literal) ->
            overrideFeatureFlag(fingerprint, literal) { bool(false) }
        }
    }
}
