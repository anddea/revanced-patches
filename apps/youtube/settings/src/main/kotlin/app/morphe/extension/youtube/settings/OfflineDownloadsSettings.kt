package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Slider
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.number
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object OfflineDownloadsSettings : SettingsGroup(YouTubeSettingsStrings) {
    val offlineUseYoutubePlayer by
        toggle(
            default = true,
            key = "revanced_offline_use_youtube_player",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val offlineAspectMode by
        text(
            default = "FIT",
            key = "revanced_offline_aspect_mode",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val offlineRemainingTime by
        toggle(
            default = false,
            key = "revanced_offline_remaining_time",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val offlineSubtitlesInclude by
        toggle(
            default = false,
            key = "revanced_offline_subtitles_include",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val offlineSponsorblockInclude by
        toggle(
            default = false,
            key = "revanced_offline_sponsorblock_include",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val offlineVoiceOverInclude by
        toggle(
            default = false,
            key = "revanced_offline_voice_over_include",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val offlineSubtitlesLanguages by
        text(
            default = "",
            key = "revanced_offline_subtitles_languages",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val offlineSubtitlesFormat by
        text(
            default = "srt",
            key = "revanced_offline_subtitles_format",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val offlineSubtitlesStyle by
        text(
            default = "1,0,0,60,1,,v2,50,0,#FFFFFF",
            key = "revanced_offline_subtitles_style",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val offlineCodecH264 by
        toggle(
            default = true,
            key = "revanced_offline_codec_h264",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val offlineCodecVp9 by
        toggle(
            default = true,
            key = "revanced_offline_codec_vp9",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val offlineCodecAv1 by
        toggle(
            default = true,
            key = "revanced_offline_codec_av1",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val offlineAudioOpus by
        toggle(
            default = true,
            key = "revanced_offline_audio_opus",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val offlineAudioAac by
        toggle(
            default = true,
            key = "revanced_offline_audio_aac",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val offlineShowFormatIds by
        toggle(
            default = false,
            key = "revanced_offline_show_format_ids",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val offlineShowOptionIcons by
        toggle(
            default = false,
            key = "revanced_offline_show_option_icons",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val offlineMinHeight by
        number(
            slider = Slider(144.0, 4320.0, 1.0),
            default = 144.0,
            key = "revanced_offline_min_height",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val offlineMaxHeight by
        number(
            slider = Slider(144.0, 4320.0, 1.0),
            default = 4320.0,
            key = "revanced_offline_max_height",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val downloadAudioLanguage by
        text(
            default = "",
            key = "revanced_download_audio_language",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val offlineSpeedLimit by
        number(
            slider = Slider(0.0, 100000.0, 1.0),
            default = 0.0,
            key = "revanced_offline_speed_limit",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val offlineVideoFolder by
        text(
            default = "RVX/Video",
            key = "revanced_offline_video_folder",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val offlineAudioFolder by
        text(
            default = "RVX/Audio",
            key = "revanced_offline_audio_folder",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val offlineThumbnailFolder by
        text(
            default = "RVX/Thumbnails",
            key = "revanced_offline_thumbnail_folder",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val offlineSaveThumbnail by
        toggle(
            default = false,
            key = "revanced_offline_save_thumbnail",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val offlineFileNameVideoId by
        toggle(
            default = true,
            key = "revanced_offline_file_name_video_id",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val markDownloadsAsWatched by
        toggle(
            default = false,
            key = "revanced_mark_downloads_as_watched",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val doubleTapSeekForward by
        number(
            default = 0.0,
            key = "revanced_double_tap_seek_forward",
            slider = Slider(0.0, 120.0, 1.0),
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val doubleTapSeekBackward by
        number(
            default = 0.0,
            key = "revanced_double_tap_seek_backward",
            slider = Slider(0.0, 120.0, 1.0),
            takesEffect = TakesEffect.IMMEDIATELY,
        )
}
