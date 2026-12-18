package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.toggle

object ShortsPlayerComponentsSettings : SettingsGroup(YouTubeSettingsStrings) {
    val hideShortsAutoDubbedLabel by
        toggle(
            default = false,
            key = "revanced_hide_shorts_auto_dubbed_label",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_player_flyout_menu_audio_track"),
        )
    val hideShortsChannelBar by
        toggle(
            default = false,
            key = "revanced_hide_shorts_channel_bar",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("account_switcher_key"),
        )
    val hideShortsCommentsPanel by
        toggle(
            default = false,
            key = "revanced_hide_shorts_comments_panel",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_quick_actions_comment_button"),
        )
    val hideShortsInfoPanel by
        toggle(
            default = true,
            key = "revanced_hide_shorts_info_panel",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("about_key"),
        )
    val hideShortsJoinButton by
        toggle(
            default = true,
            key = "revanced_hide_shorts_join_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_navigation_create_button"),
        )
    val hideShortsLiveHeader by
        toggle(
            default = false,
            key = "revanced_hide_shorts_live_header",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("live_chat_key"),
        )
    val hideShortsLivePreview by
        toggle(
            default = false,
            key = "revanced_hide_shorts_live_preview",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_preference_screen_ads"),
        )
    val hideShortsPausedHeader by
        toggle(
            default = false,
            key = "revanced_hide_shorts_paused_header",
            icon = PreferenceIcons.icon("revanced_disable_resuming_miniplayer"),
        )
    val hideShortsLensButton by
        toggle(
            default = false,
            key = "revanced_hide_shorts_lens_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_shorts_lens_button"),
        )
    val hideShortsPausedOverlayButtons by
        toggle(
            default = false,
            key = "revanced_hide_shorts_paused_overlay_buttons",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideShortsPreviewComment by
        toggle(
            default = false,
            key = "revanced_hide_shorts_preview_comment",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideShortsShoppingButton by
        toggle(
            default = true,
            key = "revanced_hide_shorts_shopping_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_shop_button"),
        )
    val hideShortsSoundMetadataLabel by
        toggle(
            default = true,
            key = "revanced_hide_shorts_sound_metadata_label",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_shorts_sound_button"),
        )
    val hideShortsStickers by
        toggle(
            default = true,
            key = "revanced_hide_shorts_stickers",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_shorts_stickers"),
        )
    val hideShortsSubscribeButton by
        toggle(
            default = true,
            key = "revanced_hide_shorts_subscribe_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("notification_key"),
        )
    val hideShortsTrendsButton by
        toggle(
            default = true,
            key = "revanced_hide_shorts_trends_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_shorts_trends_button"),
        )
    val hideShortsVideoLinkLabel by
        toggle(
            default = true,
            key = "revanced_hide_shorts_video_link_label",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_bypass_url_redirects"),
        )
    val hideShortsVideoTitle by
        toggle(
            default = false,
            key = "revanced_hide_shorts_video_title",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_shorts_video_title"),
        )
}
