package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.Verbatim
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object VideoQualitySettings : SettingsGroup(YouTubeSettingsStrings) {
    private val qualities =
        listOf(
            Choice("-2", YouTubeSettingsStrings.qualityAuto),
            Choice("144", Verbatim("144p")),
            Choice("240", Verbatim("240p")),
            Choice("360", Verbatim("360p")),
            Choice("480", Verbatim("480p")),
            Choice("720", Verbatim("720p")),
            Choice("1080", Verbatim("1080p")),
            Choice("1440", Verbatim("1440p")),
            Choice("2160", Verbatim("2160p")),
            Choice("4320", Verbatim("4320p")),
        )

    val defaultVideoQualityMobile by
        choice(
            default = "-2",
            choices = qualities,
            key = "revanced_default_video_quality_mobile",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val defaultVideoQualityWifi by
        choice(
            default = "-2",
            choices = qualities,
            key = "revanced_default_video_quality_wifi",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_default_video_quality_wifi"),
        )
    val rememberVideoQualityLastSelected by
        toggle(
            default = true,
            key = "revanced_remember_video_quality_last_selected",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val rememberVideoQualityLastSelectedToast by
        toggle(
            default = true,
            key = "revanced_remember_video_quality_last_selected_toast",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val defaultVideoQualityMobileShorts by
        choice(
            default = "-2",
            choices = qualities,
            key = "revanced_default_video_quality_mobile_shorts",
        )
    val defaultVideoQualityWifiShorts by
        choice(
            default = "-2",
            choices = qualities,
            key = "revanced_default_video_quality_wifi_shorts",
            icon = PreferenceIcons.icon("revanced_default_video_quality_wifi_shorts"),
        )
    val rememberVideoQualityShortsLastSelected by
        toggle(
            default = true,
            key = "revanced_remember_video_quality_shorts_last_selected",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val rememberVideoQualityShortsLastSelectedToast by
        toggle(
            default = true,
            key = "revanced_remember_video_quality_shorts_last_selected_toast",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val rememberLivestreamPosition by
        toggle(
            default = false,
            key = "revanced_remember_livestream_position",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_live_menu"),
        )
    val rememberLivestreamPositionTimes by
        text(
            default = "",
            key = "revanced_remember_livestream_position_times",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val advancedVideoQualityMenu by
        toggle(default = true, key = "revanced_advanced_video_quality_menu")
    val advancedVideoQualityMenuType by
        toggle(default = true, key = "revanced_advanced_video_quality_menu_type")
    val spoofDeviceDimensions by toggle(default = false, key = "revanced_spoof_device_dimensions")
    val disableDefaultPlaybackSpeedMusic by
        toggle(
            default = true,
            key = "revanced_disable_default_playback_speed_music",
            icon = PreferenceIcons.icon("revanced_disable_default_playback_speed_music"),
        )
    val disableDefaultPlaybackSpeedMusicType by
        toggle(default = false, key = "revanced_disable_default_playback_speed_music_type")
}
