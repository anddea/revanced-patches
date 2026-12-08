package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Slider
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.action
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.note
import app.reseam.patch.settings.number
import app.reseam.patch.settings.toggle

object MiscellaneousSettings : SettingsGroup(YouTubeSettingsStrings) {
    val clearCacheOnStartup by
        toggle(
            default = false,
            key = "rvx_clear_cache_on_startup",
            icon = PreferenceIcons.icon("rvx_clear_cache_on_startup"),
        )
    val backButtonAlwaysExitsFeed by
        toggle(
            default = true,
            key = "revanced_back_button_always_exits_feed",
            icon = PreferenceIcons.icon("revanced_hide_search_bar_back_button"),
        )
    val disableScrollingSpeed by
        toggle(
            default = true,
            key = "revanced_disable_scrolling_speed_limit",
            icon = PreferenceIcons.icon("revanced_disable_scrolling_speed_limit"),
        )
    val autoPauseOnLock by
        choice(
            default = "OFF",
            choices =
                listOf(
                    Choice("OFF", YouTubeSettingsStrings.autoPauseOnLockOff),
                    Choice("ALWAYS", YouTubeSettingsStrings.autoPauseOnLockAlways),
                    Choice("EXCEPT_WIRELESS_AUDIO", YouTubeSettingsStrings.autoPauseOnLockExceptWirelessAudio),
                ),
            key = "revanced_auto_pause_on_screen_lock",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_disable_resuming_miniplayer"),
        )
    val bypassUrlRedirects by
        toggle(
            default = true,
            key = "revanced_bypass_url_redirects",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_bypass_url_redirects"),
        )
    val openLinksExternally by
        toggle(
            default = true,
            key = "revanced_open_links_externally",
            icon = PreferenceIcons.icon("revanced_open_links_externally"),
        )
    val enableWatchNextProcessingDelay by
        toggle(
            default = false,
            key = "revanced_enable_watch_next_processing_delay",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_enable_watch_next_processing_delay"),
        )
    val watchNextProcessingDelay by
        number(
            default = 10000.0,
            key = "revanced_watch_next_processing_delay",
            slider = Slider(0.0, 60_000.0, 1_000.0, "ms"),
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val debugExportLogsToClipboard by action(key = "revanced_debug_export_logs_to_clipboard")
    val debugLogsClearBuffer by action(
        key = "revanced_debug_logs_clear_buffer",
        icon = PreferenceIcons.icon("revanced_debug_logs_clear_buffer"),
    )
    val webview by action(key = "revanced_webview")
    val watchHistoryManagement by action(key = "revanced_watch_history_management")
    val debugExportLogsToFile by action(
        key = "revanced_debug_export_logs_to_file",
        icon = PreferenceIcons.icon("revanced_debug_export_logs_to_file"),
    )
    val debugSavedPushNotifications by action(key = "revanced_debug_saved_push_notifications")
    val watchHistoryAbout by note(key = "revanced_watch_history_about")
    val appName by note(key = "revanced_app_name")
    val appVersion by note(key = "revanced_app_version")
    val patchesVersion by note(key = "revanced_patches_version")
    val patchedDate by note(key = "revanced_patched_date")
}
