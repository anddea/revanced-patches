package app.morphe.patches.youtube.utils.settings

import app.morphe.extension.shared.settings.BaseAppSettings
import app.morphe.extension.shared.settings.YouTubeSharedSettings
import app.morphe.extension.youtube.settings.AdsSettings
import app.morphe.extension.youtube.settings.AisListSettings
import app.morphe.extension.youtube.settings.AlternativeThumbnailsSettings
import app.morphe.extension.youtube.settings.CaptionsSettings
import app.morphe.extension.youtube.settings.CoreSettings
import app.morphe.extension.youtube.settings.ExploreMenuComponentsSettings
import app.morphe.extension.youtube.settings.FeedChannelPageSettings
import app.morphe.extension.youtube.settings.FeedFlyoutMenuSettings
import app.morphe.extension.youtube.settings.FeedSettings
import app.morphe.extension.youtube.settings.FeedVideoActionsSettings
import app.morphe.extension.youtube.settings.FeedVideoFilterSettings
import app.morphe.extension.youtube.settings.GeminiSettings
import app.morphe.extension.youtube.settings.GeneralAccountMenuSettings
import app.morphe.extension.youtube.settings.GeneralCustomFilterSettings
import app.morphe.extension.youtube.settings.GeneralNavigationBarSettings
import app.morphe.extension.youtube.settings.OfflineDownloadsSettings
import app.morphe.extension.youtube.settings.GeneralOverrideButtonsSettings
import app.morphe.extension.youtube.settings.GeneralSettings
import app.morphe.extension.youtube.settings.GeneralToolbarSettings
import app.morphe.extension.youtube.settings.LiveChatTranslationSettings
import app.morphe.extension.youtube.settings.MiscellaneousSettings
import app.morphe.extension.youtube.settings.PlayerActionButtonsSettings
import app.morphe.extension.youtube.settings.PlayerAmbientModeSettings
import app.morphe.extension.youtube.settings.PlayerButtonsSettings
import app.morphe.extension.youtube.settings.PlayerCommentsSettings
import app.morphe.extension.youtube.settings.PlayerFlyoutMenuSettings
import app.morphe.extension.youtube.settings.PlayerFullscreenSettings
import app.morphe.extension.youtube.settings.PlayerMiniplayerSettings
import app.morphe.extension.youtube.settings.PlayerSeekbarSettings
import app.morphe.extension.youtube.settings.PlayerSettings
import app.morphe.extension.youtube.settings.PlayerVideoDescriptionSettings
import app.morphe.extension.youtube.settings.PlaylistsSettings
import app.morphe.extension.youtube.settings.ReturnYouTubeDislikeSettings
import app.morphe.extension.youtube.settings.SbSettings
import app.morphe.extension.youtube.settings.ShortsExperimentalFlagsSettings
import app.morphe.extension.youtube.settings.ShortsPlayerComponentsCustomActionsSettings
import app.morphe.extension.youtube.settings.ShortsSettings
import app.morphe.extension.youtube.settings.SwipeControlsSettings
import app.morphe.extension.youtube.settings.VideoCodecSettings
import app.morphe.extension.youtube.settings.VideoPlaybackSpeedSettings
import app.morphe.extension.youtube.settings.VideoQualitySettings
import app.morphe.extension.youtube.settings.VoiceOverTranslationGoogleSettings
import app.morphe.extension.youtube.settings.VoiceOverTranslationYandexSettings
import app.morphe.extension.youtube.settings.bindings.RowAvailability
import app.reseam.patch.settings.enabledWhile
import app.reseam.patch.settings.onEnabled

