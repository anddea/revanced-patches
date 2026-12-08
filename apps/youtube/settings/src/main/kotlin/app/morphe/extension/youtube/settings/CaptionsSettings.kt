package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.action
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object CaptionsSettings : SettingsGroup(YouTubeSettingsStrings) {
    val autoTranslateAdditionalLanguages by
        toggle(
            default = true,
            key = "revanced_auto_translate_additional_languages",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val preferredCaptionLanguage by text(default = "off", key = "revanced_preferred_caption_language")
    val preferredCaptionLanguageDialog by
        action(
            key = "revanced_preferred_caption_language_dialog",
            icon = PreferenceIcons.icon("captions_key"),
        )
    val autoCaptionsStyle by
        choice(
            default = "BOTH_ENABLED",
            choices =
                listOf(
                    Choice("BOTH_ENABLED", YouTubeSettingsStrings.autoCaptionsStyleBothEnabled),
                    Choice("BOTH_DISABLED", YouTubeSettingsStrings.autoCaptionsStyleBothDisabled),
                    Choice("WITH_VOLUME_ONLY", YouTubeSettingsStrings.autoCaptionsStyleWithVolumeOnly),
                    Choice("WITHOUT_VOLUME_ONLY", YouTubeSettingsStrings.autoCaptionsStyleWithoutVolumeOnly),
                ),
            key = "revanced_auto_captions_style",
        )
    val autoCaptionsStyleMigrated by
        toggle(
            default = false,
            key = "revanced_auto_captions_style_migrated",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val spoofVideoStreamsAv1 by toggle(default = false, key = "revanced_spoof_video_streams_av1")
}
