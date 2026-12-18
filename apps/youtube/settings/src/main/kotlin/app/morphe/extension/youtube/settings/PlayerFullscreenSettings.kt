package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Slider
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.number
import app.reseam.patch.settings.toggle

object PlayerFullscreenSettings : SettingsGroup(YouTubeSettingsStrings) {
    val disableEngagementPanel by toggle(default = false, key = "revanced_disable_engagement_panel")
    val openVideosFullscreen by
        choice(
            default = "DISABLED",
            choices =
                listOf(
                    Choice("DISABLED", YouTubeSettingsStrings.openVideosFullscreenDisabled),
                    Choice("PORTRAIT", YouTubeSettingsStrings.openVideosFullscreenPortrait),
                    Choice("LANDSCAPE", YouTubeSettingsStrings.openVideosFullscreenLandscape),
                ),
            key = "revanced_open_videos_fullscreen",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val exitFullscreen by
        choice(
            default = "DISABLED",
            choices =
                listOf(
                    Choice("DISABLED", YouTubeSettingsStrings.exitFullscreenDisabled),
                    Choice("PORTRAIT", YouTubeSettingsStrings.exitFullscreenPortrait),
                    Choice("LANDSCAPE", YouTubeSettingsStrings.exitFullscreenLandscape),
                    Choice("PORTRAIT_LANDSCAPE", YouTubeSettingsStrings.exitFullscreenPortraitLandscape),
                ),
            key = "revanced_exit_fullscreen",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val showVideoTitleSection by toggle(default = true, key = "revanced_show_video_title_section")
    val hideAutoplayPreview by toggle(default = false, key = "revanced_hide_autoplay_preview")
    val hideLiveChatReplayButton by
        toggle(
            default = false,
            key = "revanced_hide_live_chat_replay_button",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideRelatedVideosOverlay by
        toggle(default = false, key = "revanced_hide_related_videos_overlay")
    val hideQuickActions by toggle(default = false, key = "revanced_hide_quick_actions")
    val hideQuickActionsCommentButton by
        toggle(
            default = false,
            key = "revanced_hide_quick_actions_comment_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_quick_actions_comment_button"),
        )
    val hideQuickActionsDislikeButton by
        toggle(
            default = false,
            key = "revanced_hide_quick_actions_dislike_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_preference_screen_ryd"),
        )
    val hideQuickActionsLikeButton by
        toggle(
            default = false,
            key = "revanced_hide_quick_actions_like_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_quick_actions_like_button"),
        )
    val hideQuickActionsLiveChatButton by
        toggle(
            default = false,
            key = "revanced_hide_quick_actions_live_chat_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("live_chat_key"),
        )
    val hideQuickActionsMoreButton by
        toggle(
            default = false,
            key = "revanced_hide_quick_actions_more_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_quick_actions_more_button"),
        )
    val hideQuickActionsOpenMixPlaylistButton by
        toggle(
            default = false,
            key = "revanced_hide_quick_actions_open_mix_playlist_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_quick_actions_open_mix_playlist_button"),
        )
    val hideQuickActionsOpenPlaylistButton by
        toggle(
            default = false,
            key = "revanced_hide_quick_actions_open_playlist_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_preference_screen_video"),
        )
    val hideQuickActionsSaveToPlaylistButton by
        toggle(
            default = false,
            key = "revanced_hide_quick_actions_save_to_playlist_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_playlist_button"),
        )
    val hideQuickActionsShareButton by
        toggle(
            default = false,
            key = "revanced_hide_quick_actions_share_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_shorts_share_button"),
        )
    val quickActionsTopMargin by
        number(
            default = 0.0,
            key = "revanced_quick_actions_top_margin",
            slider = Slider(0.0, 32.0, 1.0, "dp"),
        )
    val disableLandscapeMode by toggle(default = false, key = "revanced_disable_landscape_mode")
    val enableCompactControlsOverlay by
        toggle(default = false, key = "revanced_enable_compact_controls_overlay")
    val keepLandscapeMode by toggle(default = false, key = "revanced_keep_landscape_mode")
    val keepLandscapeModeTimeout by
        number(
            default = 3000.0,
            key = "revanced_keep_landscape_mode_timeout",
            slider = Slider(0.0, 10_000.0, 100.0, "ms"),
        )
}
