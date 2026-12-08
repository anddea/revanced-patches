package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Slider
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.number
import app.reseam.patch.settings.toggle

object FeedSettings : SettingsGroup(YouTubeSettingsStrings) {
    val hideAlbumCards by
        toggle(
            default = false,
            key = "revanced_hide_album_card",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_album_card"),
        )
    val hideAutoDubbedLabel by
        toggle(
            default = false,
            key = "revanced_hide_auto_dubbed_label",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_player_flyout_menu_audio_track"),
        )
    val hideChannelButtons by
        toggle(
            default = false,
            key = "revanced_hide_channel_buttons",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("account_switcher_key"),
        )
    val hideFeedCaptionsButton by
        toggle(
            default = false,
            key = "revanced_hide_feed_captions_button",
            icon = PreferenceIcons.icon("captions_key"),
        )
    val hideChipsShelf by
        toggle(
            default = true,
            key = "revanced_hide_chips_shelf",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideExpandableCard by
        choice(
            default = "HIDE_ALL",
            choices =
                listOf(
                    Choice("SHOW_ALL", YouTubeSettingsStrings.hideExpandableCardShowAll),
                    Choice("HIDE_PRODUCT_ONLY", YouTubeSettingsStrings.hideExpandableCardHideProductOnly),
                    Choice("HIDE_SUMMARY_ONLY", YouTubeSettingsStrings.hideExpandableCardHideSummaryOnly),
                    Choice("HIDE_PRODUCT_AND_SUMMARY", YouTubeSettingsStrings.hideExpandableCardHideProductAndSummary),
                    Choice("HIDE_ALL", YouTubeSettingsStrings.hideExpandableCardHideAll),
                ),
            key = "revanced_hide_expandable_card",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideExpandableShelf by
        toggle(
            default = true,
            key = "revanced_hide_expandable_shelf",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideFloatingButton by
        toggle(
            default = false,
            key = "revanced_hide_floating_button",
            icon = PreferenceIcons.icon("revanced_hide_floating_button"),
        )
    val hideImageShelf by
        toggle(
            default = true,
            key = "revanced_hide_image_shelf",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_image_shelf"),
        )
    val hideHypedLabel by
        toggle(
            default = false,
            key = "revanced_hide_hyped_label",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_hype_button"),
        )
    val hideInviteToMessageCard by
        toggle(
            default = true,
            key = "revanced_hide_invite_to_message_card",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideLatestPosts by
        toggle(
            default = true,
            key = "revanced_hide_latest_posts",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideLatestVideosButton by
        toggle(
            default = true,
            key = "revanced_hide_latest_videos_button",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideLiveStreams by
        toggle(
            default = false,
            key = "revanced_hide_live_streams",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideMixPlaylists by
        toggle(
            default = false,
            key = "revanced_hide_mix_playlists",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideMovieShelf by
        toggle(
            default = false,
            key = "revanced_hide_movie_shelf",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideNotifyMeButton by
        toggle(
            default = false,
            key = "revanced_hide_notify_me_button",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val postButtonsLayout by
        choice(
            default = "SERVER",
            choices =
                listOf(
                    Choice("SERVER", YouTubeSettingsStrings.postButtonsLayoutServer),
                    Choice("ENFORCED", YouTubeSettingsStrings.postButtonsLayoutEnforced),
                ),
            key = "revanced_post_buttons_layout",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hidePostLikeDislikeButtons by
        toggle(
            default = false,
            key = "revanced_hide_post_like_dislike_buttons",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hidePostDislikeButton by
        toggle(
            default = false,
            key = "revanced_hide_post_dislike_button",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hidePostCommentButton by
        toggle(
            default = false,
            key = "revanced_hide_post_comment_button",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hidePostCommentsPreview by
        toggle(
            default = false,
            key = "revanced_hide_post_comments_preview",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hidePostShareButton by
        toggle(
            default = false,
            key = "revanced_hide_post_share_button",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hidePlayables by
        toggle(
            default = false,
            key = "revanced_hide_playables",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideFeedSearchBar by
        toggle(
            default = false,
            key = "revanced_hide_feed_search_bar",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideShowMoreButton by toggle(default = false, key = "revanced_hide_show_more_button")
    val hideSubscribedChannelsBar by
        toggle(default = false, key = "revanced_hide_subscribed_channels_bar")
    val hideSurveys by
        toggle(default = true, key = "revanced_hide_surveys", takesEffect = TakesEffect.IMMEDIATELY)
    val hideTicketShelf by
        toggle(
            default = true,
            key = "revanced_hide_ticket_shelf",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideVideoRecommendationLabels by
        toggle(
            default = true,
            key = "revanced_hide_video_recommendation_labels",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideSectionHeaderInFeed by
        toggle(default = false, key = "revanced_hide_section_header_in_feed")
    val ungroupNotifications by
        toggle(
            default = false,
            key = "revanced_ungroup_notifications",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("notification_key"),
        )
    val disableAutoFeedRefresh by
        toggle(
            default = false,
            key = "revanced_disable_auto_feed_refresh",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_reload_video"),
        )
    val playbackInFeeds by
        choice(
            default = "2",
            choices =
                listOf(
                    Choice("2", YouTubeSettingsStrings.playbackInFeedsEntryAlwaysOn),
                    Choice("1", YouTubeSettingsStrings.playbackInFeedsEntryWifiOnly),
                    Choice("0", YouTubeSettingsStrings.playbackInFeedsEntryOff),
                ),
            key = "revanced_playback_in_feeds",
            icon = PreferenceIcons.icon("revanced_preference_screen_player"),
        )
    val customDpi by
        number(
            default = 0.0,
            key = "revanced_custom_dpi",
            icon = PreferenceIcons.icon("revanced_custom_dpi"),
            slider = Slider(0.0, 1_000.0, 1.0, "dpi"),
        )
    val openChannelOfLiveAvatar by
        toggle(
            default = false,
            key = "revanced_open_channel_of_live_avatar",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
}
