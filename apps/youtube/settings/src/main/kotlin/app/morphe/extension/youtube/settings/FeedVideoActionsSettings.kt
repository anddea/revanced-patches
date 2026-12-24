package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Slider
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.action
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.number
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object FeedVideoActionsSettings : SettingsGroup(YouTubeSettingsStrings) {
    val feedLongPressMenu by toggle(default = false, key = "revanced_feed_long_press_menu")
    val feedWatchLaterButton by toggle(default = false, key = "revanced_feed_watch_later_button")
    val feedMenuButtonDescription by
        text(
            default = "",
            key = "revanced_feed_menu_button_description",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val postImageDownload by
        toggle(
            default = true,
            key = "revanced_post_image_download",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val pipOverlayButton by
        toggle(
            default = false,
            key = "revanced_pip_button_overlay",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("offline_key"),
        )
    val pipFlyoutButton by
        toggle(
            default = false,
            key = "revanced_pip_button_flyout",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("offline_key"),
        )
    val overlayButtonAlwaysRepeat by
        toggle(
            default = false,
            key = "revanced_overlay_button_always_repeat",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_overlay_button_always_repeat"),
        )
    val overlayButtonCopyVideoUrl by
        toggle(
            default = false,
            key = "revanced_overlay_button_copy_video_url",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_overlay_button_copy_video_url"),
        )
    val overlayButtonCopyVideoUrlTimestamp by
        toggle(
            default = false,
            key = "revanced_overlay_button_copy_video_url_timestamp",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_overlay_button_copy_video_url_timestamp"),
        )
    val overlayButtonLoopSegment by
        toggle(
            default = false,
            key = "revanced_overlay_button_loop_segment",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_overlay_button_loop_segment"),
        )
    val overlayButtonLoopSegmentSeekbar by
        toggle(
            default = true,
            key = "revanced_overlay_button_loop_segment_seekbar",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val overlayButtonLoopSegmentMarkerSize by
        number(
            default = 10.0,
            key = "revanced_overlay_button_loop_segment_marker_size",
            slider = Slider(6.0, 24.0, 1.0, "dp"),
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val overlayButtonMuteVolume by
        toggle(
            default = false,
            key = "revanced_overlay_button_mute_volume",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_swipe_overlay_progress_volume_color"),
        )
    val overlayButtonExternalDownloader by
        toggle(
            default = false,
            key = "revanced_overlay_button_external_downloader",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_overlay_button_external_downloader"),
        )
    val overlayButtonExternalDownloaderQueueManager by
        toggle(default = false, key = "revanced_overlay_button_external_downloader_queue_manager")
    val fullscreenVideoScaleButton by
        toggle(
            default = false,
            key = "revanced_fullscreen_video_scale_button",
            icon = PreferenceIcons.icon("revanced_preference_screen_fullscreen"),
        )
    val fullscreenVideoScaleButtonFullscreenOnly by
        toggle(
            default = false,
            key = "revanced_fullscreen_video_scale_button_fullscreen_only",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val fullscreenVideoScale by
        choice(
            default = "DEFAULT",
            choices =
                listOf(
                    Choice("DEFAULT", YouTubeSettingsStrings.fullscreenVideoScaleDefault),
                    Choice("STRETCH", YouTubeSettingsStrings.fullscreenVideoScaleStretch),
                    Choice("ZOOM", YouTubeSettingsStrings.fullscreenVideoScaleZoom),
                ),
            key = "revanced_fullscreen_video_scale",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val overlayButtonSpeedDialog by
        toggle(
            default = false,
            key = "revanced_overlay_button_speed_dialog",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_overlay_button_speed_dialog"),
        )
    val overlayButtonSpeedDialogType by
        choice(
            default = "CUSTOM_MODERN",
            choices =
                listOf(
                    Choice("YOUTUBE_LEGACY", YouTubeSettingsStrings.overlayButtonSpeedDialogTypeYoutubeLegacy),
                    Choice("CUSTOM_NO_THEME", YouTubeSettingsStrings.overlayButtonSpeedDialogTypeCustomNoTheme),
                    Choice("CUSTOM_LEGACY", YouTubeSettingsStrings.overlayButtonSpeedDialogTypeCustomLegacy),
                    Choice("CUSTOM_MODERN", YouTubeSettingsStrings.overlayButtonSpeedDialogTypeCustomModern),
                ),
            key = "revanced_overlay_button_speed_dialog_type",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val overlayButtonPlayAll by
        toggle(
            default = false,
            key = "revanced_overlay_button_play_all",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_overlay_button_play_all"),
        )
    val overlayButtonPlayAllType by
        choice(
            default = "ALL_CONTENTS_WITH_TIME_DESCENDING",
            choices =
                listOf(
                    Choice("ALL_CONTENTS_WITH_TIME_ASCENDING", YouTubeSettingsStrings.overlayButtonPlayAllTypeAllContentsWithTimeAscending),
                    Choice("ALL_CONTENTS_WITH_TIME_DESCENDING", YouTubeSettingsStrings.overlayButtonPlayAllTypeAllContentsWithTimeDescending),
                    Choice("ALL_CONTENTS_WITH_POPULAR_DESCENDING", YouTubeSettingsStrings.overlayButtonPlayAllTypeAllContentsWithPopularDescending),
                    Choice("VIDEOS_ONLY_WITH_TIME_DESCENDING", YouTubeSettingsStrings.overlayButtonPlayAllTypeVideosOnlyWithTimeDescending),
                    Choice("VIDEOS_ONLY_WITH_POPULAR_DESCENDING", YouTubeSettingsStrings.overlayButtonPlayAllTypeVideosOnlyWithPopularDescending),
                    Choice("SHORTS_ONLY_WITH_TIME_DESCENDING", YouTubeSettingsStrings.overlayButtonPlayAllTypeShortsOnlyWithTimeDescending),
                    Choice("SHORTS_ONLY_WITH_POPULAR_DESCENDING", YouTubeSettingsStrings.overlayButtonPlayAllTypeShortsOnlyWithPopularDescending),
                    Choice("LIVESTREAMS_ONLY_WITH_TIME_DESCENDING", YouTubeSettingsStrings.overlayButtonPlayAllTypeLivestreamsOnlyWithTimeDescending),
                    Choice("LIVESTREAMS_ONLY_WITH_POPULAR_DESCENDING", YouTubeSettingsStrings.overlayButtonPlayAllTypeLivestreamsOnlyWithPopularDescending),
                    Choice("ALL_MEMBERSHIPS_CONTENTS", YouTubeSettingsStrings.overlayButtonPlayAllTypeAllMembershipsContents),
                    Choice("MEMBERSHIPS_VIDEOS_ONLY", YouTubeSettingsStrings.overlayButtonPlayAllTypeMembershipsVideosOnly),
                    Choice("MEMBERSHIPS_SHORTS_ONLY", YouTubeSettingsStrings.overlayButtonPlayAllTypeMembershipsShortsOnly),
                    Choice("MEMBERSHIPS_LIVESTREAMS_ONLY", YouTubeSettingsStrings.overlayButtonPlayAllTypeMembershipsLivestreamsOnly),
                ),
            key = "revanced_overlay_button_play_all_type",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val overlayButtonWhitelist by
        toggle(
            default = false,
            key = "revanced_overlay_button_whitelist",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_overlay_button_whitelist"),
        )
    val overlayButtonsMaxPortrait by
        number(
            default = 3.0,
            key = "revanced_overlay_buttons_max_portrait",
            slider = Slider(0.0, 10.0, 1.0),
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_overlay_buttons_max_portrait"),
        )
    val overlayButtonsMaxLandscape by
        number(
            default = 5.0,
            key = "revanced_overlay_buttons_max_landscape",
            slider = Slider(0.0, 10.0, 1.0),
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_overlay_buttons_max_landscape"),
        )
    val overlayButtonWhitelistSponsorblock by
        text(default = "", key = "revanced_overlay_button_whitelist_sponsorblock")
    val overlayButtonWhitelistPlaybackSpeed by
        text(default = "", key = "revanced_overlay_button_whitelist_playback_speed")
    val whitelistSettings by action(key = "revanced_whitelist_settings")
}
