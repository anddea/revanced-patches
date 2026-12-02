package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.toggle

object PlayerHapticFeedbackSettings : SettingsGroup(YouTubeSettingsStrings) {
    val disableHapticFeedbackChapters by
        toggle(
            default = false,
            key = "revanced_disable_haptic_feedback_chapters",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val disableHapticFeedbackPreciseSeeking by
        toggle(
            default = false,
            key = "revanced_disable_haptic_feedback_precise_seeking",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val disableHapticFeedbackTapAndHold by
        toggle(
            default = false,
            key = "revanced_disable_haptic_feedback_tap_and_hold",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val disableHapticFeedbackSeekUndo by
        toggle(
            default = false,
            key = "revanced_disable_haptic_feedback_seek_undo",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val disableHapticFeedbackZoom by
        toggle(
            default = false,
            key = "revanced_disable_haptic_feedback_zoom",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
}
