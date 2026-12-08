package app.morphe.extension.music.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Slider
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.action
import app.reseam.patch.settings.number
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object NavigationBarSettings : SettingsGroup(MusicSettingsStrings) {
    val enableCustomNavigationBarColor by
        toggle(default = false, key = "revanced_enable_custom_navigation_bar_color")
    val enableCustomNavigationBarColorValue by
        text(
            default = "#000000",
            key = "revanced_custom_navigation_bar_color_value",
            showValue = false,
        )
    val swipeNavigation by toggle(default = false, key = "revanced_swipe_navigation")
    val hideNavigationHomeButton by
        toggle(
            default = false,
            key = "revanced_hide_navigation_home_button",
            icon = PreferenceIcons.icon("revanced_hide_navigation_home_button"),
        )
    val hideNavigationSamplesButton by
        toggle(
            default = false,
            key = "revanced_hide_navigation_samples_button",
            icon = PreferenceIcons.icon("revanced_hide_navigation_samples_button"),
        )
    val hideNavigationExploreButton by
        toggle(
            default = false,
            key = "revanced_hide_navigation_explore_button",
            icon = PreferenceIcons.icon("revanced_hide_navigation_explore_button"),
        )
    val hideNavigationLibraryButton by
        toggle(
            default = false,
            key = "revanced_hide_navigation_library_button",
            icon = PreferenceIcons.icon("revanced_hide_navigation_library_button"),
        )
    val hideNavigationUpgradeButton by
        toggle(
            default = true,
            key = "revanced_hide_navigation_upgrade_button",
            icon = PreferenceIcons.icon("revanced_hide_navigation_upgrade_button"),
        )
    val hideNavigationBar by toggle(default = false, key = "revanced_hide_navigation_bar")
    val hideNavigationLabel by toggle(default = false, key = "revanced_hide_navigation_label")
    val navigationBarGlass by toggle(default = false, key = "revanced_music_navigation_bar_glass")
    val navigationBarGlassOpacity by
        number(
            default = 20.0,
            key = "revanced_music_navigation_bar_glass_opacity",
            takesEffect = TakesEffect.IMMEDIATELY,
            slider = Slider(0.0, 100.0, 1.0, "%"),
        )
    val navigationBarGlassLight by
        toggle(
            default = false,
            key = "revanced_music_navigation_bar_glass_light",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val navigationBarGlassHeight by
        number(
            default = 100.0,
            key = "revanced_music_navigation_bar_glass_height",
            takesEffect = TakesEffect.IMMEDIATELY,
            slider = Slider(60.0, 160.0, 5.0, "%"),
        )
    val navigationBarGlassWidth by
        number(
            default = 100.0,
            key = "revanced_music_navigation_bar_glass_width",
            takesEffect = TakesEffect.IMMEDIATELY,
            slider = Slider(50.0, 100.0, 5.0, "%"),
        )
    val navigationBarGlassButtonSpacing by
        number(
            default = 48.0,
            key = "revanced_music_navigation_bar_glass_button_spacing",
            takesEffect = TakesEffect.IMMEDIATELY,
            slider = Slider(8.0, 96.0, 4.0, "dp"),
        )
    val navigationBarGlassBottomSpacing by
        number(
            default = 14.0,
            key = "revanced_music_navigation_bar_glass_bottom_spacing",
            takesEffect = TakesEffect.IMMEDIATELY,
            slider = Slider(0.0, 96.0, 2.0, "dp"),
        )
    val navigationBarGlassBlur by
        number(
            default = 20.0,
            key = "revanced_music_navigation_bar_glass_blur",
            takesEffect = TakesEffect.IMMEDIATELY,
            slider = Slider(0.0, 40.0, 1.0, "dp", dialog = true),
        )
    val navigationBarGlassRim by
        number(
            default = 50.0,
            key = "revanced_music_navigation_bar_glass_rim",
            takesEffect = TakesEffect.IMMEDIATELY,
            slider = Slider(0.0, 100.0, 5.0, "%"),
        )
    val navigationBarGlassAlbumTint by
        toggle(
            default = false,
            key = "revanced_music_navigation_bar_glass_album_tint",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val navigationBarGlassHideIndicator by
        toggle(
            default = false,
            key = "revanced_music_navigation_bar_glass_hide_indicator",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val replaceNavigationSamplesButton by
        toggle(
            default = false,
            key = "revanced_replace_navigation_samples_button",
            icon = PreferenceIcons.icon("revanced_hide_search_button"),
        )
    val replaceNavigationUpgradeButton by
        toggle(
            default = false,
            key = "revanced_replace_navigation_upgrade_button",
            icon = PreferenceIcons.icon("revanced_preference_screen_settings"),
        )
    val replaceNavigationButtonAbout by action(key = "revanced_replace_navigation_button_about")
    val navigationBarGlassSize by action(key = "revanced_music_navigation_bar_glass_height_dialog")
}
