package app.morphe.patches.music.utils.patch

import app.morphe.patches.music.MusicPatchStrings
import app.reseam.patch.RunList
import app.reseam.patch.settings.StringRef

internal enum class PatchList(
    val title: StringRef,
    val summary: StringRef,
) {
    APP_REFRESH_RATE(MusicPatchStrings.appRefreshRate, MusicPatchStrings.appRefreshRateDescription),
    BITRATE_DEFAULT_VALUE(MusicPatchStrings.bitrateDefaultValue, MusicPatchStrings.bitrateDefaultValueDescription),
    BYPASS_IMAGE_REGION_RESTRICTIONS(MusicPatchStrings.bypassImageRegionRestrictions, MusicPatchStrings.bypassImageRegionRestrictionsDescription),
    CERTIFICATE_SPOOF(MusicPatchStrings.certificateSpoof, MusicPatchStrings.certificateSpoofDescription),
    CHANGE_SHARE_SHEET(MusicPatchStrings.changeShareSheet, MusicPatchStrings.changeShareSheetDescription),
    CHANGE_START_PAGE(MusicPatchStrings.changeStartPage, MusicPatchStrings.changeStartPageDescription),
    CUSTOM_BRANDING_FOR_YOUTUBE_MUSIC(MusicPatchStrings.customBrandingForYoutubeMusic, MusicPatchStrings.customBrandingForYoutubeMusicDescription),
    DARK_THEME(MusicPatchStrings.darkTheme, MusicPatchStrings.darkThemeDescription),
    DISABLE_CAIRO_SPLASH_ANIMATION(MusicPatchStrings.disableCairoSplashAnimation, MusicPatchStrings.disableCairoSplashAnimationDescription),
    DISABLE_FORCED_AUTO_CAPTIONS(MusicPatchStrings.disableForcedAutoCaptions, MusicPatchStrings.disableForcedAutoCaptionsDescription),
    DISABLE_DISLIKE_REDIRECTION(MusicPatchStrings.disableDislikeRedirection, MusicPatchStrings.disableDislikeRedirectionDescription),
    DISABLE_MUSIC_VIDEO_IN_ALBUM(MusicPatchStrings.disableMusicVideoInAlbum, MusicPatchStrings.disableMusicVideoInAlbumDescription),
    DISABLE_QUIC_PROTOCOL(MusicPatchStrings.disableQuicProtocol, MusicPatchStrings.disableQuicProtocolDescription),
    UNLOCK_SMART_DOWNLOADS(MusicPatchStrings.unlockSmartDownloads, MusicPatchStrings.unlockSmartDownloadsDescription),
    DOWNLOADS(MusicPatchStrings.downloads, MusicPatchStrings.downloadsDescription),
    ENABLE_DEBUG_LOGGING(MusicPatchStrings.enableDebugLogging, MusicPatchStrings.enableDebugLoggingDescription),
    ENABLE_LANDSCAPE_MODE(MusicPatchStrings.enableLandscapeMode, MusicPatchStrings.enableLandscapeModeDescription),
    FLYOUT_MENU_COMPONENTS(MusicPatchStrings.flyoutMenuComponents, MusicPatchStrings.flyoutMenuComponentsDescription),
    FORCE_ORIGINAL_AUDIO(MusicPatchStrings.forceOriginalAudio, MusicPatchStrings.forceOriginalAudioDescription),
    WEBVIEW_SIGN_IN(MusicPatchStrings.webviewSignIn, MusicPatchStrings.webviewSignInDescription),
    GMSCORE_SUPPORT(MusicPatchStrings.gmscoreSupport, MusicPatchStrings.gmscoreSupportDescription),
    HIDE_ACCOUNT_COMPONENTS(MusicPatchStrings.hideAccountComponents, MusicPatchStrings.hideAccountComponentsDescription),
    HIDE_ACTION_BAR_COMPONENTS(MusicPatchStrings.hideActionBarComponents, MusicPatchStrings.hideActionBarComponentsDescription),
    HIDE_ADS(MusicPatchStrings.hideAds, MusicPatchStrings.hideAdsDescription),
    HIDE_LAYOUT_COMPONENTS(MusicPatchStrings.hideLayoutComponents, MusicPatchStrings.hideLayoutComponentsDescription),
    HIDE_OVERLAY_FILTER(MusicPatchStrings.hideOverlayFilter, MusicPatchStrings.hideOverlayFilterDescription),
    HIDE_PLAYER_OVERLAY_FILTER(MusicPatchStrings.hidePlayerOverlayFilter, MusicPatchStrings.hidePlayerOverlayFilterDescription),
    NAVIGATION_BAR_COMPONENTS(MusicPatchStrings.navigationBarComponents, MusicPatchStrings.navigationBarComponentsDescription),
    PLAYER_COMPONENTS(MusicPatchStrings.playerComponents, MusicPatchStrings.playerComponentsDescription),
    POTOKEN_PROVIDER(MusicPatchStrings.potokenProvider, MusicPatchStrings.potokenProviderDescription),
    REMOVE_BACKGROUND_PLAYBACK_RESTRICTIONS(MusicPatchStrings.removeBackgroundPlaybackRestrictions, MusicPatchStrings.removeBackgroundPlaybackRestrictionsDescription),
    REMOVE_VIEWER_DISCRETION_DIALOG(MusicPatchStrings.removeViewerDiscretionDialog, MusicPatchStrings.removeViewerDiscretionDialogDescription),
    RESTORE_OLD_STYLE_LIBRARY_SHELF(MusicPatchStrings.restoreOldStyleLibraryShelf, MusicPatchStrings.restoreOldStyleLibraryShelfDescription),
    RETURN_YOUTUBE_DISLIKE(MusicPatchStrings.returnYoutubeDislike, MusicPatchStrings.returnYoutubeDislikeDescription),
    RETURN_YOUTUBE_USERNAME(MusicPatchStrings.returnYoutubeUsername, MusicPatchStrings.returnYoutubeUsernameDescription),
    SANITIZE_SHARING_LINKS(MusicPatchStrings.sanitizeSharingLinks, MusicPatchStrings.sanitizeSharingLinksDescription),
    SETTINGS_FOR_YOUTUBE_MUSIC(MusicPatchStrings.settingsForYoutubeMusic, MusicPatchStrings.settingsForYoutubeMusicDescription),
    SETTINGS_MENU_FILTER(MusicPatchStrings.settingsMenuFilter, MusicPatchStrings.settingsMenuFilterDescription),
    SKIP_SILENCE(MusicPatchStrings.skipSilence, MusicPatchStrings.skipSilenceDescription),
    SPONSORBLOCK(MusicPatchStrings.sponsorblock, MusicPatchStrings.sponsorblockDescription),
    SPOOF_APP_VERSION(MusicPatchStrings.spoofAppVersion, MusicPatchStrings.spoofAppVersionDescription),
    SPOOF_APP_VERSION_FOR_LYRICS(MusicPatchStrings.spoofAppVersionForLyrics, MusicPatchStrings.spoofAppVersionForLyricsDescription),
    THIRD_PARTY_LYRICS(MusicPatchStrings.thirdPartyLyrics, MusicPatchStrings.thirdPartyLyricsDescription),
    TRANSLATIONS_FOR_YOUTUBE_MUSIC(MusicPatchStrings.translationsForYoutubeMusic, MusicPatchStrings.translationsForYoutubeMusicDescription),
    VIDEO_PLAYBACK(MusicPatchStrings.videoPlayback, MusicPatchStrings.videoPlaybackDescription),
    VISUAL_PREFERENCES_ICONS_FOR_YOUTUBE_MUSIC(MusicPatchStrings.visualPreferencesIconsForYoutubeMusic, MusicPatchStrings.visualPreferencesIconsForYoutubeMusicDescription),
    WATCH_HISTORY(MusicPatchStrings.watchHistory, MusicPatchStrings.watchHistoryDescription);

    val included: Boolean
        get() = this in includedPatches.values

    fun markIncluded() = includedPatches.add(this)
}

private val includedPatches = RunList<PatchList>()
