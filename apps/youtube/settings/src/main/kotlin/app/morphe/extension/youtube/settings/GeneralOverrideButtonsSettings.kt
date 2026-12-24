package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.action
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object GeneralOverrideButtonsSettings : SettingsGroup(YouTubeSettingsStrings) {
    val overridePlaylistDownloadButton by
        toggle(
            default = false,
            key = "revanced_override_playlist_download_button",
            icon = PreferenceIcons.icon("revanced_overlay_button_play_all"),
        )
    val overridePlayNextInQueue by
        toggle(
            default = false,
            key = "revanced_override_play_next_in_queue",
            icon = PreferenceIcons.icon("revanced_override_play_next_in_queue"),
        )
    val overrideVideoDownloadButton by
        toggle(
            default = false,
            key = "revanced_override_video_download_button",
            icon = PreferenceIcons.icon("revanced_preference_screen_video"),
        )
    val overrideVideoDownloadButtonQueueManager by
        toggle(default = false, key = "revanced_override_video_download_button_queue_manager")
    val feedDownloadFlyoutButton by
        toggle(
            default = true,
            key = "revanced_feed_download_flyout_button",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val nativeDownloads by
        toggle(
            default = true,
            key = "revanced_native_downloads",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val downloadForce4k by
        toggle(
            default = false,
            key = "revanced_download_force_4k",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val inAppDownloader by
        toggle(
            default = false,
            key = "revanced_in_app_downloader",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val replaceDownloadsPage by
        toggle(
            default = false,
            key = "revanced_replace_downloads_page",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val showOfflineLibraryButton by
        toggle(default = true, key = "revanced_show_offline_library_button")
    val offlineLibrarySort by
        text(
            default = "NEWEST",
            key = "revanced_offline_library_sort",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val externalDownloaderPackageNamePlaylist by
        text(
            default = "com.deniscerri.ytdl",
            key = "revanced_external_downloader_package_name_playlist",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val externalDownloaderPackageNameVideo by
        text(
            default = "com.deniscerri.ytdl",
            key = "revanced_external_downloader_package_name_video",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val externalDownloaderPackageNameVideoLongPress by
        text(
            default = "com.maheshtechnicals.sealplus",
            key = "revanced_external_downloader_package_name_video_long_press",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val overrideYoutubeMusicButtons by
        toggle(
            default = false,
            key = "revanced_override_youtube_music_buttons",
            icon = PreferenceIcons.icon("revanced_hide_player_youtube_music_button"),
        )
    val revancedMusicPackageName by
        text(
            default = "anddea.youtube.music",
            key = "revanced_music_package_name",
            showValue = false,
        )
    val openOfflineLibrary by action(key = "revanced_open_offline_library")
    val externalDownloaderPackageNamePlaylistDialog by action(key = "revanced_external_downloader_package_name_playlist_dialog")
    val externalDownloaderPackageNameVideoDialog by action(key = "revanced_external_downloader_package_name_video_dialog")
    val externalDownloaderPackageNameVideoLongPressDialog by action(key = "revanced_external_downloader_package_name_video_long_press_dialog")
}
