package app.morphe.extension.music.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.Verbatim
import app.reseam.patch.settings.action
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.color
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object GeneralSettings : SettingsGroup(MusicSettingsStrings) {
    val darkTheme by
        choice(
            default = "modern_youtube",
            choices =
                listOf(
                    Choice("stock", MusicSettingsStrings.appRefreshRateDefault),
                    Choice("amoled_black", MusicSettingsStrings.themeEntryAmoledBlack),
                    Choice("material_you_neutral", MusicSettingsStrings.themeEntryMaterialYouNeutral),
                    Choice("material_you_primary", MusicSettingsStrings.themeEntryMaterialYouPrimary),
                    Choice("material_you_secondary", MusicSettingsStrings.themeEntryMaterialYouSecondary),
                    Choice("material_you_tertiary", MusicSettingsStrings.themeEntryMaterialYouTertiary),
                    Choice("modern_youtube", MusicSettingsStrings.themeEntryModernYoutube),
                    Choice("classic_youtube", MusicSettingsStrings.themeEntryClassicYoutube),
                    Choice("catppuccin_mocha", Verbatim("Catppuccin (Mocha)")),
                    Choice("dark_pink", MusicSettingsStrings.themeEntryDarkPink),
                    Choice("dark_blue", MusicSettingsStrings.themeEntryDarkBlue),
                    Choice("dark_green", MusicSettingsStrings.themeEntryDarkGreen),
                    Choice("dark_yellow", MusicSettingsStrings.themeEntryDarkYellow),
                    Choice("dark_orange", MusicSettingsStrings.themeEntryDarkOrange),
                    Choice("dark_red", MusicSettingsStrings.themeEntryDarkRed),
                    Choice("custom", MusicSettingsStrings.iconCustom),
                ),
            key = "revanced_dark_theme",
            icon = PreferenceIcons.icon("revanced_dark_theme"),
        )
    val darkThemeCustomColor by
        color(
            default = 0xFF000000,
            key = "revanced_dark_theme_custom_color",
        )
    val notificationDotColor by
        color(
            default = 0xFFFF0000,
            key = "revanced_notification_dot_color",
        )
    val changeStartPage by
        choice(
            default = "DEFAULT",
            key = "revanced_change_start_page",
            icon = PreferenceIcons.icon("revanced_change_start_page"),
            choices =
                listOf(
                    Choice("DEFAULT", MusicSettingsStrings.changeStartPageDefault),
                    Choice("CHARTS", MusicSettingsStrings.changeStartPageCharts),
                    Choice("EXPLORE", MusicSettingsStrings.changeStartPageExplore),
                    Choice("HISTORY", MusicSettingsStrings.changeStartPageHistory),
                    Choice("LIBRARY", MusicSettingsStrings.changeStartPageLibrary),
                    Choice("PODCASTS", MusicSettingsStrings.changeStartPagePodcasts),
                    Choice("SAMPLES", MusicSettingsStrings.changeStartPageSamples),
                    Choice("SUBSCRIPTIONS", MusicSettingsStrings.changeStartPageSubscriptions),
                    Choice(
                        "EPISODES_FOR_LATER",
                        MusicSettingsStrings.changeStartPageEpisodesForLater,
                    ),
                    Choice("LIKED_MUSIC", MusicSettingsStrings.changeStartPageLikedMusic),
                    Choice("SEARCH", MusicSettingsStrings.changeStartPageSearch),
                ),
        )
    val disableCairoSplashAnimation by
        toggle(
            default = false,
            key = "revanced_disable_cairo_splash_animation",
            icon = PreferenceIcons.icon("revanced_disable_cairo_splash_animation"),
        )
    val disableDislikeRedirection by
        toggle(
            default = false,
            key = "revanced_disable_dislike_redirection",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_preference_screen_ryd"),
        )
    val enableLandscapeMode by
        toggle(
            default = false,
            key = "revanced_enable_landscape_mode",
            icon = PreferenceIcons.icon("revanced_enable_landscape_mode"),
        )
    val customFilter by
        toggle(
            default = false,
            key = "revanced_custom_filter",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_custom_filter"),
        )
    val customFilterStrings by
        text(default = "", multiline = true, key = "revanced_custom_filter_strings")
    val settingsMenuFilterStrings by
        text(default = "", multiline = true, key = "revanced_settings_menu_filter_strings")
    val settingsMenuFilterDiscovered by
        text(default = "", key = "revanced_settings_menu_filter_discovered")
    val hideYouMayAlsoLikeSection by
        toggle(default = false, key = "revanced_music_hide_you_may_also_like_section")
    val hideYourDownloadsShelf by
        toggle(default = false, key = "revanced_music_hide_your_downloads_shelf")
    val hideButtonShelf by
        toggle(
            default = false,
            key = "revanced_hide_button_shelf",
            icon = PreferenceIcons.icon("revanced_hide_button_shelf"),
        )
    val hideCarouselShelf by
        toggle(
            default = false,
            key = "revanced_hide_carousel_shelf",
            icon = PreferenceIcons.icon("revanced_hide_carousel_shelf"),
        )
    val hideCastButton by
        toggle(
            default = false,
            key = "revanced_hide_cast_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_cast_button"),
        )
    val hideCategoryBar by
        toggle(
            default = false,
            key = "revanced_hide_category_bar",
            icon = PreferenceIcons.icon("revanced_hide_category_bar"),
        )
    val hideFloatingButton by
        toggle(
            default = false,
            key = "revanced_hide_floating_button",
            icon = PreferenceIcons.icon("revanced_hide_floating_button"),
        )
    val hideHistoryButton by
        toggle(
            default = false,
            key = "revanced_hide_history_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_history_button"),
        )
    val hideNotificationButton by
        toggle(
            default = false,
            key = "revanced_hide_notification_button",
            icon = PreferenceIcons.icon("settings_header_notifications"),
        )
    val hidePlaylistCardShelf by toggle(default = false, key = "revanced_hide_playlist_card_shelf")
    val hideSampleShelf by
        toggle(
            default = false,
            key = "revanced_hide_samples_shelf",
            icon = PreferenceIcons.icon("revanced_hide_navigation_samples_button"),
        )
    val hideSearchButton by
        toggle(
            default = false,
            key = "revanced_hide_search_button",
            icon = PreferenceIcons.icon("revanced_hide_search_button"),
        )
    val hideSoundSearchButton by
        toggle(
            default = false,
            key = "revanced_hide_sound_search_button",
            icon = PreferenceIcons.icon("revanced_hide_sound_search_button"),
        )
    val hideTapToUpdateButton by
        toggle(
            default = false,
            key = "revanced_hide_tap_to_update_button",
            icon = PreferenceIcons.icon("revanced_hide_tap_to_update_button"),
        )
    val hideVoiceSearchButton by
        toggle(
            default = false,
            key = "revanced_hide_voice_search_button",
            icon = PreferenceIcons.icon("revanced_hide_voice_search_button"),
        )
    val removeViewerDiscretionDialog by
        toggle(
            default = false,
            key = "revanced_remove_viewer_discretion_dialog",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val restoreOldStyleLibraryShelf by
        toggle(default = false, key = "revanced_restore_old_style_library_shelf")
    val spoofAppVersion by toggle(default = false, key = "revanced_spoof_app_version")
    val spoofAppVersionTarget by
        text(default = "8.05.50", key = "revanced_spoof_app_version_target")
    val spoofAppVersionForLyrics by
        toggle(default = false, key = "revanced_spoof_app_version_for_lyrics")
    val spoofAppVersionForLyricsTarget by
        choice(
            default = "6.42.55",
            choices =
                listOf(
                    Choice("6.42.55", MusicSettingsStrings.spoofAppVersionForLyricsTargetEntry64255),
                    Choice("7.12.52", MusicSettingsStrings.spoofAppVersionForLyricsTargetEntry71252),
                    Choice("8.06.52", MusicSettingsStrings.spoofAppVersionForLyricsTargetEntry80652),
                    Choice("8.33.54", MusicSettingsStrings.spoofAppVersionForLyricsTargetEntry83354),
                ),
            key = "revanced_spoof_app_version_for_lyrics_target",
        )
    val settingsMenuFilterScreen by action(key = "revanced_settings_menu_filter_screen")
}
