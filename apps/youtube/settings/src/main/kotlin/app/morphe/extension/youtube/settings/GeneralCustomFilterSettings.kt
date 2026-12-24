package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object GeneralCustomFilterSettings : SettingsGroup(YouTubeSettingsStrings) {
    val customFilter by
        toggle(
            default = false,
            key = "revanced_custom_filter",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val customFilterStrings by
        text(
            default = "",
            multiline = true,
            key = "revanced_custom_filter_strings",
            showValue = false,
        )
}
