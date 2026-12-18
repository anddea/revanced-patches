package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.toggle

object PlayerMoreButtonsSettings : SettingsGroup(YouTubeSettingsStrings) {
    val unlockQueue by
        toggle(default = true, key = "revanced_unlock_queue", takesEffect = TakesEffect.IMMEDIATELY)
    val reloadVideo by
        toggle(
            default = false,
            key = "revanced_reload_video",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_reload_video"),
        )
}
