package app.morphe.patches.youtube.utils.fix.bottomui

import app.reseam.patch.methods

internal const val FULLSCREEN_BUTTON_POSITION_FEATURE_FLAG = 45627640L
internal const val FULLSCREEN_BUTTON_VIEW_STUB_FEATURE_FLAG = 45617294L
internal const val PLAYER_BOTTOM_CONTROLS_EXPLODER_FEATURE_FLAG = 45643739L

internal val fullscreenButtonPositionFingerprint = methods("fullscreenButtonPositionFingerprint") {
    returns("Z")
    literals(FULLSCREEN_BUTTON_POSITION_FEATURE_FLAG)
}

internal val fullscreenButtonViewStubFingerprint = methods("fullscreenButtonViewStubFingerprint") {
    returns("Z")
    literals(FULLSCREEN_BUTTON_VIEW_STUB_FEATURE_FLAG)
}

internal val playerBottomControlsExploderFeatureFlagFingerprint = methods("playerBottomControlsExploderFeatureFlagFingerprint") {
    returns("Z")
    literals(PLAYER_BOTTOM_CONTROLS_EXPLODER_FEATURE_FLAG)
}
