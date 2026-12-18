package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Slider
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.action
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.color
import app.reseam.patch.settings.range
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object PlayerSeekbarSettings : SettingsGroup(YouTubeSettingsStrings) {
    val appendTimeStampInformation by
        toggle(default = true, key = "revanced_append_time_stamp_information")
    val appendTimeStampInformationType by
        toggle(
            default = true,
            key = "revanced_append_time_stamp_information_type",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val appendTimeStampInformationPlaybackSpeedMenuType by
        choice(
            default = "CUSTOM_MODERN",
            choices =
                listOf(
                    Choice("YOUTUBE_LEGACY", YouTubeSettingsStrings.appendTimeStampInformationPlaybackSpeedMenuTypeYoutubeLegacy),
                    Choice("CUSTOM_NO_THEME", YouTubeSettingsStrings.appendTimeStampInformationPlaybackSpeedMenuTypeCustomNoTheme),
                    Choice("CUSTOM_LEGACY", YouTubeSettingsStrings.appendTimeStampInformationPlaybackSpeedMenuTypeCustomLegacy),
                    Choice("CUSTOM_MODERN", YouTubeSettingsStrings.appendTimeStampInformationPlaybackSpeedMenuTypeCustomModern),
                ),
            key = "revanced_append_time_stamp_information_playback_speed_menu_type",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val appendTimeStampInformationVideoQualityMenuType by
        toggle(
            default = true,
            key = "revanced_append_time_stamp_information_video_quality_menu_type",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val replaceTimeStampAction by toggle(default = true, key = "revanced_replace_time_stamp_action")
    val disableSeekbarChapters by toggle(default = false, key = "revanced_disable_seekbar_chapters")
    val enableCustomSeekbarColor by
        toggle(default = false, key = "revanced_enable_custom_seekbar_color")
    val customSeekbarColorPrimary by
        color(
            default = 0xFFFF0033,
            key = "revanced_custom_seekbar_color_primary",
        )
    val customSeekbarColorAccent by
        color(
            default = 0xFFFF2791,
            key = "revanced_custom_seekbar_color_accent",
        )
    val gradientSeekbarPositions by
        range(
            default = 0.7..1.0,
            key = "revanced_gradient_seekbar_positions",
            takesEffect = TakesEffect.IMMEDIATELY,
            slider = Slider(min = 0.0, max = 1.0, step = 0.001),
        )
    val enableSeekbarTapping by
        toggle(
            default = true,
            key = "revanced_enable_seekbar_tapping",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideSeekbarChapterLabel by
        toggle(default = false, key = "revanced_hide_seekbar_chapter_label")
    val hideSeekbar by toggle(default = false, key = "revanced_hide_seekbar")
    val customSeekbarThumb by
        toggle(
            default = false,
            key = "revanced_custom_seekbar_thumb",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val customSeekbarThumbFile by
        text(
            default = "",
            key = "revanced_custom_seekbar_thumb_file",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val customSeekbarThumbScaleType by
        choice(
            default = "FIT_SEEKBAR",
            choices =
                listOf(
                    Choice("FIT_SEEKBAR", YouTubeSettingsStrings.customSeekbarThumbScaleTypeFitSeekbar),
                    Choice("ORIGINAL", YouTubeSettingsStrings.customSeekbarThumbScaleTypeOriginal),
                ),
            key = "revanced_custom_seekbar_thumb_scale_type",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideSeekbarThumbnail by toggle(default = false, key = "revanced_hide_seekbar_thumbnail")
    val fullscreenLargeSeekbar by
        toggle(
            default = false,
            key = "revanced_fullscreen_large_seekbar",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideTimeStamp by toggle(default = false, key = "revanced_hide_time_stamp")
    val thumbnailPreview by
        toggle(
            default = true,
            key = "revanced_seekbar_thumbnail_preview",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val customSeekbarThumbFilePicker by action(key = "revanced_custom_seekbar_thumb_file_picker")
}
