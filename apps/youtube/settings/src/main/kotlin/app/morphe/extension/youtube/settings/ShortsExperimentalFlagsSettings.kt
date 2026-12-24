package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Slider
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.number
import app.reseam.patch.settings.toggle

object ShortsExperimentalFlagsSettings : SettingsGroup(YouTubeSettingsStrings) {
    val enableShortsTimeStamp by toggle(default = false, key = "revanced_enable_shorts_time_stamp")
    val enableShortsClearMode by toggle(default = false, key = "revanced_enable_shorts_clear_mode")
    val hideShortsNavigationBar by
        toggle(
            default = false,
            key = "revanced_hide_shorts_navigation_bar",
            icon = PreferenceIcons.icon("revanced_preference_screen_navigation_bar"),
        )
    val shortsNavigationBarHeightPercentage by
        number(
            default = 45.0,
            key = "revanced_shorts_navigation_bar_height_percentage",
            slider = Slider(0.0, 100.0, 1.0, "%"),
        )
    val hideShortsToolbar by
        toggle(
            default = false,
            key = "revanced_hide_shorts_toolbar",
            icon = PreferenceIcons.icon("revanced_preference_screen_toolbar"),
        )
    val replaceChannelHandle by
        toggle(
            default = false,
            key = "revanced_replace_channel_handle",
            icon = PreferenceIcons.icon("revanced_preference_screen_return_youtube_username"),
        )
    val restoreShortsOldPlayerLayout by
        toggle(default = false, key = "revanced_restore_shorts_old_player_layout")
}
