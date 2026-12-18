package app.morphe.extension.shared.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.action
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object BaseAppSettings : SettingsGroup(SharedSettingsStrings) {
    val debug by
        toggle(
            default = false,
            key = "revanced_debug",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = SharedPreferenceIcons.icon("revanced_debug"),
        )
    val debugProtobuffer by
        toggle(
            default = false,
            key = "revanced_debug_protobuffer",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val debugSpannable by
        toggle(
            default = false,
            key = "revanced_debug_spannable",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val debugToastOnError by
        toggle(
            default = false,
            key = "revanced_debug_toast_on_error",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val settingsInitialized by
        toggle(
            default = false,
            key = "revanced_settings_initialized",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val gmsShowDialog by
        toggle(
            default = true,
            key = "revanced_gms_show_dialog",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val revancedLanguage by
        choice(
            default = "DEFAULT",
            key = "revanced_language",
            icon = SharedPreferenceIcons.icon("revanced_language"),
            choices =
                listOf(
                    Choice("DEFAULT", SharedSettingsStrings.revancedLanguageDefault),
                    Choice("GA", SharedSettingsStrings.revancedLanguageGa),
                    Choice("AF", SharedSettingsStrings.revancedLanguageAf),
                    Choice("AM", SharedSettingsStrings.revancedLanguageAm),
                    Choice("AR", SharedSettingsStrings.revancedLanguageAr),
                    Choice("AS", SharedSettingsStrings.revancedLanguageAs),
                    Choice("AZ", SharedSettingsStrings.revancedLanguageAz),
                    Choice("BE", SharedSettingsStrings.revancedLanguageBe),
                    Choice("BG", SharedSettingsStrings.revancedLanguageBg),
                    Choice("BN", SharedSettingsStrings.revancedLanguageBn),
                    Choice("BS", SharedSettingsStrings.revancedLanguageBs),
                    Choice("CA", SharedSettingsStrings.revancedLanguageCa),
                    Choice("CS", SharedSettingsStrings.revancedLanguageCs),
                    Choice("DA", SharedSettingsStrings.revancedLanguageDa),
                    Choice("DE", SharedSettingsStrings.revancedLanguageDe),
                    Choice("EL", SharedSettingsStrings.revancedLanguageEl),
                    Choice("EN", SharedSettingsStrings.revancedLanguageEn),
                    Choice("ES", SharedSettingsStrings.revancedLanguageEs),
                    Choice("ET", SharedSettingsStrings.revancedLanguageEt),
                    Choice("EU", SharedSettingsStrings.revancedLanguageEu),
                    Choice("FA", SharedSettingsStrings.revancedLanguageFa),
                    Choice("FI", SharedSettingsStrings.revancedLanguageFi),
                    Choice("FR", SharedSettingsStrings.revancedLanguageFr),
                    Choice("GL", SharedSettingsStrings.revancedLanguageGl),
                    Choice("GU", SharedSettingsStrings.revancedLanguageGu),
                    Choice("HE", SharedSettingsStrings.revancedLanguageHe),
                    Choice("HI", SharedSettingsStrings.revancedLanguageHi),
                    Choice("HR", SharedSettingsStrings.revancedLanguageHr),
                    Choice("HU", SharedSettingsStrings.revancedLanguageHu),
                    Choice("HY", SharedSettingsStrings.revancedLanguageHy),
                    Choice("ID", SharedSettingsStrings.revancedLanguageId),
                    Choice("IS", SharedSettingsStrings.revancedLanguageIs),
                    Choice("IT", SharedSettingsStrings.revancedLanguageIt),
                    Choice("JA", SharedSettingsStrings.revancedLanguageJa),
                    Choice("KA", SharedSettingsStrings.revancedLanguageKa),
                    Choice("KK", SharedSettingsStrings.revancedLanguageKk),
                    Choice("KM", SharedSettingsStrings.revancedLanguageKm),
                    Choice("KN", SharedSettingsStrings.revancedLanguageKn),
                    Choice("KO", SharedSettingsStrings.revancedLanguageKo),
                    Choice("KY", SharedSettingsStrings.revancedLanguageKy),
                    Choice("LO", SharedSettingsStrings.revancedLanguageLo),
                    Choice("LT", SharedSettingsStrings.revancedLanguageLt),
                    Choice("LV", SharedSettingsStrings.revancedLanguageLv),
                    Choice("MK", SharedSettingsStrings.revancedLanguageMk),
                    Choice("ML", SharedSettingsStrings.revancedLanguageMl),
                    Choice("MN", SharedSettingsStrings.revancedLanguageMn),
                    Choice("MR", SharedSettingsStrings.revancedLanguageMr),
                    Choice("MS", SharedSettingsStrings.revancedLanguageMs),
                    Choice("MY", SharedSettingsStrings.revancedLanguageMy),
                    Choice("NB", SharedSettingsStrings.revancedLanguageNb),
                    Choice("NE", SharedSettingsStrings.revancedLanguageNe),
                    Choice("NL", SharedSettingsStrings.revancedLanguageNl),
                    Choice("OR", SharedSettingsStrings.revancedLanguageOr),
                    Choice("PA", SharedSettingsStrings.revancedLanguagePa),
                    Choice("PL", SharedSettingsStrings.revancedLanguagePl),
                    Choice("PT", SharedSettingsStrings.revancedLanguagePt),
                    Choice("RO", SharedSettingsStrings.revancedLanguageRo),
                    Choice("RU", SharedSettingsStrings.revancedLanguageRu),
                    Choice("SI", SharedSettingsStrings.revancedLanguageSi),
                    Choice("SK", SharedSettingsStrings.revancedLanguageSk),
                    Choice("SL", SharedSettingsStrings.revancedLanguageSl),
                    Choice("SQ", SharedSettingsStrings.revancedLanguageSq),
                    Choice("SR", SharedSettingsStrings.revancedLanguageSr),
                    Choice("SV", SharedSettingsStrings.revancedLanguageSv),
                    Choice("SW", SharedSettingsStrings.revancedLanguageSw),
                    Choice("TA", SharedSettingsStrings.revancedLanguageTa),
                    Choice("TE", SharedSettingsStrings.revancedLanguageTe),
                    Choice("TH", SharedSettingsStrings.revancedLanguageTh),
                    Choice("TL", SharedSettingsStrings.revancedLanguageTl),
                    Choice("TR", SharedSettingsStrings.revancedLanguageTr),
                    Choice("UK", SharedSettingsStrings.revancedLanguageUk),
                    Choice("UR", SharedSettingsStrings.revancedLanguageUr),
                    Choice("UZ", SharedSettingsStrings.revancedLanguageUz),
                    Choice("VI", SharedSettingsStrings.revancedLanguageVi),
                    Choice("ZH", SharedSettingsStrings.revancedLanguageZh),
                    Choice("ZU", SharedSettingsStrings.revancedLanguageZu),
                ),
        )
    val spoofStreamingData by toggle(default = true, key = "revanced_spoof_streaming_data")
    val spoofStreamingDataUseJs by
        toggle(default = true, key = "revanced_spoof_streaming_data_use_js")
    val enableCommentsScrollTop by
        toggle(default = true, key = "revanced_enable_comments_scroll_top")
    val hideCommentsInformationButton by
        toggle(
            default = false,
            key = "revanced_hide_comments_information_button",
            icon = SharedPreferenceIcons.icon("settings_header_about_youtube_music"),
        )
    val hideFullscreenAds by toggle(default = true, key = "revanced_hide_fullscreen_ads")
    val hidePromotionAlertBanner by
        toggle(
            default = true,
            key = "revanced_hide_promotion_alert_banner",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val disableAutoCaptions by
        toggle(
            default = false,
            key = "revanced_disable_auto_captions",
            icon = SharedPreferenceIcons.icon("captions_key"),
        )
    val disableDrcAudio by
        toggle(
            default = false,
            key = "revanced_disable_drc_audio",
            icon = SharedPreferenceIcons.icon("revanced_disable_drc_audio"),
        )
    val disableQuicProtocol by
        toggle(
            default = false,
            key = "revanced_disable_quic_protocol",
            icon = SharedPreferenceIcons.icon("revanced_disable_quic_protocol"),
        )
    val enableOpusCodec by
        toggle(
            default = true,
            key = "revanced_enable_opus_codec",
            icon = SharedPreferenceIcons.icon("revanced_enable_opus_codec"),
        )
    val bypassImageRegionRestrictions by
        toggle(
            default = false,
            key = "revanced_bypass_image_region_restrictions",
            icon = SharedPreferenceIcons.icon("revanced_bypass_image_region_restrictions"),
        )
    val watchHistoryType by
        choice(
            default = "REPLACE",
            key = "revanced_watch_history_type",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = SharedPreferenceIcons.icon("revanced_watch_history_type"),
            choices =
                listOf(
                    Choice("ORIGINAL", SharedSettingsStrings.watchHistoryTypeOriginal),
                    Choice("REPLACE", SharedSettingsStrings.watchHistoryTypeReplace),
                    Choice("BLOCK", SharedSettingsStrings.watchHistoryTypeBlock),
                ),
        )
    val returnYoutubeUsernameEnabled by
        toggle(default = false, key = "revanced_return_youtube_username_enabled")
    val returnYoutubeUsernameDisplayFormat by
        choice(
            default = "USERNAME_ONLY",
            key = "revanced_return_youtube_username_display_format",
            choices =
                listOf(
                    Choice(
                        "USERNAME_ONLY",
                        SharedSettingsStrings.returnYoutubeUsernameDisplayFormatUsernameOnly,
                    ),
                    Choice(
                        "USERNAME_HANDLE",
                        SharedSettingsStrings.returnYoutubeUsernameDisplayFormatUsernameHandle,
                    ),
                    Choice(
                        "HANDLE_USERNAME",
                        SharedSettingsStrings.returnYoutubeUsernameDisplayFormatHandleUsername,
                    ),
                ),
        )
    val returnYoutubeUsernameYoutubeDataApiV3DeveloperKey by
        text(
            default = "",
            key = "revanced_return_youtube_username_youtube_data_api_v3_developer_key",
            showValue = false,
        )
    val settingsSearchHistory by
        toggle(
            default = true,
            key = "revanced_settings_search_history",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = SharedPreferenceIcons.icon("history_key"),
        )
    val showSliderSummaries by
        toggle(
            default = true,
            key = "revanced_settings_show_slider_summaries",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = SharedPreferenceIcons.icon("revanced_preference_screen_seekbar"),
        )
    val settingsSearchEntries by text(default = "", key = "revanced_settings_search_entries")
    val settingsDisableBoldIcons by
        toggle(default = false, key = "revanced_settings_disable_bold_icons")
    val bypassImageRegionRestrictionsDomain by
        text(default = "yt4.ggpht.com", key = "revanced_bypass_image_region_restrictions_domain")
    val defaultAppSettings by
        action(
            key = "revanced_default_app_settings",
            icon = SharedPreferenceIcons.icon("revanced_preference_screen_settings_menu"),
        )
    val gmsCoreSettings by
        action(key = "gms_core_settings", icon = SharedPreferenceIcons.icon("gms_core_settings"))
    val returnYoutubeUsernameYoutubeDataApiV3About by
        action(key = "revanced_return_youtube_username_youtube_data_api_v3_about")
}
