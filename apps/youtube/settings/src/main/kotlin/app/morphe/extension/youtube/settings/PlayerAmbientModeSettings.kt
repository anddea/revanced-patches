package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Slider
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.number
import app.reseam.patch.settings.toggle

object PlayerAmbientModeSettings : SettingsGroup(YouTubeSettingsStrings) {
    val enhancedAmbientMode by toggle(default = false, key = "revanced_enhanced_ambient_mode")
    val enhancedAmbientModeStrength by
        number(
            default = 100.0,
            key = "revanced_enhanced_ambient_mode_strength",
            slider = Slider(10.0, 100.0, 5.0, "%", dialog = true),
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val enhancedAmbientModeSmoothing by
        number(
            default = 0.0,
            key = "revanced_enhanced_ambient_mode_smoothing",
            slider = Slider(0.0, 30.0, 1.0, "s", scale = 0.1, dialog = true),
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val enhancedAmbientModeBlur by
        number(
            default = 0.0,
            key = "revanced_enhanced_ambient_mode_blur",
            slider = Slider(0.0, 100.0, 5.0, "%", dialog = true),
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val enhancedAmbientModeReadableText by
        toggle(
            default = false,
            key = "revanced_enhanced_ambient_mode_readable_text",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val enhancedAmbientModeDimWhileScrolling by
        toggle(
            default = true,
            key = "revanced_enhanced_ambient_mode_dim_while_scrolling",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val enhancedAmbientModeDimDuration by
        number(
            default = 3.0,
            key = "revanced_enhanced_ambient_mode_dim_duration",
            slider = Slider(0.0, 10.0, 1.0, "s", dialog = true),
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val disableAmbientMode by toggle(default = false, key = "revanced_disable_ambient_mode")
    val bypassAmbientModeRestrictions by
        toggle(
            default = false,
            key = "revanced_bypass_ambient_mode_restrictions",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val disableAmbientModeInFullscreen by
        toggle(default = false, key = "revanced_disable_ambient_mode_in_fullscreen")
}
