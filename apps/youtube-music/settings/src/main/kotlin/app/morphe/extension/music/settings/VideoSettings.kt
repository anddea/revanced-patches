package app.morphe.extension.music.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object VideoSettings : SettingsGroup(MusicSettingsStrings) {
    val customPlaybackSpeeds by
        text(
            default = "0.5\n0.8\n1.0\n1.2\n1.5\n1.8\n2.0",
            multiline = true,
            key = "revanced_custom_playback_speeds",
            showValue = false,
        )
    val rememberPlaybackSpeedLastSelected by
        toggle(
            default = true,
            key = "revanced_remember_playback_speed_last_selected",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_remember_playback_speed_last_selected"),
        )
    val rememberPlaybackSpeedLastSelectedToast by
        toggle(
            default = true,
            key = "revanced_remember_playback_speed_last_selected_toast",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val rememberVideoQualityLastSelected by
        toggle(
            default = true,
            key = "revanced_remember_video_quality_last_selected",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_remember_video_quality_last_selected"),
        )
    val rememberVideoQualityLastSelectedToast by
        toggle(
            default = true,
            key = "revanced_remember_video_quality_last_selected_toast",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val defaultPlaybackSpeed by
        text(
            default = "1.0",
            key = "revanced_default_playback_speed",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val defaultVideoQualityMobile by
        text(
            default = "-2",
            key = "revanced_default_video_quality_mobile",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val defaultVideoQualityWifi by
        text(
            default = "-2",
            key = "revanced_default_video_quality_wifi",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
}
