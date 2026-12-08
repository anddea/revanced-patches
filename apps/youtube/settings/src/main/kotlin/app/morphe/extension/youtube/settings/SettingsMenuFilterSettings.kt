package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.action
import app.reseam.patch.settings.text

object SettingsMenuFilterSettings : SettingsGroup(YouTubeSettingsStrings) {
    val settingsMenuFilterStrings by text(default = "", key = "revanced_settings_menu_filter_strings")
    val settingsMenuFilterDiscovered by
        text(default = "", key = "revanced_settings_menu_filter_discovered")
    val settingsMenuFilter by action(key = "revanced_settings_menu_filter")
}