/** When RVX let each row take changes: while another switch was on, or by its own condition. */
internal fun enableRowsLikeRvx() {
    enabledWhile(AdsSettings.adsChannelWhitelist, AdsSettings.hideVideoAds)
    enabledWhile(AisListSettings.aislistSubmitUsername, AisListSettings.aislistSubmitFlyoutMenu)
    enabledWhile(PlayerSeekbarSettings.customSeekbarThumbFilePicker, PlayerSeekbarSettings.customSeekbarThumb)
    enabledWhile(PlayerSeekbarSettings.customSeekbarThumbScaleType, PlayerSeekbarSettings.customSeekbarThumb)
    enabledWhile(AlternativeThumbnailsSettings.dearrowCasualMode, AlternativeThumbnailsSettings.dearrowTitles)
    enabledWhile(AlternativeThumbnailsSettings.dearrowTitlesIcon, AlternativeThumbnailsSettings.dearrowTitles)
    enabledWhile(AlternativeThumbnailsSettings.dearrowVoteTimeStep, AlternativeThumbnailsSettings.dearrowVoteButton)
    enabledWhile(OfflineDownloadsSettings.downloadAudioLanguage, GeneralOverrideButtonsSettings.nativeDownloads)
    enabledWhile(GeneralOverrideButtonsSettings.downloadForce4k, GeneralOverrideButtonsSettings.nativeDownloads)
    enabledWhile(PlayerAmbientModeSettings.enhancedAmbientModeBlur, PlayerAmbientModeSettings.enhancedAmbientMode)
    enabledWhile(PlayerAmbientModeSettings.enhancedAmbientModeDimWhileScrolling, PlayerAmbientModeSettings.enhancedAmbientMode)
    enabledWhile(PlayerAmbientModeSettings.enhancedAmbientModeReadableText, PlayerAmbientModeSettings.enhancedAmbientMode)
    enabledWhile(PlayerAmbientModeSettings.enhancedAmbientModeSmoothing, PlayerAmbientModeSettings.enhancedAmbientMode)
    enabledWhile(PlayerAmbientModeSettings.enhancedAmbientModeStrength, PlayerAmbientModeSettings.enhancedAmbientMode)
    enabledWhile(FeedVideoActionsSettings.fullscreenVideoScaleButtonFullscreenOnly, FeedVideoActionsSettings.fullscreenVideoScaleButton)
    enabledWhile(LiveChatTranslationSettings.liveChatTranslateBold, LiveChatTranslationSettings.liveChatTranslate)
    enabledWhile(LiveChatTranslationSettings.liveChatTranslateCopyButton, LiveChatTranslationSettings.liveChatTranslate)
    enabledWhile(LiveChatTranslationSettings.liveChatTranslateExclude, LiveChatTranslationSettings.liveChatTranslate)
    enabledWhile(LiveChatTranslationSettings.liveChatTranslateLanguage, LiveChatTranslationSettings.liveChatTranslate)
    enabledWhile(LiveChatTranslationSettings.liveChatTranslateMaxLength, LiveChatTranslationSettings.liveChatTranslate)
    enabledWhile(LiveChatTranslationSettings.liveChatTranslateProvider, LiveChatTranslationSettings.liveChatTranslate)
    enabledWhile(LiveChatTranslationSettings.liveChatTranslateStyle, LiveChatTranslationSettings.liveChatTranslate)
    enabledWhile(LiveChatTranslationSettings.liveChatTranslateUseColor, LiveChatTranslationSettings.liveChatTranslate)
    enabledWhile(GeneralOverrideButtonsSettings.revancedMusicPackageName, GeneralOverrideButtonsSettings.overrideYoutubeMusicButtons)
    enabledWhile(LiveChatTranslationSettings.spoofVideoStreamsClientType, YouTubeSharedSettings.spoofVideoStreams)
    enabledWhile(PlaylistsSettings.swapSaveAndQueueActions, PlaylistsSettings.saveToWatchLaterButton)
    enabledWhile(VoiceOverTranslationGoogleSettings.googleVotAutoTranslate, VoiceOverTranslationGoogleSettings.googleVotEnabled)
    enabledWhile(VoiceOverTranslationGoogleSettings.googleVotCaptionLanguage, VoiceOverTranslationGoogleSettings.googleVotEnabled)
    enabledWhile(VoiceOverTranslationGoogleSettings.googleVotMaxSpeechRate, VoiceOverTranslationGoogleSettings.googleVotEnabled)
    enabledWhile(VoiceOverTranslationGoogleSettings.googleVotOriginalAudioVolume, VoiceOverTranslationGoogleSettings.googleVotEnabled)
    enabledWhile(VoiceOverTranslationGoogleSettings.googleVotPauseWhilePreparing, VoiceOverTranslationGoogleSettings.googleVotEnabled)
    enabledWhile(VoiceOverTranslationGoogleSettings.googleVotTranslationService, VoiceOverTranslationGoogleSettings.googleVotEnabled)
    enabledWhile(VoiceOverTranslationGoogleSettings.googleVotTranslationVolume, VoiceOverTranslationGoogleSettings.googleVotEnabled)
    enabledWhile(VoiceOverTranslationGoogleSettings.googleVotTtsVoiceType, VoiceOverTranslationGoogleSettings.googleVotEnabled)
    enabledWhile(VoiceOverTranslationGoogleSettings.googleVotUseNativeTts, VoiceOverTranslationGoogleSettings.googleVotEnabled)
    enabledWhile(VoiceOverTranslationGoogleSettings.votMymemoryInfo, VoiceOverTranslationGoogleSettings.googleVotEnabled)
    enabledWhile(VoiceOverTranslationGoogleSettings.votOpenrouterInfo, VoiceOverTranslationGoogleSettings.googleVotEnabled)
    enabledWhile(VideoQualitySettings.advancedVideoQualityMenuType, VideoQualitySettings.advancedVideoQualityMenu)
    enabledWhile(PlayerSeekbarSettings.appendTimeStampInformationPlaybackSpeedMenuType, PlayerSeekbarSettings.appendTimeStampInformation)
    enabledWhile(PlayerSeekbarSettings.appendTimeStampInformationType, PlayerSeekbarSettings.appendTimeStampInformation)
    enabledWhile(PlayerSeekbarSettings.appendTimeStampInformationVideoQualityMenuType, PlayerSeekbarSettings.appendTimeStampInformation)
    enabledWhile(GeneralCustomFilterSettings.customFilterStrings, GeneralCustomFilterSettings.customFilter)
    enabledWhile(VideoPlaybackSpeedSettings.customPlaybackAudioPitches, VideoPlaybackSpeedSettings.enablePlaybackAudioPitch)
    enabledWhile(VideoPlaybackSpeedSettings.customPlaybackSpeedMenuType, VideoPlaybackSpeedSettings.enableCustomPlaybackSpeed)
    enabledWhile(VideoPlaybackSpeedSettings.customPlaybackSpeeds, VideoPlaybackSpeedSettings.enableCustomPlaybackSpeed)
    enabledWhile(PlayerSeekbarSettings.customSeekbarColorAccent, PlayerSeekbarSettings.enableCustomSeekbarColor)
    enabledWhile(PlayerSeekbarSettings.customSeekbarColorPrimary, PlayerSeekbarSettings.enableCustomSeekbarColor)
    enabledWhile(BaseAppSettings.debugProtobuffer, BaseAppSettings.debug)
    enabledWhile(BaseAppSettings.debugSpannable, BaseAppSettings.debug)
    enabledWhile(VideoQualitySettings.disableDefaultPlaybackSpeedMusicType, VideoQualitySettings.disableDefaultPlaybackSpeedMusic)
    enabledWhile(VideoPlaybackSpeedSettings.enablePlaybackAudioPitch, VideoPlaybackSpeedSettings.enableCustomPlaybackSpeed)
    enabledWhile(ShortsExperimentalFlagsSettings.enableShortsClearMode, ShortsExperimentalFlagsSettings.enableShortsTimeStamp)
    enabledWhile(GeneralToolbarSettings.enableWideSearchBarInYouTab, GeneralToolbarSettings.enableWideSearchBar)
    enabledWhile(GeneralToolbarSettings.enableWideSearchBarWithHeader, GeneralToolbarSettings.enableWideSearchBar)
    enabledWhile(PlayerSeekbarSettings.gradientSeekbarPositions, PlayerSeekbarSettings.enableCustomSeekbarColor)
    enabledWhile(GeneralAccountMenuSettings.hideAccountMenuFilterStrings, GeneralAccountMenuSettings.hideAccountMenu)
    enabledWhile(GeneralAccountMenuSettings.hideAccountMenuFilterType, GeneralAccountMenuSettings.hideAccountMenu)
    enabledWhile(FeedChannelPageSettings.hideChannelTabFilterStrings, FeedChannelPageSettings.hideChannelTab)
    enabledWhile(PlayerCommentsSettings.hideCommentsCarouselFilterStrings, PlayerCommentsSettings.hideCommentsCarousel)
    enabledWhile(PlayerCommentsSettings.hideCommentsCarouselFilterType, PlayerCommentsSettings.hideCommentsCarousel)
    enabledWhile(FeedFlyoutMenuSettings.hideFeedFlyoutMenuFilterStrings, FeedFlyoutMenuSettings.hideFeedFlyoutMenu)
    enabledWhile(FeedFlyoutMenuSettings.hideFeedFlyoutMenuFilterType, FeedFlyoutMenuSettings.hideFeedFlyoutMenu)
    enabledWhile(GeneralNavigationBarSettings.hideNavigationNotificationsButton, GeneralNavigationBarSettings.switchCreateWithNotificationsButton)
    enabledWhile(PlayerCommentsSettings.hidePreviewCommentType, PlayerCommentsSettings.hidePreviewComment)
    enabledWhile(ShortsSettings.hideShortsShelfChannel, ShortsSettings.hideShortsShelf)
    enabledWhile(ShortsSettings.hideShortsShelfHistory, ShortsSettings.hideShortsShelf)
    enabledWhile(ShortsSettings.hideShortsShelfHomeRelatedVideos, ShortsSettings.hideShortsShelf)
    enabledWhile(ShortsSettings.hideShortsShelfSearch, ShortsSettings.hideShortsShelf)
    enabledWhile(ShortsSettings.hideShortsShelfSubscriptions, ShortsSettings.hideShortsShelf)
    enabledWhile(ShortsSettings.hideShortsShelfVideoDescription, ShortsSettings.hideShortsShelf)
    enabledWhile(PlayerFullscreenSettings.keepLandscapeModeTimeout, PlayerFullscreenSettings.keepLandscapeMode)
    enabledWhile(FeedVideoActionsSettings.overlayButtonExternalDownloaderQueueManager, FeedVideoActionsSettings.overlayButtonExternalDownloader)
    enabledWhile(FeedVideoActionsSettings.overlayButtonLoopSegmentMarkerSize, FeedVideoActionsSettings.overlayButtonLoopSegmentSeekbar)
    enabledWhile(FeedVideoActionsSettings.overlayButtonPlayAllType, FeedVideoActionsSettings.overlayButtonPlayAll)
    enabledWhile(FeedVideoActionsSettings.overlayButtonSpeedDialogType, FeedVideoActionsSettings.overlayButtonSpeedDialog)
    enabledWhile(GeneralOverrideButtonsSettings.overrideVideoDownloadButtonQueueManager, GeneralOverrideButtonsSettings.overrideVideoDownloadButton)
    enabledWhile(VideoPlaybackSpeedSettings.rememberPlaybackSpeedLastSelectedToast, VideoPlaybackSpeedSettings.rememberPlaybackSpeedLastSelected)
    enabledWhile(VideoPlaybackSpeedSettings.rememberPlaybackSpeedShortsLastSelectedToast, VideoPlaybackSpeedSettings.rememberPlaybackSpeedShortsLastSelected)
    enabledWhile(VideoQualitySettings.rememberVideoQualityLastSelectedToast, VideoQualitySettings.rememberVideoQualityLastSelected)
    enabledWhile(VideoQualitySettings.rememberVideoQualityShortsLastSelectedToast, VideoQualitySettings.rememberVideoQualityShortsLastSelected)
    enabledWhile(PlayerActionButtonsSettings.remixButtonIndex, PlayerActionButtonsSettings.hideActionButtonIndex)
    enabledWhile(GeneralOverrideButtonsSettings.replaceDownloadsPage, GeneralOverrideButtonsSettings.inAppDownloader)
    enabledWhile(OfflineDownloadsSettings.offlineUseYoutubePlayer, GeneralOverrideButtonsSettings.inAppDownloader)
    enabledWhile(OfflineDownloadsSettings.offlineCodecH264, GeneralOverrideButtonsSettings.inAppDownloader)
    enabledWhile(OfflineDownloadsSettings.offlineCodecVp9, GeneralOverrideButtonsSettings.inAppDownloader)
    enabledWhile(OfflineDownloadsSettings.offlineCodecAv1, GeneralOverrideButtonsSettings.inAppDownloader)
    enabledWhile(OfflineDownloadsSettings.offlineAudioOpus, GeneralOverrideButtonsSettings.inAppDownloader)
    enabledWhile(OfflineDownloadsSettings.offlineAudioAac, GeneralOverrideButtonsSettings.inAppDownloader)
    enabledWhile(OfflineDownloadsSettings.offlineMinHeight, GeneralOverrideButtonsSettings.inAppDownloader)
    enabledWhile(OfflineDownloadsSettings.offlineSpeedLimit, GeneralOverrideButtonsSettings.inAppDownloader)
    enabledWhile(OfflineDownloadsSettings.offlineMaxHeight, GeneralOverrideButtonsSettings.inAppDownloader)
    enabledWhile(OfflineDownloadsSettings.offlineShowFormatIds, GeneralOverrideButtonsSettings.inAppDownloader)
    enabledWhile(OfflineDownloadsSettings.offlineShowOptionIcons, GeneralOverrideButtonsSettings.inAppDownloader)
    enabledWhile(OfflineDownloadsSettings.offlineVideoFolder, GeneralOverrideButtonsSettings.inAppDownloader)
    enabledWhile(OfflineDownloadsSettings.offlineAudioFolder, GeneralOverrideButtonsSettings.inAppDownloader)
    enabledWhile(OfflineDownloadsSettings.offlineThumbnailFolder, GeneralOverrideButtonsSettings.inAppDownloader)
    enabledWhile(OfflineDownloadsSettings.offlineSaveThumbnail, GeneralOverrideButtonsSettings.inAppDownloader)
    enabledWhile(OfflineDownloadsSettings.offlineFileNameVideoId, GeneralOverrideButtonsSettings.inAppDownloader)
    enabledWhile(OfflineDownloadsSettings.doubleTapSeekBackward, GeneralOverrideButtonsSettings.inAppDownloader)
    enabledWhile(OfflineDownloadsSettings.doubleTapSeekForward, GeneralOverrideButtonsSettings.inAppDownloader)
    enabledWhile(PlayerSeekbarSettings.replaceTimeStampAction, PlayerSeekbarSettings.appendTimeStampInformation)
    enabledWhile(BaseAppSettings.returnYoutubeUsernameDisplayFormat, BaseAppSettings.returnYoutubeUsernameEnabled)
    enabledWhile(BaseAppSettings.returnYoutubeUsernameYoutubeDataApiV3DeveloperKey, BaseAppSettings.returnYoutubeUsernameEnabled)
    enabledWhile(GeneralSettings.setTranscriptCookiesAll, GeneralSettings.setTranscriptCookies)
    enabledWhile(PlaylistsSettings.shortsCustomActionsSpeedDialogType, ShortsPlayerComponentsCustomActionsSettings.shortsCustomActionsSpeedDialog)
    enabledWhile(ShortsExperimentalFlagsSettings.shortsNavigationBarHeightPercentage, ShortsExperimentalFlagsSettings.hideShortsNavigationBar)
    enabledWhile(GeneralOverrideButtonsSettings.showOfflineLibraryButton, GeneralOverrideButtonsSettings.inAppDownloader)
    enabledWhile(GeneralNavigationBarSettings.showSettingsButtonType, GeneralNavigationBarSettings.showSettingsButton)
    enabledWhile(GeneralToolbarSettings.showToolbarSettingsButtonIndex, GeneralToolbarSettings.showToolbarSettingsButton)
    enabledWhile(GeneralToolbarSettings.showToolbarSettingsButtonType, GeneralToolbarSettings.showToolbarSettingsButton)
    enabledWhile(GeneralToolbarSettings.showToolbarSettingsButtonTypeInYouTab, GeneralToolbarSettings.showToolbarSettingsButton)
    enabledWhile(PlayerFullscreenSettings.showVideoTitleSection, PlayerFullscreenSettings.disableEngagementPanel)
    enabledWhile(PlayerSettings.skipAutoplayCountdown, PlayerSettings.hideEndScreenSuggestedVideo)
    enabledWhile(GeneralSettings.spoofAppVersionTarget, GeneralSettings.spoofAppVersion)
    enabledWhile(GeneralSettings.transcriptCookies, GeneralSettings.setTranscriptCookies)
    enabledWhile(GeneralSettings.transcriptCookiesAbout, GeneralSettings.setTranscriptCookies)
    enabledWhile(MiscellaneousSettings.watchNextProcessingDelay, MiscellaneousSettings.enableWatchNextProcessingDelay)
    enabledWhile(ReturnYouTubeDislikeSettings.rydCompactLayout, ReturnYouTubeDislikeSettings.rydEnabled)
    enabledWhile(ReturnYouTubeDislikeSettings.rydDislikePercentage, ReturnYouTubeDislikeSettings.rydEnabled)
    enabledWhile(ReturnYouTubeDislikeSettings.rydEstimatedLike, ReturnYouTubeDislikeSettings.rydEnabled)
    enabledWhile(ReturnYouTubeDislikeSettings.rydToastOnConnectionError, ReturnYouTubeDislikeSettings.rydEnabled)
    enabledWhile(SbSettings.sbApiUrl, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbAutoHideSkipButton, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbAutoHideSkipButtonDuration, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbCompactSkipButton, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbCreateNewSegment, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbCreateNewSegmentStep, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbCategoryFiller, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbCategoryFillerColor, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbCategoryHighlight, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbCategoryHighlightColor, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbCategoryHook, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbCategoryHookColor, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbCategoryInteraction, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbCategoryInteractionColor, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbCategoryIntro, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbCategoryIntroColor, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbLocalTimeSavedMilliseconds, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbLocalTimeSavedNumberSegments, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbSegmentMinDuration, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbCategoryMusicOfftopic, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbCategoryMusicOfftopicColor, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbOfflineSegments, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbCategoryOutro, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbCategoryOutroColor, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbCategoryPreview, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbCategoryPreviewColor, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbCategorySelfPromo, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbCategorySelfPromoColor, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbCategorySponsor, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbCategorySponsorColor, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbSquareLayout, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbToastOnConnectionError, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbToastOnSkip, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbTrackSkipCount, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbVideoLengthWithoutSegments, SbSettings.sbEnabled)
    enabledWhile(SbSettings.sbVotingButton, SbSettings.sbEnabled)
    enabledWhile(VoiceOverTranslationYandexSettings.votAudioProxyEnabled, VoiceOverTranslationYandexSettings.votEnabled)
    enabledWhile(VoiceOverTranslationYandexSettings.votProxyUrlFetch, VoiceOverTranslationYandexSettings.votEnabled)
    enabledWhile(VoiceOverTranslationYandexSettings.votOauthSignIn, VoiceOverTranslationYandexSettings.votEnabled)
    enabledWhile(VoiceOverTranslationYandexSettings.votAutoTranslate, VoiceOverTranslationYandexSettings.votEnabled)
    enabledWhile(VoiceOverTranslationYandexSettings.votOauthDisplayName, VoiceOverTranslationYandexSettings.votEnabled)
    enabledWhile(VoiceOverTranslationYandexSettings.votOauthToken, VoiceOverTranslationYandexSettings.votEnabled)
    enabledWhile(VoiceOverTranslationYandexSettings.votOauthTokenExpiresAt, VoiceOverTranslationYandexSettings.votEnabled)
    enabledWhile(VoiceOverTranslationYandexSettings.votOriginalAudioVolume, VoiceOverTranslationYandexSettings.votEnabled)
    enabledWhile(VoiceOverTranslationYandexSettings.votPauseVideoWhilePreparingTranslation, VoiceOverTranslationYandexSettings.votEnabled)
    enabledWhile(VoiceOverTranslationYandexSettings.votProxyUrl, VoiceOverTranslationYandexSettings.votEnabled)
    enabledWhile(VoiceOverTranslationYandexSettings.votSourceLanguage, VoiceOverTranslationYandexSettings.votEnabled)
    enabledWhile(VoiceOverTranslationYandexSettings.votTargetLanguage, VoiceOverTranslationYandexSettings.votEnabled)
    enabledWhile(VoiceOverTranslationYandexSettings.votTranslationVolume, VoiceOverTranslationYandexSettings.votEnabled)
    enabledWhile(VoiceOverTranslationYandexSettings.votUseLiveVoices, VoiceOverTranslationYandexSettings.votEnabled)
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
    onEnabled(AlternativeThumbnailsSettings.dearrowCasualModeMinVotes) {
        returnValue(RowAvailability.isEnabled(string("revanced_dearrow_casual_mode_min_votes")))
    }
    onEnabled(AlternativeThumbnailsSettings.dearrowCleanUpTitles) {
        returnValue(RowAvailability.isEnabled(string("revanced_dearrow_clean_up_titles")))
    }
    onEnabled(GeneralNavigationBarSettings.disableAutoHideNavigationBar) {
        returnValue(RowAvailability.isEnabled(string("revanced_disable_auto_hide_navigation_bar")))
    }
    onEnabled(GeneralNavigationBarSettings.disableIconOnlyNavigationButtons) {
        returnValue(RowAvailability.isEnabled(string("revanced_disable_icon_only_navigation_buttons")))
    }
    onEnabled(PlayerAmbientModeSettings.enhancedAmbientMode) {
        returnValue(RowAvailability.isEnabled(string("revanced_enhanced_ambient_mode")))
    }
    onEnabled(PlayerAmbientModeSettings.enhancedAmbientModeDimDuration) {
        returnValue(RowAvailability.isEnabled(string("revanced_enhanced_ambient_mode_dim_duration")))
    }
    onEnabled(ExploreMenuComponentsSettings.hideCoursesMenu) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_courses_menu")))
    }
    onEnabled(ExploreMenuComponentsSettings.hideFashionMenu) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_fashion_menu")))
    }
    onEnabled(ExploreMenuComponentsSettings.hideGamingMenu) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_gaming_menu")))
    }
    onEnabled(ExploreMenuComponentsSettings.hideHypeMenu) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_hype_menu")))
    }
    onEnabled(ExploreMenuComponentsSettings.hideLearningMenu) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_learning_menu")))
    }
    onEnabled(ExploreMenuComponentsSettings.hideLiveMenu) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_live_menu")))
    }
    onEnabled(ExploreMenuComponentsSettings.hideMembershipsMenu) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_memberships_menu")))
    }
    onEnabled(ExploreMenuComponentsSettings.hideMoviesMenu) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_movies_menu")))
    }
    onEnabled(ExploreMenuComponentsSettings.hideMusicMenu) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_music_menu")))
    }
    onEnabled(ExploreMenuComponentsSettings.hideNewsMenu) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_news_menu")))
    }
    onEnabled(ExploreMenuComponentsSettings.hidePlayablesMenu) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_playables_menu")))
    }
    onEnabled(ExploreMenuComponentsSettings.hidePodcastsMenu) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_podcasts_menu")))
    }
    onEnabled(FeedSettings.hidePostDislikeButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_post_dislike_button")))
    }
    onEnabled(ExploreMenuComponentsSettings.hidePrivacyTosFooter) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_privacy_tos_footer")))
    }
    onEnabled(ExploreMenuComponentsSettings.hideShoppingMenu) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_shopping_menu")))
    }
    onEnabled(ExploreMenuComponentsSettings.hideSportsMenu) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_sports_menu")))
    }
    onEnabled(ExploreMenuComponentsSettings.hideYoutubeCreateMenu) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_youtube_create_menu")))
    }
    onEnabled(ExploreMenuComponentsSettings.hideYoutubeKidsMenu) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_youtube_kids_menu")))
    }
    onEnabled(ExploreMenuComponentsSettings.hideYoutubeMusicMenu) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_youtube_music_menu")))
    }
    onEnabled(ExploreMenuComponentsSettings.hideYoutubePremiumMenu) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_youtube_premium_menu")))
    }
    onEnabled(ExploreMenuComponentsSettings.hideYoutubeStudioMenu) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_youtube_studio_menu")))
    }
    onEnabled(ExploreMenuComponentsSettings.hideYoutubeWorksMenu) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_youtube_works_menu")))
    }
    onEnabled(GeneralSettings.lightThemeCustomColor) {
        returnValue(RowAvailability.isEnabled(string("revanced_light_theme_custom_color")))
    }
    onEnabled(LiveChatTranslationSettings.liveChatTranslateColor) {
        returnValue(RowAvailability.isEnabled(string("revanced_live_chat_translate_color")))
    }
    onEnabled(LiveChatTranslationSettings.liveChatTranslateDeeplApiKey) {
        returnValue(RowAvailability.isEnabled(string("revanced_live_chat_translate_deepl_api_key")))
    }
    onEnabled(PlayerMiniplayerSettings.miniplayerGlass) {
        returnValue(RowAvailability.isEnabled(string("revanced_miniplayer_glass")))
    }
    onEnabled(PlayerMiniplayerSettings.miniplayerGlassBottomSpacing) {
        returnValue(RowAvailability.isEnabled(string("revanced_miniplayer_glass_bottom_spacing")))
    }
    onEnabled(GeneralNavigationBarSettings.navigationBarGlass) {
        returnValue(RowAvailability.isEnabled(string("revanced_navigation_bar_glass")))
    }
    onEnabled(GeneralNavigationBarSettings.navigationBarGlassBottomSpacing) {
        returnValue(RowAvailability.isEnabled(string("revanced_navigation_bar_glass_bottom_spacing")))
    }
    onEnabled(GeneralNavigationBarSettings.navigationBarGlassButtonSpacing) {
        returnValue(RowAvailability.isEnabled(string("revanced_navigation_bar_glass_button_spacing")))
    }
    onEnabled(PlayerMiniplayerSettings.navigationBarGlassEdge) {
        returnValue(RowAvailability.isEnabled(string("revanced_navigation_bar_glass_edge")))
    }
    onEnabled(GeneralNavigationBarSettings.navigationBarGlassHeight) {
        returnValue(RowAvailability.isEnabled(string("revanced_navigation_bar_glass_height")))
    }
    onEnabled(GeneralNavigationBarSettings.navigationBarGlassSize) {
        returnValue(RowAvailability.isEnabled(string("revanced_navigation_bar_glass_height")))
    }
    onEnabled(GeneralNavigationBarSettings.navigationBarGlassOpacity) {
        returnValue(RowAvailability.isEnabled(string("revanced_navigation_bar_glass_opacity")))
    }
    onEnabled(PlayerMiniplayerSettings.navigationBarGlassRound) {
        returnValue(RowAvailability.isEnabled(string("revanced_navigation_bar_glass_round")))
    }
    onEnabled(GeneralNavigationBarSettings.navigationBarGlassWidth) {
        returnValue(RowAvailability.isEnabled(string("revanced_navigation_bar_glass_width")))
    }
    onEnabled(GeneralNavigationBarSettings.navigationBarStyle) {
        returnValue(RowAvailability.isEnabled(string("revanced_navigation_bar_style")))
    }
    onEnabled(GeneralSettings.notificationDotColor) {
        returnValue(RowAvailability.isEnabled(string("revanced_notification_dot_color")))
    }
    onEnabled(FeedVideoActionsSettings.pipFlyoutButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_pip_button_flyout")))
    }
    onEnabled(FeedVideoActionsSettings.pipOverlayButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_pip_button_overlay")))
    }
    onEnabled(YouTubeSharedSettings.potokenProvider) {
        returnValue(RowAvailability.isEnabled(string("revanced_potoken_provider")))
    }
    onEnabled(PlayerButtonsSettings.playerControlButtonsBackgroundOpacity) {
        returnValue(RowAvailability.isEnabled(string("revanced_player_control_buttons_background_opacity")))
    }
    onEnabled(CoreSettings.secondaryCaptionLanguageDialog) {
        returnValue(RowAvailability.isEnabled(string("revanced_secondary_caption_language")))
    }
    onEnabled(GeneralNavigationBarSettings.showWatchLaterButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_show_watch_later_button")))
    }
    onEnabled(CaptionsSettings.spoofVideoStreamsAv1) {
        returnValue(RowAvailability.isEnabled(string("revanced_spoof_video_streams_av1")))
    }
    onEnabled(CoreSettings.stableCaptionBlocks) {
        returnValue(RowAvailability.isEnabled(string("revanced_stable_caption_blocks")))
    }
    onEnabled(GeneralSettings.themeColorChangeForeground) {
        returnValue(RowAvailability.isEnabled(string("revanced_theme_color_change_foreground")))
    }
    onEnabled(SwipeControlsSettings.volumeBoost) {
        returnValue(RowAvailability.isEnabled(string("revanced_volume_boost")))
    }
    onEnabled(VoiceOverTranslationGoogleSettings.googleVotMymemoryEmail) {
        returnValue(RowAvailability.isEnabled(string("revanced_vot_mymemory_email")))
    }
    onEnabled(VoiceOverTranslationGoogleSettings.googleVotOpenrouterApiKey) {
        returnValue(RowAvailability.isEnabled(string("revanced_vot_openrouter_api_key")))
    }
    onEnabled(VoiceOverTranslationGoogleSettings.googleVotOpenrouterModelDialog) {
        returnValue(RowAvailability.isEnabled(string("revanced_vot_openrouter_model")))
    }
    onEnabled(AlternativeThumbnailsSettings.dearrowApiUrl) {
        returnValue(RowAvailability.isEnabled(string("revanced_alt_thumbnail_dearrow_api_url")))
    }
    onEnabled(AlternativeThumbnailsSettings.dearrowConnectionToast) {
        returnValue(RowAvailability.isEnabled(string("revanced_alt_thumbnail_dearrow_connection_toast")))
    }
    onEnabled(AlternativeThumbnailsSettings.dearrowThumbnailStillsTime) {
        returnValue(RowAvailability.isEnabled(string("revanced_alt_thumbnail_stills_time")))
    }
    onEnabled(PlayerAmbientModeSettings.bypassAmbientModeRestrictions) {
        returnValue(RowAvailability.isEnabled(string("revanced_bypass_ambient_mode_restrictions")))
    }
    onEnabled(GeneralSettings.changeStartPageType) {
        returnValue(RowAvailability.isEnabled(string("revanced_change_start_page_type")))
    }
    onEnabled(PlayerAmbientModeSettings.disableAmbientMode) {
        returnValue(RowAvailability.isEnabled(string("revanced_disable_ambient_mode")))
    }
    onEnabled(PlayerAmbientModeSettings.disableAmbientModeInFullscreen) {
        returnValue(RowAvailability.isEnabled(string("revanced_disable_ambient_mode_in_fullscreen")))
    }
    onEnabled(SwipeControlsSettings.disableHdrAutoBrightness) {
        returnValue(RowAvailability.isEnabled(string("revanced_disable_hdr_auto_brightness")))
    }
    onEnabled(GeneralNavigationBarSettings.enableNarrowNavigationButtons) {
        returnValue(RowAvailability.isEnabled(string("revanced_enable_narrow_navigation_buttons")))
    }
    onEnabled(PlaylistsSettings.enableShortsCustomActionsFlyoutMenu) {
        returnValue(RowAvailability.isEnabled(string("revanced_enable_shorts_custom_actions_flyout_menu")))
    }
    onEnabled(PlaylistsSettings.enableShortsCustomActionsToolbar) {
        returnValue(RowAvailability.isEnabled(string("revanced_enable_shorts_custom_actions_toolbar")))
    }
    onEnabled(GeneralOverrideButtonsSettings.externalDownloaderPackageNameVideoDialog) {
        returnValue(RowAvailability.isEnabled(string("revanced_external_downloader_package_name_video")))
    }
    onEnabled(SwipeControlsSettings.fixSwipeTapAndHoldSpeed) {
        returnValue(RowAvailability.isEnabled(string("revanced_fix_swipe_tap_and_hold_speed")))
    }
    onEnabled(VideoCodecSettings.disableVp9Codec) {
        returnValue(RowAvailability.isEnabled(string("revanced_disable_vp9_codec")))
    }
    onEnabled(VideoCodecSettings.forceHdrVideo) {
        returnValue(RowAvailability.isEnabled(string("revanced_force_hdr_video")))
    }
    onEnabled(GeminiSettings.geminiGoogleSearch) {
        returnValue(RowAvailability.isEnabled(string("revanced_gemini_google_search")))
    }
    onEnabled(GeminiSettings.geminiHighlightWords) {
        returnValue(RowAvailability.isEnabled(string("revanced_gemini_highlight_words")))
    }
    onEnabled(GeminiSettings.geminiModels) { returnValue(RowAvailability.isEnabled(string("revanced_gemini_models"))) }
    onEnabled(GeminiSettings.geminiTranscribeSubtitlesFontSize) {
        returnValue(RowAvailability.isEnabled(string("revanced_gemini_transcribe_subtitles_font_size")))
    }
    onEnabled(PlayerActionButtonsSettings.hideActionButtonIndex) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_action_button_index")))
    }
    onEnabled(PlayerActionButtonsSettings.hideAskButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_ask_button")))
    }
    onEnabled(PlayerActionButtonsSettings.hideClipButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_clip_button")))
    }
    onEnabled(PlayerActionButtonsSettings.hideCommentsButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_comments_button")))
    }
    onEnabled(PlayerActionButtonsSettings.hideConnectButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_connect_button")))
    }
    onEnabled(PlayerActionButtonsSettings.hideDislikeButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_dislike_button")))
    }
    onEnabled(PlayerActionButtonsSettings.hideDownloadButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_download_button")))
    }
    onEnabled(PlayerVideoDescriptionSettings.hideExploreCourseSection) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_explore_course_section")))
    }
    onEnabled(PlayerVideoDescriptionSettings.hideFeaturedChannelsSection) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_featured_channels_section")))
    }
    onEnabled(PlayerVideoDescriptionSettings.hideFeaturedLinksSection) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_featured_links_section")))
    }
    onEnabled(PlayerVideoDescriptionSettings.hideFeaturedPlaylistsSection) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_featured_playlists_section")))
    }
    onEnabled(PlayerVideoDescriptionSettings.hideFeaturedVideosSection) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_featured_videos_section")))
    }
    onEnabled(PlayerActionButtonsSettings.hideHypeButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_hype_button")))
    }
    onEnabled(FeedVideoFilterSettings.hideKeywordContentPhrases) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_keyword_content_phrases")))
    }
    onEnabled(FeedVideoFilterSettings.hideKeywordContentUseAndOperator) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_keyword_content_use_and_operator")))
    }
    onEnabled(PlayerActionButtonsSettings.hideLikeButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_like_button")))
    }
    onEnabled(PlayerActionButtonsSettings.hideLikeDislikeButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_like_dislike_button")))
    }
    onEnabled(PlayerActionButtonsSettings.hideMoreButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_more_button")))
    }
    onEnabled(GeneralNavigationBarSettings.hideNavigationCreateButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_navigation_create_button")))
    }
    onEnabled(PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuAudioTrack) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_player_flyout_menu_audio_track")))
    }
    onEnabled(PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuCaptionsFooter) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_player_flyout_menu_captions_footer")))
    }
    onEnabled(PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuQualityFooter) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_player_flyout_menu_quality_footer")))
    }
    onEnabled(PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuQualityHeader) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_player_flyout_menu_quality_header")))
    }
    onEnabled(PlayerActionButtonsSettings.hidePlaylistButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_playlist_button")))
    }
    onEnabled(PlayerActionButtonsSettings.hidePromoteButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_promote_button")))
    }
    onEnabled(PlayerFullscreenSettings.hideQuickActions) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_quick_actions")))
    }
    onEnabled(PlayerFullscreenSettings.hideQuickActionsCommentButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_quick_actions_comment_button")))
    }
    onEnabled(PlayerFullscreenSettings.hideQuickActionsDislikeButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_quick_actions_dislike_button")))
    }
    onEnabled(PlayerFullscreenSettings.hideQuickActionsLikeButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_quick_actions_like_button")))
    }
    onEnabled(PlayerFullscreenSettings.hideQuickActionsLiveChatButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_quick_actions_live_chat_button")))
    }
    onEnabled(PlayerFullscreenSettings.hideQuickActionsMoreButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_quick_actions_more_button")))
    }
    onEnabled(PlayerFullscreenSettings.hideQuickActionsOpenMixPlaylistButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_quick_actions_open_mix_playlist_button")))
    }
    onEnabled(PlayerFullscreenSettings.hideQuickActionsOpenPlaylistButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_quick_actions_open_playlist_button")))
    }
    onEnabled(PlayerFullscreenSettings.hideQuickActionsSaveToPlaylistButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_quick_actions_save_to_playlist_button")))
    }
    onEnabled(PlayerFullscreenSettings.hideQuickActionsShareButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_quick_actions_share_button")))
    }
    onEnabled(PlayerActionButtonsSettings.hideRemixButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_remix_button")))
    }
    onEnabled(PlayerActionButtonsSettings.hideReportButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_report_button")))
    }
    onEnabled(PlayerActionButtonsSettings.hideRewardsButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_rewards_button")))
    }
    onEnabled(PlayerActionButtonsSettings.hideShareButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_share_button")))
    }
    onEnabled(PlayerActionButtonsSettings.hideShopButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_shop_button")))
    }
    onEnabled(PlayerActionButtonsSettings.hideStopAdsButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_stop_ads_button")))
    }
    onEnabled(PlayerVideoDescriptionSettings.hideSubscribeButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_subscribe_button")))
    }
    onEnabled(PlayerActionButtonsSettings.hideThanksButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_thanks_button")))
    }
    onEnabled(AisListSettings.hideVideoViewCountsGreaterThan) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_video_view_counts_greater_than")))
    }
    onEnabled(AisListSettings.hideVideoViewCountsLessThan) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_video_view_counts_less_than")))
    }
    onEnabled(AisListSettings.hideVideoViewCountsMultiplier) {
        returnValue(RowAvailability.isEnabled(string("revanced_hide_video_view_counts_multiplier")))
    }
    onEnabled(PlayerMiniplayerSettings.miniplayerDisableHorizontalDragPlayback) {
        returnValue(RowAvailability.isEnabled(string("revanced_miniplayer_disable_horizontal_drag_playback")))
    }
    onEnabled(PlayerMiniplayerSettings.miniplayerDisableHorizontalReposition) {
        returnValue(RowAvailability.isEnabled(string("revanced_miniplayer_disable_horizontal_reposition")))
    }
    onEnabled(PlayerMiniplayerSettings.miniplayerDoubleTapAction) {
        returnValue(RowAvailability.isEnabled(string("revanced_miniplayer_double_tap_action")))
    }
    onEnabled(PlayerMiniplayerSettings.miniplayerDragAndDrop) {
        returnValue(RowAvailability.isEnabled(string("revanced_miniplayer_drag_and_drop")))
    }
    onEnabled(PlayerMiniplayerSettings.miniplayerHideOverlayButtons) {
        returnValue(RowAvailability.isEnabled(string("revanced_miniplayer_hide_overlay_buttons")))
    }
    onEnabled(PlayerMiniplayerSettings.miniplayerHideRewindForward) {
        returnValue(RowAvailability.isEnabled(string("revanced_miniplayer_hide_rewind_forward")))
    }
    onEnabled(PlayerMiniplayerSettings.miniplayerHideSubtext) {
        returnValue(RowAvailability.isEnabled(string("revanced_miniplayer_hide_subtext")))
    }
    onEnabled(PlayerMiniplayerSettings.miniplayerHideTitle) {
        returnValue(RowAvailability.isEnabled(string("revanced_miniplayer_hide_title")))
    }
    onEnabled(PlayerMiniplayerSettings.miniplayerHorizontalDrag) {
        returnValue(RowAvailability.isEnabled(string("revanced_miniplayer_horizontal_drag")))
    }
    onEnabled(PlayerMiniplayerSettings.miniplayerOpacity) {
        returnValue(RowAvailability.isEnabled(string("revanced_miniplayer_opacity")))
    }
    onEnabled(PlayerMiniplayerSettings.miniplayerRoundedCorners) {
        returnValue(RowAvailability.isEnabled(string("revanced_miniplayer_rounded_corners")))
    }
    onEnabled(PlayerMiniplayerSettings.miniplayerWidthDip) {
        returnValue(RowAvailability.isEnabled(string("revanced_miniplayer_width_dip")))
    }
    onEnabled(GeneralNavigationBarSettings.navigationBarAnimations) {
        returnValue(RowAvailability.isEnabled(string("revanced_navigation_bar_animations")))
    }
    onEnabled(GeneralNavigationBarSettings.navigationBarOrder) {
        returnValue(RowAvailability.isEnabled(string("revanced_navigation_bar_order")))
    }
    onEnabled(GeminiSettings.geminiApiKey) {
        returnValue(RowAvailability.isEnabled(string("revanced_overlay_button_gemini_summarize_api_key")))
    }
    onEnabled(VideoPlaybackSpeedSettings.playbackAudioTimeStretching) {
        returnValue(RowAvailability.isEnabled(string("revanced_playback_audio_time_stretching")))
    }
    onEnabled(GeneralToolbarSettings.searchInChannelUseWebview) {
        returnValue(RowAvailability.isEnabled(string("revanced_search_in_channel_use_webview")))
    }
    onEnabled(GeneralNavigationBarSettings.showSearchButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_show_search_button")))
    }
    onEnabled(GeneralNavigationBarSettings.showSettingsButton) {
        returnValue(RowAvailability.isEnabled(string("revanced_show_settings_button")))
    }
    onEnabled(PlayerSettings.speedOverlayValue) {
        returnValue(RowAvailability.isEnabled(string("revanced_speed_overlay_value")))
    }
    onEnabled(BaseAppSettings.spoofStreamingDataUseJs) {
        returnValue(RowAvailability.isEnabled(string("revanced_spoof_streaming_data_use_js")))
    }
    onEnabled(SwipeControlsSettings.swipeBrightnessDistance) {
        returnValue(RowAvailability.isEnabled(string("revanced_swipe_brightness_distance")))
    }
    onEnabled(SwipeControlsSettings.swipeDelay) {
        returnValue(RowAvailability.isEnabled(string("revanced_swipe_delay")))
    }
    onEnabled(SwipeControlsSettings.swipeLockMode) {
        returnValue(RowAvailability.isEnabled(string("revanced_swipe_gestures_lock_mode")))
    }
    onEnabled(SwipeControlsSettings.swipeHapticFeedback) {
        returnValue(RowAvailability.isEnabled(string("revanced_swipe_haptic_feedback")))
    }
    onEnabled(SwipeControlsSettings.swipeHorizontalZone) {
        returnValue(RowAvailability.isEnabled(string("revanced_swipe_horizontal_zone")))
    }
    onEnabled(SwipeControlsSettings.swipeLowestValueEnableAutoBrightness) {
        returnValue(RowAvailability.isEnabled(string("revanced_swipe_lowest_value_enable_auto_brightness")))
    }
    onEnabled(SwipeControlsSettings.swipeOverlayOpacity) {
        returnValue(RowAvailability.isEnabled(string("revanced_swipe_overlay_background_opacity")))
    }
    onEnabled(SwipeControlsSettings.swipeOverlayBrightnessColor) {
        returnValue(RowAvailability.isEnabled(string("revanced_swipe_overlay_progress_brightness_color")))
    }
    onEnabled(SwipeControlsSettings.swipeOverlaySeekColor) {
        returnValue(RowAvailability.isEnabled(string("revanced_swipe_overlay_progress_seek_color")))
    }
    onEnabled(SwipeControlsSettings.swipeOverlaySpeedColor) {
        returnValue(RowAvailability.isEnabled(string("revanced_swipe_overlay_progress_speed_color")))
    }
    onEnabled(SwipeControlsSettings.swipeOverlayVolumeColor) {
        returnValue(RowAvailability.isEnabled(string("revanced_swipe_overlay_progress_volume_color")))
    }
    onEnabled(SwipeControlsSettings.swipeOverlayStyle) {
        returnValue(RowAvailability.isEnabled(string("revanced_swipe_overlay_style")))
    }
    onEnabled(SwipeControlsSettings.swipeOverlayTimeout) {
        returnValue(RowAvailability.isEnabled(string("revanced_swipe_overlay_timeout")))
    }
    onEnabled(SwipeControlsSettings.swipePressToEngage) {
        returnValue(RowAvailability.isEnabled(string("revanced_swipe_press_to_engage")))
    }
    onEnabled(SwipeControlsSettings.swipeSaveAndRestoreBrightness) {
        returnValue(RowAvailability.isEnabled(string("revanced_swipe_save_and_restore_brightness")))
    }
    onEnabled(SwipeControlsSettings.swipeSeekDistance) {
        returnValue(RowAvailability.isEnabled(string("revanced_swipe_seek_distance")))
    }
    onEnabled(SwipeControlsSettings.swipeSpeedDistance) {
        returnValue(RowAvailability.isEnabled(string("revanced_swipe_speed_distance")))
    }
    onEnabled(SwipeControlsSettings.swipeOverlayTextSize) {
        returnValue(RowAvailability.isEnabled(string("revanced_swipe_text_overlay_size")))
    }
    onEnabled(SwipeControlsSettings.swipeMagnitudeThreshold) {
        returnValue(RowAvailability.isEnabled(string("revanced_swipe_threshold")))
    }
    onEnabled(SwipeControlsSettings.swipeVerticalZone) {
        returnValue(RowAvailability.isEnabled(string("revanced_swipe_vertical_zone")))
    }
    onEnabled(SwipeControlsSettings.swipeVolumeDistance) {
        returnValue(RowAvailability.isEnabled(string("revanced_swipe_volume_distance")))
    }
    onEnabled(SwipeControlsSettings.swipeVolumesSensitivity) {
        returnValue(RowAvailability.isEnabled(string("revanced_swipe_volumes_sensitivity")))
    }
    onEnabled(GeminiSettings.yandexTranscribeSubtitles) {
        returnValue(RowAvailability.isEnabled(string("revanced_yandex_transcribe_subtitles")))
    }
    onEnabled(GeminiSettings.yandexTranscribeSubtitlesLanguage) {
        returnValue(RowAvailability.isEnabled(string("revanced_yandex_transcribe_subtitles_language")))
    }
    onEnabled(SbSettings.sbPrivateUserId) {
        returnValue(RowAvailability.isEnabled(string("sb_private_user_id_Do_Not_Share")))
    }
    onEnabled(SbSettings.sbToastOnSkipDuration) {
        returnValue(RowAvailability.isEnabled(string("sb_toast_on_skip_duration")))
    }
    onEnabled(ShortsPlayerComponentsCustomActionsSettings.shortsCustomActionsSpeedDialog) {
        returnValue(RowAvailability.isEnabled(string("revanced_shorts_custom_actions_speed_dialog")))
    }
}
