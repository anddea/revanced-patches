package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object FeedFlyoutMenuSettings : SettingsGroup(YouTubeSettingsStrings) {
    val hideFeedFlyoutMenu by
        toggle(
            default = false,
            key = "revanced_hide_feed_flyout_menu",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideFeedFlyoutMenuFilterType by
        toggle(
            default = false,
            key = "revanced_hide_feed_flyout_menu_filter_type",
        )
    val hideFeedFlyoutMenuFilterStrings by
        text(
            default = "",
            multiline = true,
            key = "revanced_hide_feed_flyout_menu_filter_strings",
            showValue = false,
        )
}
