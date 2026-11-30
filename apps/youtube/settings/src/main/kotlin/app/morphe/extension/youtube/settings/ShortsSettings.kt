package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.toggle

object ShortsSettings : SettingsGroup(YouTubeSettingsStrings) {
    val disableResumingShortsPlayer by
        toggle(
            default = true,
            key = "revanced_disable_resuming_shorts_player",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_disable_resuming_miniplayer"),
        )
    val disableShortsBackgroundPlayback by
        toggle(
            default = false,
            key = "revanced_disable_shorts_background_playback",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("offline_key"),
        )
    val hideShortsFloatingButton by
        toggle(
            default = true,
            key = "revanced_hide_shorts_floating_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_floating_button"),
        )
    val hideShortsShelf by
        toggle(
            default = false,
            key = "revanced_hide_shorts_shelf",
            icon = PreferenceIcons.icon("revanced_preference_screen_shorts"),
        )
    val hideShortsShelfChannel by
        toggle(
            default = false,
            key = "revanced_hide_shorts_shelf_channel",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("account_switcher_key"),
        )
    val hideShortsShelfHomeRelatedVideos by
        toggle(
            default = true,
            key = "revanced_hide_shorts_shelf_home_related_videos",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_navigation_home_button"),
        )
    val hideShortsShelfSearch by
        toggle(
            default = true,
            key = "revanced_hide_shorts_shelf_search",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_shorts_shelf_search"),
        )
    val hideShortsShelfSubscriptions by
        toggle(
            default = true,
            key = "revanced_hide_shorts_shelf_subscriptions",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_navigation_subscriptions_button"),
        )
    val hideShortsShelfVideoDescription by
        toggle(
            default = true,
            key = "revanced_hide_shorts_shelf_video_description",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_preference_screen_video_description"),
        )
    val hideShortsShelfHistory by
        toggle(
            default = false,
            key = "revanced_hide_shorts_shelf_history",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("history_key"),
        )
    val shortsAutoplay by
        toggle(
            default = false,
            key = "revanced_shorts_autoplay",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_shorts_autoplay"),
        )
    val shortsAutoplayBackground by
        toggle(
            default = true,
            key = "revanced_shorts_autoplay_background",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val shortsPlayerType by
        choice(
            default = "SHORTS_PLAYER",
            choices =
                listOf(
                    Choice("SHORTS_PLAYER", YouTubeSettingsStrings.shortsPlayerTypeShortsPlayer),
                    Choice("REGULAR_PLAYER", YouTubeSettingsStrings.shortsPlayerTypeRegularPlayer),
                    Choice("REGULAR_PLAYER_FULLSCREEN", YouTubeSettingsStrings.shortsPlayerTypeRegularPlayerFullscreen),
                ),
            key = "revanced_shorts_player_type",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_preference_screen_player"),
        )
}
