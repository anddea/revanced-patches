package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.Verbatim
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object PlayerActionButtonsSettings : SettingsGroup(YouTubeSettingsStrings) {
    val disableLikeDislikeGlow by
        toggle(
            default = false,
            key = "revanced_disable_like_dislike_glow",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideActionBar by toggle(default = false, key = "revanced_hide_action_bar")
    val hideAskButton by
        toggle(
            default = false,
            key = "revanced_hide_ask_button",
            icon = PreferenceIcons.icon("revanced_preference_screen_gemini"),
        )
    val hideClipButton by
        toggle(
            default = false,
            key = "revanced_hide_clip_button",
            icon = PreferenceIcons.icon("revanced_hide_clip_button"),
        )
    val hideCommentsButton by
        toggle(
            default = false,
            key = "revanced_hide_comments_button",
            icon = PreferenceIcons.icon("revanced_hide_quick_actions_comment_button"),
        )
    val hideConnectButton by
        toggle(
            default = false,
            key = "revanced_hide_connect_button",
            icon = PreferenceIcons.icon("revanced_hide_connect_button"),
        )
    val hideDislikeButton by
        toggle(
            default = false,
            key = "revanced_hide_dislike_button",
            icon = PreferenceIcons.icon("revanced_preference_screen_ryd"),
        )
    val hideDownloadButton by
        toggle(
            default = false,
            key = "revanced_hide_download_button",
            icon = PreferenceIcons.icon("revanced_overlay_button_external_downloader"),
        )
    val hideHypeButton by
        toggle(
            default = false,
            key = "revanced_hide_hype_button",
            icon = PreferenceIcons.icon("revanced_hide_hype_button"),
        )
    val hideLikeButton by
        toggle(
            default = false,
            key = "revanced_hide_like_button",
            icon = PreferenceIcons.icon("revanced_hide_quick_actions_like_button"),
        )
    val hideLikeDislikeButton by
        toggle(
            default = false,
            key = "revanced_hide_like_dislike_button",
            icon = PreferenceIcons.icon("sb_voting_button"),
        )
    val hideMoreButton by
        toggle(
            default = false,
            key = "revanced_hide_more_button",
            icon = PreferenceIcons.icon("revanced_hide_quick_actions_more_button"),
        )
    val hidePlaylistButton by
        toggle(
            default = false,
            key = "revanced_hide_playlist_button",
            icon = PreferenceIcons.icon("revanced_hide_playlist_button"),
        )
    val hidePromoteButton by
        toggle(
            default = false,
            key = "revanced_hide_promote_button",
            icon = PreferenceIcons.icon("revanced_preference_screen_ads"),
        )
    val hideRemixButton by
        toggle(
            default = false,
            key = "revanced_hide_remix_button",
            icon = PreferenceIcons.icon("revanced_hide_shorts_remix_button"),
        )
    val hideRewardsButton by
        toggle(
            default = false,
            key = "revanced_hide_rewards_button",
            icon = PreferenceIcons.icon("revanced_hide_rewards_button"),
        )
    val hideReportButton by
        toggle(
            default = false,
            key = "revanced_hide_report_button",
            icon = PreferenceIcons.icon("revanced_hide_report_button"),
        )
    val hideShareButton by
        toggle(
            default = false,
            key = "revanced_hide_share_button",
            icon = PreferenceIcons.icon("revanced_hide_shorts_share_button"),
        )
    val hideShopButton by
        toggle(
            default = false,
            key = "revanced_hide_shop_button",
            icon = PreferenceIcons.icon("revanced_hide_shop_button"),
        )
    val hideStopAdsButton by
        toggle(
            default = false,
            key = "revanced_hide_stop_ads_button",
            icon = PreferenceIcons.icon("revanced_hide_stop_ads_button"),
        )
    val hideThanksButton by
        toggle(
            default = false,
            key = "revanced_hide_thanks_button",
            icon = PreferenceIcons.icon("revanced_hide_thanks_button"),
        )
    val deprecatedRestoreOldVideoActionBar by
        toggle(
            default = false,
            key = "revanced_restore_old_video_action_bar",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_restore_old_video_action_bar"),
        )
    val videoActionBarLayout by
        choice(
            default = "CLASSIC",
            choices =
                listOf(
                    Choice("DEFAULT", YouTubeSettingsStrings.videoActionBarLayoutDefault),
                    Choice("CLASSIC", YouTubeSettingsStrings.videoActionBarLayoutClassic),
                    Choice("CLASSIC_TWO_ROWS", YouTubeSettingsStrings.videoActionBarLayoutClassicTwoRows),
                    Choice("MINIMAL", YouTubeSettingsStrings.videoActionBarLayoutMinimal),
                ),
            key = "revanced_video_action_bar_layout",
            icon = PreferenceIcons.icon("revanced_preference_screen_action_buttons"),
        )
    val innertubeColdConfigData by
        text(
            default = "",
            key = "revanced_innertube_cold_config_data",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val innertubeColdHashData by
        text(
            default = "",
            key = "revanced_innertube_cold_hash_data",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideActionButtonIndex by toggle(default = false, key = "revanced_hide_action_button_index")
    val remixButtonIndex by
        choice(
            default = "3",
            choices =
                listOf(
                    Choice("3", Verbatim("3")),
                    Choice("4", Verbatim("4")),
                    Choice("5", Verbatim("5")),
                    Choice("6", Verbatim("6")),
                    Choice("7", Verbatim("7")),
                    Choice("8", Verbatim("8")),
                ),
            key = "revanced_remix_button_index",
        )
}
