package app.morphe.extension.shared.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Slider
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.Verbatim
import app.reseam.patch.settings.action
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.color
import app.reseam.patch.settings.number
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object YouTubeSharedSettings : SettingsGroup(SharedSettingsStrings) {
    val settingsNewIndicatorDays by
        number(
            default = 3.0,
            key = "revanced_settings_new_indicator_days",
            slider = Slider(0.0, 30.0, 1.0, minLabel = SharedSettingsStrings.settingsNewIndicatorDaysOff, dialog = true),
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = SharedPreferenceIcons.icon("revanced_settings_new_indicator_days"),
        )
    val settingsUseAppTheme by
        toggle(
            default = false,
            key = "rvx_settings_use_app_theme",
            icon = SharedPreferenceIcons.icon("rvx_settings_use_app_theme"),
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val settingsAccentColor by
        color(
            default = 0xFF9BE40B,
            key = "rvx_settings_accent_color",
            icon = SharedPreferenceIcons.icon("rvx_settings_accent_color"),
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val settingsCardShading by
        number(
            default = 100.0,
            key = "rvx_settings_card_shading",
            slider = Slider(0.0, 100.0, 1.0, "%", dialog = true),
            icon = SharedPreferenceIcons.icon("rvx_settings_card_shading"),
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val settingsWinterStyle by
        toggle(
            default = true,
            key = "rvx_settings_winter_style",
            icon = SharedPreferenceIcons.icon("rvx_settings_winter_style"),
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val settingsName by
        choice(
            default = "DEFAULT",
            choices =
                listOf(
                    Choice("DEFAULT", SharedSettingsStrings.appRefreshRateDefault),
                    Choice("PREMIUM", SharedSettingsStrings.settingsNameEntry1),
                    Choice("EXTRAS", SharedSettingsStrings.settingsNameEntry2),
                    Choice("TWEAKS", SharedSettingsStrings.settingsNameEntry3),
                    Choice("MORPHING_TIME", SharedSettingsStrings.settingsNameEntry4),
                    Choice("CUSTOM", SharedSettingsStrings.iconCustom),
                ),
            key = "revanced_settings_name",
        )
    val customBrandingIcon by
        choice(
            default = "original",
            choices = listOf(Choice("original", Verbatim("Stock"))),
            key = "revanced_custom_branding_icon",
            icon = SharedPreferenceIcons.icon("revanced_custom_branding_icon"),
        )
    val customBrandingName by
        choice(
            default = "1",
            choices = (1..4).map { Choice(it.toString(), Verbatim(it.toString())) },
            key = "revanced_custom_branding_name",
            icon = SharedPreferenceIcons.icon("revanced_custom_branding_name"),
        )
    val customBrandingUseAsSystemSplash by
        toggle(default = false, key = "revanced_custom_branding_use_as_system_splash")
    val customBrandingSplashAnimationSize by
        number(
            default = 100.0,
            key = "revanced_custom_branding_splash_animation_size",
            slider = Slider(25.0, 200.0, 5.0, "%"),
        )
    val customBrandingApplyToRvxSettings by
        toggle(default = false, key = "revanced_custom_branding_apply_to_rvx_settings")
    val skipSilence by
        toggle(
            default = false,
            key = "revanced_skip_silence",
            icon = SharedPreferenceIcons.icon("revanced_skip_silence"),
        )
    val skipSilenceMinimumPause by
        choice(
            default = "MS_700",
            key = "revanced_skip_silence_minimum_pause",
            choices =
                listOf(
                    Choice("MS_500", SharedSettingsStrings.skipSilenceMinimumPauseMs500),
                    Choice("MS_700", SharedSettingsStrings.skipSilenceMinimumPauseMs700),
                    Choice("S_1", SharedSettingsStrings.skipSilenceMinimumPauseS1),
                    Choice("S_2", SharedSettingsStrings.skipSilenceMinimumPauseS2),
                    Choice("S_3", SharedSettingsStrings.skipSilenceMinimumPauseS3),
                    Choice("S_5", SharedSettingsStrings.skipSilenceMinimumPauseS5),
                    Choice("S_10", SharedSettingsStrings.skipSilenceMinimumPauseS10),
                ),
        )
    val forceOriginalAudio by
        toggle(
            default = true,
            key = "revanced_force_original_audio",
            icon = SharedPreferenceIcons.icon("revanced_hide_player_flyout_menu_audio_track"),
        )
    val livestreamDvr by toggle(default = false, key = "revanced_livestream_dvr")
    val expandLivestreamDvrDuration by
        toggle(default = false, key = "revanced_expand_livestream_dvr_duration")
    val spoofVideoStreams by
        toggle(
            default = false,
            key = "revanced_spoof_video_streams",
            icon = SharedPreferenceIcons.icon("revanced_spoof_video_streams"),
        )
    val spoofVideoStreamsClientFailingDialog by
        toggle(default = false, key = "revanced_spoof_video_streams_client_failing_dialog", takesEffect = TakesEffect.IMMEDIATELY)
    val spoofVideoStreamsClientFailingDialogLastShown by
        text(default = "0", key = "revanced_spoof_video_streams_client_failing_dialog_last_shown", takesEffect = TakesEffect.IMMEDIATELY)
    val spoofVideoStreamsWebviewDialog by
        toggle(default = true, key = "revanced_spoof_video_streams_webview_dialog", takesEffect = TakesEffect.IMMEDIATELY)
    val spoofVideoStreamsStatsForNerds by
        toggle(
            default = true,
            key = "revanced_spoof_video_streams_stats_for_nerds",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val spoofVideoStreamsPlayerJsVariant by
        choice(
            default = "HOUSE_BRAND",
            key = "revanced_spoof_video_streams_player_js_variant",
            choices =
                listOf(
                    Choice(
                        "HOUSE_BRAND",
                        SharedSettingsStrings.spoofVideoStreamsPlayerJsVariantHouseBrand,
                    ),
                    Choice("PHONE", SharedSettingsStrings.spoofVideoStreamsPlayerJsVariantPhone),
                    Choice("TV_ES6", SharedSettingsStrings.spoofVideoStreamsPlayerJsVariantTvEs6),
                    Choice("WEB", SharedSettingsStrings.spoofVideoStreamsPlayerJsVariantWeb),
                    Choice("WEB_ES6", SharedSettingsStrings.spoofVideoStreamsPlayerJsVariantWebEs6),
                    Choice(
                        "WEB_EMBED",
                        SharedSettingsStrings.spoofVideoStreamsPlayerJsVariantWebEmbed,
                    ),
                ),
        )
    val spoofVideoStreamsPlayerJsHashValue by
        text(default = "", key = "revanced_spoof_video_streams_player_js_hash_value")
    val spoofVideoStreamsPlayerJsSavedMilliseconds by
        text(
            default = "-1",
            key = "revanced_spoof_video_streams_player_js_saved_milliseconds",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val oauth2RefreshToken by
        text(
            default = "",
            key = "revanced_oauth2_refresh_token",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val spoofVideoStreamsClientIds by
        text(
            default = "",
            key = "revanced_spoof_video_streams_clent_id",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val potokenProvider by
        toggle(
            default = false,
            key = "revanced_potoken_provider",
            icon = SharedPreferenceIcons.icon("revanced_potoken_provider"),
        )
    val sanitizeSharingLinks by
        toggle(
            default = true,
            key = "revanced_sanitize_sharing_links",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = SharedPreferenceIcons.icon("revanced_sanitize_sharing_links"),
        )
    val replaceMusicLinksWithYoutube by
        toggle(
            default = false,
            key = "revanced_replace_music_with_youtube",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val replaceLinksWithShortener by
        toggle(
            default = false,
            key = "revanced_replace_links_with_shortener",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val appRefreshRate by text(default = "DEFAULT", key = "revanced_app_refresh_rate")
    val appRefreshRateDialog by
        action(
            key = "revanced_app_refresh_rate_dialog",
            icon = SharedPreferenceIcons.icon("revanced_app_refresh_rate"),
        )
    val appRefreshRateType by
        choice(
            default = "ALWAYS",
            key = "revanced_app_refresh_rate_type",
            choices =
                listOf(
                    Choice("ALWAYS", SharedSettingsStrings.appRefreshRateTypeAlways),
                    Choice("PORTRAIT", SharedSettingsStrings.appRefreshRateTypePortrait),
                    Choice("FULLSCREEN", SharedSettingsStrings.appRefreshRateTypeFullscreen),
                    Choice(
                        "PORTRAIT_FULLSCREEN",
                        SharedSettingsStrings.appRefreshRateTypePortraitFullscreen,
                    ),
                ),
        )
    val spoofVideoStreamsSignInAndroidVrAbout by
        action(key = "revanced_spoof_video_streams_sign_in_android_vr_about")
    val spoofVideoStreamsSignInMwebAbout by
        action(key = "revanced_spoof_video_streams_sign_in_mweb_about")
}

/** Keep the same preference key so existing custom colors survive an update. */
object YouTubeAccent : SettingsGroup(SharedSettingsStrings) {
    val settingsAccentColor by
        color(
            default = 0xFFFF0033,
            key = "rvx_settings_accent_color",
            icon = SharedPreferenceIcons.icon("rvx_settings_accent_color"),
            takesEffect = TakesEffect.IMMEDIATELY,
        )
}
