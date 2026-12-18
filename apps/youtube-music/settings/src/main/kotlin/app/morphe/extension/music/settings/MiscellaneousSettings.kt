package app.morphe.extension.music.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.Verbatim
import app.reseam.patch.settings.action
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object MiscellaneousSettings : SettingsGroup(MusicSettingsStrings) {
    val spoofVideoStreamsClientType by
        choice(
            default = "VISIONOS_1_02",
            key = "revanced_spoof_video_streams_client_type",
            choices =
                listOf(
                    Choice(
                        "ANDROID_MUSIC_NO_SDK",
                        MusicSettingsStrings.spoofVideoStreamsClientTypeAndroidMusicNoSdk,
                    ),
                    Choice(
                        "ANDROID_MUSIC_REEL",
                        MusicSettingsStrings.spoofVideoStreamsClientTypeAndroidMusicReel,
                    ),
                    Choice(
                        "ANDROID_VR_SABR",
                        MusicSettingsStrings.spoofVideoStreamsClientTypeAndroidVrSabr,
                    ),
                    Choice(
                        "ANDROID_VR_DASH",
                        MusicSettingsStrings.spoofVideoStreamsClientTypeAndroidVrDash,
                    ),
                    Choice(
                        "ANDROID_VR_EXPERIMENTAL",
                        MusicSettingsStrings.spoofVideoStreamsClientTypeAndroidVrExperimental,
                    ),
                    Choice(
                        "ANDROID_XR_SABR",
                        MusicSettingsStrings.spoofVideoStreamsClientTypeAndroidXrSabr,
                    ),
                    Choice(
                        "ANDROID_XR_DASH",
                        MusicSettingsStrings.spoofVideoStreamsClientTypeAndroidXrDash,
                    ),
                    Choice(
                        "ANDROID_XR_EXPERIMENTAL",
                        MusicSettingsStrings.spoofVideoStreamsClientTypeAndroidXrExperimental,
                    ),
                    Choice(
                        "ANDROID_CREATOR",
                        MusicSettingsStrings.spoofVideoStreamsClientTypeAndroidCreator,
                    ),
                    Choice("TV_SABR", MusicSettingsStrings.spoofVideoStreamsClientTypeTvSabr),
                    Choice(
                        "TV_SABR_WII_U",
                        MusicSettingsStrings.spoofVideoStreamsClientTypeTvSabrWiiU,
                    ),
                    Choice("TV_DASH", MusicSettingsStrings.spoofVideoStreamsClientTypeTvDash),
                    Choice("TV_SIMPLY", MusicSettingsStrings.spoofVideoStreamsClientTypeTvSimply),
                    Choice("MWEB", MusicSettingsStrings.spoofVideoStreamsClientTypeMweb),
                    Choice(
                        "VISIONOS_1_03",
                        MusicSettingsStrings.spoofVideoStreamsClientTypeVisionos103,
                    ),
                    Choice(
                        "VISIONOS_1_02",
                        MusicSettingsStrings.spoofVideoStreamsClientTypeVisionos102,
                    ),
                    Choice(
                        "VISIONOS_1_06",
                        MusicSettingsStrings.spoofVideoStreamsClientTypeVisionos106,
                    ),
                    Choice(
                        "VISIONOS_1_06_AV1",
                        MusicSettingsStrings.spoofVideoStreamsClientTypeVisionos106Av1,
                    ),
                    Choice("ANDROID", MusicSettingsStrings.spoofVideoStreamsClientTypeAndroid),
                    Choice(
                        "GET_CHANNEL_FROM_ID",
                        MusicSettingsStrings.spoofVideoStreamsClientTypeGetChannelFromId,
                    ),
                    Choice(
                        "SAVE_TO_WATCH_LATER",
                        MusicSettingsStrings.spoofVideoStreamsClientTypeSaveToWatchLater,
                    ),
                ),
        )
    val changeShareSheet by
        toggle(
            default = false,
            key = "revanced_change_share_sheet",
            icon = PreferenceIcons.icon("revanced_hide_action_button_share"),
        )
    val playAlbumSongs by
        toggle(
            default = false,
            key = "revanced_music_play_album_songs",
            icon = PreferenceIcons.icon("revanced_music_play_album_songs"),
        )
    val disableMusicVideoInAlbum by
        toggle(
            default = false,
            key = "revanced_disable_music_video_in_album",
            icon = PreferenceIcons.icon("revanced_disable_music_video_in_album"),
        )
    val disableMusicVideoInAlbumRedirectType by
        choice(
            default = "REDIRECT",
            key = "revanced_disable_music_video_in_album_redirect_type",
            choices =
                listOf(
                    Choice(
                        "REDIRECT",
                        MusicSettingsStrings.disableMusicVideoInAlbumRedirectTypeRedirect,
                    ),
                    Choice(
                        "ON_CLICK",
                        MusicSettingsStrings.disableMusicVideoInAlbumRedirectTypeOnClick,
                    ),
                    Choice(
                        "ON_LONG_CLICK",
                        MusicSettingsStrings.disableMusicVideoInAlbumRedirectTypeOnLongClick,
                    ),
                ),
        )
    val externalDownloaderActionButton by
        toggle(
            default = false,
            key = "revanced_external_downloader_action",
            icon = PreferenceIcons.icon("settings_header_downloads_and_storage"),
        )
    val externalDownloaderFlyoutMenu by
        toggle(default = false, key = "revanced_external_downloader_flyout_menu")
    val externalDownloaderPackageName by
        text(
            default = "com.deniscerri.ytdl",
            key = "revanced_external_downloader_package_name",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val nativeDownloads by
        toggle(
            default = true,
            key = "revanced_music_native_downloads",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val smartDownloadsListened by
        toggle(
            default = false,
            key = "revanced_smart_downloads_listened",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val smartDownloadsLimit by
        choice(
            default = "100",
            key = "revanced_smart_downloads_limit",
            choices = listOf("25", "50", "100", "250").map { Choice(it, Verbatim(it)) },
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val inAppDownloads by
        toggle(
            default = true,
            key = "revanced_music_in_app_downloads",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val downloadsMark by
        toggle(
            default = true,
            key = "revanced_music_downloads_mark",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val downloadsSort by
        text(
            default = "ARTIST",
            key = "revanced_music_downloads_sort",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val appInfo by action(key = "revanced_app_info")
    val externalDownloaderPackageNameDialog by action(key = "revanced_external_downloader_package_name_dialog")
}
