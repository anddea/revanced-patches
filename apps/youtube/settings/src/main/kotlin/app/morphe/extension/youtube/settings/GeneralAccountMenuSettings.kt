package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object GeneralAccountMenuSettings : SettingsGroup(YouTubeSettingsStrings) {
    val hideAccountMenu by
        toggle(
            default = false,
            key = "revanced_hide_account_menu",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideAccountMenuFilterType by
        toggle(
            default = false,
            key = "revanced_hide_account_menu_filter_type",
        )
    val hideAccountMenuFilterStrings by
        text(
            default = "",
            multiline = true,
            key = "revanced_hide_account_menu_filter_strings",
            showValue = false,
        )
    val hideHandle by toggle(default = true, key = "revanced_hide_handle")
}
