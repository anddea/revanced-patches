package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.toggle

object PlayerChannelBarSettings : SettingsGroup(YouTubeSettingsStrings) {
    val hideJoinButton by
        toggle(
            default = true,
            key = "revanced_hide_join_button",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideStartTrialButton by
        toggle(
            default = true,
            key = "revanced_hide_start_trial_button",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
}
