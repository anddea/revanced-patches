package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Slider
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.color
import app.reseam.patch.settings.note
import app.reseam.patch.settings.number
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object SwipeControlsSettings : SettingsGroup(YouTubeSettingsStrings) {
    val swipeBrightness by toggle(default = true, key = "revanced_swipe_brightness")
    val swipeVolume by toggle(default = true, key = "revanced_swipe_volume")
    val swipeSpeed by toggle(default = true, key = "revanced_swipe_speed")
    val swipeSeek by toggle(default = true, key = "revanced_swipe_seek")
    val swipeSwitchSpeedAndSeek by
        toggle(default = false, key = "revanced_swipe_switch_speed_and_seek")
    val swipeLeftZone by
        choice(
            default = "BRIGHTNESS",
            choices =
                listOf(
                    Choice("OFF", YouTubeSettingsStrings.swipeLeftZoneOff),
                    Choice("VOLUME", YouTubeSettingsStrings.swipeLeftZoneVolume),
                    Choice("BRIGHTNESS", YouTubeSettingsStrings.swipeLeftZoneBrightness),
                    Choice("SPEED", YouTubeSettingsStrings.swipeLeftZoneSpeed),
                    Choice("SEEK", YouTubeSettingsStrings.swipeLeftZoneSeek),
                ),
            key = "revanced_swipe_left_zone",
            icon = PreferenceIcons.icon("revanced_swipe_left_zone"),
        )
    val swipeRightZone by
        choice(
            default = "VOLUME",
            choices =
                listOf(
                    Choice("OFF", YouTubeSettingsStrings.swipeRightZoneOff),
                    Choice("VOLUME", YouTubeSettingsStrings.swipeRightZoneVolume),
                    Choice("BRIGHTNESS", YouTubeSettingsStrings.swipeRightZoneBrightness),
                    Choice("SPEED", YouTubeSettingsStrings.swipeRightZoneSpeed),
                    Choice("SEEK", YouTubeSettingsStrings.swipeRightZoneSeek),
                ),
            key = "revanced_swipe_right_zone",
            icon = PreferenceIcons.icon("revanced_swipe_right_zone"),
        )
    val swipeTopZone by
        choice(
            default = "SEEK",
            choices =
                listOf(
                    Choice("OFF", YouTubeSettingsStrings.swipeTopZoneOff),
                    Choice("VOLUME", YouTubeSettingsStrings.swipeTopZoneVolume),
                    Choice("BRIGHTNESS", YouTubeSettingsStrings.swipeTopZoneBrightness),
                    Choice("SPEED", YouTubeSettingsStrings.swipeTopZoneSpeed),
                    Choice("SEEK", YouTubeSettingsStrings.swipeTopZoneSeek),
                ),
            key = "revanced_swipe_top_zone",
            icon = PreferenceIcons.icon("revanced_swipe_top_zone"),
        )
    val swipeBottomZone by
        choice(
            default = "SPEED",
            choices =
                listOf(
                    Choice("OFF", YouTubeSettingsStrings.swipeBottomZoneOff),
                    Choice("VOLUME", YouTubeSettingsStrings.swipeBottomZoneVolume),
                    Choice("BRIGHTNESS", YouTubeSettingsStrings.swipeBottomZoneBrightness),
                    Choice("SPEED", YouTubeSettingsStrings.swipeBottomZoneSpeed),
                    Choice("SEEK", YouTubeSettingsStrings.swipeBottomZoneSeek),
                ),
            key = "revanced_swipe_bottom_zone",
            icon = PreferenceIcons.icon("revanced_swipe_bottom_zone"),
        )
    val swipeDelay by
        number(
            default = 50.0,
            key = "revanced_swipe_delay",
            slider = Slider(0.0, 1_000.0, 10.0, "ms"),
        )
    val swipeLowestValueEnableAutoBrightness by
        toggle(
            default = true,
            key = "revanced_swipe_lowest_value_enable_auto_brightness",
            icon = PreferenceIcons.icon("revanced_swipe_lowest_value_enable_auto_brightness"),
        )
    val swipePressToEngage by
        toggle(
            default = false,
            key = "revanced_swipe_press_to_engage",
            icon = PreferenceIcons.icon("revanced_swipe_press_to_engage"),
        )
    val swipeHapticFeedback by
        toggle(
            default = true,
            key = "revanced_swipe_haptic_feedback",
            icon = PreferenceIcons.icon("revanced_swipe_haptic_feedback"),
        )
    val swipeSaveAndRestoreBrightness by
        toggle(
            default = true,
            key = "revanced_swipe_save_and_restore_brightness",
            icon = PreferenceIcons.icon("revanced_swipe_save_and_restore_brightness"),
        )
    val swipeLockMode by
        toggle(
            default = false,
            key = "revanced_swipe_gestures_lock_mode",
            icon = PreferenceIcons.icon("revanced_hide_player_flyout_menu_lock_screen"),
        )
    val swipeMagnitudeThreshold by
        number(
            default = 30.0,
            key = "revanced_swipe_threshold",
            slider = Slider(0.0, 100.0, 1.0, "px"),
            icon = PreferenceIcons.icon("revanced_swipe_threshold"),
        )
    val swipeOverlayStyle by
        choice(
            default = "HORIZONTAL",
            choices =
                listOf(
                    Choice("LEGACY", YouTubeSettingsStrings.swipeOverlayStyleLegacy),
                    Choice("HORIZONTAL", YouTubeSettingsStrings.swipeOverlayStyleHorizontal),
                    Choice("HORIZONTAL_MINIMAL_TOP", YouTubeSettingsStrings.swipeOverlayStyleHorizontalMinimalTop),
                    Choice("HORIZONTAL_MINIMAL_CENTER", YouTubeSettingsStrings.swipeOverlayStyleHorizontalMinimalCenter),
                    Choice("CIRCULAR", YouTubeSettingsStrings.swipeOverlayStyleCircular),
                    Choice("CIRCULAR_MINIMAL", YouTubeSettingsStrings.swipeOverlayStyleCircularMinimal),
                    Choice("VERTICAL", YouTubeSettingsStrings.swipeOverlayStyleVertical),
                    Choice("VERTICAL_MINIMAL", YouTubeSettingsStrings.swipeOverlayStyleVerticalMinimal),
                ),
            key = "revanced_swipe_overlay_style",
            icon = PreferenceIcons.icon("revanced_swipe_overlay_style"),
        )
    val swipeOverlayBrightnessColor by
        color(
            default = 0xBFFFFFFF,
            key = "revanced_swipe_overlay_progress_brightness_color",
            icon = PreferenceIcons.icon("revanced_swipe_overlay_progress_brightness_color"),
            opacity = true,
        )
    val swipeOverlayVolumeColor by
        color(
            default = 0xBFFFFFFF,
            key = "revanced_swipe_overlay_progress_volume_color",
            icon = PreferenceIcons.icon("revanced_swipe_overlay_progress_volume_color"),
            opacity = true,
        )
    val swipeOverlaySpeedColor by
        color(
            default = 0xFFFFFFFF,
            key = "revanced_swipe_overlay_progress_speed_color",
            icon = PreferenceIcons.icon("revanced_overlay_button_speed_dialog"),
        )
    val swipeOverlaySeekColor by
        color(
            default = 0xFFFFFFFF,
            key = "revanced_swipe_overlay_progress_seek_color",
            icon = PreferenceIcons.icon("revanced_preference_screen_seekbar"),
        )
    val swipeOverlayOpacity by
        number(
            default = 60.0,
            key = "revanced_swipe_overlay_background_opacity",
            slider = Slider(0.0, 100.0, 1.0, "%"),
            icon = PreferenceIcons.icon("revanced_swipe_overlay_background_opacity"),
        )
    val swipeVerticalZone by
        number(
            default = 20.0,
            key = "revanced_swipe_vertical_zone",
            slider = Slider(0.0, 50.0, 1.0, "%"),
            icon = PreferenceIcons.icon("revanced_swipe_horizontal_zone"),
        )
    val swipeHorizontalZone by
        number(
            default = 20.0,
            key = "revanced_swipe_horizontal_zone",
            slider = Slider(0.0, 50.0, 1.0, "%"),
            icon = PreferenceIcons.icon("revanced_swipe_horizontal_zone"),
        )
    val swipeOverlayTextSize by
        number(
            default = 14.0,
            key = "revanced_swipe_text_overlay_size",
            slider = Slider(1.0, 30.0, 1.0, "sp"),
            icon = PreferenceIcons.icon("revanced_custom_branding_name"),
        )
    val swipeOverlayTimeout by
        number(
            default = 500.0,
            key = "revanced_swipe_overlay_timeout",
            slider = Slider(0.0, 5_000.0, 100.0, "ms"),
            icon = PreferenceIcons.icon("revanced_swipe_overlay_timeout"),
        )
    val swipeVolumesSensitivity by
        number(
            default = 1.0,
            key = "revanced_swipe_volumes_sensitivity",
            slider = Slider(1.0, 1_000.0, 1.0),
        )
    val swipeBrightnessValue by
        text(
            default = "-1",
            key = "revanced_swipe_brightness_value",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val volumeBoost by
        toggle(default = false, key = "revanced_volume_boost", takesEffect = TakesEffect.IMMEDIATELY)
    val swipeVolumeDistance by
        number(
            default = 100.0,
            key = "revanced_swipe_volume_distance",
            slider = Slider(1.0, 1_000.0, 1.0, "px"),
        )
    val swipeBrightnessDistance by
        number(
            default = 100.0,
            key = "revanced_swipe_brightness_distance",
            slider = Slider(1.0, 1_000.0, 1.0, "px"),
        )
    val swipeSpeedDistance by
        number(
            default = 100.0,
            key = "revanced_swipe_speed_distance",
            slider = Slider(1.0, 1_000.0, 1.0, "px"),
        )
    val swipeSeekDistance by
        number(
            default = 100.0,
            key = "revanced_swipe_seek_distance",
            slider = Slider(1.0, 1_000.0, 1.0, "px"),
        )
    val enableSwipeToSwitchVideo by
        toggle(default = false, key = "revanced_enable_swipe_to_switch_video")
    val disableHdrAutoBrightness by
        toggle(
            default = true,
            key = "revanced_disable_hdr_auto_brightness",
            icon = PreferenceIcons.icon("revanced_disable_hdr_video"),
        )
    val disableSwipeToEnterFullscreenModeBelowThePlayer by
        toggle(
            default = false,
            key = "revanced_disable_swipe_to_enter_fullscreen_mode_below_the_player",
        )
    val disableSwipeToEnterFullscreenModeInThePlayer by
        toggle(
            default = false,
            key = "revanced_disable_swipe_to_enter_fullscreen_mode_in_the_player",
        )
    val disableSwipeToExitFullscreenMode by
        toggle(default = false, key = "revanced_disable_swipe_to_exit_fullscreen_mode")
    val disableFullscreenZoomGesture by
        toggle(default = false, key = "revanced_disable_fullscreen_zoom_gesture")
    val fixSwipeTapAndHoldSpeed by
        toggle(default = false, key = "revanced_fix_swipe_tap_and_hold_speed")
    val swipeVerticalZonePreview by note(key = "revanced_swipe_vertical_zone_preview")
    val swipeHorizontalZonePreview by note(key = "revanced_swipe_horizontal_zone_preview")
}
