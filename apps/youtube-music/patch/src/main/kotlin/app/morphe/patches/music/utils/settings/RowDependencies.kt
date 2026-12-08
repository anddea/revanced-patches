package app.morphe.patches.music.utils.settings

import app.morphe.extension.music.settings.AccountSettings
import app.morphe.extension.music.settings.ActionBarSettings
import app.morphe.extension.music.settings.FlyoutMenuSettings
import app.morphe.extension.music.settings.GeneralSettings
import app.morphe.extension.music.settings.LyricsSettings
import app.morphe.extension.music.settings.MiscellaneousSettings
import app.morphe.extension.music.settings.NavigationBarSettings
import app.morphe.extension.music.settings.PlayerSettings
import app.morphe.extension.music.settings.ReturnYouTubeDislikeSettings
import app.morphe.extension.music.settings.SbSettings
import app.morphe.extension.music.settings.VideoSettings
import app.morphe.extension.music.settings.bindings.RowAvailability
import app.morphe.extension.shared.settings.BaseAppSettings
import app.morphe.extension.shared.settings.YouTubeSharedSettings
import app.reseam.patch.settings.enabledWhile
import app.reseam.patch.settings.onEnabled

/** When RVX let each row take changes: while another switch was on, or by its own condition. */
internal fun enableRowsLikeRvx() {
    enabledWhile(AccountSettings.hideAccountMenuEmptyComponent, AccountSettings.hideAccountMenu)
    enabledWhile(AccountSettings.hideAccountMenuFilterStrings, AccountSettings.hideAccountMenu)
    enabledWhile(ActionBarSettings.replaceActionButtonLikeType, ActionBarSettings.replaceActionButtonLike)
    enabledWhile(FlyoutMenuSettings.replaceFlyoutMenuDismissQueueContinueWatch, FlyoutMenuSettings.replaceFlyoutMenuDismissQueue)
    enabledWhile(FlyoutMenuSettings.replaceFlyoutMenuReportOnlyPlayer, FlyoutMenuSettings.replaceFlyoutMenuReport)
    enabledWhile(GeneralSettings.customFilterStrings, GeneralSettings.customFilter)
    enabledWhile(GeneralSettings.spoofAppVersionForLyricsTarget, GeneralSettings.spoofAppVersionForLyrics)
    enabledWhile(LyricsSettings.lyricsAbout, LyricsSettings.lyricsEnabled)
    enabledWhile(LyricsSettings.lyricsClearCache, LyricsSettings.lyricsEnabled)
    enabledWhile(LyricsSettings.lyricsCreditLineRegex, LyricsSettings.lyricsEnabled)
    enabledWhile(LyricsSettings.lyricsSourceAdvice, LyricsSettings.lyricsEnabled)
    enabledWhile(LyricsSettings.lyricsTextFilter, LyricsSettings.lyricsEnabled)
    enabledWhile(MiscellaneousSettings.disableMusicVideoInAlbumRedirectType, MiscellaneousSettings.disableMusicVideoInAlbum)
    enabledWhile(MiscellaneousSettings.externalDownloaderPackageNameDialog, MiscellaneousSettings.externalDownloaderActionButton)
    enabledWhile(NavigationBarSettings.enableCustomNavigationBarColorValue, NavigationBarSettings.enableCustomNavigationBarColor)
    enabledWhile(PlayerSettings.customPlayerBackgroundColorPrimary, PlayerSettings.changePlayerBackgroundColor)
    enabledWhile(PlayerSettings.customPlayerBackgroundColorSecondary, PlayerSettings.changePlayerBackgroundColor)
    enabledWhile(PlayerSettings.enableZenModePodcast, PlayerSettings.enableZenMode)
    enabledWhile(ReturnYouTubeDislikeSettings.rydCompactLayout, ReturnYouTubeDislikeSettings.rydEnabled)
    enabledWhile(ReturnYouTubeDislikeSettings.rydDislikePercentage, ReturnYouTubeDislikeSettings.rydEnabled)
    enabledWhile(ReturnYouTubeDislikeSettings.rydEstimatedLike, ReturnYouTubeDislikeSettings.rydEnabled)
    enabledWhile(ReturnYouTubeDislikeSettings.rydToastOnConnectionError, ReturnYouTubeDislikeSettings.rydEnabled)
    enabledWhile(SbSettings.sbApiUrl, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbCategoryFillerColor, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbCategoryHookColor, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbCategoryInteractionColor, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbCategoryIntroColor, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbCategoryMusicOfftopicColor, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbCategoryOutroColor, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbCategoryPreviewColor, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbCategorySelfPromoColor, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbCategorySponsorColor, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbToastOnConnectionError, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbToastOnSkip, SbSettings.sbEnabled)
    enabledWhile(VideoSettings.rememberPlaybackSpeedLastSelectedToast, VideoSettings.rememberPlaybackSpeedLastSelected)
    enabledWhile(VideoSettings.rememberVideoQualityLastSelectedToast, VideoSettings.rememberVideoQualityLastSelected)
    enabledWhile(YouTubeSharedSettings.spoofVideoStreamsSignInAndroidVrAbout, YouTubeSharedSettings.spoofVideoStreams)
    enabledWhile(YouTubeSharedSettings.spoofVideoStreamsSignInMwebAbout, YouTubeSharedSettings.spoofVideoStreams)
    enabledWhile(MiscellaneousSettings.downloadsMark, MiscellaneousSettings.inAppDownloads)
    enabledWhile(LyricsSettings.lyricsDynamicBackground, LyricsSettings.lyricsEnabled)
    enabledWhile(LyricsSettings.lyricsFocusSpotlight, LyricsSettings.lyricsEnabled)
    enabledWhile(LyricsSettings.lyricsForceCapitalize, LyricsSettings.lyricsEnabled)
    enabledWhile(LyricsSettings.lyricsForceCenter, LyricsSettings.lyricsEnabled)
    enabledWhile(LyricsSettings.lyricsGapDots, LyricsSettings.lyricsEnabled)
    enabledWhile(LyricsSettings.lyricsHanForm, LyricsSettings.lyricsEnabled)
    enabledWhile(LyricsSettings.lyricsHideInfo, LyricsSettings.lyricsEnabled)
    enabledWhile(LyricsSettings.lyricsHidePlayed, LyricsSettings.lyricsEnabled)
    enabledWhile(LyricsSettings.lyricsHideUnplayed, LyricsSettings.lyricsEnabled)
    enabledWhile(LyricsSettings.lyricsKeepScreenOn, LyricsSettings.lyricsEnabled)
    enabledWhile(LyricsSettings.lyricsMediasession, LyricsSettings.lyricsEnabled)
    enabledWhile(LyricsSettings.lyricsMiniplayer, LyricsSettings.lyricsEnabled)
    enabledWhile(LyricsSettings.lyricsOffsetMs, LyricsSettings.lyricsEnabled)
    enabledWhile(LyricsSettings.lyricsRomanize, LyricsSettings.lyricsEnabled)
    enabledWhile(LyricsSettings.lyricsRomanizeOnly, LyricsSettings.lyricsEnabled)
    enabledWhile(LyricsSettings.lyricsSbMatching, LyricsSettings.lyricsEnabled)
    enabledWhile(LyricsSettings.lyricsShowCopyButton, LyricsSettings.lyricsEnabled)
    enabledWhile(LyricsSettings.lyricsShowCurrentButton, LyricsSettings.lyricsEnabled)
    enabledWhile(LyricsSettings.lyricsShowRefreshButton, LyricsSettings.lyricsEnabled)
    enabledWhile(LyricsSettings.lyricsShowRomanizeButton, LyricsSettings.lyricsEnabled)
    enabledWhile(LyricsSettings.lyricsShowSection, LyricsSettings.lyricsEnabled)
    enabledWhile(LyricsSettings.lyricsShowTranslateButton, LyricsSettings.lyricsEnabled)
    enabledWhile(LyricsSettings.lyricsSourceDialog, LyricsSettings.lyricsEnabled)
    enabledWhile(LyricsSettings.lyricsSplitBackground, LyricsSettings.lyricsEnabled)
    enabledWhile(LyricsSettings.lyricsSpringScroll, LyricsSettings.lyricsEnabled)
    enabledWhile(LyricsSettings.lyricsStripTrailingPunctuation, LyricsSettings.lyricsEnabled)
    enabledWhile(LyricsSettings.lyricsTapToSeek, LyricsSettings.lyricsEnabled)
    enabledWhile(LyricsSettings.lyricsTextSize, LyricsSettings.lyricsEnabled)
    enabledWhile(LyricsSettings.lyricsTranslate, LyricsSettings.lyricsEnabled)
    enabledWhile(LyricsSettings.lyricsTranslateOnly, LyricsSettings.lyricsEnabled)
    enabledWhile(LyricsSettings.lyricsUseEmbedded, LyricsSettings.lyricsEnabled)
    enabledWhile(LyricsSettings.lyricsWordSync, LyricsSettings.lyricsEnabled)
    enabledWhile(PlayerSettings.miniplayerGlassAlbumTint, PlayerSettings.miniplayerGlass)
    enabledWhile(PlayerSettings.miniplayerGlassArtworkPadding, PlayerSettings.miniplayerGlass)
    onEnabled(PlayerSettings.miniplayerGlassMergeNavigationBar) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_miniplayer_glass_merge_navigation_bar")))
    }
    enabledWhile(PlayerSettings.miniplayerGlassBlur, PlayerSettings.miniplayerGlass)
    enabledWhile(PlayerSettings.miniplayerGlassBottomSpacing, PlayerSettings.miniplayerGlass)
    enabledWhile(PlayerSettings.miniplayerGlassCornerRadius, PlayerSettings.miniplayerGlass)
    enabledWhile(PlayerSettings.miniplayerGlassStyle, PlayerSettings.miniplayerGlass)
    enabledWhile(PlayerSettings.miniplayerGlassHideProgressBar, PlayerSettings.miniplayerGlass)
    enabledWhile(PlayerSettings.miniplayerGlassLight, PlayerSettings.miniplayerGlass)
    enabledWhile(PlayerSettings.miniplayerGlassOpacity, PlayerSettings.miniplayerGlass)
    enabledWhile(PlayerSettings.miniplayerGlassRim, PlayerSettings.miniplayerGlass)
    enabledWhile(PlayerSettings.miniplayerGlassSpinningArtwork, PlayerSettings.miniplayerGlass)
    enabledWhile(MiscellaneousSettings.spoofVideoStreamsClientType, YouTubeSharedSettings.spoofVideoStreams)
    enabledWhile(BaseAppSettings.debugProtobuffer, BaseAppSettings.debug)
    enabledWhile(BaseAppSettings.debugSpannable, BaseAppSettings.debug)
    enabledWhile(MiscellaneousSettings.externalDownloaderFlyoutMenu, MiscellaneousSettings.externalDownloaderActionButton)
    enabledWhile(BaseAppSettings.returnYoutubeUsernameDisplayFormat, BaseAppSettings.returnYoutubeUsernameEnabled)
    enabledWhile(BaseAppSettings.returnYoutubeUsernameYoutubeDataApiV3DeveloperKey, BaseAppSettings.returnYoutubeUsernameEnabled)
    enabledWhile(YouTubeSharedSettings.skipSilenceMinimumPause, YouTubeSharedSettings.skipSilence)
    enabledWhile(YouTubeSharedSettings.spoofVideoStreamsStatsForNerds, YouTubeSharedSettings.spoofVideoStreams)
    onEnabled(YouTubeSharedSettings.customBrandingSplashAnimationSize) {
        returnValue(RowAvailability.isEnabled(string("revanced_custom_branding_splash_animation_size")))
    }
    onEnabled(YouTubeSharedSettings.spoofVideoStreams) {
        returnValue(RowAvailability.isEnabled(string("revanced_spoof_video_streams")))
    }
    onEnabled(YouTubeSharedSettings.spoofVideoStreamsPlayerJsVariant) {
        returnValue(RowAvailability.isEnabled(string("revanced_spoof_video_streams_player_js_variant")))
    }
    onEnabled(GeneralSettings.darkThemeCustomColor) {
        returnValue(RowAvailability.isEnabled(string("revanced_dark_theme_custom_color")))
    }
    onEnabled(LyricsSettings.lyricsLineScale) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_lyrics_line_scale")))
    }
    onEnabled(YouTubeSharedSettings.potokenProvider) {
        returnValue(RowAvailability.isEnabled(string("revanced_potoken_provider")))
    }
    onEnabled(PlayerSettings.crossfadeCurvePreview) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_crossfade_curve")))
    }
    onEnabled(PlayerSettings.crossfadeCurve) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_crossfade_curve")))
    }
    onEnabled(PlayerSettings.crossfadeDuration) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_crossfade_duration")))
    }
    onEnabled(PlayerSettings.crossfadeOnAutoAdvance) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_crossfade_on_auto_advance")))
    }
    onEnabled(PlayerSettings.crossfadeOnSkip) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_crossfade_on_skip")))
    }
    onEnabled(PlayerSettings.crossfadeSessionControl) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_crossfade_session_control")))
    }
    onEnabled(LyricsSettings.lyricsAllowTransliteration) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_lyrics_allow_transliteration")))
    }
    onEnabled(LyricsSettings.lyricsBlurInactive) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_lyrics_blur_inactive")))
    }
    onEnabled(LyricsSettings.lyricsDuetOppositeSide) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_lyrics_duet_opposite_side")))
    }
    onEnabled(LyricsSettings.lyricsDynamicBackgroundAnimated) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_lyrics_dynamic_background_animated")))
    }
    onEnabled(LyricsSettings.lyricsLocalDictionaries) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_lyrics_local_dictionaries")))
    }
    onEnabled(LyricsSettings.lyricsMiniCharLimitDialog) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_lyrics_mini_char_limit")))
    }
    onEnabled(LyricsSettings.lyricsMiniEncapsulation) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_lyrics_mini_encapsulation")))
    }
    onEnabled(LyricsSettings.lyricsMiniInstrumental) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_lyrics_mini_instrumental")))
    }
    onEnabled(LyricsSettings.lyricsMiniNextOffsetMs) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_lyrics_mini_next_offset_ms")))
    }
    onEnabled(LyricsSettings.lyricsMiniTrackFormatDialog) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_lyrics_mini_track_format")))
    }
    onEnabled(LyricsSettings.lyricsRelaxScroll) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_lyrics_relax_scroll")))
    }
    onEnabled(LyricsSettings.lyricsRimeBuiltinSelected) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_lyrics_rime_builtin_selected")))
    }
    onEnabled(LyricsSettings.lyricsRomanizationProvidersDialog) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_lyrics_romanization_provider")))
    }
    onEnabled(LyricsSettings.lyricsRomanizeLanguageDialog) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_lyrics_romanize_language")))
    }
    onEnabled(LyricsSettings.lyricsSwapTransRoma) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_lyrics_swap_trans_roma")))
    }
    onEnabled(LyricsSettings.lyricsTranslationLanguageDialog) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_lyrics_translation_language")))
    }
    onEnabled(LyricsSettings.lyricsTranslationProvidersDialog) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_lyrics_translation_provider")))
    }
    onEnabled(LyricsSettings.lyricsUseAiSection) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_lyrics_use_ai_section")))
    }
    onEnabled(LyricsSettings.lyricsWordSmoothSweep) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_lyrics_word_smooth_sweep")))
    }
    onEnabled(NavigationBarSettings.navigationBarGlass) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_navigation_bar_glass")))
    }
    onEnabled(NavigationBarSettings.navigationBarGlassAlbumTint) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_navigation_bar_glass_album_tint")))
    }
    onEnabled(NavigationBarSettings.navigationBarGlassBlur) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_navigation_bar_glass_blur")))
    }
    onEnabled(NavigationBarSettings.navigationBarGlassBottomSpacing) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_navigation_bar_glass_bottom_spacing")))
    }
    onEnabled(NavigationBarSettings.navigationBarGlassButtonSpacing) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_navigation_bar_glass_button_spacing")))
    }
    onEnabled(NavigationBarSettings.navigationBarGlassHeight) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_navigation_bar_glass_height")))
    }
    onEnabled(NavigationBarSettings.navigationBarGlassSize) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_navigation_bar_glass_height")))
    }
    onEnabled(NavigationBarSettings.navigationBarGlassHideIndicator) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_navigation_bar_glass_hide_indicator")))
    }
    onEnabled(NavigationBarSettings.navigationBarGlassLight) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_navigation_bar_glass_light")))
    }
    onEnabled(NavigationBarSettings.navigationBarGlassOpacity) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_navigation_bar_glass_opacity")))
    }
    onEnabled(NavigationBarSettings.navigationBarGlassRim) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_navigation_bar_glass_rim")))
    }
    onEnabled(NavigationBarSettings.navigationBarGlassWidth) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_navigation_bar_glass_width")))
    }
    onEnabled(GeneralSettings.notificationDotColor) {
        returnValue(RowAvailability.isEnabled(string("revanced_notification_dot_color")))
    }
    onEnabled(PlayerSettings.changeMiniplayerColor) {
        returnValue(RowAvailability.isEnabled(string("revanced_change_miniplayer_color")))
    }
    onEnabled(PlayerSettings.changeNavigationBarColor) {
        returnValue(RowAvailability.isEnabled(string("revanced_music_change_navigation_bar_color")))
    }
    onEnabled(BaseAppSettings.spoofStreamingDataUseJs) {
        returnValue(RowAvailability.isEnabled(string("revanced_spoof_streaming_data_use_js")))
    }
}
