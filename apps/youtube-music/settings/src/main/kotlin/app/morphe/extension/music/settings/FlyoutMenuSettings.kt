package app.morphe.extension.music.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.toggle

object FlyoutMenuSettings : SettingsGroup(MusicSettingsStrings) {
    val disableTrimSilence by
        toggle(
            default = true,
            key = "revanced_disable_trim_silence",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val enableCompactDialog by
        toggle(
            default = false,
            key = "revanced_enable_compact_dialog",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideFlyoutMenuLikeDislike by
        toggle(
            default = false,
            key = "revanced_hide_flyout_menu_like_dislike",
            icon = PreferenceIcons.icon("settings_header_recommendations"),
        )
    val hideFlyoutMenu3ColumnComponent by
        toggle(
            default = false,
            key = "revanced_hide_flyout_menu_3_column_component",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideFlyoutMenuAddToQueue by
        toggle(
            default = false,
            key = "revanced_hide_flyout_menu_add_to_queue",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_flyout_menu_add_to_queue"),
        )
    val hideFlyoutMenuCaptions by
        toggle(
            default = false,
            key = "revanced_hide_flyout_menu_captions",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_flyout_menu_captions"),
        )
    val hideFlyoutMenuDeletePlaylist by
        toggle(
            default = false,
            key = "revanced_hide_flyout_menu_delete_playlist",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_flyout_menu_delete_playlist"),
        )
    val hideFlyoutMenuDismissQueue by
        toggle(
            default = false,
            key = "revanced_hide_flyout_menu_dismiss_queue",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_flyout_menu_dismiss_queue"),
        )
    val hideFlyoutMenuDownload by
        toggle(
            default = false,
            key = "revanced_hide_flyout_menu_download",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("settings_header_downloads_and_storage"),
        )
    val hideFlyoutMenuEditPlaylist by
        toggle(
            default = false,
            key = "revanced_hide_flyout_menu_edit_playlist",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_flyout_menu_edit_playlist"),
        )
    val hideFlyoutMenuGoToAlbum by
        toggle(
            default = false,
            key = "revanced_hide_flyout_menu_go_to_album",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_flyout_menu_go_to_album"),
        )
    val hideFlyoutMenuGoToArtist by
        toggle(
            default = false,
            key = "revanced_hide_flyout_menu_go_to_artist",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_flyout_menu_go_to_artist"),
        )
    val hideFlyoutMenuGoToEpisode by
        toggle(
            default = false,
            key = "revanced_hide_flyout_menu_go_to_episode",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("settings_header_about_youtube_music"),
        )
    val hideFlyoutMenuGoToPodcast by
        toggle(
            default = false,
            key = "revanced_hide_flyout_menu_go_to_podcast",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_flyout_menu_go_to_podcast"),
        )
    val hideFlyoutMenuHelp by
        toggle(
            default = false,
            key = "revanced_hide_flyout_menu_help",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_flyout_menu_help"),
        )
    val hideFlyoutMenuNotInterested by
        toggle(
            default = false,
            key = "revanced_hide_flyout_menu_not_interested",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_flyout_menu_not_interested"),
        )
    val hideFlyoutMenuPinToSpeedDial by
        toggle(
            default = false,
            key = "revanced_hide_flyout_menu_pin_to_speed_dial",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_flyout_menu_pin_to_speed_dial"),
        )
    val hideFlyoutMenuPlayNext by
        toggle(
            default = false,
            key = "revanced_hide_flyout_menu_play_next",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_flyout_menu_play_next"),
        )
    val hideFlyoutMenuQuality by
        toggle(
            default = false,
            key = "revanced_hide_flyout_menu_quality",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_preference_screen_settings"),
        )
    val hideFlyoutMenuRemoveFromLibrary by
        toggle(
            default = false,
            key = "revanced_hide_flyout_menu_remove_from_library",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_flyout_menu_remove_from_library"),
        )
    val hideFlyoutMenuRemoveFromPlaylist by
        toggle(
            default = false,
            key = "revanced_hide_flyout_menu_remove_from_playlist",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_flyout_menu_delete_playlist"),
        )
    val hideFlyoutMenuReport by
        toggle(
            default = false,
            key = "revanced_hide_flyout_menu_report",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_flyout_menu_report"),
        )
    val hideFlyoutMenuSaveEpisodeForLaterSaveToLibrary by
        toggle(
            default = false,
            key = "revanced_hide_flyout_menu_save_episode_for_later_save_to_library",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_flyout_menu_save_episode_for_later_save_to_library"),
        )
    val hideFlyoutMenuSaveToPlaylist by
        toggle(
            default = false,
            key = "revanced_hide_flyout_menu_save_to_playlist",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_action_button_add_to_playlist"),
        )
    val hideFlyoutMenuShare by
        toggle(
            default = false,
            key = "revanced_hide_flyout_menu_share",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_action_button_share"),
        )
    val hideFlyoutMenuShufflePlay by
        toggle(
            default = false,
            key = "revanced_hide_flyout_menu_shuffle_play",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_flyout_menu_shuffle_play"),
        )
    val hideFlyoutMenuSleepTimer by
        toggle(
            default = false,
            key = "revanced_hide_flyout_menu_sleep_timer",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_flyout_menu_sleep_timer"),
        )
    val hideFlyoutMenuStartRadio by
        toggle(
            default = false,
            key = "revanced_hide_flyout_menu_start_radio",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_action_button_radio"),
        )
    val hideFlyoutMenuStatsForNerds by
        toggle(
            default = false,
            key = "revanced_hide_flyout_menu_stats_for_nerds",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_flyout_menu_stats_for_nerds"),
        )
    val hideFlyoutMenuSubscribe by
        toggle(
            default = false,
            key = "revanced_hide_flyout_menu_subscribe",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("settings_header_notifications"),
        )
    val hideFlyoutMenuTasteMatch by
        toggle(
            default = false,
            key = "revanced_hide_flyout_menu_taste_match",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_flyout_menu_taste_match"),
        )
    val hideFlyoutMenuUnpinFromSpeedDial by
        toggle(
            default = false,
            key = "revanced_hide_flyout_menu_unpin_from_speed_dial",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_flyout_menu_unpin_from_speed_dial"),
        )
    val hideFlyoutMenuViewSongCredit by
        toggle(
            default = false,
            key = "revanced_hide_flyout_menu_view_song_credit",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_flyout_menu_view_song_credit"),
        )
    val replaceFlyoutMenuDismissQueue by
        toggle(
            default = false,
            key = "revanced_replace_flyout_menu_dismiss_queue",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_replace_flyout_menu_dismiss_queue"),
        )
    val replaceFlyoutMenuDismissQueueContinueWatch by
        toggle(
            default = true,
            key = "revanced_replace_flyout_menu_dismiss_queue_continue_watch",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val replaceFlyoutMenuReport by
        toggle(
            default = true,
            key = "revanced_replace_flyout_menu_report",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_flyout_menu_report"),
        )
    val replaceFlyoutMenuReportOnlyPlayer by
        toggle(
            default = true,
            key = "revanced_replace_flyout_menu_report_only_player",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
}
