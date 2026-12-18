package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object MiscellaneousExperimentalFlagsSettings : SettingsGroup(YouTubeSettingsStrings) {
    val changeShareSheet by
        toggle(
            default = false,
            key = "revanced_change_share_sheet",
            icon = PreferenceIcons.icon("revanced_hide_shorts_share_button"),
        )
    val doubleBackToCloseTimeout by
        text(
            default = "2000",
            key = "revanced_double_back_to_close_timeout",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
}
