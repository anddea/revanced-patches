package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Slider
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.number
import app.reseam.patch.settings.toggle

object PlayerSettings : SettingsGroup(YouTubeSettingsStrings) {
    val customPlayerOverlayOpacity by
        number(
            default = 100.0,
            key = "revanced_custom_player_overlay_opacity",
            slider = Slider(0.0, 100.0, 1.0, "%"),
            icon = PreferenceIcons.icon("revanced_swipe_overlay_background_opacity"),
        )
    val disableAutoSwitchMixPlaylists by
        toggle(default = false, key = "revanced_disable_auto_switch_mix_playlists")
    val disableAutoPlayerPopupPanels by
        toggle(default = true, key = "revanced_disable_auto_player_popup_panels")
    val disablePlaylistAutoplay by
        toggle(
            default = false,
            key = "revanced_disable_playlist_autoplay",
            icon = PreferenceIcons.icon("revanced_overlay_button_play_all"),
        )
    val disableChapterSkipDoubleTap by
        toggle(
            default = false,
            key = "revanced_disable_chapter_skip_double_tap",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val disableSpeedOverlay by toggle(default = false, key = "revanced_disable_speed_overlay")
    val speedOverlayValue by
        number(
            default = 2.0,
            key = "revanced_speed_overlay_value",
            slider = Slider(0.0, 8.0, 0.1, "x"),
        )
    val hideChannelWatermark by
        toggle(
            default = true,
            key = "revanced_hide_channel_watermark",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideCrowdfundingBox by toggle(default = true, key = "revanced_hide_crowdfunding_box")
    val hideDoubleTapOverlayFilter by
        toggle(default = false, key = "revanced_hide_double_tap_overlay_filter")
    val hideEndScreenCards by toggle(default = false, key = "revanced_hide_end_screen_cards")
    val hideEndScreenSuggestedVideo by
        toggle(default = true, key = "revanced_hide_end_screen_suggested_video")
    val skipAutoplayCountdown by toggle(default = false, key = "revanced_skip_autoplay_countdown")
    val hideFilmstripOverlay by toggle(default = false, key = "revanced_hide_filmstrip_overlay")
    val hideInfoCards by toggle(default = false, key = "revanced_hide_info_cards")
    val hideInfoPanel by
        toggle(
            default = true,
            key = "revanced_hide_info_panel",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideMedicalPanel by
        toggle(
            default = true,
            key = "revanced_hide_medical_panel",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideSeekMessage by toggle(default = false, key = "revanced_hide_seek_message")
    val hideSeekUndoMessage by toggle(default = false, key = "revanced_hide_seek_undo_message")
    val hideSuggestedAction by toggle(default = true, key = "revanced_hide_suggested_actions")
    val hideTimedReactions by
        toggle(
            default = true,
            key = "revanced_hide_timed_reactions",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideZoomOverlay by toggle(default = false, key = "revanced_hide_zoom_overlay")
    val sanitizeVideoSubtitle by
        toggle(
            default = false,
            key = "revanced_sanitize_video_subtitle",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideRelatedVideos by toggle(default = false, key = "revanced_hide_related_videos")
}
