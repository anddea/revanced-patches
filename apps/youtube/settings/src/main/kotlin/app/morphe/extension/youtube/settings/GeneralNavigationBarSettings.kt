package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Slider
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.action
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.number
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object GeneralNavigationBarSettings : SettingsGroup(YouTubeSettingsStrings) {
    val switchCreateWithNotificationsButton by
        toggle(default = true, key = "revanced_switch_create_with_notifications_button")
    val hideNavigationCreateButton by
        toggle(
            default = false,
            key = "revanced_hide_navigation_create_button",
            icon = PreferenceIcons.icon("revanced_hide_navigation_create_button"),
        )
    val swipeNavigation by toggle(default = false, key = "revanced_swipe_navigation")
    val hideNavigationHomeButton by
        toggle(
            default = false,
            key = "revanced_hide_navigation_home_button",
            icon = PreferenceIcons.icon("revanced_hide_navigation_home_button"),
        )
    val hideNavigationLibraryButton by
        toggle(default = false, key = "revanced_hide_navigation_library_button")
    val hideNavigationNotificationsButton by
        toggle(default = false, key = "revanced_hide_navigation_notifications_button")
    val hideNavigationShortsButton by
        toggle(default = false, key = "revanced_hide_navigation_shorts_button")
    val hideNavigationSubscriptionsButton by
        toggle(
            default = false,
            key = "revanced_hide_navigation_subscriptions_button",
            icon = PreferenceIcons.icon("revanced_hide_navigation_subscriptions_button"),
        )
    val hideNavigationLabel by toggle(default = false, key = "revanced_hide_navigation_label")
    val deprecatedDisableTranslucentNavigationBar by
        toggle(
            default = false,
            key = "revanced_disable_translucent_navigation_bar",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideNavigationBar by toggle(default = false, key = "revanced_hide_navigation_bar")
    val navigationBarStyle by
        choice(
            default = "DEFAULT",
            choices =
                listOf(
                    Choice("DEFAULT", YouTubeSettingsStrings.navigationBarStyleDefault),
                    Choice("TRANSLUCENT", YouTubeSettingsStrings.navigationBarStyleTranslucent),
                    Choice("TRANSPARENT", YouTubeSettingsStrings.navigationBarStyleTransparent),
                    Choice("OPAQUE", YouTubeSettingsStrings.navigationBarStyleOpaque),
                ),
            key = "revanced_navigation_bar_style",
        )
    val disableAutoHideNavigationBar by
        toggle(default = false, key = "revanced_disable_auto_hide_navigation_bar")
    val disableIconOnlyNavigationButtons by
        toggle(default = true, key = "revanced_disable_icon_only_navigation_buttons")
    val disableToolbarNavigationTabs by
        toggle(default = true, key = "revanced_disable_toolbar_navigation_tabs")
    val navigationBarGlass by toggle(default = false, key = "revanced_navigation_bar_glass")
    val navigationBarGlassOpacity by
        number(
            default = 20.0,
            key = "revanced_navigation_bar_glass_opacity",
            slider = Slider(0.0, 100.0, 1.0, "%", dialog = true),
        )
    val navigationBarGlassHeight by
        number(
            default = 100.0,
            key = "revanced_navigation_bar_glass_height",
            slider = Slider(60.0, 160.0, 5.0, "%"),
        )
    val navigationBarGlassWidth by
        number(
            default = 100.0,
            key = "revanced_navigation_bar_glass_width",
            slider = Slider(50.0, 100.0, 5.0, "%"),
        )
    val navigationBarGlassButtonSpacing by
        number(
            default = 48.0,
            key = "revanced_navigation_bar_glass_button_spacing",
            slider = Slider(8.0, 96.0, 4.0, "dp"),
        )
    val navigationBarGlassBottomSpacing by
        number(
            default = 14.0,
            key = "revanced_navigation_bar_glass_bottom_spacing",
            slider = Slider(0.0, 96.0, 2.0, "dp"),
        )
    val enableNarrowNavigationButtons by
        toggle(default = false, key = "revanced_enable_narrow_navigation_buttons")
    val navigationBarAnimations by
        toggle(default = false, key = "revanced_navigation_bar_animations")
    val showSettingsButton by toggle(default = false, key = "revanced_show_settings_button")
    val showSettingsButtonType by
        toggle(default = false, key = "revanced_show_settings_button_type")
    val showWatchLaterButton by toggle(default = false, key = "revanced_show_watch_later_button")
    val hideNavigationExploreButton by
        toggle(default = false, key = "revanced_hide_navigation_explore_button")
    val showSearchButton by toggle(default = false, key = "revanced_show_search_button")
    val navigationBarOrder by text(default = "", key = "revanced_navigation_bar_order")
    val navigationBarOrderDialog by action(key = "revanced_navigation_bar_order_dialog")
    val navigationBarGlassSize by action(key = "revanced_navigation_bar_glass_height_dialog")
}
