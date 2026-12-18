package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Slider
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.Verbatim
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.color
import app.reseam.patch.settings.note
import app.reseam.patch.settings.number
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object LiveChatTranslationSettings : SettingsGroup(YouTubeSettingsStrings) {
    val liveChatTranslate by
        toggle(
            default = false,
            key = "revanced_live_chat_translate",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val liveChatTranslateLanguage by
        choice(
            default = "default",
            choices =
                listOf(
                    Choice("default", YouTubeSettingsStrings.languageDefault),
                    Choice("ko", Verbatim("한국어")),
                    Choice("en", Verbatim("English")),
                    Choice("ja", Verbatim("日本語")),
                    Choice("af", Verbatim("Afrikaans")),
                    Choice("az", Verbatim("Azərbaycan")),
                    Choice("ms", Verbatim("Bahasa Melayu")),
                    Choice("jv", Verbatim("Basa Jawa")),
                    Choice("su", Verbatim("Basa Sunda")),
                    Choice("nb", Verbatim("Bokmål")),
                    Choice("bg", Verbatim("Български")),
                    Choice("bs", Verbatim("Bosanski")),
                    Choice("ca", Verbatim("Català")),
                    Choice("cs", Verbatim("Čeština")),
                    Choice("sr", Verbatim("Српски")),
                    Choice("cy", Verbatim("Cymraeg")),
                    Choice("da", Verbatim("Dansk")),
                    Choice("de", Verbatim("Deutsch")),
                    Choice("et", Verbatim("Eesti")),
                    Choice("el", Verbatim("Ελληνικά")),
                    Choice("es", Verbatim("Español")),
                    Choice("fil", Verbatim("Filipino")),
                    Choice("fr", Verbatim("Français")),
                    Choice("ga", Verbatim("Gaeilge")),
                    Choice("gl", Verbatim("Galego")),
                    Choice("hr", Verbatim("Hrvatski")),
                    Choice("id", Verbatim("Indonesia")),
                    Choice("zu", Verbatim("isiZulu")),
                    Choice("is", Verbatim("Íslenska")),
                    Choice("it", Verbatim("Italiano")),
                    Choice("sw", Verbatim("Kiswahili")),
                    Choice("kk", Verbatim("Қазақша")),
                    Choice("lv", Verbatim("Latviešu")),
                    Choice("lt", Verbatim("Lietuvių")),
                    Choice("mk", Verbatim("Македонски")),
                    Choice("hu", Verbatim("Magyar")),
                    Choice("mt", Verbatim("Malti")),
                    Choice("mn", Verbatim("Монгол")),
                    Choice("nl", Verbatim("Nederlands")),
                    Choice("uz", Verbatim("Oʻzbekcha")),
                    Choice("pl", Verbatim("Polski")),
                    Choice("pt-BR", Verbatim("Português (Brasil)")),
                    Choice("pt-PT", Verbatim("Português (Portugal)")),
                    Choice("ro", Verbatim("Română")),
                    Choice("sq", Verbatim("Shqip")),
                    Choice("sk", Verbatim("Slovenčina")),
                    Choice("sl", Verbatim("Slovenščina")),
                    Choice("so", Verbatim("Soomaali")),
                    Choice("fi", Verbatim("Suomi")),
                    Choice("sv", Verbatim("Svenska")),
                    Choice("vi", Verbatim("Tiếng Việt")),
                    Choice("tr", Verbatim("Türkçe")),
                    Choice("ru", Verbatim("Русский")),
                    Choice("uk", Verbatim("Українська")),
                    Choice("am", Verbatim("አማርኛ")),
                    Choice("bn", Verbatim("বাংলা")),
                    Choice("gu", Verbatim("ગુજરાતી")),
                    Choice("hi", Verbatim("हिन्दी")),
                    Choice("iu", Verbatim("ᐃᓄᒃᑎᑐᑦ")),
                    Choice("ka", Verbatim("ქართული")),
                    Choice("km", Verbatim("ភាសាខ្មែរ")),
                    Choice("kn", Verbatim("ಕನ್ನಡ")),
                    Choice("lo", Verbatim("ລາວ")),
                    Choice("ml", Verbatim("മലയാളം")),
                    Choice("mr", Verbatim("मराठी")),
                    Choice("my", Verbatim("မြန်မာစာ")),
                    Choice("ne", Verbatim("नेपाली")),
                    Choice("si", Verbatim("සිංහල")),
                    Choice("ta", Verbatim("தமிழ்")),
                    Choice("te", Verbatim("తెలుగు")),
                    Choice("th", Verbatim("ไทย")),
                    Choice("zh-CN", Verbatim("中文 (简体)")),
                    Choice("zh-TW", Verbatim("中文 (繁體)")),
                    Choice("ar", Verbatim("العربية")),
                    Choice("fa", Verbatim("فارسی")),
                    Choice("he", Verbatim("עברית")),
                    Choice("ps", Verbatim("پښتو")),
                    Choice("ur", Verbatim("اردو")),
                ),
            key = "revanced_live_chat_translate_language",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val liveChatTranslateExclude by
        text(
            default = "",
            key = "revanced_live_chat_translate_exclude",
            takesEffect = TakesEffect.IMMEDIATELY,
            showValue = false,
        )
    val liveChatTranslateProvider by
        choice(
            default = "GOOGLE",
            choices =
                listOf(
                    Choice("GOOGLE", YouTubeSettingsStrings.liveChatTranslateProviderGoogle),
                    Choice("DEEPL", YouTubeSettingsStrings.liveChatTranslateProviderDeepl),
                ),
            key = "revanced_live_chat_translate_provider",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val liveChatTranslateDeeplApiKey by
        text(
            default = "",
            key = "revanced_live_chat_translate_deepl_api_key",
            takesEffect = TakesEffect.IMMEDIATELY,
            showValue = false,
        )
    val liveChatTranslateCopyButton by
        toggle(
            default = false,
            key = "revanced_live_chat_translate_copy_button",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val liveChatTranslateStyle by
        choice(
            default = "ORIGINAL_AND_TRANSLATED",
            choices =
                listOf(
                    Choice("TRANSLATED_ONLY", YouTubeSettingsStrings.liveChatTranslateStyleTranslatedOnly),
                    Choice("ORIGINAL_AND_TRANSLATED", YouTubeSettingsStrings.liveChatTranslateStyleOriginalAndTranslated),
                    Choice("TRANSLATED_AND_ORIGINAL", YouTubeSettingsStrings.liveChatTranslateStyleTranslatedAndOriginal),
                ),
            key = "revanced_live_chat_translate_style",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val liveChatTranslateBold by
        toggle(
            default = false,
            key = "revanced_live_chat_translate_bold",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val liveChatTranslateUseColor by
        toggle(
            default = true,
            key = "revanced_live_chat_translate_use_color",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val liveChatTranslateColor by
        color(
            default = 0xFF38BDF8,
            key = "revanced_live_chat_translate_color",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val liveChatTranslateMaxLength by
        number(
            default = 500.0,
            key = "revanced_live_chat_translate_max_length",
            slider = Slider(20.0, 500.0, 20.0, maxLabel = YouTubeSettingsStrings.liveChatTranslateMaxLengthNoLimit, dialog = true),
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val playbackBufferSize by
        choice(
            default = "DEFAULT",
            choices =
                listOf(
                    Choice("DEFAULT", YouTubeSettingsStrings.playbackBufferSizeDefault),
                    Choice("LOW", YouTubeSettingsStrings.playbackBufferSizeLow),
                    Choice("MEDIUM", YouTubeSettingsStrings.playbackBufferSizeMedium),
                    Choice("MAXIMUM", YouTubeSettingsStrings.playbackBufferSizeMaximum),
                ),
            key = "revanced_playback_buffer_size",
            icon = PreferenceIcons.icon("revanced_playback_buffer_size"),
        )
    val restoreOriginalTitles by toggle(default = false, key = "revanced_restore_original_titles")
    val spoofVideoStreamsClientType by
        choice(
            default = "TV_SABR",
            choices =
                listOf(
                    Choice("ANDROID_MUSIC_NO_SDK", YouTubeSettingsStrings.spoofVideoStreamsClientTypeAndroidMusicNoSdk),
                    Choice("ANDROID_MUSIC_REEL", YouTubeSettingsStrings.spoofVideoStreamsClientTypeAndroidMusicReel),
                    Choice("ANDROID_VR_SABR", YouTubeSettingsStrings.spoofVideoStreamsClientTypeAndroidVrSabr),
                    Choice("ANDROID_VR_DASH", YouTubeSettingsStrings.spoofVideoStreamsClientTypeAndroidVrDash),
                    Choice("ANDROID_VR_EXPERIMENTAL", YouTubeSettingsStrings.spoofVideoStreamsClientTypeAndroidVrExperimental),
                    Choice("ANDROID_XR_SABR", YouTubeSettingsStrings.spoofVideoStreamsClientTypeAndroidXrSabr),
                    Choice("ANDROID_XR_DASH", YouTubeSettingsStrings.spoofVideoStreamsClientTypeAndroidXrDash),
                    Choice("ANDROID_XR_EXPERIMENTAL", YouTubeSettingsStrings.spoofVideoStreamsClientTypeAndroidXrExperimental),
                    Choice("ANDROID_CREATOR", YouTubeSettingsStrings.spoofVideoStreamsClientTypeAndroidCreator),
                    Choice("TV_SABR", YouTubeSettingsStrings.spoofVideoStreamsClientTypeTvSabr),
                    Choice("TV_SABR_WII_U", YouTubeSettingsStrings.spoofVideoStreamsClientTypeTvSabrWiiU),
                    Choice("TV_DASH", YouTubeSettingsStrings.spoofVideoStreamsClientTypeTvDash),
                    Choice("TV_SIMPLY", YouTubeSettingsStrings.spoofVideoStreamsClientTypeTvSimply),
                    Choice("MWEB", YouTubeSettingsStrings.spoofVideoStreamsClientTypeMweb),
                    Choice("VISIONOS_1_03", YouTubeSettingsStrings.spoofVideoStreamsClientTypeVisionos103),
                    Choice("VISIONOS_1_02", YouTubeSettingsStrings.spoofVideoStreamsClientTypeVisionos102),
                    Choice("VISIONOS_1_06", YouTubeSettingsStrings.spoofVideoStreamsClientTypeVisionos106),
                    Choice("VISIONOS_1_06_AV1", YouTubeSettingsStrings.spoofVideoStreamsClientTypeVisionos106Av1),
                    Choice("ANDROID", YouTubeSettingsStrings.spoofVideoStreamsClientTypeAndroid),
                    Choice("GET_CHANNEL_FROM_ID", YouTubeSettingsStrings.spoofVideoStreamsClientTypeGetChannelFromId),
                    Choice("SAVE_TO_WATCH_LATER", YouTubeSettingsStrings.spoofVideoStreamsClientTypeSaveToWatchLater),
                ),
            key = "revanced_spoof_video_streams_client_type",
        )
    val forceAvcCodec by toggle(default = false, key = "revanced_force_avc_codec")
    val videoQualityPrioritize by toggle(default = true, key = "revanced_video_quality_prioritize")
    val debugSavePushNotifications by
        toggle(
            default = false,
            key = "revanced_debug_save_push_notifications",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("notification_key"),
        )
    val spoofVideoStreamsAbout by note(key = "revanced_spoof_video_streams_about")
}
