package app.morphe.patches.youtube.utils.fix.bottomui

import app.morphe.patches.shared.overrideFeatureFlag
import app.reseam.patch.patch

val cfBottomUIPatch = patch {

    execute {
        /**
         * This issue only affects some versions of YouTube.
         * Therefore, this patch only applies to versions that can resolve this fingerprint.
         */
        mapOf(
            fullscreenButtonPositionFingerprint to FULLSCREEN_BUTTON_POSITION_FEATURE_FLAG,
            fullscreenButtonViewStubFingerprint to FULLSCREEN_BUTTON_VIEW_STUB_FEATURE_FLAG,
            playerBottomControlsExploderFeatureFlagFingerprint to PLAYER_BOTTOM_CONTROLS_EXPLODER_FEATURE_FLAG,
        ).forEach { (fingerprint, literalValue) ->
            if (fingerprint.all.isNotEmpty()) {
                overrideFeatureFlag(fingerprint, literalValue) { bool(false) }
            }
        }
    }
}
