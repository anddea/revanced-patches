package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Slider
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.Verbatim
import app.reseam.patch.settings.action
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.number
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object VoiceOverTranslationGoogleSettings : SettingsGroup(YouTubeSettingsStrings) {
    val googleVotEnabled by toggle(default = false, key = "revanced_vot_enabled")
    val googleVotAutoTranslate by
        toggle(
            default = false,
            key = "revanced_vot_auto_translate",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val googleVotPauseWhilePreparing by
        toggle(
            default = false,
            key = "revanced_vot_pause_while_preparing",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val googleVotSessionEnabled by
        toggle(
            default = false,
            key = "revanced_vot_session_enabled",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val googleVotCaptionLanguage by
        choice(
            default = "app",
            choices =
                listOf(
                    Choice("app", YouTubeSettingsStrings.languageDefault),
                    Choice("af-ZA", Verbatim("Afrikaans")),
                    Choice("az-AZ", Verbatim("Azərbaycan")),
                    Choice("ms-MY", Verbatim("Bahasa Melayu")),
                    Choice("jv-ID", Verbatim("Basa Jawa")),
                    Choice("su-ID", Verbatim("Basa Sunda")),
                    Choice("nb-NO", Verbatim("Bokmål")),
                    Choice("bg-BG", Verbatim("Български")),
                    Choice("bs-BA", Verbatim("Bosanski")),
                    Choice("ca-ES", Verbatim("Català")),
                    Choice("cs-CZ", Verbatim("Čeština")),
                    Choice("sr-RS", Verbatim("Српски")),
                    Choice("cy-GB", Verbatim("Cymraeg")),
                    Choice("da-DK", Verbatim("Dansk")),
                    Choice("de-DE", Verbatim("Deutsch")),
                    Choice("et-EE", Verbatim("Eesti")),
                    Choice("el-GR", Verbatim("Ελληνικά")),
                    Choice("en-US", Verbatim("English")),
                    Choice("es-ES", Verbatim("Español")),
                    Choice("fil-PH", Verbatim("Filipino")),
                    Choice("fr-FR", Verbatim("Français")),
                    Choice("ga-IE", Verbatim("Gaeilge")),
                    Choice("gl-ES", Verbatim("Galego")),
                    Choice("hr-HR", Verbatim("Hrvatski")),
                    Choice("id-ID", Verbatim("Indonesia")),
                    Choice("zu-ZA", Verbatim("isiZulu")),
                    Choice("is-IS", Verbatim("Íslenska")),
                    Choice("it-IT", Verbatim("Italiano")),
                    Choice("sw-TZ", Verbatim("Kiswahili")),
                    Choice("kk-KZ", Verbatim("Қазақша")),
                    Choice("lv-LV", Verbatim("Latviešu")),
                    Choice("lt-LT", Verbatim("Lietuvių")),
                    Choice("mk-MK", Verbatim("Македонски")),
                    Choice("hu-HU", Verbatim("Magyar")),
                    Choice("mt-MT", Verbatim("Malti")),
                    Choice("mn-MN", Verbatim("Монгол")),
                    Choice("nl-NL", Verbatim("Nederlands")),
                    Choice("uz-UZ", Verbatim("Oʻzbekcha")),
                    Choice("pl-PL", Verbatim("Polski")),
                    Choice("pt-BR", Verbatim("Português (Brasil)")),
                    Choice("pt-PT", Verbatim("Português (Portugal)")),
                    Choice("ro-RO", Verbatim("Română")),
                    Choice("sq-AL", Verbatim("Shqip")),
                    Choice("sk-SK", Verbatim("Slovenčina")),
                    Choice("sl-SI", Verbatim("Slovenščina")),
                    Choice("so-SO", Verbatim("Soomaali")),
                    Choice("fi-FI", Verbatim("Suomi")),
                    Choice("sv-SE", Verbatim("Svenska")),
                    Choice("vi-VN", Verbatim("Tiếng Việt")),
                    Choice("tr-TR", Verbatim("Türkçe")),
                    Choice("ru-RU", Verbatim("Русский")),
                    Choice("uk-UA", Verbatim("Українська")),
                    Choice("am-ET", Verbatim("አማርኛ")),
                    Choice("ar-EG", Verbatim("العربية")),
                    Choice("bn-BD", Verbatim("বাংলা")),
                    Choice("fa-IR", Verbatim("فارسی")),
                    Choice("gu-IN", Verbatim("ગુજરાતી")),
                    Choice("he-IL", Verbatim("עברית")),
                    Choice("hi-IN", Verbatim("हिन्दी")),
                    Choice("iu-CA", Verbatim("ᐃᓄᒃᑎᑐᑦ")),
                    Choice("ka-GE", Verbatim("ქართული")),
                    Choice("km-KH", Verbatim("ភាសាខ្មែរ")),
                    Choice("kn-IN", Verbatim("ಕನ್ನಡ")),
                    Choice("lo-LA", Verbatim("ລາວ")),
                    Choice("ml-IN", Verbatim("മലയാളം")),
                    Choice("mr-IN", Verbatim("मराठी")),
                    Choice("my-MM", Verbatim("မြန်မာစာ")),
                    Choice("ne-NP", Verbatim("नेपाली")),
                    Choice("ps-AF", Verbatim("پښتو")),
                    Choice("si-LK", Verbatim("සිංහල")),
                    Choice("ta-IN", Verbatim("தமிழ்")),
                    Choice("te-IN", Verbatim("తెలుగు")),
                    Choice("th-TH", Verbatim("ไทย")),
                    Choice("ur-PK", Verbatim("اردو")),
                    Choice("ja-JP", Verbatim("日本語")),
                    Choice("ko-KR", Verbatim("한국어")),
                    Choice("zh-CN", Verbatim("中文")),
                ),
            key = "revanced_vot_caption_language",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val googleVotTtsVoiceType by
        text(
            default = "auto",
            key = "revanced_vot_tts_voice_type",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val googleVotOriginalAudioVolume by
        number(
            default = 50.0,
            key = "revanced_vot_original_audio_volume",
            slider = Slider(0.0, 100.0, 10.0, "%"),
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val googleVotTranslationVolume by
        number(
            default = 100.0,
            key = "revanced_vot_translation_volume",
            slider = Slider(0.0, 100.0, 10.0, "%"),
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val googleVotMaxSpeechRate by
        number(
            default = 1.5,
            key = "revanced_vot_max_speech_rate",
            slider = Slider(1.0, 1.5, 0.1, "x"),
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val googleVotTranslationService by
        choice(
            default = "google",
            choices =
                listOf(
                    Choice("google", YouTubeSettingsStrings.votServiceGoogle),
                    Choice("openrouter", YouTubeSettingsStrings.votServiceOpenrouter),
                    Choice("mymemory", YouTubeSettingsStrings.votServiceMymemory),
                ),
            key = "revanced_vot_translation_service",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val googleVotOpenrouterApiKey by
        text(
            default = "",
            key = "revanced_vot_openrouter_api_key",
            takesEffect = TakesEffect.IMMEDIATELY,
            showValue = false,
        )
    val googleVotOpenrouterModel by
        text(
            default = "mistralai/mistral-nemo",
            key = "revanced_vot_openrouter_model",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val googleVotOpenrouterModelDialog by action(key = "revanced_vot_openrouter_model_dialog")
    val googleVotMymemoryEmail by
        text(
            default = "",
            key = "revanced_vot_mymemory_email",
            takesEffect = TakesEffect.IMMEDIATELY,
            showValue = false,
        )
    val googleVotUseNativeTts by
        toggle(
            default = false,
            key = "revanced_vot_use_native_tts",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val googleVotShowHttpErrorDialog by
        toggle(
            default = true,
            key = "revanced_vot_show_http_error_dialog",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val googleVotHideExportWarning by
        toggle(
            default = false,
            key = "revanced_vot_hide_export_warning",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val votOpenrouterInfo by action(key = "revanced_vot_openrouter_info")
    val votMymemoryInfo by action(key = "revanced_vot_mymemory_info")
}
