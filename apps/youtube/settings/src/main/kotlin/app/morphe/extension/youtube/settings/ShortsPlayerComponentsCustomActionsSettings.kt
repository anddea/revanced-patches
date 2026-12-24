package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.note
import app.reseam.patch.settings.toggle

object ShortsPlayerComponentsCustomActionsSettings : SettingsGroup(YouTubeSettingsStrings) {
    val shortsCustomActionsCopyVideoUrlTimestamp by
        toggle(
            default = false,
            key = "revanced_shorts_custom_actions_copy_video_url_timestamp",
            icon = PreferenceIcons.icon("revanced_overlay_button_copy_video_url_timestamp"),
        )
    val shortsCustomActionsCopyVideoUrl by
        toggle(
            default = false,
            key = "revanced_shorts_custom_actions_copy_video_url",
            icon = PreferenceIcons.icon("revanced_overlay_button_copy_video_url"),
        )
    val shortsCustomActionsExternalDownloader by
        toggle(
            default = false,
            key = "revanced_shorts_custom_actions_external_downloader",
            icon = PreferenceIcons.icon("revanced_overlay_button_external_downloader"),
        )
    val shortsCustomActionsOpenVideo by
        toggle(
            default = false,
            key = "revanced_shorts_custom_actions_open_video",
            icon = PreferenceIcons.icon("revanced_preference_screen_player"),
        )
    val shortsCustomActionsSpeedDialog by
        toggle(
            default = false,
            key = "revanced_shorts_custom_actions_speed_dialog",
            icon = PreferenceIcons.icon("revanced_overlay_button_speed_dialog"),
        )
    val shortsCustomActionsVoiceOverTranslation by
        toggle(default = false, key = "revanced_shorts_custom_actions_voice_over_translation")
    val shortsCustomActionsRepeatState by
        toggle(
            default = false,
            key = "revanced_shorts_custom_actions_repeat_state",
            icon = PreferenceIcons.icon("revanced_overlay_button_always_repeat"),
        )
    val shortsCustomActionsAbout by note(key = "revanced_shorts_custom_actions_about_about")
}
