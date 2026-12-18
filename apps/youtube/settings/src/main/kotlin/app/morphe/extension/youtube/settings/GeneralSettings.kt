package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.Verbatim
import app.reseam.patch.settings.action
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.color
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object GeneralSettings : SettingsGroup(YouTubeSettingsStrings) {
    val darkTheme by
        choice(
            default = "stock",
            choices =
                listOf(
                    Choice("stock", YouTubeSettingsStrings.iconDefault),
                    Choice("amoled_black", YouTubeSettingsStrings.themeEntryAmoledBlack),
                    Choice("material_you_neutral", YouTubeSettingsStrings.themeEntryMaterialYouNeutral),
                    Choice("material_you_primary", YouTubeSettingsStrings.themeEntryMaterialYouPrimary),
                    Choice("material_you_secondary", YouTubeSettingsStrings.themeEntryMaterialYouSecondary),
                    Choice("material_you_tertiary", YouTubeSettingsStrings.themeEntryMaterialYouTertiary),
                    Choice("modern_youtube", YouTubeSettingsStrings.themeEntryModernYoutube),
                    Choice("classic_youtube", YouTubeSettingsStrings.themeEntryClassicYoutube),
                    Choice("catppuccin_mocha", Verbatim("Catppuccin (Mocha)")),
                    Choice("dark_pink", YouTubeSettingsStrings.themeEntryDarkPink),
                    Choice("dark_blue", YouTubeSettingsStrings.themeEntryDarkBlue),
                    Choice("dark_green", YouTubeSettingsStrings.themeEntryDarkGreen),
                    Choice("dark_yellow", YouTubeSettingsStrings.themeEntryDarkYellow),
                    Choice("dark_orange", YouTubeSettingsStrings.themeEntryDarkOrange),
                    Choice("dark_red", YouTubeSettingsStrings.themeEntryDarkRed),
                    Choice("custom", YouTubeSettingsStrings.iconCustom),
                ),
            key = "revanced_dark_theme",
            icon = PreferenceIcons.icon("revanced_dark_theme"),
        )
    val darkThemeCustomColor by
        color(
            default = 0xFF000000,
            key = "revanced_dark_theme_custom_color",
        )
    val lightTheme by
        choice(
            default = "white",
            choices =
                listOf(
                    Choice("white", YouTubeSettingsStrings.themeEntryWhite),
                    Choice("material_you_neutral", YouTubeSettingsStrings.themeEntryMaterialYouNeutral),
                    Choice("material_you_primary", YouTubeSettingsStrings.themeEntryMaterialYouPrimary),
                    Choice("material_you_secondary", YouTubeSettingsStrings.themeEntryMaterialYouSecondary),
                    Choice("material_you_tertiary", YouTubeSettingsStrings.themeEntryMaterialYouTertiary),
                    Choice("catppuccin_latte", Verbatim("Catppuccin (Latte)")),
                    Choice("light_pink", YouTubeSettingsStrings.themeEntryLightPink),
                    Choice("light_blue", YouTubeSettingsStrings.themeEntryLightBlue),
                    Choice("light_green", YouTubeSettingsStrings.themeEntryLightGreen),
                    Choice("light_yellow", YouTubeSettingsStrings.themeEntryLightYellow),
                    Choice("light_orange", YouTubeSettingsStrings.themeEntryLightOrange),
                    Choice("light_red", YouTubeSettingsStrings.themeEntryLightRed),
                    Choice("pale_blue", YouTubeSettingsStrings.themeEntryPaleBlue),
                    Choice("pale_green", YouTubeSettingsStrings.themeEntryPaleGreen),
                    Choice("pale_yellow", YouTubeSettingsStrings.themeEntryPaleYellow),
                    Choice("custom", YouTubeSettingsStrings.iconCustom),
                ),
            key = "revanced_light_theme",
            icon = PreferenceIcons.icon("revanced_light_theme"),
        )
    val lightThemeCustomColor by
        color(
            default = 0xFFFFFFFF,
            key = "revanced_light_theme_custom_color",
        )
    val notificationDotColor by
        color(
            default = 0xFFFF0000,
            key = "revanced_notification_dot_color",
        )
    val themeColorChangeForeground by
        toggle(default = false, key = "revanced_theme_color_change_foreground")
    val themeLastUsedDarkMode by
        toggle(
            default = false,
            key = "revanced_theme_last_used_dark_mode",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val changeStartPage by
        choice(
            default = "DEFAULT",
            choices =
                listOf(
                    Choice("DEFAULT", YouTubeSettingsStrings.changeStartPageDefault),
                    Choice("ALL_SUBSCRIPTIONS", YouTubeSettingsStrings.changeStartPageAllSubscriptions),
                    Choice("BROWSE", YouTubeSettingsStrings.changeStartPageBrowse),
                    Choice("HISTORY", YouTubeSettingsStrings.changeStartPageHistory),
                    Choice("LIBRARY", YouTubeSettingsStrings.changeStartPageLibrary),
                    Choice("MOVIE", YouTubeSettingsStrings.changeStartPageMovie),
                    Choice("NOTIFICATIONS", YouTubeSettingsStrings.changeStartPageNotifications),
                    Choice("PLAYLISTS", YouTubeSettingsStrings.changeStartPagePlaylists),
                    Choice("SUBSCRIPTIONS", YouTubeSettingsStrings.changeStartPageSubscriptions),
                    Choice("TRENDING", YouTubeSettingsStrings.changeStartPageTrending),
                    Choice("YOUR_CLIPS", YouTubeSettingsStrings.changeStartPageYourClips),
                    Choice("COURSES", YouTubeSettingsStrings.changeStartPageCourses),
                    Choice("FASHION", YouTubeSettingsStrings.changeStartPageFashion),
                    Choice("GAMING", YouTubeSettingsStrings.changeStartPageGaming),
                    Choice("LIVE", YouTubeSettingsStrings.changeStartPageLive),
                    Choice("MUSIC", YouTubeSettingsStrings.changeStartPageMusic),
                    Choice("SPORTS", YouTubeSettingsStrings.changeStartPageSports),
                    Choice("VIRTUAL_REALITY", YouTubeSettingsStrings.changeStartPageVirtualReality),
                    Choice("LIKED_VIDEO", YouTubeSettingsStrings.changeStartPageLikedVideo),
                    Choice("WATCH_LATER", YouTubeSettingsStrings.changeStartPageWatchLater),
                    Choice("SEARCH", YouTubeSettingsStrings.changeStartPageSearch),
                    Choice("SHORTS", YouTubeSettingsStrings.changeStartPageShorts),
                ),
            key = "revanced_change_start_page",
            icon = PreferenceIcons.icon("revanced_change_start_page"),
        )
    val changeStartPageType by toggle(default = false, key = "revanced_change_start_page_type")
    val disableSigninToTvPopup by
        toggle(
            default = false,
            key = "revanced_disable_signin_to_tv_popup",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("pair_with_tv_key"),
        )
    val splashScreenAnimationStyle by
        choice(
            default = "FPS_60_ONE_SECOND",
            choices =
                listOf(
                    Choice("DISABLED", YouTubeSettingsStrings.splashScreenAnimationStyleDisabled),
                    Choice("FPS_60_ONE_SECOND", YouTubeSettingsStrings.splashScreenAnimationStyleFps60OneSecond),
                    Choice("FPS_60_TWO_SECOND", YouTubeSettingsStrings.splashScreenAnimationStyleFps60TwoSecond),
                    Choice("FPS_60_FIVE_SECOND", YouTubeSettingsStrings.splashScreenAnimationStyleFps60FiveSecond),
                    Choice("FPS_60_BLACK_AND_WHITE", YouTubeSettingsStrings.splashScreenAnimationStyleFps60BlackAndWhite),
                    Choice("FPS_30_ONE_SECOND", YouTubeSettingsStrings.splashScreenAnimationStyleFps30OneSecond),
                    Choice("FPS_30_TWO_SECOND", YouTubeSettingsStrings.splashScreenAnimationStyleFps30TwoSecond),
                    Choice("FPS_30_FIVE_SECOND", YouTubeSettingsStrings.splashScreenAnimationStyleFps30FiveSecond),
                    Choice("FPS_30_BLACK_AND_WHITE", YouTubeSettingsStrings.splashScreenAnimationStyleFps30BlackAndWhite),
                ),
            key = "revanced_splash_screen_animation_style",
            icon = PreferenceIcons.icon("revanced_splash_screen_animation_style"),
        )
    val disableSystemSplash by toggle(default = false, key = "revanced_disable_system_splash")
    val enableGradientLoadingScreen by
        toggle(
            default = false,
            key = "revanced_enable_gradient_loading_screen",
            icon = PreferenceIcons.icon("revanced_enable_gradient_loading_screen"),
        )
    val hideFloatingMicrophone by
        toggle(
            default = true,
            key = "revanced_hide_floating_microphone",
            icon = PreferenceIcons.icon("revanced_hide_floating_microphone"),
        )
    val hideVisualSpacer by
        toggle(
            default = true,
            key = "revanced_hide_visual_spacer",
            icon = PreferenceIcons.icon("revanced_hide_visual_spacer"),
        )
    val hideSyncButton by toggle(default = false, key = "revanced_hide_sync_button")
    val removeViewerDiscretionDialog by
        toggle(
            default = false,
            key = "revanced_remove_viewer_discretion_dialog",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_remove_viewer_discretion_dialog"),
        )
    val fixTranscript by toggle(default = true, key = "revanced_fix_transcript")
    val setTranscriptCookies by
        toggle(
            default = false,
            key = "revanced_set_transcript_cookies",
            icon = PreferenceIcons.icon("revanced_set_transcript_cookies"),
        )
    val setTranscriptCookiesAll by
        toggle(default = false, key = "revanced_set_transcript_cookies_all")
    val transcriptCookies by
        text(
            default = "",
            key = "revanced_transcript_cookies",
            showValue = false,
        )
    val changeFormFactor by
        choice(
            default = "DEFAULT",
            choices =
                listOf(
                    Choice("DEFAULT", YouTubeSettingsStrings.changeFormFactorDefault),
                    Choice("UNKNOWN", YouTubeSettingsStrings.changeFormFactorUnknown),
                    Choice("SMALL", YouTubeSettingsStrings.changeFormFactorSmall),
                    Choice("SMALL_WIDTH_DP", YouTubeSettingsStrings.changeFormFactorSmallWidthDp),
                    Choice("LARGE", YouTubeSettingsStrings.changeFormFactorLarge),
                    Choice("LARGE_WIDTH_DP", YouTubeSettingsStrings.changeFormFactorLargeWidthDp),
                    Choice("AUTOMOTIVE", YouTubeSettingsStrings.changeFormFactorAutomotive),
                    Choice("WEARABLE", YouTubeSettingsStrings.changeFormFactorWearable),
                ),
            key = "revanced_change_form_factor",
        )
    val deprecatedTabletLayoutInPlayer by
        toggle(
            default = false,
            key = "revanced_tablet_layout_in_player",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val disableLayoutUpdates by toggle(default = false, key = "revanced_disable_layout_updates")
    val hideStatusBar by toggle(default = false, key = "revanced_hide_status_bar")
    val fixStatusBarLayout by toggle(default = true, key = "revanced_fix_status_bar_layout")
    val windowBelowStatusBar by
        toggle(
            default = false,
            key = "revanced_window_below_status_bar",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val windowAboveNavigationBar by
        toggle(
            default = false,
            key = "revanced_window_above_navigation_bar",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val statusBarTranslucency by
        choice(
            default = "DEFAULT",
            choices =
                listOf(
                    Choice("DEFAULT", YouTubeSettingsStrings.statusBarTranslucencyDefault),
                    Choice("OPAQUE", YouTubeSettingsStrings.statusBarTranslucencyOpaque),
                    Choice("TRANSPARENT", YouTubeSettingsStrings.statusBarTranslucencyTransparent),
                ),
            key = "revanced_status_bar_translucency",
        )
    val fixHypeButtonIcon by toggle(default = true, key = "revanced_fix_hype_button_icon")
    val restoreOldSettingsMenus by
        toggle(default = false, key = "revanced_restore_old_settings_menus")
    val spoofAppVersion by toggle(default = false, key = "revanced_spoof_app_version")
    val spoofAppVersionTarget by
        text(default = "20.05.46", key = "revanced_spoof_app_version_target")
    val transcriptCookiesAbout by action(key = "revanced_transcript_cookies_about")
}
