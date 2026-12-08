package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Slider
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.action
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.note
import app.reseam.patch.settings.number
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object VoiceOverTranslationYandexSettings : SettingsGroup(YouTubeSettingsStrings) {
    val votEnabled by
        toggle(default = false, key = "vot_enabled", takesEffect = TakesEffect.IMMEDIATELY)
    val votSourceLanguage by
        choice(
            default = "auto",
            choices =
                listOf(
                    Choice("auto", YouTubeSettingsStrings.votLangAuto),
                    Choice("en", YouTubeSettingsStrings.languageEn),
                    Choice("ru", YouTubeSettingsStrings.languageRu),
                    Choice("de", YouTubeSettingsStrings.languageDe),
                    Choice("fr", YouTubeSettingsStrings.languageFr),
                    Choice("es", YouTubeSettingsStrings.languageEs),
                    Choice("it", YouTubeSettingsStrings.languageIt),
                    Choice("ja", YouTubeSettingsStrings.languageJa),
                    Choice("ko", YouTubeSettingsStrings.languageKo),
                    Choice("zh", YouTubeSettingsStrings.languageZh),
                ),
            key = "vot_source_language",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val votTargetLanguage by
        choice(
            default = "ru",
            choices =
                listOf(
                    Choice("ru", YouTubeSettingsStrings.languageRu),
                    Choice("en", YouTubeSettingsStrings.languageEn),
                    Choice("kk", YouTubeSettingsStrings.languageKk),
                ),
            key = "vot_target_language",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val votAutoTranslate by
        toggle(default = false, key = "vot_auto_translate", takesEffect = TakesEffect.IMMEDIATELY)
    val votPauseVideoWhilePreparingTranslation by
        toggle(
            default = false,
            key = "vot_pause_video_while_preparing_translation",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val votTranslationVolume by
        number(
            default = 100.0,
            key = "vot_translation_volume",
            slider = Slider(0.0, 100.0, 1.0, "%"),
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val votOriginalAudioVolume by
        number(
            default = 20.0,
            key = "vot_original_audio_volume",
            slider = Slider(0.0, 100.0, 1.0, "%"),
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val votUseLiveVoices by
        toggle(default = true, key = "vot_use_live_voices", takesEffect = TakesEffect.IMMEDIATELY)
    val votProxyUrl by
        text(
            default = "vot-worker.eu.cc",
            key = "vot_proxy_url",
            takesEffect = TakesEffect.IMMEDIATELY,
            showValue = false,
        )
    val votAudioProxyEnabled by
        toggle(
            default = false,
            key = "vot_audio_proxy_enabled",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val votOauthToken by
        text(default = "", key = "vot_oauth_token", takesEffect = TakesEffect.IMMEDIATELY)
    val votOauthDisplayName by
        text(default = "", key = "vot_oauth_display_name", takesEffect = TakesEffect.IMMEDIATELY)
    val votOauthTokenExpiresAt by
        text(
            default = "0",
            key = "vot_oauth_token_expires_at",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val votProxyUrlFetch by action(key = "vot_proxy_url_fetch")
    val votOauthSignIn by action(key = "vot_oauth_sign_in")
    val votAbout by note(key = "revanced_vot_about")
    val votCredits by note(key = "revanced_vot_credits")
}
