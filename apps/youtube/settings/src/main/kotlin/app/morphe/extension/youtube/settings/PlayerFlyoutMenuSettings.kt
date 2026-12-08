package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.toggle

object PlayerFlyoutMenuSettings : SettingsGroup(YouTubeSettingsStrings) {
    val changePlayerFlyoutMenuToggle by
        toggle(
            default = false,
            key = "revanced_change_player_flyout_menu_toggle",
            icon = PreferenceIcons.icon("revanced_change_player_flyout_menu_toggle"),
        )
    val hidePlayerFlyoutMenuEnhancedBitrate by
        toggle(
            default = false,
            key = "revanced_hide_player_flyout_menu_enhanced_bitrate",
            icon = PreferenceIcons.icon("video_quality_settings_key"),
        )
    val hidePlayerFlyoutMenuAudioTrack by
        toggle(
            default = false,
            key = "revanced_hide_player_flyout_menu_audio_track",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_player_flyout_menu_audio_track"),
        )
    val hidePlayerFlyoutMenuCaptions by
        toggle(
            default = false,
            key = "revanced_hide_player_flyout_menu_captions",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("captions_key"),
        )
    val hidePlayerFlyoutMenuCaptionsFooter by
        toggle(default = false, key = "revanced_hide_player_flyout_menu_captions_footer")
    val hidePlayerFlyoutMenuLockScreen by
        toggle(
            default = false,
            key = "revanced_hide_player_flyout_menu_lock_screen",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_player_flyout_menu_lock_screen"),
        )
    val hidePlayerFlyoutOnTheGo by
        toggle(
            default = false,
            key = "revanced_hide_player_flyout_on_the_go",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_player_flyout_on_the_go"),
        )
    val hidePlayerFlyoutMenuMore by
        toggle(
            default = false,
            key = "revanced_hide_player_flyout_menu_more_info",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("about_key"),
        )
    val hidePlayerFlyoutMenuPlaybackSpeed by
        toggle(
            default = false,
            key = "revanced_hide_player_flyout_menu_playback_speed",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_player_flyout_menu_playback_speed"),
        )
    val hidePlayerFlyoutMenuQuality by
        toggle(
            default = false,
            key = "revanced_hide_player_flyout_quality",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_default_video_quality_wifi"),
        )
    val hidePlayerFlyoutMenuQualityHeader by
        toggle(
            default = false,
            key = "revanced_hide_player_flyout_menu_quality_header",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hidePlayerFlyoutMenuQualityFooter by
        toggle(default = false, key = "revanced_hide_player_flyout_menu_quality_footer")
    val hidePlayerFlyoutMenuReport by
        toggle(
            default = false,
            key = "revanced_hide_player_flyout_menu_report",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_report_button"),
        )
    val hidePlayerFlyoutMenuSleepTimer by
        toggle(
            default = false,
            key = "revanced_hide_player_flyout_menu_sleep_timer",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_player_flyout_menu_sleep_timer"),
        )
    val hidePlayerFlyoutMenuAdditionalSettings by
        toggle(
            default = false,
            key = "revanced_hide_player_flyout_menu_additional_settings",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hidePlayerFlyoutMenuAmbient by
        toggle(
            default = false,
            key = "revanced_hide_player_flyout_menu_ambient_mode",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_preference_screen_ambient_mode"),
        )
    val hidePlayerFlyoutMenuHelp by
        toggle(
            default = true,
            key = "revanced_hide_player_flyout_menu_help",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_player_flyout_menu_help"),
        )
    val hidePlayerFlyoutMenuLoop by
        toggle(
            default = false,
            key = "revanced_hide_player_flyout_menu_loop_video",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_overlay_button_always_repeat"),
        )
    val hidePlayerFlyoutMenuPip by
        toggle(
            default = false,
            key = "revanced_hide_player_flyout_menu_pip",
            icon = PreferenceIcons.icon("offline_key"),
        )
    val hidePlayerFlyoutMenuPremiumControls by
        toggle(
            default = false,
            key = "revanced_hide_player_flyout_menu_premium_controls",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("premium_early_access_browse_page_key"),
        )
    val hidePlayerFlyoutMenuStableVolume by
        toggle(
            default = false,
            key = "revanced_hide_player_flyout_menu_stable_volume",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_player_flyout_menu_stable_volume"),
        )
    val hidePlayerFlyoutMenuStatsForNerds by
        toggle(
            default = false,
            key = "revanced_hide_player_flyout_menu_stats_for_nerds",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_player_flyout_menu_stats_for_nerds"),
        )
    val hidePlayerFlyoutMenuWatchInVr by
        toggle(
            default = false,
            key = "revanced_hide_player_flyout_menu_watch_in_vr",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_player_flyout_menu_watch_in_vr"),
        )
    val hidePlayerFlyoutMenuYtMusic by
        toggle(
            default = false,
            key = "revanced_hide_player_flyout_menu_listen_with_youtube_music",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_player_youtube_music_button"),
        )
}
