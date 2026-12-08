package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.toggle

object PlaylistsSettings : SettingsGroup(YouTubeSettingsStrings) {
    val playlistWideDragHandles by
        toggle(
            default = true,
            key = "revanced_playlist_wide_drag_handles",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val playlistHideRemovalSnackbar by
        toggle(
            default = false,
            key = "revanced_playlist_hide_removal_snackbar",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val playlistLongPressDrag by
        toggle(
            default = false,
            key = "revanced_playlist_long_press_drag",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val deprecatedWatchLaterWideDragHandles by
        toggle(
            default = true,
            key = "revanced_watch_later_wide_drag_handles",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val deprecatedWatchLaterHideRemovalSnackbar by
        toggle(
            default = false,
            key = "revanced_watch_later_hide_removal_snackbar",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val saveToWatchLaterButton by
        toggle(
            default = false,
            key = "revanced_save_to_watch_later_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_save_to_watch_later_button"),
        )
    val swapSaveAndQueueActions by
        toggle(default = true, key = "revanced_swap_save_and_queue_actions")
    val shortsCustomActionsSpeedDialogType by
        choice(
            default = "CUSTOM_LEGACY",
            choices =
                listOf(
                    Choice("YOUTUBE_LEGACY", YouTubeSettingsStrings.shortsCustomActionsSpeedDialogTypeYoutubeLegacy),
                    Choice("CUSTOM_NO_THEME", YouTubeSettingsStrings.shortsCustomActionsSpeedDialogTypeCustomNoTheme),
                    Choice("CUSTOM_LEGACY", YouTubeSettingsStrings.shortsCustomActionsSpeedDialogTypeCustomLegacy),
                    Choice("CUSTOM_MODERN", YouTubeSettingsStrings.shortsCustomActionsSpeedDialogTypeCustomModern),
                ),
            key = "revanced_shorts_custom_actions_speed_dialog_type",
        )
    val enableShortsCustomActionsFlyoutMenu by
        toggle(
            default = true,
            key = "revanced_enable_shorts_custom_actions_flyout_menu",
            icon = PreferenceIcons.icon("revanced_preference_screen_player_flyout_menu"),
        )
    val enableShortsCustomActionsToolbar by
        toggle(
            default = true,
            key = "revanced_enable_shorts_custom_actions_toolbar",
            icon = PreferenceIcons.icon("revanced_preference_screen_toolbar"),
        )
}
