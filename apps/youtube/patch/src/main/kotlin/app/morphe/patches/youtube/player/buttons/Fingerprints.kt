package app.morphe.patches.youtube.player.buttons

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.returnsLike
import app.morphe.patches.youtube.utils.resourceid.cfFullscreenButton
import app.morphe.patches.youtube.utils.resourceid.fadeDurationFast
import app.morphe.patches.youtube.utils.resourceid.fullScreenButton
import app.morphe.patches.youtube.utils.resourceid.musicAppDeeplinkButtonView
import app.morphe.patches.youtube.utils.resourceid.playerCollapseButton
import app.morphe.patches.youtube.utils.resourceid.titleAnchor
import app.morphe.patches.youtube.utils.resourceid.youTubeControlsOverlaySubtitleButton
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point

internal val FullScreenButtonFingerprint = method("FullScreenButtonFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Landroid/view/View;")
    literals(fullScreenButton)
    custom {
        containsLiteral(fadeDurationFast) // YouTube 18.29.38 ~ YouTube 19.18.41
                || containsLiteral(cfFullscreenButton) // YouTube 19.19.39 ~
    }
}

internal const val LITHO_SUBTITLE_BUTTON_FEATURE_FLAG = 45421555L
internal const val CAST_BUTTON_PLAYER_FEATURE_FLAG = 45690091L
internal const val CAST_BUTTON_ACTION_FEATURE_FLAG = 45690090L

internal val MediaRouteButtonFingerprint = method("MediaRouteButtonFingerprint") {
    name("setVisibility")
    params("I")
    custom { owner.endsWith("/MediaRouteButton;") }
}

internal val CastButtonPlayerFeatureFlagFingerprint = method("CastButtonPlayerFeatureFlagFingerprint") {
    returns("Z")
    literals(CAST_BUTTON_PLAYER_FEATURE_FLAG)
}

internal val CastButtonPlayerFeatureFlagFingerprintMatch0 = CastButtonPlayerFeatureFlagFingerprint.point {
    literal(CAST_BUTTON_PLAYER_FEATURE_FLAG)
}

internal val CastButtonActionFeatureFlagFingerprint = method("CastButtonActionFeatureFlagFingerprint") {
    returns("Z")
    literals(CAST_BUTTON_ACTION_FEATURE_FLAG)
}

internal val CastButtonActionFeatureFlagFingerprintMatch0 = CastButtonActionFeatureFlagFingerprint.point {
    literal(CAST_BUTTON_ACTION_FEATURE_FLAG)
}

/**
 * Added in YouTube v18.31.40
 *
 * When this value is TRUE, litho subtitle button is used.
 * In this case, the empty area remains, so set this value to FALSE.
 */
internal val LithoSubtitleButtonConfigFingerprint = method("LithoSubtitleButtonConfigFingerprint") {
    literals(LITHO_SUBTITLE_BUTTON_FEATURE_FLAG)
}

internal val MusicAppDeeplinkButtonFingerprint = method("MusicAppDeeplinkButtonFingerprint") {
    inClass(MusicAppDeeplinkButtonParentFingerprint)
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Z", "Z")
}

private val musicAppDeeplinkButtonViewMethods = methods("musicAppDeeplinkButtonViewMethods") {
    returns("V")
    literals(musicAppDeeplinkButtonView)
}

// Only its class is used.
internal val MusicAppDeeplinkButtonParentFingerprint = classTarget("MusicAppDeeplinkButtonParentFingerprint") {
    musicAppDeeplinkButtonViewMethods.all.map { it.method.classDef }.distinctBy { it.descriptor }.single()
}

internal val PlayerControlsVisibilityModelFingerprint = method("PlayerControlsVisibilityModelFingerprint") {
    strings("Missing required properties:", "hasNext", "hasPrevious")
    opcode(Opcode.INVOKE_DIRECT_RANGE)
}

internal val TitleAnchorFingerprint = method("TitleAnchorFingerprint") {
    returns("V")
    literals(playerCollapseButton, titleAnchor)
}

/**
 * The parameters of the method have changed in YouTube v18.31.40.
 * Therefore, this fingerprint does not check the method's parameters.
 *
 * This fingerprint is compatible from YouTube v18.25.40 to YouTube v18.45.43
 */
internal val YoutubeControlsOverlaySubtitleButtonFingerprint = method("YoutubeControlsOverlaySubtitleButtonFingerprint") {
    returnsLike("L")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    literals(youTubeControlsOverlaySubtitleButton)
}
