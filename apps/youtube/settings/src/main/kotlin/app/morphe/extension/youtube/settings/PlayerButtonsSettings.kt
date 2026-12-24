package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Slider
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.number
import app.reseam.patch.settings.toggle

object PlayerButtonsSettings : SettingsGroup(YouTubeSettingsStrings) {
    val hidePlayerAutoplayButton by
        toggle(
            default = true,
            key = "revanced_hide_player_autoplay_button",
            icon = PreferenceIcons.icon("revanced_change_player_flyout_menu_toggle"),
        )
    val hidePlayerCaptionsButton by
        toggle(
            default = false,
            key = "revanced_hide_player_captions_button",
            icon = PreferenceIcons.icon("captions_key"),
        )
    val hidePlayerCastButton by
        toggle(
            default = false,
            key = "revanced_hide_player_cast_button",
            icon = PreferenceIcons.icon("revanced_hide_player_cast_button"),
        )
    val hidePlayerCollapseButton by
        toggle(
            default = false,
            key = "revanced_hide_player_collapse_button",
            icon = PreferenceIcons.icon("revanced_hide_player_collapse_button"),
        )
    val hidePlayerFullscreenButton by
        toggle(
            default = false,
            key = "revanced_hide_player_fullscreen_button",
            icon = PreferenceIcons.icon("revanced_preference_screen_fullscreen"),
        )
    val hidePlayerPreviousNextButton by
        toggle(
            default = false,
            key = "revanced_hide_player_previous_next_button",
            icon = PreferenceIcons.icon("revanced_hide_player_previous_next_button"),
        )
    val hidePlayerControlButtonsBackground by
        toggle(
            default = false,
            key = "revanced_hide_player_control_buttons_background",
            icon = PreferenceIcons.icon("revanced_disable_resuming_miniplayer"),
        )
    val playerControlButtonsBackgroundOpacity by
        number(
            default = 30.0,
            key = "revanced_player_control_buttons_background_opacity",
            slider = Slider(0.0, 100.0, 1.0, "%"),
        )
    val hidePlayerYoutubeMusicButton by
        toggle(
            default = false,
            key = "revanced_hide_player_youtube_music_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_player_youtube_music_button"),
        )
    val restoreOldPlayerButtons by
        toggle(
            default = false,
            key = "revanced_restore_old_player_buttons",
            icon = PreferenceIcons.icon("revanced_restore_old_video_action_bar"),
        )
    val alwaysRepeat by
        toggle(
            default = false,
            key = "revanced_always_repeat",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val alwaysRepeatPause by
        toggle(
            default = false,
            key = "revanced_always_repeat_pause",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val copyVideoTitle by
        toggle(
            default = true,
            key = "revanced_copy_video_title",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_overlay_button_copy_video_url"),
        )
    val copyComments by
        toggle(default = true, key = "revanced_copy_comments", takesEffect = TakesEffect.IMMEDIATELY)
    val copySelectText by
        toggle(
            default = true,
            key = "revanced_copy_select_text",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val searchComments by
        toggle(
            default = true,
            key = "revanced_search_comments",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_shorts_shelf_search"),
        )
}
