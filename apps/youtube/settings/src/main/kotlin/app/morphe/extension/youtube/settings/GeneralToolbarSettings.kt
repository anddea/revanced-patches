package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.Verbatim
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.toggle

object GeneralToolbarSettings : SettingsGroup(YouTubeSettingsStrings) {
    val changeYoutubeHeader by
        toggle(
            default = true,
            key = "revanced_change_youtube_header",
            icon = PreferenceIcons.icon("revanced_change_youtube_header"),
        )
    val enableWideSearchBar by
        toggle(
            default = false,
            key = "revanced_enable_wide_search_bar",
            icon = PreferenceIcons.icon("revanced_enable_wide_search_bar"),
        )
    val enableWideSearchBarWithHeader by
        toggle(default = true, key = "revanced_enable_wide_search_bar_with_header")
    val enableWideSearchBarInYouTab by
        toggle(default = false, key = "revanced_enable_wide_search_bar_in_you_tab")
    val hideToolbarCastButton by
        toggle(
            default = false,
            key = "revanced_hide_toolbar_cast_button",
            icon = PreferenceIcons.icon("revanced_hide_player_cast_button"),
        )
    val hideToolbarCreateButton by
        toggle(
            default = false,
            key = "revanced_hide_toolbar_create_button",
            icon = PreferenceIcons.icon("revanced_hide_navigation_create_button"),
        )
    val hideToolbarMessagesButton by
        toggle(
            default = false,
            key = "revanced_hide_toolbar_messages_button",
            icon = PreferenceIcons.icon("revanced_hide_toolbar_messages_button"),
        )
    val hideToolbarNotificationButton by
        toggle(
            default = false,
            key = "revanced_hide_toolbar_notification_button",
            icon = PreferenceIcons.icon("notification_key"),
        )
    val hideToolbarSearchButton by
        toggle(
            default = false,
            key = "revanced_hide_toolbar_search_button",
            icon = PreferenceIcons.icon("revanced_hide_shorts_shelf_search"),
        )
    val hideSearchTermThumbnail by
        toggle(
            default = false,
            key = "revanced_hide_search_term_thumbnail",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_preference_screen_alt_thumbnails"),
        )
    val searchInChannelUseWebview by
        toggle(
            default = true,
            key = "revanced_search_in_channel_use_webview",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_search_in_channel_use_webview"),
        )
    val hideImageSearchButton by toggle(default = false, key = "revanced_hide_image_search_button")
    val hideSearchBarBackButton by
        toggle(
            default = false,
            key = "revanced_hide_search_bar_back_button",
            icon = PreferenceIcons.icon("revanced_hide_search_bar_back_button"),
        )
    val hideVoiceSearchButton by
        toggle(
            default = false,
            key = "revanced_hide_voice_search_button",
            icon = PreferenceIcons.icon("revanced_hide_floating_microphone"),
        )
    val hideYouMayLikeSection by toggle(default = false, key = "revanced_hide_you_may_like_section")
    val hideYoutubeDoodles by toggle(default = false, key = "revanced_hide_youtube_doodles")
    val showToolbarSettingsButton by
        toggle(
            default = false,
            key = "revanced_show_toolbar_settings_button",
            icon = PreferenceIcons.icon("revanced_preference_screen_settings_menu"),
        )
    val showToolbarSettingsButtonIndex by
        choice(
            default = "3",
            choices =
                listOf(
                    Choice("1", Verbatim("1")),
                    Choice("2", Verbatim("2")),
                    Choice("3", Verbatim("3")),
                ),
            key = "revanced_show_toolbar_settings_button_index",
        )
    val showToolbarSettingsButtonType by
        toggle(default = false, key = "revanced_show_toolbar_settings_button_type")
    val showToolbarSettingsButtonTypeInYouTab by
        toggle(default = true, key = "revanced_show_toolbar_settings_button_type_in_you_tab")
}
