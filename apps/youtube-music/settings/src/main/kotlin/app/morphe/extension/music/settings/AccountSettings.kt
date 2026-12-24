package app.morphe.extension.music.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object AccountSettings : SettingsGroup(MusicSettingsStrings) {
    val hideAccountMenu by
        toggle(
            default = false,
            key = "revanced_hide_account_menu",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideAccountMenuFilterStrings by
        text(default = "", multiline = true, key = "revanced_hide_account_menu_filter_strings")
    val hideAccountMenuEmptyComponent by
        toggle(
            default = false,
            key = "revanced_hide_account_menu_empty_component",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideHandle by toggle(default = true, key = "revanced_hide_handle")
    val hideTermsContainer by
        toggle(
            default = false,
            key = "revanced_hide_terms_container",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
}
