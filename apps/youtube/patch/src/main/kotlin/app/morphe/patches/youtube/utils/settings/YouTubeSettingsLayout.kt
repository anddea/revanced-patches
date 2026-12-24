package app.morphe.patches.youtube.utils.settings

import app.morphe.extension.youtube.settings.YouTubeSettingsStrings
import app.morphe.extension.youtube.settings.PreferenceIcons
import app.morphe.patches.shared.settings.listing
import app.reseam.patch.settings.SettingsPage
import app.reseam.patch.settings.SettingsContribution
import app.reseam.patch.settings.SettingsSection
import app.reseam.patch.settings.section
import app.reseam.patch.settings.stored
import app.morphe.extension.shared.settings.BaseAppSettings
import app.morphe.extension.shared.settings.SharedSettingsStrings
import app.morphe.extension.shared.settings.YouTubeSharedSettings
import app.morphe.extension.youtube.settings.AdsSettings
import app.morphe.extension.youtube.settings.AisListSettings
import app.morphe.extension.youtube.settings.AlternativeThumbnailsSettings
import app.morphe.extension.youtube.settings.CaptionsSettings
import app.morphe.extension.youtube.settings.CoreSettings
import app.morphe.extension.youtube.settings.ExploreMenuComponentsSettings
import app.morphe.extension.youtube.settings.FeedCarouselShelfSettings
import app.morphe.extension.youtube.settings.FeedCategoryBarSettings
import app.morphe.extension.youtube.settings.FeedChannelPageSettings
import app.morphe.extension.youtube.settings.FeedCommunityPostsSettings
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
import app.morphe.extension.youtube.settings.GeneralSnackBarSettings
import app.morphe.extension.youtube.settings.GeneralToolbarSettings
import app.morphe.extension.youtube.settings.LiveChatTranslationSettings
import app.morphe.extension.youtube.settings.MiscellaneousExperimentalFlagsSettings
import app.morphe.extension.youtube.settings.MiscellaneousSettings
import app.morphe.extension.youtube.settings.PlayerActionButtonsSettings
import app.morphe.extension.youtube.settings.PlayerAmbientModeSettings
import app.morphe.extension.youtube.settings.PlayerButtonsSettings
import app.morphe.extension.youtube.settings.PlayerChannelBarSettings
import app.morphe.extension.youtube.settings.PlayerCommentsSettings
import app.morphe.extension.youtube.settings.PlayerFlyoutMenuSettings
import app.morphe.extension.youtube.settings.PlayerFullscreenSettings
import app.morphe.extension.youtube.settings.PlayerHapticFeedbackSettings
import app.morphe.extension.youtube.settings.PlayerMiniplayerSettings
import app.morphe.extension.youtube.settings.PlayerMoreButtonsSettings
import app.morphe.extension.youtube.settings.PlayerSeekbarSettings
import app.morphe.extension.youtube.settings.PlayerSettings
import app.morphe.extension.youtube.settings.PlayerVideoDescriptionSettings
import app.morphe.extension.youtube.settings.PlaylistsSettings
import app.morphe.extension.youtube.settings.ReturnYouTubeDislikeSettings
import app.morphe.extension.youtube.settings.SbSettings
import app.morphe.extension.youtube.settings.SettingsMenuFilterSettings
import app.morphe.extension.youtube.settings.ShortsExperimentalFlagsSettings
import app.morphe.extension.youtube.settings.ShortsPlayerComponentsActionButtonsSettings
import app.morphe.extension.youtube.settings.ShortsPlayerComponentsAnimationFeedbackSettings
import app.morphe.extension.youtube.settings.ShortsPlayerComponentsCustomActionsSettings
import app.morphe.extension.youtube.settings.ShortsPlayerComponentsSettings
import app.morphe.extension.youtube.settings.ShortsPlayerComponentsSuggestedActionsSettings
import app.morphe.extension.youtube.settings.ShortsSettings
import app.morphe.extension.youtube.settings.SwipeControlsSettings
import app.morphe.extension.youtube.settings.VideoCodecSettings
import app.morphe.extension.youtube.settings.VideoPlaybackSpeedSettings
import app.morphe.extension.youtube.settings.VideoQualitySettings
import app.morphe.extension.youtube.settings.VoiceOverTranslationGoogleSettings
import app.morphe.extension.youtube.settings.VoiceOverTranslationYandexSettings

object YouTubeSettingsPages {
    val general = SettingsPage("revanced_preference_screen_general", YouTubeSettingsStrings.pageRevancedPreferenceScreenGeneralTitle, order = 1, icon = PreferenceIcons.icon("general_key"))
    val themeSettings = SettingsPage("revanced_preference_screen_theme_settings", SharedSettingsStrings.pageRevancedThemeSettingsTitle, parent = general, order = 1, summary = YouTubeSettingsStrings.pageRevancedThemeSettingsSummary, icon = PreferenceIcons.icon("revanced_preference_screen_theme_settings"))
    val accountMenu = SettingsPage("revanced_preference_screen_account_menu", YouTubeSettingsStrings.pageRevancedPreferenceScreenAccountMenuTitle, parent = general, order = 2, summary = YouTubeSettingsStrings.pageRevancedPreferenceScreenAccountMenuSummary, icon = PreferenceIcons.icon("account_switcher_key"))
    val customFilter = SettingsPage("revanced_preference_screen_custom_filter", YouTubeSettingsStrings.pageRevancedCustomFilterStringsTitle, parent = general, order = 3, summary = YouTubeSettingsStrings.pageRevancedPreferenceScreenCustomFilterSummary, icon = PreferenceIcons.icon("revanced_preference_screen_custom_filter"))
    val exploreMenu = SettingsPage("revanced_preference_screen_explore_menu", YouTubeSettingsStrings.pageRevancedExploreMenuScreenTitle, parent = general, order = 4, summary = YouTubeSettingsStrings.pageRevancedExploreMenuScreenSummary, icon = PreferenceIcons.icon("revanced_preference_screen_explore_menu"))
    val hookButtons = SettingsPage("revanced_preference_screen_hook_buttons", YouTubeSettingsStrings.pageRevancedPreferenceScreenHookButtonsTitle, parent = general, order = 5, summary = YouTubeSettingsStrings.pageRevancedPreferenceScreenHookButtonsSummary, icon = PreferenceIcons.icon("revanced_preference_screen_player_buttons"))
    val navigationBar = SettingsPage("revanced_preference_screen_navigation_bar", YouTubeSettingsStrings.pageRevancedPreferenceScreenNavigationBarTitle, parent = general, order = 6, summary = YouTubeSettingsStrings.pageRevancedPreferenceScreenNavigationBarSummary, icon = PreferenceIcons.icon("revanced_preference_screen_navigation_bar"))
    val settingsMenu = SettingsPage("revanced_preference_screen_settings_menu", YouTubeSettingsStrings.pageRevancedPreferenceScreenSettingsMenuTitle, parent = general, order = 7, summary = YouTubeSettingsStrings.pageRevancedPreferenceScreenSettingsMenuSummary, icon = PreferenceIcons.icon("revanced_preference_screen_settings_menu"))
    val snackBar = SettingsPage("revanced_preference_screen_snack_bar", YouTubeSettingsStrings.pageRevancedPreferenceScreenSnackBarTitle, parent = general, order = 8, summary = YouTubeSettingsStrings.pageRevancedPreferenceScreenSnackBarSummary, icon = PreferenceIcons.icon("revanced_preference_screen_action_buttons"))
    val toolbar = SettingsPage("revanced_preference_screen_toolbar", YouTubeSettingsStrings.pageRevancedPreferenceScreenToolbarTitle, parent = general, order = 9, summary = YouTubeSettingsStrings.pageRevancedPreferenceScreenToolbarSummary, icon = PreferenceIcons.icon("revanced_preference_screen_toolbar"))
    val ads = SettingsPage("revanced_preference_screen_ads", YouTubeSettingsStrings.pageRevancedPreferenceScreenAdsTitle, order = 2, icon = PreferenceIcons.icon("revanced_preference_screen_ads"))
    val altThumbnails = SettingsPage("revanced_preference_screen_alt_thumbnails", YouTubeSettingsStrings.pageRevancedDearrowVoteTitle, order = 3, icon = PreferenceIcons.icon("revanced_preference_screen_alt_thumbnails"))
    val feed = SettingsPage("revanced_preference_screen_feed", YouTubeSettingsStrings.pageRevancedPreferenceScreenFeedTitle, order = 4, icon = PreferenceIcons.icon("revanced_preference_screen_feed"))
    val hideAislistScreen = SettingsPage("revanced_hide_aislist_screen", YouTubeSettingsStrings.pageRevancedHideAislistScreenTitle, parent = feed, order = 1, summary = YouTubeSettingsStrings.pageRevancedHideAislistScreenSummary, icon = PreferenceIcons.icon("revanced_preference_screen_gemini"))
    val carouselShelf = SettingsPage("revanced_preference_screen_carousel_shelf", YouTubeSettingsStrings.pageRevancedPreferenceScreenCarouselShelfTitle, parent = feed, order = 2, summary = YouTubeSettingsStrings.pageRevancedPreferenceScreenCarouselShelfSummary, icon = PreferenceIcons.icon("revanced_preference_screen_carousel_shelf"))
    val categoryBar = SettingsPage("revanced_preference_screen_category_bar", YouTubeSettingsStrings.pageRevancedPreferenceScreenCategoryBarTitle, parent = feed, order = 3, summary = YouTubeSettingsStrings.pageRevancedPreferenceScreenCategoryBarSummary, icon = PreferenceIcons.icon("revanced_preference_screen_category_bar"))
    val channelPage = SettingsPage("revanced_preference_screen_channel_page", YouTubeSettingsStrings.pageRevancedPreferenceScreenChannelPageTitle, parent = feed, order = 4, summary = YouTubeSettingsStrings.pageRevancedPreferenceScreenChannelPageSummary, icon = PreferenceIcons.icon("account_switcher_key"))
    val communityPosts = SettingsPage("revanced_preference_screen_community_posts", YouTubeSettingsStrings.pageRevancedPreferenceScreenCommunityPostsTitle, parent = feed, order = 5, summary = YouTubeSettingsStrings.pageRevancedPreferenceScreenCommunityPostsSummary, icon = PreferenceIcons.icon("revanced_preference_screen_community_posts"))
    val feedFlyoutMenu = SettingsPage("revanced_preference_screen_feed_flyout_menu", YouTubeSettingsStrings.pageRevancedPreferenceScreenFeedFlyoutMenuTitle, parent = feed, order = 6, summary = YouTubeSettingsStrings.pageRevancedPreferenceScreenFeedFlyoutMenuSummary, icon = PreferenceIcons.icon("revanced_preference_screen_player_flyout_menu"))
    val postButtonsScreen = SettingsPage("revanced_post_buttons_screen", YouTubeSettingsStrings.pageRevancedPostButtonsScreenTitle, parent = feed, order = 7, summary = YouTubeSettingsStrings.pageRevancedPostButtonsScreenSummary, icon = PreferenceIcons.icon("revanced_post_buttons_screen"))
    val videoFilter = SettingsPage("revanced_preference_screen_video_filter", YouTubeSettingsStrings.pageRevancedPreferenceScreenVideoFilterTitle, parent = feed, order = 8, summary = YouTubeSettingsStrings.pageRevancedPreferenceScreenVideoFilterSummary, icon = PreferenceIcons.icon("revanced_preference_screen_video"))
    val player = SettingsPage("revanced_preference_screen_player", YouTubeSettingsStrings.pageRevancedPreferenceScreenPlayerTitle, order = 5, icon = PreferenceIcons.icon("revanced_preference_screen_player"))
    val playerButtons = SettingsPage("revanced_preference_screen_player_buttons", YouTubeSettingsStrings.pageRevancedPreferenceScreenPlayerButtonsTitle, parent = player, order = 0, summary = YouTubeSettingsStrings.pageRevancedPreferenceScreenPlayerButtonsSummary, icon = PreferenceIcons.icon("revanced_preference_screen_player_buttons"))
    val actionButtons = SettingsPage("revanced_preference_screen_action_buttons", YouTubeSettingsStrings.pageRevancedPreferenceCategoryActionButtons, parent = player, order = 1, summary = YouTubeSettingsStrings.pageRevancedPreferenceScreenActionButtonsSummary, icon = PreferenceIcons.icon("revanced_preference_screen_action_buttons"))
    val ambientMode = SettingsPage("revanced_preference_screen_ambient_mode", YouTubeSettingsStrings.pageRevancedPreferenceScreenAmbientModeTitle, parent = player, order = 2, summary = YouTubeSettingsStrings.pageRevancedPreferenceScreenAmbientModeSummary, icon = PreferenceIcons.icon("revanced_preference_screen_ambient_mode"))
    val captionsScreen = SettingsPage("revanced_captions_screen", YouTubeSettingsStrings.pageRevancedCaptionsScreenTitle, parent = player, order = 3, summary = YouTubeSettingsStrings.pageRevancedCaptionsScreenSummary, icon = PreferenceIcons.icon("captions_key"))
    val castScreen = SettingsPage("revanced_cast_screen", YouTubeSettingsStrings.revancedCastScreenTitle, parent = player, order = 4, icon = PreferenceIcons.icon("revanced_cast_screen"), summary = YouTubeSettingsStrings.revancedCastScreenSummary)
    val channelBar = SettingsPage("revanced_preference_screen_channel_bar", YouTubeSettingsStrings.pageRevancedPreferenceScreenChannelBarTitle, parent = player, order = 5, summary = YouTubeSettingsStrings.pageRevancedPreferenceScreenChannelBarSummary, icon = PreferenceIcons.icon("account_switcher_key"))
    val comments = SettingsPage("revanced_preference_screen_comments", YouTubeSettingsStrings.pageRevancedPreferenceScreenCommentsTitle, parent = player, order = 6, summary = YouTubeSettingsStrings.pageRevancedPreferenceScreenCommentsSummary, icon = PreferenceIcons.icon("revanced_hide_quick_actions_comment_button"))
    val playerFlyoutMenu = SettingsPage("revanced_preference_screen_player_flyout_menu", YouTubeSettingsStrings.pageRevancedPreferenceScreenFeedFlyoutMenuTitle, parent = player, order = 7, summary = YouTubeSettingsStrings.pageRevancedPreferenceScreenPlayerFlyoutMenuSummary, icon = PreferenceIcons.icon("revanced_preference_screen_player_flyout_menu"))
    val fullscreen = SettingsPage("revanced_preference_screen_fullscreen", YouTubeSettingsStrings.pageRevancedPreferenceScreenFullscreenTitle, parent = player, order = 8, summary = YouTubeSettingsStrings.pageRevancedPreferenceScreenFullscreenSummary, icon = PreferenceIcons.icon("revanced_preference_screen_fullscreen"))
    val hapticFeedback = SettingsPage("revanced_preference_screen_haptic_feedback", YouTubeSettingsStrings.pageRevancedPreferenceScreenHapticFeedbackTitle, parent = player, order = 9, summary = YouTubeSettingsStrings.pageRevancedPreferenceScreenHapticFeedbackSummary, icon = PreferenceIcons.icon("revanced_swipe_haptic_feedback"))
    val liveChatTranslateScreen = SettingsPage("revanced_live_chat_translate_screen", YouTubeSettingsStrings.pageRevancedLiveChatTranslateScreenTitle, parent = player, order = 10, summary = YouTubeSettingsStrings.pageRevancedLiveChatTranslateScreenSummary, icon = PreferenceIcons.icon("live_chat_key"))
    val miniplayer = SettingsPage("revanced_preference_screen_miniplayer", YouTubeSettingsStrings.pageRevancedPreferenceScreenMiniplayerTitle, parent = player, order = 11, summary = YouTubeSettingsStrings.pageRevancedPreferenceScreenMiniplayerSummary, icon = PreferenceIcons.icon("offline_key"))
    val seekbar = SettingsPage("revanced_preference_screen_seekbar", YouTubeSettingsStrings.pageRevancedPreferenceScreenSeekbarTitle, parent = player, order = 12, summary = YouTubeSettingsStrings.pageRevancedPreferenceScreenSeekbarSummary, icon = PreferenceIcons.icon("revanced_preference_screen_seekbar"))
    val videoDescription = SettingsPage("revanced_preference_screen_video_description", YouTubeSettingsStrings.pageRevancedPreferenceScreenVideoDescriptionTitle, parent = player, order = 13, summary = YouTubeSettingsStrings.pageRevancedPreferenceScreenVideoDescriptionSummary, icon = PreferenceIcons.icon("revanced_preference_screen_video_description"))
    val shorts = SettingsPage("revanced_preference_screen_shorts", YouTubeSettingsStrings.pageRevancedChangeStartPageEntryShorts, order = 6, icon = PreferenceIcons.icon("revanced_preference_screen_shorts"))
    val shortsPlayer = SettingsPage("revanced_preference_screen_shorts_player", YouTubeSettingsStrings.pageRevancedPreferenceScreenShortsPlayerTitle, parent = shorts, order = 1, summary = YouTubeSettingsStrings.pageRevancedPreferenceScreenShortsPlayerSummary, icon = PreferenceIcons.icon("revanced_preference_screen_shorts"))
    val swipeControls = SettingsPage("revanced_preference_screen_swipe_controls", YouTubeSettingsStrings.pageRevancedPreferenceScreenSwipeControlsTitle, order = 7, icon = PreferenceIcons.icon("revanced_preference_screen_swipe_controls"))
    val video = SettingsPage("revanced_preference_screen_video", YouTubeSettingsStrings.pageRevancedPreferenceScreenVideoTitle, order = 8, icon = PreferenceIcons.icon("revanced_preference_screen_video"))
    val ryd = SettingsPage("revanced_preference_screen_ryd", YouTubeSettingsStrings.pageRevancedPreferenceScreenRydTitle, order = 9, icon = PreferenceIcons.icon("revanced_preference_screen_ryd"))
    val returnYoutubeUsername = SettingsPage("revanced_preference_screen_return_youtube_username", YouTubeSettingsStrings.pageRevancedPreferenceScreenReturnYoutubeUsernameTitle, order = 10, icon = PreferenceIcons.icon("revanced_preference_screen_return_youtube_username"))
    val sb = SettingsPage("revanced_preference_screen_sb", YouTubeSettingsStrings.pageRevancedPreferenceGroupSbTitle, order = 11, icon = PreferenceIcons.icon("revanced_preference_screen_sb"))
    val gemini = SettingsPage("revanced_preference_screen_gemini", YouTubeSettingsStrings.pageRevancedPreferenceScreenGeminiTitle, order = 12, icon = PreferenceIcons.icon("revanced_preference_screen_gemini"))
    val vot = SettingsPage("revanced_preference_screen_vot", YouTubeSettingsStrings.pageRevancedOverlayButtonVotTitle, order = 13, icon = PreferenceIcons.icon("revanced_preference_screen_vot"))
    val votGoogle = SettingsPage("revanced_preference_screen_vot_google", YouTubeSettingsStrings.pageRevancedVotGoogleTitle, parent = vot, order = 1)
    val votYandex = SettingsPage("revanced_preference_screen_vot_yandex", YouTubeSettingsStrings.pageRevancedVotYandexTitle, parent = vot, order = 2)
    val misc = SettingsPage("revanced_preference_screen_misc", YouTubeSettingsStrings.pageRevancedPreferenceScreenMiscTitle, order = 14, icon = PreferenceIcons.icon("revanced_preference_screen_misc"))
    val spoofVideoStreamsScreen = SettingsPage("revanced_spoof_video_streams_screen", YouTubeSettingsStrings.pageRevancedSpoofVideoStreamsScreenTitle, parent = misc, order = 1, summary = YouTubeSettingsStrings.pageRevancedSpoofVideoStreamsScreenSummary, icon = PreferenceIcons.icon("revanced_spoof_video_streams_screen"))
    val debugging = SettingsPage("revanced_preference_screen_debugging", YouTubeSettingsStrings.pageRevancedPreferenceScreenDebuggingTitle, parent = misc, order = 2, summary = YouTubeSettingsStrings.pageRevancedPreferenceScreenDebuggingSummary, icon = PreferenceIcons.icon("revanced_debug"))
    val watchHistory = SettingsPage("revanced_preference_screen_watch_history", YouTubeSettingsStrings.pageRevancedPreferenceScreenWatchHistoryTitle, parent = misc, order = 4, summary = YouTubeSettingsStrings.pageRevancedPreferenceScreenWatchHistorySummary, icon = PreferenceIcons.icon("history_key"))
    val patchInformation = SettingsPage("revanced_preference_screen_patch_information", YouTubeSettingsStrings.pageRevancedPreferenceCategoryPatchInformation, parent = misc, order = 5, summary = YouTubeSettingsStrings.pageRevancedPreferenceScreenPatchInformationSummary, icon = PreferenceIcons.icon("about_key"))
}

object YouTubeSettingsLayout {
    val CUSTOM_BRANDING: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.themeSettings, SharedSettingsStrings.sectionAppThemeTitle, YouTubeSharedSettings.customBrandingName, YouTubeSharedSettings.settingsName, YouTubeSharedSettings.customBrandingIcon, YouTubeSharedSettings.customBrandingSplashAnimationSize, YouTubeSharedSettings.customBrandingUseAsSystemSplash, YouTubeSharedSettings.customBrandingApplyToRvxSettings),
    )
    val RUNTIME_THEME: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.themeSettings, SharedSettingsStrings.sectionAppThemeTitle, GeneralSettings.darkTheme, GeneralSettings.darkThemeCustomColor, GeneralSettings.lightTheme, GeneralSettings.lightThemeCustomColor, GeneralSettings.notificationDotColor),
    )
    val THEME_COLOR_CHANGE_FOREGROUND: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.themeSettings, SharedSettingsStrings.sectionAppThemeTitle, GeneralSettings.themeColorChangeForeground),
    )
    val SPLASH_SCREEN_ANIMATION_STYLE: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.themeSettings, SharedSettingsStrings.sectionAppThemeTitle, GeneralSettings.splashScreenAnimationStyle.listing("DISABLED", "FPS_60_ONE_SECOND", "FPS_60_BLACK_AND_WHITE")),
    )
    val DISABLE_SYSTEM_SPLASH: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.themeSettings, SharedSettingsStrings.sectionAppThemeTitle, GeneralSettings.disableSystemSplash),
    )
    val CUSTOM_DPI: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.themeSettings, SharedSettingsStrings.sectionAppThemeTitle, FeedSettings.customDpi),
    )
    val HIDE_LAYOUT_COMPONENTS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.accountMenu, YouTubeSettingsStrings.sectionRevancedPreferenceScreenAccountMenuTitle, GeneralAccountMenuSettings.hideAccountMenu, GeneralAccountMenuSettings.hideAccountMenuFilterType, GeneralAccountMenuSettings.hideAccountMenuFilterStrings, GeneralAccountMenuSettings.hideHandle),
        section(YouTubeSettingsPages.customFilter, YouTubeSettingsStrings.sectionRevancedCustomFilterStringsTitle, GeneralCustomFilterSettings.customFilter, GeneralCustomFilterSettings.customFilterStrings),
        section(YouTubeSettingsPages.exploreMenu, YouTubeSettingsStrings.sectionRevancedExploreMenuScreenTitle, ExploreMenuComponentsSettings.hideExploreButton, ExploreMenuComponentsSettings.hideShoppingMenu, ExploreMenuComponentsSettings.hideMusicMenu, ExploreMenuComponentsSettings.hideMoviesMenu, ExploreMenuComponentsSettings.hideHypeMenu, ExploreMenuComponentsSettings.hideLiveMenu, ExploreMenuComponentsSettings.hideGamingMenu, ExploreMenuComponentsSettings.hideNewsMenu, ExploreMenuComponentsSettings.hideSportsMenu, ExploreMenuComponentsSettings.hideCoursesMenu, ExploreMenuComponentsSettings.hideFashionMenu, ExploreMenuComponentsSettings.hidePodcastsMenu, ExploreMenuComponentsSettings.hidePostsMenu, ExploreMenuComponentsSettings.hidePlayablesMenu, ExploreMenuComponentsSettings.hideMembershipsMenu, ExploreMenuComponentsSettings.hideLearningMenu, ExploreMenuComponentsSettings.hideYoutubePremiumMenu, ExploreMenuComponentsSettings.hideYoutubeStudioMenu, ExploreMenuComponentsSettings.hideYoutubeMusicMenu, ExploreMenuComponentsSettings.hideYoutubeKidsMenu, ExploreMenuComponentsSettings.hideYoutubeCreateMenu, ExploreMenuComponentsSettings.hideYoutubeWorksMenu, ExploreMenuComponentsSettings.hidePrivacyTosFooter),
        section(YouTubeSettingsPages.general, YouTubeSettingsStrings.sectionRevancedPreferenceScreenGeneralTitle, GeneralSettings.hideFloatingMicrophone, GeneralSettings.hideVisualSpacer, GeneralSettings.hideSyncButton),
        section(YouTubeSettingsPages.postButtonsScreen, YouTubeSettingsStrings.sectionRevancedPostButtonsScreenTitle, FeedSettings.postButtonsLayout, FeedVideoActionsSettings.postImageDownload, FeedSettings.hidePostLikeDislikeButtons, FeedSettings.hidePostDislikeButton, FeedSettings.hidePostCommentButton, FeedSettings.hidePostCommentsPreview, FeedSettings.hidePostShareButton),
    )
    val HOOK_DOWNLOAD_ACTIONS: Array<SettingsContribution> = arrayOf(
        section(YouTubeSettingsPages.hookButtons, YouTubeSettingsStrings.sectionRevancedPreferenceScreenHookButtonsTitle, GeneralOverrideButtonsSettings.overridePlaylistDownloadButton, GeneralOverrideButtonsSettings.externalDownloaderPackageNamePlaylistDialog, GeneralOverrideButtonsSettings.overrideVideoDownloadButton, GeneralOverrideButtonsSettings.externalDownloaderPackageNameVideoDialog, GeneralOverrideButtonsSettings.overrideVideoDownloadButtonQueueManager, GeneralOverrideButtonsSettings.feedDownloadFlyoutButton, GeneralOverrideButtonsSettings.nativeDownloads, GeneralOverrideButtonsSettings.downloadForce4k, OfflineDownloadsSettings.downloadAudioLanguage, GeneralOverrideButtonsSettings.inAppDownloader, OfflineDownloadsSettings.offlineUseYoutubePlayer, OfflineDownloadsSettings.doubleTapSeekBackward, OfflineDownloadsSettings.doubleTapSeekForward, OfflineDownloadsSettings.offlineCodecH264, OfflineDownloadsSettings.offlineCodecVp9, OfflineDownloadsSettings.offlineCodecAv1, OfflineDownloadsSettings.offlineAudioOpus, OfflineDownloadsSettings.offlineAudioAac, OfflineDownloadsSettings.offlineMinHeight, OfflineDownloadsSettings.offlineMaxHeight, OfflineDownloadsSettings.offlineSpeedLimit, OfflineDownloadsSettings.offlineShowFormatIds, OfflineDownloadsSettings.offlineShowOptionIcons, OfflineDownloadsSettings.offlineVideoFolder, OfflineDownloadsSettings.offlineAudioFolder, OfflineDownloadsSettings.offlineThumbnailFolder, OfflineDownloadsSettings.offlineSaveThumbnail, OfflineDownloadsSettings.offlineFileNameVideoId, OfflineDownloadsSettings.markDownloadsAsWatched, GeneralOverrideButtonsSettings.replaceDownloadsPage, GeneralOverrideButtonsSettings.openOfflineLibrary),
        stored(OfflineDownloadsSettings.offlineAspectMode, OfflineDownloadsSettings.offlineRemainingTime,
            OfflineDownloadsSettings.offlineSubtitlesInclude, OfflineDownloadsSettings.offlineSubtitlesLanguages,
            OfflineDownloadsSettings.offlineSubtitlesFormat, OfflineDownloadsSettings.offlineSubtitlesStyle,
            OfflineDownloadsSettings.offlineSponsorblockInclude, OfflineDownloadsSettings.offlineVoiceOverInclude,
            GeneralOverrideButtonsSettings.offlineLibrarySort),
    )
    val SHOW_OFFLINE_LIBRARY_BUTTON: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.hookButtons, YouTubeSettingsStrings.sectionRevancedPreferenceScreenHookButtonsTitle, GeneralOverrideButtonsSettings.showOfflineLibraryButton),
    )
    val OVERRIDE_PLAY_NEXT_IN_QUEUE: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.hookButtons, YouTubeSettingsStrings.sectionRevancedPreferenceScreenHookButtonsTitle, GeneralOverrideButtonsSettings.overridePlayNextInQueue),
    )
    val OVERRIDE_YOUTUBE_MUSIC_BUTTONS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.hookButtons, YouTubeSettingsStrings.sectionRevancedPreferenceScreenHookButtonsTitle, GeneralOverrideButtonsSettings.overrideYoutubeMusicButtons, GeneralOverrideButtonsSettings.revancedMusicPackageName),
    )
    val HIDE_NAVIGATION_COMPONENTS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.navigationBar, YouTubeSettingsStrings.sectionRevancedPreferenceScreenNavigationBarTitle, GeneralNavigationBarSettings.swipeNavigation, GeneralNavigationBarSettings.enableNarrowNavigationButtons, GeneralNavigationBarSettings.hideNavigationLabel, GeneralNavigationBarSettings.disableIconOnlyNavigationButtons, GeneralNavigationBarSettings.hideNavigationBar),
    )
    val REORDER_NAVIGATION_BAR: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.navigationBar, YouTubeSettingsStrings.sectionRevancedPreferenceScreenNavigationBarTitle, GeneralNavigationBarSettings.navigationBarOrderDialog, GeneralNavigationBarSettings.navigationBarOrder, GeneralNavigationBarSettings.hideNavigationHomeButton, GeneralNavigationBarSettings.hideNavigationShortsButton, GeneralNavigationBarSettings.hideNavigationCreateButton, GeneralNavigationBarSettings.hideNavigationSubscriptionsButton, GeneralNavigationBarSettings.hideNavigationNotificationsButton, GeneralNavigationBarSettings.hideNavigationLibraryButton, GeneralNavigationBarSettings.hideNavigationExploreButton, GeneralNavigationBarSettings.showSearchButton, GeneralNavigationBarSettings.showSettingsButton, GeneralNavigationBarSettings.showWatchLaterButton, GeneralNavigationBarSettings.switchCreateWithNotificationsButton),
    )
    val NAVIGATION_BAR_GLASS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.navigationBar, YouTubeSettingsStrings.sectionRevancedPreferenceScreenNavigationBarTitle, GeneralNavigationBarSettings.navigationBarGlass, GeneralNavigationBarSettings.navigationBarGlassOpacity, PlayerMiniplayerSettings.navigationBarGlassRound, PlayerMiniplayerSettings.navigationBarGlassEdge, GeneralNavigationBarSettings.navigationBarGlassHeight, GeneralNavigationBarSettings.navigationBarGlassWidth, GeneralNavigationBarSettings.navigationBarGlassButtonSpacing, GeneralNavigationBarSettings.navigationBarGlassBottomSpacing, GeneralNavigationBarSettings.navigationBarGlassSize),
    )
    val ANIMATED_NAVIGATION_BAR: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.navigationBar, YouTubeSettingsStrings.sectionRevancedPreferenceScreenNavigationBarTitle, GeneralNavigationBarSettings.navigationBarAnimations, GeneralNavigationBarSettings.showSettingsButtonType),
    )
    val DISABLE_TOOLBAR_NAVIGATION_TABS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.navigationBar, YouTubeSettingsStrings.sectionRevancedPreferenceScreenNavigationBarTitle, GeneralNavigationBarSettings.disableToolbarNavigationTabs),
    )
    val DISABLE_AUTO_HIDE_NAVIGATION_BAR: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.navigationBar, YouTubeSettingsStrings.sectionRevancedPreferenceScreenNavigationBarTitle, GeneralNavigationBarSettings.disableAutoHideNavigationBar),
    )
    val NAVIGATION_BAR_STYLE: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.navigationBar, YouTubeSettingsStrings.sectionRevancedPreferenceScreenNavigationBarTitle, GeneralNavigationBarSettings.navigationBarStyle),
    )
    val HIDE_STATUS_BAR: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.navigationBar, YouTubeSettingsStrings.sectionRevancedPreferenceScreenNavigationBarTitle, GeneralSettings.hideStatusBar, GeneralSettings.fixStatusBarLayout),
    )
    val STATUS_BAR_TRANSLUCENCY: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.navigationBar, YouTubeSettingsStrings.sectionRevancedPreferenceScreenNavigationBarTitle, GeneralSettings.statusBarTranslucency),
    )
    val RESTORE_OLD_SETTINGS_MENUS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.settingsMenu, YouTubeSettingsStrings.sectionRevancedPreferenceScreenSettingsMenuTitle, GeneralSettings.restoreOldSettingsMenus),
    )
    val HIDE_SETTINGS_MENU_FILTER: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.settingsMenu, YouTubeSettingsStrings.sectionRevancedPreferenceScreenSettingsMenuTitle, SettingsMenuFilterSettings.settingsMenuFilter, SettingsMenuFilterSettings.settingsMenuFilterStrings),
    )
    val SNACK_BAR_COMPONENTS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.snackBar, YouTubeSettingsStrings.sectionRevancedPreferenceScreenSnackBarTitle, GeneralSnackBarSettings.hideSnackBar, GeneralSnackBarSettings.hideServerSideSnackBar, GeneralSnackBarSettings.invertSnackBarTheme, GeneralSnackBarSettings.changeServerSideSnackBarBackground),
    )
    val TOOLBAR_COMPONENTS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.toolbar, YouTubeSettingsStrings.sectionRevancedPreferenceScreenToolbarTitle, GeneralToolbarSettings.changeYoutubeHeader, GeneralToolbarSettings.hideToolbarCastButton, GeneralToolbarSettings.hideToolbarCreateButton, GeneralToolbarSettings.hideToolbarMessagesButton, GeneralToolbarSettings.hideToolbarNotificationButton, GeneralToolbarSettings.hideToolbarSearchButton, GeneralToolbarSettings.searchInChannelUseWebview, GeneralToolbarSettings.hideSearchTermThumbnail, GeneralToolbarSettings.hideSearchBarBackButton, GeneralToolbarSettings.hideVoiceSearchButton, GeneralToolbarSettings.hideYoutubeDoodles),
    )
    val ENABLE_WIDE_SEARCH_BAR: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.toolbar, YouTubeSettingsStrings.sectionRevancedPreferenceScreenToolbarTitle, GeneralToolbarSettings.enableWideSearchBar, GeneralToolbarSettings.enableWideSearchBarWithHeader, GeneralToolbarSettings.enableWideSearchBarInYouTab),
    )
    val HIDE_IMAGE_SEARCH_BUTTON: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.toolbar, YouTubeSettingsStrings.sectionRevancedPreferenceScreenToolbarTitle, GeneralToolbarSettings.hideImageSearchButton),
    )
    val SHOW_TOOLBAR_SETTINGS_BUTTON: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.toolbar, YouTubeSettingsStrings.sectionRevancedPreferenceScreenToolbarTitle, GeneralToolbarSettings.showToolbarSettingsButton, GeneralToolbarSettings.showToolbarSettingsButtonIndex, GeneralToolbarSettings.showToolbarSettingsButtonType, GeneralToolbarSettings.showToolbarSettingsButtonTypeInYouTab),
    )
    val HIDE_YOU_MAY_LIKE_SECTION: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.toolbar, YouTubeSettingsStrings.sectionRevancedPreferenceScreenToolbarTitle, GeneralToolbarSettings.hideYouMayLikeSection),
    )
    val CHANGE_START_PAGE: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.general, YouTubeSettingsStrings.sectionRevancedPreferenceScreenGeneralTitle, GeneralSettings.changeStartPage.listing("DEFAULT", "ALL_SUBSCRIPTIONS", "BROWSE", "COURSES", "FASHION", "GAMING", "HISTORY", "LIBRARY", "LIKED_VIDEO", "LIVE", "MOVIE", "MUSIC", "NOTIFICATIONS", "PLAYLISTS", "SEARCH", "SHORTS", "SPORTS", "SUBSCRIPTIONS", "TRENDING", "VIRTUAL_REALITY", "WATCH_LATER", "YOUR_CLIPS"), GeneralSettings.changeStartPageType),
    )
    val FORCE_ORIGINAL_AUDIO: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.general, YouTubeSettingsStrings.sectionRevancedPreferenceScreenGeneralTitle, YouTubeSharedSettings.forceOriginalAudio),
    )
    val PREFERRED_CAPTION_LANGUAGE: Array<SettingsContribution> = arrayOf(
        section(YouTubeSettingsPages.general, YouTubeSettingsStrings.sectionRevancedPreferenceScreenGeneralTitle, CaptionsSettings.preferredCaptionLanguageDialog),
        stored(CaptionsSettings.preferredCaptionLanguage),
    )
    val AUTO_CAPTIONS_STYLE: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.general, YouTubeSettingsStrings.sectionRevancedPreferenceScreenGeneralTitle, CaptionsSettings.autoCaptionsStyle),
    )
    val DISABLE_AUTO_CAPTIONS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.general, YouTubeSettingsStrings.sectionRevancedPreferenceScreenGeneralTitle, BaseAppSettings.disableAutoCaptions),
    )
    val AUTO_TRANSLATE_ADDITIONAL_LANGUAGES: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.general, YouTubeSettingsStrings.sectionRevancedPreferenceScreenGeneralTitle, CaptionsSettings.autoTranslateAdditionalLanguages),
    )
    val DISABLE_SIGN_IN_TO_TV_POPUP: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.general, YouTubeSettingsStrings.sectionRevancedPreferenceScreenGeneralTitle, GeneralSettings.disableSigninToTvPopup),
    )
    val ENABLE_GRADIENT_LOADING_SCREEN: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.general, YouTubeSettingsStrings.sectionRevancedPreferenceScreenGeneralTitle, GeneralSettings.enableGradientLoadingScreen),
    )
    val REMOVE_VIEWER_DISCRETION_DIALOG: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.general, YouTubeSettingsStrings.sectionRevancedPreferenceScreenGeneralTitle, GeneralSettings.removeViewerDiscretionDialog),
    )
    val SET_TRANSCRIPT_COOKIES: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.general, YouTubeSettingsStrings.sectionRevancedPreferenceScreenGeneralTitle, GeneralSettings.setTranscriptCookies, GeneralSettings.setTranscriptCookiesAll, GeneralSettings.transcriptCookies, GeneralSettings.transcriptCookiesAbout),
    )
    val SEARCH_COMMENTS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.general, YouTubeSettingsStrings.sectionRevancedPreferenceScreenGeneralTitle, PlayerButtonsSettings.searchComments),
    )
    val COPY_TEXT: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.general, YouTubeSettingsStrings.sectionRevancedPreferenceScreenGeneralTitle, PlayerButtonsSettings.copyVideoTitle, PlayerButtonsSettings.copyComments, PlayerButtonsSettings.copySelectText),
    )
    val FIX_TRANSCRIPT: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.general, YouTubeSettingsStrings.sectionRevancedPreferenceScreenGeneralTitle, GeneralSettings.fixTranscript),
    )
    val UNLOCK_QUEUE: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.general, YouTubeSettingsStrings.sectionRevancedPreferenceScreenGeneralTitle, PlayerMoreButtonsSettings.unlockQueue),
    )
    val DISABLE_BOLD_ICONS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.general, YouTubeSettingsStrings.sectionRevancedPreferenceScreenGeneralTitle, BaseAppSettings.settingsDisableBoldIcons),
    )
    val DISABLE_LAYOUT_UPDATES: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.general, YouTubeSettingsStrings.sectionRevancedPreferenceScreenGeneralTitle, GeneralSettings.disableLayoutUpdates),
    )
    val FIX_HYPE_BUTTON_ICON: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.general, YouTubeSettingsStrings.sectionRevancedPreferenceScreenGeneralTitle, GeneralSettings.fixHypeButtonIcon),
    )
    val CHANGE_FORM_FACTOR: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.general, YouTubeSettingsStrings.sectionRevancedPreferenceScreenGeneralTitle, GeneralSettings.changeFormFactor.listing("DEFAULT", "SMALL", "SMALL_WIDTH_DP", "LARGE", "LARGE_WIDTH_DP", "AUTOMOTIVE")),
    )
    val SPOOF_APP_VERSION: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.general, YouTubeSettingsStrings.sectionRevancedPreferenceScreenGeneralTitle, GeneralSettings.spoofAppVersion, GeneralSettings.spoofAppVersionTarget),
    )
    val SCREEN_ADS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.ads, YouTubeSettingsStrings.sectionRevancedPreferenceScreenAdsTitle, AdsSettings.hideCreatorStoreShelf, AdsSettings.hideEndScreenStoreBanner, BaseAppSettings.hideFullscreenAds, AdsSettings.hideGeneralAds, AdsSettings.hideMerchandiseShelf, AdsSettings.hidePaidPromotionLabel, AdsSettings.hidePlayerPopupAds, BaseAppSettings.hidePromotionAlertBanner, AdsSettings.hideSelfSponsorCards, AdsSettings.hideShoppingLinks, AdsSettings.hideVideoAds, AdsSettings.hideViewProducts, AdsSettings.hideWebSearchResults, AdsSettings.hideYoutubePremiumPromotion),
    )
    val DEARROW: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.altThumbnails, YouTubeSettingsStrings.sectionRevancedDearrowVoteTitle, AlternativeThumbnailsSettings.dearrowVoteButton, AlternativeThumbnailsSettings.dearrowTitles, AlternativeThumbnailsSettings.dearrowTitlesIcon, AlternativeThumbnailsSettings.dearrowCleanUpTitles, AlternativeThumbnailsSettings.dearrowCasualMode, AlternativeThumbnailsSettings.dearrowCasualModeMinVotes, AlternativeThumbnailsSettings.dearrowThumbnailHome, AlternativeThumbnailsSettings.dearrowThumbnailPlayer, AlternativeThumbnailsSettings.dearrowThumbnailSearch, AlternativeThumbnailsSettings.dearrowThumbnailSubscriptions, AlternativeThumbnailsSettings.dearrowThumbnailLibrary),
        section(YouTubeSettingsPages.altThumbnails, YouTubeSettingsStrings.sectionRevancedDearrowSubmittingTitle, AlternativeThumbnailsSettings.dearrowGuidelines, AlternativeThumbnailsSettings.dearrowVoteTimeStep, SbSettings.sbPrivateUserId, AlternativeThumbnailsSettings.dearrowAccount),
        section(YouTubeSettingsPages.altThumbnails, YouTubeSettingsStrings.sectionRevancedDearrowVoteTitle, AlternativeThumbnailsSettings.dearrowAbout, AlternativeThumbnailsSettings.dearrowConnectionToast, AlternativeThumbnailsSettings.dearrowApiUrl, AlternativeThumbnailsSettings.dearrowThumbnailStillsTime, AlternativeThumbnailsSettings.altThumbnailStillsAbout),
    )
    val BYPASS_IMAGE_REGION_RESTRICTIONS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.altThumbnails, YouTubeSettingsStrings.sectionRevancedDearrowVoteTitle, BaseAppSettings.bypassImageRegionRestrictions),
    )
    val HIDE_FEED_COMPONENTS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.hideAislistScreen, YouTubeSettingsStrings.sectionRevancedHideAislistBlocklistCategoryTitle, AisListSettings.hideAislistBlocklistHome, AisListSettings.hideAislistBlocklistSearch),
        section(YouTubeSettingsPages.hideAislistScreen, YouTubeSettingsStrings.sectionRevancedHideAislistWarnlistCategoryTitle, AisListSettings.hideAislistWarnlistHome, AisListSettings.hideAislistWarnlistSearch),
        section(YouTubeSettingsPages.hideAislistScreen, YouTubeSettingsStrings.sectionRevancedAislistSubmitCategoryTitle, AisListSettings.aislistSubmitFlyoutMenu, AisListSettings.aislistSubmitUsername),
        section(YouTubeSettingsPages.hideAislistScreen, YouTubeSettingsStrings.sectionStatsTitle, AisListSettings.aislistHiddenDay, AisListSettings.aislistHiddenAllTime, AisListSettings.aislistBlocklistChannels, AisListSettings.aislistWarnlistChannels),
        section(YouTubeSettingsPages.hideAislistScreen, YouTubeSettingsStrings.sectionAboutTitle, AisListSettings.hideAislistAbout, AisListSettings.hideAislistAttribution),
        section(YouTubeSettingsPages.carouselShelf, YouTubeSettingsStrings.sectionRevancedPreferenceScreenCarouselShelfTitle, FeedCarouselShelfSettings.hideCarouselShelfHome, FeedCarouselShelfSettings.hideCarouselShelfSubscriptions, FeedCarouselShelfSettings.hideCarouselShelfSearch, FeedCarouselShelfSettings.hideCarouselShelfAbout),
        section(YouTubeSettingsPages.categoryBar, YouTubeSettingsStrings.sectionRevancedPreferenceScreenCategoryBarTitle, FeedCategoryBarSettings.hideCategoryBarInComments, FeedCategoryBarSettings.hideCategoryBarInFeed, FeedCategoryBarSettings.hideCategoryBarInRelatedVideos, FeedCategoryBarSettings.hideCategoryBarInPlaylist, FeedCategoryBarSettings.hideCategoryBarInSearch, FeedCategoryBarSettings.hideCategoryBarInHistory),
        section(YouTubeSettingsPages.channelPage, YouTubeSettingsStrings.sectionRevancedPreferenceScreenChannelPageTitle, FeedChannelPageSettings.hideChannelTab, FeedChannelPageSettings.hideChannelTabFilterStrings, FeedChannelPageSettings.hideCommunityButton, FeedChannelPageSettings.hideJoinButtonInChannelPage, FeedChannelPageSettings.hideLinksPreview, FeedChannelPageSettings.hideMembersShelf, FeedChannelPageSettings.hideStoreButton, FeedChannelPageSettings.hideSubscribeButtonInChannelPage),
        section(YouTubeSettingsPages.communityPosts, YouTubeSettingsStrings.sectionRevancedPreferenceScreenCommunityPostsTitle, FeedCommunityPostsSettings.hideCommunityPostsChannel, FeedCommunityPostsSettings.hideCommunityPostsHomeRelatedVideos, FeedCommunityPostsSettings.hideCommunityPostsSubscriptions),
        section(YouTubeSettingsPages.videoFilter, YouTubeSettingsStrings.sectionRevancedPreferenceCategoryKeywordFilter, FeedVideoFilterSettings.hideKeywordContentHome, FeedVideoFilterSettings.hideKeywordContentSearch, FeedVideoFilterSettings.hideKeywordContentSubscriptions, FeedVideoFilterSettings.hideKeywordContentComments, FeedVideoFilterSettings.hideKeywordContentPhrases, FeedVideoFilterSettings.hideKeywordContentUseAndOperator, FeedVideoFilterSettings.hideKeywordContentAbout, FeedVideoFilterSettings.hideKeywordContentAboutWholeWords),
        section(YouTubeSettingsPages.videoFilter, YouTubeSettingsStrings.sectionRevancedPreferenceCategoryViewCountsFilter, AisListSettings.hideVideoByViewCountsHome, AisListSettings.hideVideoByViewCountsSearch, AisListSettings.hideVideoByViewCountsSubscriptions, AisListSettings.hideVideoViewCountsLessThan, AisListSettings.hideVideoViewCountsGreaterThan, AisListSettings.hideVideoViewCountsMultiplier, FeedVideoFilterSettings.hideVideoByViewCountsAbout),
        section(YouTubeSettingsPages.feed, YouTubeSettingsStrings.sectionRevancedPreferenceScreenFeedTitle, FeedSettings.hideAlbumCards, FeedSettings.hideFeedCaptionsButton, FeedSettings.hideFloatingButton, FeedSettings.hideImageShelf, FeedSettings.hideAutoDubbedLabel, FeedSettings.hideChannelButtons, FeedSettings.hideHypedLabel, FeedSettings.hideInviteToMessageCard, FeedSettings.hideChipsShelf, FeedSettings.hideExpandableShelf, FeedSettings.hideLatestPosts, FeedSettings.hideLatestVideosButton, FeedSettings.hideLiveStreams, FeedSettings.hideMixPlaylists, FeedSettings.hideMovieShelf, FeedSettings.hideNotifyMeButton, FeedSettings.hidePlayables, FeedSettings.hideFeedSearchBar, FeedSettings.hideShowMoreButton, FeedSettings.hideSubscribedChannelsBar, FeedSettings.hideSectionHeaderInFeed, FeedSettings.hideSurveys, FeedSettings.hideTicketShelf, FeedSettings.hideVideoRecommendationLabels),
    )
    val HIDE_FEED_FLYOUT_MENU: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.feedFlyoutMenu, YouTubeSettingsStrings.sectionRevancedPreferenceScreenFeedFlyoutMenuTitle, FeedFlyoutMenuSettings.hideFeedFlyoutMenu, FeedFlyoutMenuSettings.hideFeedFlyoutMenuFilterType, FeedFlyoutMenuSettings.hideFeedFlyoutMenuFilterStrings),
    )
    val PLAYBACK_IN_FEEDS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.feed, YouTubeSettingsStrings.sectionRevancedPreferenceScreenFeedTitle, FeedSettings.playbackInFeeds),
    )
    val UNGROUP_NOTIFICATIONS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.feed, YouTubeSettingsStrings.sectionRevancedPreferenceScreenFeedTitle, FeedSettings.ungroupNotifications),
    )
    val DISABLE_AUTO_FEED_REFRESH: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.feed, YouTubeSettingsStrings.sectionRevancedPreferenceScreenFeedTitle, FeedSettings.disableAutoFeedRefresh),
    )
    val HIDE_EXPANDABLE_CARD: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.feed, YouTubeSettingsStrings.sectionRevancedPreferenceScreenFeedTitle, FeedSettings.hideExpandableCard),
    )
    val LEGACY_HIDE_EXPANDABLE_CARD: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.feed, YouTubeSettingsStrings.sectionRevancedPreferenceScreenFeedTitle, FeedSettings.hideExpandableCard.listing("SHOW_ALL", "HIDE_ALL")),
    )
    val OPEN_CHANNEL_OF_LIVE_AVATAR: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.feed, YouTubeSettingsStrings.sectionRevancedPreferenceScreenFeedTitle, FeedSettings.openChannelOfLiveAvatar),
    )
    val RESTORE_ORIGINAL_TITLES: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.feed, YouTubeSettingsStrings.sectionRevancedPreferenceScreenFeedTitle, LiveChatTranslationSettings.restoreOriginalTitles),
    )
    val FEED_VIDEO_ACTIONS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.feed, YouTubeSettingsStrings.sectionRevancedPreferenceScreenFeedTitle, FeedVideoActionsSettings.feedLongPressMenu, FeedVideoActionsSettings.feedWatchLaterButton),
    )
    val PLAYLIST_IMPROVEMENTS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.feed, YouTubeSettingsStrings.sectionRevancedPreferenceScreenFeedTitle, PlaylistsSettings.playlistWideDragHandles, PlaylistsSettings.playlistHideRemovalSnackbar),
    )
    val PLAYLIST_LONG_PRESS_DRAG: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.feed, YouTubeSettingsStrings.sectionRevancedPreferenceScreenFeedTitle, PlaylistsSettings.playlistLongPressDrag),
    )
    val HIDE_PLAYER_BUTTONS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.playerButtons, YouTubeSettingsStrings.sectionRevancedPreferenceScreenPlayerButtonsTitle, PlayerButtonsSettings.hidePlayerAutoplayButton, PlayerButtonsSettings.hidePlayerCaptionsButton, PlayerButtonsSettings.hidePlayerCastButton, PlayerButtonsSettings.hidePlayerCollapseButton, PlayerButtonsSettings.hidePlayerFullscreenButton, PlayerButtonsSettings.hidePlayerControlButtonsBackground, PlayerButtonsSettings.playerControlButtonsBackgroundOpacity, PlayerButtonsSettings.hidePlayerPreviousNextButton, PlayerButtonsSettings.hidePlayerYoutubeMusicButton),
    )
    val PICTURE_IN_PICTURE_OVERLAY_BUTTON: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.playerButtons, YouTubeSettingsStrings.sectionRevancedPreferenceScreenPlayerButtonsTitle, FeedVideoActionsSettings.pipOverlayButton),
    )
    val RELOAD_VIDEO: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.playerButtons, YouTubeSettingsStrings.sectionRevancedPreferenceScreenPlayerButtonsTitle, PlayerMoreButtonsSettings.reloadVideo),
    )
    val SAVE_TO_WATCH_LATER: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.playerButtons, YouTubeSettingsStrings.sectionRevancedPreferenceScreenPlayerButtonsTitle, PlaylistsSettings.saveToWatchLaterButton, PlaylistsSettings.swapSaveAndQueueActions),
    )
    val RESTORE_OLD_PLAYER_BUTTONS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.playerButtons, YouTubeSettingsStrings.sectionRevancedPreferenceScreenPlayerButtonsTitle, PlayerButtonsSettings.restoreOldPlayerButtons),
    )
    val OVERLAY_BUTTONS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.playerButtons, YouTubeSettingsStrings.sectionRevancedPreferenceScreenPlayerButtonsTitle, FeedVideoActionsSettings.overlayButtonSpeedDialog, FeedVideoActionsSettings.overlayButtonSpeedDialogType, FeedVideoActionsSettings.overlayButtonCopyVideoUrl, FeedVideoActionsSettings.overlayButtonCopyVideoUrlTimestamp, FeedVideoActionsSettings.overlayButtonLoopSegment, FeedVideoActionsSettings.overlayButtonLoopSegmentSeekbar, FeedVideoActionsSettings.overlayButtonLoopSegmentMarkerSize, FeedVideoActionsSettings.overlayButtonMuteVolume, FeedVideoActionsSettings.overlayButtonWhitelist, FeedVideoActionsSettings.whitelistSettings, FeedVideoActionsSettings.overlayButtonPlayAll, FeedVideoActionsSettings.overlayButtonPlayAllType, FeedVideoActionsSettings.overlayButtonAlwaysRepeat, FeedVideoActionsSettings.overlayButtonExternalDownloader, GeneralOverrideButtonsSettings.externalDownloaderPackageNameVideoDialog, GeneralOverrideButtonsSettings.externalDownloaderPackageNameVideoLongPressDialog, FeedVideoActionsSettings.overlayButtonExternalDownloaderQueueManager, FeedVideoActionsSettings.overlayButtonsMaxPortrait, FeedVideoActionsSettings.overlayButtonsMaxLandscape),
    )
    val FULLSCREEN_VIDEO_SCALE: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.playerButtons, YouTubeSettingsStrings.sectionRevancedPreferenceScreenPlayerButtonsTitle, FeedVideoActionsSettings.fullscreenVideoScaleButton, FeedVideoActionsSettings.fullscreenVideoScaleButtonFullscreenOnly, FeedVideoActionsSettings.fullscreenVideoScale),
    )
    val VIDEO_ACTION_BAR_LAYOUT: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.actionButtons, YouTubeSettingsStrings.sectionRevancedPreferenceCategoryActionButtons, PlayerActionButtonsSettings.videoActionBarLayout),
    )
    val HIDE_ACTION_BUTTONS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.actionButtons, YouTubeSettingsStrings.sectionRevancedPreferenceCategoryActionButtons, PlayerActionButtonsSettings.hideActionBar, PlayerActionButtonsSettings.hideLikeDislikeButton, PlayerActionButtonsSettings.disableLikeDislikeGlow, PlayerActionButtonsSettings.hideLikeButton, PlayerActionButtonsSettings.hideDislikeButton, PlayerActionButtonsSettings.hideShareButton, PlayerActionButtonsSettings.hidePlaylistButton, PlayerActionButtonsSettings.hideRemixButton, PlayerActionButtonsSettings.hideDownloadButton, PlayerActionButtonsSettings.hideCommentsButton, PlayerActionButtonsSettings.hideConnectButton, PlayerActionButtonsSettings.hideStopAdsButton, PlayerActionButtonsSettings.hideAskButton, PlayerActionButtonsSettings.hideHypeButton, PlayerActionButtonsSettings.hideMoreButton, PlayerActionButtonsSettings.hidePromoteButton, PlayerActionButtonsSettings.hideThanksButton, PlayerActionButtonsSettings.hideClipButton, PlayerActionButtonsSettings.hideReportButton, PlayerActionButtonsSettings.hideRewardsButton, PlayerActionButtonsSettings.hideShopButton, PlayerActionButtonsSettings.hideActionButtonIndex, PlayerActionButtonsSettings.remixButtonIndex),
    )
    val AMBIENT_MODE_CONTROLS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.ambientMode, YouTubeSettingsStrings.sectionRevancedPreferenceScreenAmbientModeTitle, PlayerAmbientModeSettings.enhancedAmbientMode, PlayerAmbientModeSettings.enhancedAmbientModeStrength, PlayerAmbientModeSettings.enhancedAmbientModeSmoothing, PlayerAmbientModeSettings.enhancedAmbientModeBlur, PlayerAmbientModeSettings.enhancedAmbientModeReadableText, PlayerAmbientModeSettings.enhancedAmbientModeDimWhileScrolling, PlayerAmbientModeSettings.enhancedAmbientModeDimDuration, PlayerAmbientModeSettings.bypassAmbientModeRestrictions, PlayerAmbientModeSettings.disableAmbientMode, PlayerAmbientModeSettings.disableAmbientModeInFullscreen),
    )
    val BILINGUAL_CAPTIONS: Array<SettingsContribution> = arrayOf(
        section(YouTubeSettingsPages.captionsScreen, YouTubeSettingsStrings.sectionRevancedCaptionsScreenTitle, CoreSettings.secondaryCaptionLanguageDialog, CoreSettings.captionScale, CoreSettings.stableCaptionBlocks),
        stored(CoreSettings.secondaryCaptionLanguage),
    )
    val PLAYER_COMPONENTS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.channelBar, YouTubeSettingsStrings.sectionRevancedPreferenceScreenChannelBarTitle, PlayerChannelBarSettings.hideJoinButton, PlayerChannelBarSettings.hideStartTrialButton, FeedChannelPageSettings.hideGetPremiumButton),
        section(YouTubeSettingsPages.player, YouTubeSettingsStrings.sectionRevancedPreferenceScreenPlayerTitle, PlayerSettings.customPlayerOverlayOpacity, PlayerSettings.disableAutoSwitchMixPlaylists, PlayerSettings.disableChapterSkipDoubleTap, PlayerSettings.disableAutoPlayerPopupPanels, PlayerSettings.disableSpeedOverlay, PlayerSettings.speedOverlayValue, PlayerSettings.hideChannelWatermark, PlayerSettings.hideCrowdfundingBox, PlayerSettings.hideDoubleTapOverlayFilter, PlayerSettings.hideEndScreenCards, PlayerSettings.hideEndScreenSuggestedVideo, PlayerSettings.skipAutoplayCountdown, PlayerSettings.hideFilmstripOverlay, PlayerSettings.hideInfoCards, PlayerSettings.hideInfoPanel, PlayerSettings.hideMedicalPanel, PlayerSettings.hideRelatedVideos, PlayerSettings.hideSeekMessage, PlayerSettings.hideSeekUndoMessage, PlayerSettings.hideSuggestedAction, PlayerSettings.hideTimedReactions, PlayerSettings.hideZoomOverlay, PlayerSettings.sanitizeVideoSubtitle),
    )
    val HIDE_COMMENTS_COMPONENTS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.comments, YouTubeSettingsStrings.sectionRevancedPreferenceScreenCommentsTitle, PlayerCommentsSettings.hideCommentsCarousel, PlayerCommentsSettings.hideCommentsCarouselFilterStrings, PlayerCommentsSettings.hideCommentsCarouselFilterType, BaseAppSettings.enableCommentsScrollTop, PlayerCommentsSettings.hideAiChatSummary, PlayerCommentsSettings.hideAiCommentsSummary, PlayerCommentsSettings.hideChannelGuidelines, PlayerCommentsSettings.hideCommentsByMembers, PlayerCommentsSettings.hideCommentsSection, PlayerCommentsSettings.hideCommentsSectionInHomeFeed, PlayerCommentsSettings.hideCommentsCreateAShortButton, PlayerCommentsSettings.hideCommentsEmojiAndTimestampButtons, PlayerCommentsSettings.hideCommentsGifsAndImages, PlayerCommentsSettings.hideCommentsHighlightedSearchLinks, BaseAppSettings.hideCommentsInformationButton, PlayerCommentsSettings.hideLiveChatMessages, PlayerCommentsSettings.hidePreviewComment, PlayerCommentsSettings.hidePreviewCommentType, PlayerCommentsSettings.hideCommentsThanksButton, PlayerCommentsSettings.sanitizeCommentsCategoryBar),
    )
    val PICTURE_IN_PICTURE_FLYOUT_BUTTON: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.playerFlyoutMenu, YouTubeSettingsStrings.sectionRevancedPreferenceScreenFeedFlyoutMenuTitle, FeedVideoActionsSettings.pipFlyoutButton),
    )
    val CHANGE_PLAYER_FLYOUT_MENU_TOGGLE: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.playerFlyoutMenu, YouTubeSettingsStrings.sectionRevancedPreferenceScreenFeedFlyoutMenuTitle, PlayerFlyoutMenuSettings.changePlayerFlyoutMenuToggle),
    )
    val HIDE_PLAYER_FLYOUT_MENU: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.playerFlyoutMenu, YouTubeSettingsStrings.sectionRevancedPreferenceScreenFeedFlyoutMenuTitle, PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuEnhancedBitrate, PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuQuality, PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuQualityHeader, PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuQualityFooter, PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuPlaybackSpeed, PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuCaptions, PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuCaptionsFooter, PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuAudioTrack, PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuLockScreen, PlayerFlyoutMenuSettings.hidePlayerFlyoutOnTheGo, PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuMore, PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuReport),
        section(YouTubeSettingsPages.playerFlyoutMenu, YouTubeSettingsStrings.sectionRevancedPreferenceCategoryAdditionalSettings, PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuLoop, PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuAmbient, PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuStableVolume, PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuYtMusic, PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuWatchInVr, PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuHelp, PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuStatsForNerds, PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuPip, PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuPremiumControls),
    )
    val HIDE_SLEEP_TIMER_MENU: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.playerFlyoutMenu, YouTubeSettingsStrings.sectionRevancedPreferenceCategoryAdditionalSettings, PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuSleepTimer),
    )
    val FULLSCREEN_COMPONENTS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.fullscreen, YouTubeSettingsStrings.sectionRevancedPreferenceScreenFullscreenTitle, PlayerFullscreenSettings.disableEngagementPanel, PlayerFullscreenSettings.openVideosFullscreen, PlayerFullscreenSettings.exitFullscreen, PlayerFullscreenSettings.showVideoTitleSection, PlayerFullscreenSettings.hideAutoplayPreview, PlayerFullscreenSettings.hideRelatedVideosOverlay),
        section(YouTubeSettingsPages.fullscreen, YouTubeSettingsStrings.sectionRevancedPreferenceCategoryQuickActions, PlayerFullscreenSettings.hideQuickActions, PlayerFullscreenSettings.hideQuickActionsLikeButton, PlayerFullscreenSettings.hideQuickActionsDislikeButton, PlayerFullscreenSettings.hideQuickActionsCommentButton, PlayerFullscreenSettings.hideQuickActionsLiveChatButton, PlayerFullscreenSettings.hideLiveChatReplayButton, PlayerFullscreenSettings.hideQuickActionsSaveToPlaylistButton, PlayerFullscreenSettings.hideQuickActionsShareButton, PlayerFullscreenSettings.hideQuickActionsMoreButton, PlayerFullscreenSettings.hideQuickActionsOpenMixPlaylistButton, PlayerFullscreenSettings.hideQuickActionsOpenPlaylistButton, PlayerFullscreenSettings.quickActionsTopMargin),
        section(YouTubeSettingsPages.fullscreen, YouTubeSettingsStrings.sectionRevancedPreferenceScreenFullscreenTitle, PlayerFullscreenSettings.disableLandscapeMode, PlayerFullscreenSettings.enableCompactControlsOverlay),
    )
    val KEEP_LANDSCAPE_MODE: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.fullscreen, YouTubeSettingsStrings.sectionRevancedPreferenceScreenFullscreenTitle, PlayerFullscreenSettings.keepLandscapeMode, PlayerFullscreenSettings.keepLandscapeModeTimeout),
    )
    val DISABLE_HAPTIC_FEEDBACK: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.hapticFeedback, YouTubeSettingsStrings.sectionRevancedPreferenceScreenHapticFeedbackTitle, PlayerHapticFeedbackSettings.disableHapticFeedbackChapters, PlayerHapticFeedbackSettings.disableHapticFeedbackPreciseSeeking, PlayerHapticFeedbackSettings.disableHapticFeedbackTapAndHold, PlayerHapticFeedbackSettings.disableHapticFeedbackSeekUndo, PlayerHapticFeedbackSettings.disableHapticFeedbackZoom),
    )
    val TRANSLATE_LIVE_CHAT: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.liveChatTranslateScreen, YouTubeSettingsStrings.sectionRevancedLiveChatTranslateScreenTitle, LiveChatTranslationSettings.liveChatTranslate, LiveChatTranslationSettings.liveChatTranslateLanguage, LiveChatTranslationSettings.liveChatTranslateExclude, LiveChatTranslationSettings.liveChatTranslateProvider, LiveChatTranslationSettings.liveChatTranslateDeeplApiKey, LiveChatTranslationSettings.liveChatTranslateCopyButton, LiveChatTranslationSettings.liveChatTranslateStyle, LiveChatTranslationSettings.liveChatTranslateBold, LiveChatTranslationSettings.liveChatTranslateUseColor, LiveChatTranslationSettings.liveChatTranslateColor, LiveChatTranslationSettings.liveChatTranslateMaxLength),
    )
    val BASE: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.themeSettings, SharedSettingsStrings.sectionRvxSettingsTitle, YouTubeSharedSettings.settingsUseAppTheme, YouTubeSharedSettings.settingsAccentColor, YouTubeSharedSettings.settingsCardShading, YouTubeSharedSettings.settingsWinterStyle),
        section(YouTubeSettingsPages.miniplayer, YouTubeSettingsStrings.sectionRevancedPreferenceScreenMiniplayerTitle, PlayerMiniplayerSettings.disableResumingMiniplayer),
        section(YouTubeSettingsPages.misc, YouTubeSettingsStrings.sectionRevancedPreferenceScreenMiscTitle, MiscellaneousSettings.backButtonAlwaysExitsFeed, BaseAppSettings.defaultAppSettings, BaseAppSettings.revancedLanguage.listing("DEFAULT", "AM", "AR", "AZ", "BE", "BG", "BN", "CA", "CS", "DA", "DE", "EL", "EN", "ES", "ET", "FA", "FI", "FR", "GU", "HI", "HR", "HU", "ID", "IT", "JA", "KK", "KO", "LT", "LV", "MK", "MN", "MR", "MS", "MY", "NL", "OR", "PA", "PL", "PT", "RO", "RU", "SK", "SQ", "SL", "SR", "SV", "SW", "TA", "TE", "TH", "TL", "TR", "UK", "UR", "VI", "ZH"), YouTubeSharedSettings.settingsNewIndicatorDays),
        section(YouTubeSettingsPages.misc, YouTubeSettingsStrings.sectionRevancedSearchSettingsCategoryTitle, BaseAppSettings.settingsSearchHistory, BaseAppSettings.showSliderSummaries),
        section(YouTubeSettingsPages.misc, YouTubeSettingsStrings.sectionRevancedPreferenceCategoryExperimentalFlag, MiscellaneousSettings.clearCacheOnStartup),
        section(YouTubeSettingsPages.patchInformation, MiscellaneousSettings.appName, MiscellaneousSettings.appVersion, MiscellaneousSettings.patchesVersion, MiscellaneousSettings.patchedDate),
    )
    val GMS_CORE_SETTINGS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.misc, YouTubeSettingsStrings.sectionRevancedPreferenceScreenMiscTitle, BaseAppSettings.gmsCoreSettings, BaseAppSettings.gmsShowDialog),
    )
    val MINIPLAYER_TYPE_19_14: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.miniplayer, YouTubeSettingsStrings.sectionRevancedPreferenceScreenMiniplayerTitle, PlayerMiniplayerSettings.miniplayerType.listing("DEFAULT", "MINIMAL", "TABLET")),
    )
    val MINIPLAYER_TYPE_19_16: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.miniplayer, YouTubeSettingsStrings.sectionRevancedPreferenceScreenMiniplayerTitle, PlayerMiniplayerSettings.miniplayerType.listing("DEFAULT", "MINIMAL", "TABLET", "MODERN_1", "MODERN_2", "MODERN_3")),
    )
    val MINIPLAYER_TYPE_19_43: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.miniplayer, YouTubeSettingsStrings.sectionRevancedPreferenceScreenMiniplayerTitle, PlayerMiniplayerSettings.miniplayerType.listing("DISABLED", "DEFAULT", "MINIMAL", "TABLET", "MODERN_1", "MODERN_2", "MODERN_3")),
    )
    val MINIPLAYER_TYPE_20_03: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.miniplayer, YouTubeSettingsStrings.sectionRevancedPreferenceScreenMiniplayerTitle, PlayerMiniplayerSettings.miniplayerType.listing("DISABLED", "DEFAULT", "MINIMAL", "TABLET", "MODERN_1", "MODERN_2", "MODERN_3", "MODERN_4")),
    )
    val MINIPLAYER_TYPE_20_37: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.miniplayer, YouTubeSettingsStrings.sectionRevancedPreferenceScreenMiniplayerTitle, PlayerMiniplayerSettings.miniplayerType.listing("DISABLED", "DEFAULT", "MINIMAL_BAR", "MINIMAL_BAR_2", "MODERN_1", "MODERN_2", "MODERN_3", "MODERN_4", titles = mapOf("MINIMAL_BAR" to YouTubeSettingsStrings.miniplayerTypeMinimal, "MINIMAL_BAR_2" to YouTubeSettingsStrings.miniplayerTypeMinimal2))),
    )
    val MINIPLAYER_TYPE_21_29: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.miniplayer, YouTubeSettingsStrings.sectionRevancedPreferenceScreenMiniplayerTitle, PlayerMiniplayerSettings.miniplayerType.listing("DISABLED", "MODERN_4", "MINIMAL_BAR", "MINIMAL_BAR_2", default = "MODERN_4", titles = mapOf("MODERN_4" to YouTubeSettingsStrings.miniplayerTypeDefault, "MINIMAL_BAR" to YouTubeSettingsStrings.miniplayerTypeMinimal, "MINIMAL_BAR_2" to YouTubeSettingsStrings.miniplayerTypeMinimal2))),
    )
    val MINIPLAYER_DOUBLE_TAP_ACTION: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.miniplayer, YouTubeSettingsStrings.sectionRevancedPreferenceScreenMiniplayerTitle, PlayerMiniplayerSettings.miniplayerDoubleTapAction),
    )
    val MINIPLAYER_DRAG_AND_DROP: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.miniplayer, YouTubeSettingsStrings.sectionRevancedPreferenceScreenMiniplayerTitle, PlayerMiniplayerSettings.miniplayerDragAndDrop),
    )
    val MINIPLAYER_HORIZONTAL_DRAG: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.miniplayer, YouTubeSettingsStrings.sectionRevancedPreferenceScreenMiniplayerTitle, PlayerMiniplayerSettings.miniplayerHorizontalDrag),
    )
    val MINIPLAYER_DISABLE_HORIZONTAL_DRAG_PLAYBACK: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.miniplayer, YouTubeSettingsStrings.sectionRevancedPreferenceScreenMiniplayerTitle, PlayerMiniplayerSettings.miniplayerDisableHorizontalDragPlayback),
    )
    val MINIPLAYER_DISABLE_HORIZONTAL_REPOSITION: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.miniplayer, YouTubeSettingsStrings.sectionRevancedPreferenceScreenMiniplayerTitle, PlayerMiniplayerSettings.miniplayerDisableHorizontalReposition),
    )
    val MINIPLAYER_ROUNDED_CORNERS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.miniplayer, YouTubeSettingsStrings.sectionRevancedPreferenceScreenMiniplayerTitle, PlayerMiniplayerSettings.miniplayerRoundedCorners),
    )
    val MINIPLAYER_OVERLAY_BUTTONS_19_25: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.miniplayer, YouTubeSettingsStrings.sectionRevancedPreferenceScreenMiniplayerTitle, PlayerMiniplayerSettings.miniplayerHideOverlayButtons),
    )
    val MINIPLAYER_OVERLAY_BUTTONS_19_26: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.miniplayer, YouTubeSettingsStrings.sectionRevancedPreferenceScreenMiniplayerTitle, PlayerMiniplayerSettings.miniplayerHideOverlayButtons),
    )
    val MINIPLAYER_REWIND_FORWARD: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.miniplayer, YouTubeSettingsStrings.sectionRevancedPreferenceScreenMiniplayerTitle, PlayerMiniplayerSettings.miniplayerHideRewindForward),
    )
    val MINIPLAYER_TYPE_MODERN: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.miniplayer, YouTubeSettingsStrings.sectionRevancedPreferenceScreenMiniplayerTitle, PlayerMiniplayerSettings.miniplayerHideSubtext, PlayerMiniplayerSettings.miniplayerOpacity),
    )
    val MINIPLAYER_HIDE_TITLE: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.miniplayer, YouTubeSettingsStrings.sectionRevancedPreferenceScreenMiniplayerTitle, PlayerMiniplayerSettings.miniplayerGlass, PlayerMiniplayerSettings.miniplayerGlassBottomSpacing, PlayerMiniplayerSettings.miniplayerHideTitle),
    )
    val MINIPLAYER_WIDTH_DIP: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.miniplayer, YouTubeSettingsStrings.sectionRevancedPreferenceScreenMiniplayerTitle, PlayerMiniplayerSettings.miniplayerWidthDip),
    )
    val SEEKBAR_COMPONENTS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.seekbar, YouTubeSettingsStrings.sectionRevancedPreferenceScreenSeekbarTitle, PlayerSeekbarSettings.appendTimeStampInformation, PlayerSeekbarSettings.appendTimeStampInformationType, PlayerSeekbarSettings.appendTimeStampInformationPlaybackSpeedMenuType, PlayerSeekbarSettings.appendTimeStampInformationVideoQualityMenuType, PlayerSeekbarSettings.replaceTimeStampAction, PlayerSeekbarSettings.disableSeekbarChapters, PlayerSeekbarSettings.enableCustomSeekbarColor, PlayerSeekbarSettings.customSeekbarColorPrimary, PlayerSeekbarSettings.fullscreenLargeSeekbar, PlayerSeekbarSettings.enableSeekbarTapping, PlayerSeekbarSettings.customSeekbarThumb, PlayerSeekbarSettings.customSeekbarThumbFilePicker, PlayerSeekbarSettings.customSeekbarThumbScaleType, PlayerSeekbarSettings.thumbnailPreview, PlayerSeekbarSettings.hideSeekbarChapterLabel, PlayerSeekbarSettings.hideTimeStamp, PlayerSeekbarSettings.hideSeekbar, PlayerSeekbarSettings.hideSeekbarThumbnail),
    )
    val CUSTOM_SEEKBAR_COLOR_ACCENT: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.seekbar, YouTubeSettingsStrings.sectionRevancedPreferenceScreenSeekbarTitle, PlayerSeekbarSettings.customSeekbarColorAccent, PlayerSeekbarSettings.gradientSeekbarPositions),
    )
    val LIVESTREAM_DVR: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.seekbar, YouTubeSettingsStrings.sectionRevancedPreferenceScreenSeekbarTitle, YouTubeSharedSettings.livestreamDvr, YouTubeSharedSettings.expandLivestreamDvrDuration),
    )
    val DISABLE_ROLLING_NUMBER_ANIMATIONS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.videoDescription, YouTubeSettingsStrings.sectionRevancedPreferenceScreenVideoDescriptionTitle, PlayerVideoDescriptionSettings.disableRollingNumberAnimations),
    )
    val DESCRIPTION_COMPONENTS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.videoDescription, YouTubeSettingsStrings.sectionRevancedPreferenceScreenVideoDescriptionTitle, PlayerVideoDescriptionSettings.hideAiGeneratedVideoSummarySection, PlayerVideoDescriptionSettings.hideAskSection, PlayerVideoDescriptionSettings.hideAttributesSection, PlayerVideoDescriptionSettings.hideAutoGeneratedChapters, PlayerVideoDescriptionSettings.hideChaptersSection, PlayerVideoDescriptionSettings.hideCorrectionsSection, PlayerVideoDescriptionSettings.hideCourseProgressSection, PlayerVideoDescriptionSettings.hideExploreSection, PlayerVideoDescriptionSettings.hideExploreCourseSection, PlayerVideoDescriptionSettings.hideExplorePodcastSection, PlayerVideoDescriptionSettings.hideFeaturedChannelsSection, PlayerVideoDescriptionSettings.hideFeaturedLinksSection, PlayerVideoDescriptionSettings.hideFeaturedPlaylistsSection, PlayerVideoDescriptionSettings.hideFeaturedVideosSection, PlayerVideoDescriptionSettings.hideHashtagSection, PlayerVideoDescriptionSettings.hideHowThisWasMadeSection, PlayerVideoDescriptionSettings.hideHypePointsSection, PlayerVideoDescriptionSettings.hideInfoCardsSection, PlayerVideoDescriptionSettings.hideKeyConceptsSection, PlayerVideoDescriptionSettings.hideSearchInsideThisVideoSection, PlayerVideoDescriptionSettings.hideSubscribeButton, PlayerVideoDescriptionSettings.hideTranscriptSection, PlayerVideoDescriptionSettings.hideVideoDetailsSection),
    )
    val DESCRIPTION_INTERACTION: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.videoDescription, YouTubeSettingsStrings.sectionRevancedPreferenceCategoryExperimentalFlag, PlayerVideoDescriptionSettings.disableVideoDescriptionInteraction, PlayerVideoDescriptionSettings.expandVideoDescription),
    )
    val DISABLE_PLAYLIST_AUTOPLAY: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.player, YouTubeSettingsStrings.sectionRevancedPreferenceScreenPlayerTitle, PlayerSettings.disablePlaylistAutoplay),
    )
    val SHORTS_COMPONENTS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.shortsPlayer, YouTubeSettingsStrings.sectionRevancedPreferenceScreenShortsPlayerTitle, ShortsPlayerComponentsSettings.hideShortsAutoDubbedLabel, ShortsPlayerComponentsSettings.hideShortsChannelBar, ShortsPlayerComponentsSettings.hideShortsCommentsPanel, ShortsPlayerComponentsSettings.hideShortsPreviewComment, ShortsPlayerComponentsSettings.hideShortsInfoPanel, ShortsPlayerComponentsSettings.hideShortsJoinButton, ShortsPlayerComponentsSettings.hideShortsLensButton, ShortsPlayerComponentsSettings.hideShortsLiveHeader, ShortsPlayerComponentsSettings.hideShortsLivePreview, ShortsPlayerComponentsSettings.hideShortsPausedHeader, ShortsPlayerComponentsSettings.hideShortsPausedOverlayButtons, ShortsPlayerComponentsSettings.hideShortsShoppingButton, ShortsPlayerComponentsSettings.hideShortsSoundMetadataLabel, ShortsPlayerComponentsSettings.hideShortsStickers, ShortsPlayerComponentsSettings.hideShortsSubscribeButton, ShortsPlayerComponentsSettings.hideShortsTrendsButton, ShortsPlayerComponentsSettings.hideShortsVideoLinkLabel, ShortsPlayerComponentsSettings.hideShortsVideoTitle, ShortsPlayerComponentsSuggestedActionsSettings.hideShortsGreenScreenButton, ShortsPlayerComponentsSuggestedActionsSettings.hideShortsHashtagButton, ShortsPlayerComponentsSuggestedActionsSettings.hideShortsLocationButton, ShortsPlayerComponentsSuggestedActionsSettings.hideShortsNewPostsButton, ShortsPlayerComponentsSuggestedActionsSettings.hideShortsSaveMusicButton, ShortsPlayerComponentsSuggestedActionsSettings.hideShortsSearchSuggestionsButton, ShortsPlayerComponentsSuggestedActionsSettings.hideShortsShopButton, ShortsPlayerComponentsSuggestedActionsSettings.hideShortsBuySuperThanksButton, ShortsPlayerComponentsSuggestedActionsSettings.hideShortsTaggedProducts, ShortsPlayerComponentsSuggestedActionsSettings.hideShortsUseThisTemplateButton, ShortsPlayerComponentsSuggestedActionsSettings.hideShortsUseThisSoundButton, ShortsPlayerComponentsActionButtonsSettings.hideShortsLikeButton, ShortsPlayerComponentsActionButtonsSettings.hideShortsCommentsButton, ShortsPlayerComponentsActionButtonsSettings.hideShortsSaveButton, ShortsPlayerComponentsActionButtonsSettings.hideShortsShareButton, ShortsPlayerComponentsActionButtonsSettings.hideShortsRemixButton, ShortsPlayerComponentsActionButtonsSettings.hideShortsSoundButton, ShortsPlayerComponentsAnimationFeedbackSettings.disableShortsLikeButtonFountainAnimation, ShortsPlayerComponentsAnimationFeedbackSettings.animationType, ShortsExperimentalFlagsSettings.hideShortsNavigationBar, ShortsExperimentalFlagsSettings.shortsNavigationBarHeightPercentage, ShortsExperimentalFlagsSettings.replaceChannelHandle),
        section(YouTubeSettingsPages.shorts, YouTubeSettingsStrings.sectionRevancedChangeStartPageEntryShorts, ShortsSettings.hideShortsFloatingButton, ShortsSettings.hideShortsShelf, ShortsSettings.hideShortsShelfChannel, ShortsSettings.hideShortsShelfHomeRelatedVideos, ShortsSettings.hideShortsShelfSubscriptions, ShortsSettings.hideShortsShelfVideoDescription, ShortsSettings.hideShortsShelfSearch, ShortsSettings.hideShortsShelfHistory, ShortsSettings.shortsAutoplay, ShortsSettings.shortsAutoplayBackground, ShortsSettings.shortsPlayerType),
    )
    val SHORTS_PLAY_PAUSE_BUTTON_BACKGROUND: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.shortsPlayer, YouTubeSettingsStrings.sectionRevancedPreferenceScreenShortsPlayerTitle, ShortsPlayerComponentsAnimationFeedbackSettings.hideShortsPlayPauseButtonBackground),
    )
    val SHORTS_CUSTOM_ACTIONS_FLYOUT_MENU: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.shortsPlayer, YouTubeSettingsStrings.sectionRevancedPreferenceScreenShortsPlayerTitle, PlaylistsSettings.enableShortsCustomActionsFlyoutMenu),
    )
    val SHORTS_CUSTOM_ACTIONS_TOOLBAR: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.shortsPlayer, YouTubeSettingsStrings.sectionRevancedPreferenceScreenShortsPlayerTitle, PlaylistsSettings.enableShortsCustomActionsToolbar),
    )
    val SHORTS_CUSTOM_ACTIONS_SHARED: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.shortsPlayer, YouTubeSettingsStrings.sectionRevancedPreferenceScreenShortsPlayerTitle, ShortsPlayerComponentsCustomActionsSettings.shortsCustomActionsCopyVideoUrl, ShortsPlayerComponentsCustomActionsSettings.shortsCustomActionsCopyVideoUrlTimestamp, ShortsPlayerComponentsCustomActionsSettings.shortsCustomActionsExternalDownloader, GeneralOverrideButtonsSettings.externalDownloaderPackageNameVideoDialog, ShortsPlayerComponentsCustomActionsSettings.shortsCustomActionsOpenVideo, ShortsPlayerComponentsCustomActionsSettings.shortsCustomActionsSpeedDialog, PlaylistsSettings.shortsCustomActionsSpeedDialogType, ShortsPlayerComponentsCustomActionsSettings.shortsCustomActionsRepeatState, ShortsPlayerComponentsCustomActionsSettings.shortsCustomActionsAbout),
    )
    val SHORTS_TIME_STAMP: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.shortsPlayer, YouTubeSettingsStrings.sectionRevancedPreferenceScreenShortsPlayerTitle, ShortsExperimentalFlagsSettings.enableShortsTimeStamp, ShortsExperimentalFlagsSettings.enableShortsClearMode),
    )
    val SHORTS_HIDE_TOOLBAR: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.shortsPlayer, YouTubeSettingsStrings.sectionRevancedPreferenceScreenShortsPlayerTitle, ShortsExperimentalFlagsSettings.hideShortsToolbar),
    )
    val RESTORE_SHORTS_OLD_PLAYER_LAYOUT: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.shortsPlayer, YouTubeSettingsStrings.sectionRevancedPreferenceScreenShortsPlayerTitle, ShortsExperimentalFlagsSettings.restoreShortsOldPlayerLayout),
    )
    val DISABLE_SHORTS_BACKGROUND_PLAYBACK: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.shorts, YouTubeSettingsStrings.sectionRevancedChangeStartPageEntryShorts, ShortsSettings.disableShortsBackgroundPlayback),
    )
    val DISABLE_RESUMING_SHORTS_PLAYER: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.shorts, YouTubeSettingsStrings.sectionRevancedChangeStartPageEntryShorts, ShortsSettings.disableResumingShortsPlayer),
    )
    val SCREEN_SWIPE_CONTROLS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.swipeControls, YouTubeSettingsStrings.sectionRevancedPreferenceScreenSwipeControlsTitle, SwipeControlsSettings.swipeVerticalZonePreview, SwipeControlsSettings.swipeLeftZone, SwipeControlsSettings.swipeRightZone, SwipeControlsSettings.swipeVerticalZone, SwipeControlsSettings.swipeHorizontalZonePreview, SwipeControlsSettings.swipeTopZone, SwipeControlsSettings.swipeBottomZone, SwipeControlsSettings.swipeHorizontalZone, SwipeControlsSettings.swipeOverlayStyle, SwipeControlsSettings.swipeOverlayBrightnessColor, SwipeControlsSettings.swipeBrightnessDistance, SwipeControlsSettings.swipeLowestValueEnableAutoBrightness, SwipeControlsSettings.swipeSaveAndRestoreBrightness, SwipeControlsSettings.swipeOverlayVolumeColor, SwipeControlsSettings.swipeVolumeDistance, SwipeControlsSettings.swipeVolumesSensitivity, SwipeControlsSettings.swipeOverlaySpeedColor, SwipeControlsSettings.swipeSpeedDistance, SwipeControlsSettings.swipeOverlaySeekColor, SwipeControlsSettings.swipeSeekDistance, SwipeControlsSettings.swipeDelay, SwipeControlsSettings.swipePressToEngage, SwipeControlsSettings.swipeHapticFeedback, SwipeControlsSettings.swipeLockMode, SwipeControlsSettings.swipeOverlayOpacity, SwipeControlsSettings.swipeMagnitudeThreshold, SwipeControlsSettings.swipeOverlayTimeout, SwipeControlsSettings.swipeOverlayTextSize, SwipeControlsSettings.disableFullscreenZoomGesture, SwipeControlsSettings.fixSwipeTapAndHoldSpeed),
    )
    val PLAYER_FULLSCREEN_SWIPE_GESTURES: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.swipeControls, YouTubeSettingsStrings.sectionRevancedPreferenceScreenSwipeControlsTitle, SwipeControlsSettings.disableSwipeToEnterFullscreenModeInThePlayer, SwipeControlsSettings.disableSwipeToExitFullscreenMode),
    )
    val VOLUME_BOOST: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.swipeControls, YouTubeSettingsStrings.sectionRevancedPreferenceScreenSwipeControlsTitle, SwipeControlsSettings.volumeBoost),
    )
    val DISABLE_HDR_BRIGHTNESS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.swipeControls, YouTubeSettingsStrings.sectionRevancedPreferenceScreenSwipeControlsTitle, SwipeControlsSettings.disableHdrAutoBrightness),
    )
    val DISABLE_SWIPE_TO_ENTER_FULLSCREEN_MODE_BELOW_THE_PLAYER: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.swipeControls, YouTubeSettingsStrings.sectionRevancedPreferenceScreenSwipeControlsTitle, SwipeControlsSettings.disableSwipeToEnterFullscreenModeBelowThePlayer),
    )
    val ENABLE_SWIPE_TO_SWITCH_VIDEO: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.swipeControls, YouTubeSettingsStrings.sectionRevancedPreferenceScreenSwipeControlsTitle, SwipeControlsSettings.enableSwipeToSwitchVideo),
    )
    val SCREEN_VIDEO: Array<SettingsContribution> = arrayOf(
        section(YouTubeSettingsPages.video, YouTubeSettingsStrings.sectionRevancedPreferenceScreenVideoTitle, VideoQualitySettings.defaultVideoQualityWifi, VideoQualitySettings.defaultVideoQualityMobile, VideoQualitySettings.rememberVideoQualityLastSelected, VideoQualitySettings.advancedVideoQualityMenu, VideoQualitySettings.advancedVideoQualityMenuType, VideoQualitySettings.rememberVideoQualityLastSelectedToast, VideoQualitySettings.spoofDeviceDimensions, LiveChatTranslationSettings.videoQualityPrioritize, VideoQualitySettings.defaultVideoQualityWifiShorts, VideoQualitySettings.defaultVideoQualityMobileShorts, VideoQualitySettings.rememberVideoQualityShortsLastSelected, VideoQualitySettings.rememberVideoQualityShortsLastSelectedToast, VideoPlaybackSpeedSettings.defaultPlaybackSpeedDialog, VideoPlaybackSpeedSettings.enableCustomPlaybackSpeed, VideoPlaybackSpeedSettings.customPlaybackSpeeds, VideoPlaybackSpeedSettings.customPlaybackSpeedMenuType, VideoPlaybackSpeedSettings.rememberPlaybackSpeedLastSelected, VideoPlaybackSpeedSettings.rememberPlaybackSpeedLastSelectedToast, VideoPlaybackSpeedSettings.defaultPlaybackAudioPitchDialog, VideoPlaybackSpeedSettings.enablePlaybackAudioPitch, VideoPlaybackSpeedSettings.customPlaybackAudioPitches, VideoPlaybackSpeedSettings.playbackAudioTimeStretching, VideoPlaybackSpeedSettings.defaultPlaybackSpeedShortsDialog, VideoPlaybackSpeedSettings.rememberPlaybackSpeedShortsLastSelected, VideoPlaybackSpeedSettings.rememberPlaybackSpeedShortsLastSelectedToast, VideoQualitySettings.disableDefaultPlaybackSpeedMusic, VideoQualitySettings.disableDefaultPlaybackSpeedMusicType, VideoCodecSettings.videoCodec, BaseAppSettings.disableDrcAudio, VideoCodecSettings.disableHdrVideo, VideoCodecSettings.forceHdrVideo, VideoCodecSettings.disableVp9Codec, BaseAppSettings.enableOpusCodec),
        stored(VideoPlaybackSpeedSettings.defaultPlaybackSpeed, VideoPlaybackSpeedSettings.defaultPlaybackSpeedShorts, VideoPlaybackSpeedSettings.defaultPlaybackAudioPitch),
    )
    val REMEMBER_LIVESTREAM_POSITION: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.video, YouTubeSettingsStrings.sectionRevancedPreferenceScreenVideoTitle, VideoQualitySettings.rememberLivestreamPosition),
    )
    val PLAYBACK_BUFFER: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.video, YouTubeSettingsStrings.sectionRevancedPreferenceScreenVideoTitle, LiveChatTranslationSettings.playbackBufferSize),
    )
    val SKIP_SILENCE: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.video, YouTubeSettingsStrings.sectionRevancedPreferenceScreenVideoTitle, YouTubeSharedSettings.skipSilence, YouTubeSharedSettings.skipSilenceMinimumPause),
    )
    val SCREEN_RETURN_YOUTUBE_DISLIKE: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.ryd, YouTubeSettingsStrings.sectionRevancedPreferenceScreenRydTitle, ReturnYouTubeDislikeSettings.rydEnabled, ReturnYouTubeDislikeSettings.rydDislikePercentage, ReturnYouTubeDislikeSettings.rydCompactLayout, ReturnYouTubeDislikeSettings.rydEstimatedLike, ReturnYouTubeDislikeSettings.rydToastOnConnectionError),
        section(YouTubeSettingsPages.ryd, YouTubeSettingsStrings.sectionAboutTitle, ReturnYouTubeDislikeSettings.rydAttribution),
    )
    val SCREEN_RETURN_YOUTUBE_USERNAME: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.returnYoutubeUsername, YouTubeSettingsStrings.sectionRevancedPreferenceScreenReturnYoutubeUsernameTitle, BaseAppSettings.returnYoutubeUsernameEnabled, BaseAppSettings.returnYoutubeUsernameDisplayFormat, BaseAppSettings.returnYoutubeUsernameYoutubeDataApiV3DeveloperKey, BaseAppSettings.returnYoutubeUsernameYoutubeDataApiV3About),
    )
    val SCREEN_SPONSOR_BLOCK: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.sb, SbSettings.sbEnabled, SbSettings.sbOfflineSegments),
        section(YouTubeSettingsPages.sb, YouTubeSettingsStrings.sectionSbAppearanceTitle, SbSettings.sbVotingButton, SbSettings.sbCompactSkipButton, SbSettings.sbAutoHideSkipButton, SbSettings.sbAutoHideSkipButtonDuration, SbSettings.sbToastOnSkip, SbSettings.sbToastOnSkipDuration, SbSettings.sbVideoLengthWithoutSegments, SbSettings.sbSquareLayout),
        section(YouTubeSettingsPages.sb, YouTubeSettingsStrings.sectionSbDiffSegmentsTitle, SbSettings.sbCategorySponsorColor, SbSettings.sbCategorySelfPromoColor, SbSettings.sbCategoryInteractionColor, SbSettings.sbCategoryHighlightColor, SbSettings.sbCategoryIntroColor, SbSettings.sbCategoryOutroColor, SbSettings.sbCategoryPreviewColor, SbSettings.sbCategoryHookColor, SbSettings.sbCategoryFillerColor, SbSettings.sbCategoryMusicOfftopicColor),
        section(YouTubeSettingsPages.sb, YouTubeSettingsStrings.sectionSbCreateSegmentTitle, SbSettings.sbCreateNewSegment, SbSettings.sbCreateNewSegmentStep, SbSettings.sbGuidelines),
        section(YouTubeSettingsPages.sb, YouTubeSettingsStrings.sectionSbGeneralTitle, SbSettings.sbToastOnConnectionError, SbSettings.sbTrackSkipCount, SbSettings.sbSegmentMinDuration, SbSettings.sbPrivateUserId, SbSettings.sbApiUrl, SbSettings.sbImportExport),
        section(YouTubeSettingsPages.sb, YouTubeSettingsStrings.sectionStatsTitle, SbSettings.sbStats),
        section(YouTubeSettingsPages.sb, YouTubeSettingsStrings.sectionAboutTitle, SbSettings.sbAboutApi),
    )
    val SCREEN_GEMINI: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.gemini, YouTubeSettingsStrings.sectionRevancedPreferenceScreenGeminiTitle, GeminiSettings.overlayButtonGemini, GeminiSettings.shortsCustomActionsGemini, GeminiSettings.geminiSettingsSearch, GeminiSettings.geminiApiKey, GeminiSettings.geminiModels, GeminiSettings.geminiTranscribeSubtitlesFontSize, GeminiSettings.geminiGoogleSearch, GeminiSettings.geminiHighlightWords, GeminiSettings.yandexTranscribeSubtitles, GeminiSettings.yandexTranscribeSubtitlesLanguage, GeminiSettings.overlayButtonGeminiAbout),
    )
    val SCREEN_VOICE_OVER_TRANSLATION: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.votGoogle, YouTubeSettingsStrings.sectionRevancedVotGoogleTitle, VoiceOverTranslationGoogleSettings.googleVotEnabled, VoiceOverTranslationGoogleSettings.googleVotPauseWhilePreparing, VoiceOverTranslationGoogleSettings.googleVotAutoTranslate, VoiceOverTranslationGoogleSettings.googleVotCaptionLanguage, VoiceOverTranslationGoogleSettings.googleVotMaxSpeechRate, VoiceOverTranslationGoogleSettings.googleVotTranslationService, VoiceOverTranslationGoogleSettings.votOpenrouterInfo, VoiceOverTranslationGoogleSettings.googleVotOpenrouterApiKey, VoiceOverTranslationGoogleSettings.googleVotOpenrouterModel, VoiceOverTranslationGoogleSettings.googleVotOpenrouterModelDialog, VoiceOverTranslationGoogleSettings.votMymemoryInfo, VoiceOverTranslationGoogleSettings.googleVotMymemoryEmail),
        section(YouTubeSettingsPages.votYandex, YouTubeSettingsStrings.sectionRevancedVotYandexTitle, VoiceOverTranslationYandexSettings.votEnabled, ShortsPlayerComponentsCustomActionsSettings.shortsCustomActionsVoiceOverTranslation, VoiceOverTranslationYandexSettings.votSourceLanguage, VoiceOverTranslationYandexSettings.votTargetLanguage, VoiceOverTranslationYandexSettings.votPauseVideoWhilePreparingTranslation, VoiceOverTranslationYandexSettings.votAutoTranslate, VoiceOverTranslationYandexSettings.votTranslationVolume, VoiceOverTranslationYandexSettings.votOriginalAudioVolume, VoiceOverTranslationYandexSettings.votProxyUrl, VoiceOverTranslationYandexSettings.votProxyUrlFetch, VoiceOverTranslationYandexSettings.votUseLiveVoices, VoiceOverTranslationYandexSettings.votAudioProxyEnabled, VoiceOverTranslationYandexSettings.votOauthSignIn, VoiceOverTranslationYandexSettings.votOauthToken, VoiceOverTranslationYandexSettings.votAbout, VoiceOverTranslationYandexSettings.votCredits),
    )
    val POTOKEN_PROVIDER: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.misc, YouTubeSettingsStrings.sectionRevancedPreferenceScreenMiscTitle, YouTubeSharedSettings.potokenProvider),
    )
    val SPOOF_VIDEO_STREAMS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.spoofVideoStreamsScreen, YouTubeSettingsStrings.sectionRevancedSpoofVideoStreamsScreenTitle, YouTubeSharedSettings.spoofVideoStreams, LiveChatTranslationSettings.spoofVideoStreamsClientType.listing("ANDROID_CREATOR", "ANDROID_VR_SABR", "ANDROID_VR_DASH", "ANDROID_VR_EXPERIMENTAL", "MWEB", "TV_SABR", "TV_SIMPLY", "VISIONOS_1_02", "VISIONOS_1_06"), YouTubeSharedSettings.spoofVideoStreamsStatsForNerds, YouTubeSharedSettings.spoofVideoStreamsSignInMwebAbout, YouTubeSharedSettings.spoofVideoStreamsSignInAndroidVrAbout, CaptionsSettings.spoofVideoStreamsAv1, YouTubeSharedSettings.spoofVideoStreamsPlayerJsVariant, LiveChatTranslationSettings.spoofVideoStreamsAbout),
    )
    val DEBUGGING: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.debugging, YouTubeSettingsStrings.sectionRevancedPreferenceScreenDebuggingTitle, BaseAppSettings.debug, BaseAppSettings.debugProtobuffer, BaseAppSettings.debugSpannable, BaseAppSettings.debugToastOnError, MiscellaneousSettings.debugExportLogsToClipboard, MiscellaneousSettings.debugExportLogsToFile, MiscellaneousSettings.debugLogsClearBuffer, MiscellaneousSettings.webview, LiveChatTranslationSettings.debugSavePushNotifications, MiscellaneousSettings.debugSavedPushNotifications),
    )
    val WATCH_NEXT_PROCESSING_DELAY: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.debugging, YouTubeSettingsStrings.sectionRevancedPreferenceScreenDebuggingTitle, MiscellaneousSettings.enableWatchNextProcessingDelay, MiscellaneousSettings.watchNextProcessingDelay),
    )
    val WATCH_HISTORY: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.watchHistory, YouTubeSettingsStrings.sectionRevancedPreferenceScreenWatchHistoryTitle, MiscellaneousSettings.watchHistoryManagement, BaseAppSettings.watchHistoryType, MiscellaneousSettings.watchHistoryAbout),
    )
    val APP_REFRESH_RATE: Array<SettingsContribution> = arrayOf(
        section(YouTubeSettingsPages.misc, YouTubeSettingsStrings.sectionRevancedPreferenceScreenMiscTitle, YouTubeSharedSettings.appRefreshRateDialog, YouTubeSharedSettings.appRefreshRateType),
        stored(YouTubeSharedSettings.appRefreshRate),
    )
    val AUTO_PAUSE_ON_SCREEN_LOCK: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.misc, YouTubeSettingsStrings.sectionRevancedPreferenceScreenMiscTitle, MiscellaneousSettings.autoPauseOnLock),
    )
    val BYPASS_URL_REDIRECTS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.misc, YouTubeSettingsStrings.sectionRevancedPreferenceScreenMiscTitle, MiscellaneousSettings.bypassUrlRedirects),
    )
    val DISABLE_QUIC_PROTOCOL: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.misc, YouTubeSettingsStrings.sectionRevancedPreferenceScreenMiscTitle, BaseAppSettings.disableQuicProtocol),
    )
    val DISABLE_SCROLLING_SPEED_LIMIT: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.misc, YouTubeSettingsStrings.sectionRevancedPreferenceScreenMiscTitle, MiscellaneousSettings.disableScrollingSpeed),
    )
    val OPEN_LINKS_EXTERNALLY: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.misc, YouTubeSettingsStrings.sectionRevancedPreferenceScreenMiscTitle, MiscellaneousSettings.openLinksExternally),
    )
    val SANITIZE_SHARING_LINKS: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.misc, YouTubeSettingsStrings.sectionRevancedPreferenceScreenMiscTitle, YouTubeSharedSettings.sanitizeSharingLinks, YouTubeSharedSettings.replaceLinksWithShortener),
    )
    val CHANGE_SHARE_SHEET: Array<SettingsSection> = arrayOf(
        section(YouTubeSettingsPages.misc, YouTubeSettingsStrings.sectionRevancedPreferenceScreenMiscTitle, MiscellaneousExperimentalFlagsSettings.changeShareSheet),
    )

    val byMarker: Map<String, Array<out SettingsContribution>> = mapOf(
        "SETTINGS: CUSTOM_BRANDING" to CUSTOM_BRANDING,
        "SETTINGS: RUNTIME_THEME" to RUNTIME_THEME,
        "SETTINGS: THEME_COLOR_CHANGE_FOREGROUND" to THEME_COLOR_CHANGE_FOREGROUND,
        "SETTINGS: SPLASH_SCREEN_ANIMATION_STYLE" to SPLASH_SCREEN_ANIMATION_STYLE,
        "SETTINGS: DISABLE_SYSTEM_SPLASH" to DISABLE_SYSTEM_SPLASH,
        "SETTINGS: CUSTOM_DPI" to CUSTOM_DPI,
        "SETTINGS: HIDE_LAYOUT_COMPONENTS" to HIDE_LAYOUT_COMPONENTS,
        "SETTINGS: HOOK_DOWNLOAD_ACTIONS" to HOOK_DOWNLOAD_ACTIONS,
        "SETTINGS: SHOW_OFFLINE_LIBRARY_BUTTON" to SHOW_OFFLINE_LIBRARY_BUTTON,
        "SETTINGS: OVERRIDE_PLAY_NEXT_IN_QUEUE" to OVERRIDE_PLAY_NEXT_IN_QUEUE,
        "SETTINGS: OVERRIDE_YOUTUBE_MUSIC_BUTTONS" to OVERRIDE_YOUTUBE_MUSIC_BUTTONS,
        "SETTINGS: HIDE_NAVIGATION_COMPONENTS" to HIDE_NAVIGATION_COMPONENTS,
        "SETTINGS: REORDER_NAVIGATION_BAR" to REORDER_NAVIGATION_BAR,
        "SETTINGS: NAVIGATION_BAR_GLASS" to NAVIGATION_BAR_GLASS,
        "SETTINGS: ANIMATED_NAVIGATION_BAR" to ANIMATED_NAVIGATION_BAR,
        "SETTINGS: DISABLE_TOOLBAR_NAVIGATION_TABS" to DISABLE_TOOLBAR_NAVIGATION_TABS,
        "SETTINGS: DISABLE_AUTO_HIDE_NAVIGATION_BAR" to DISABLE_AUTO_HIDE_NAVIGATION_BAR,
        "SETTINGS: NAVIGATION_BAR_STYLE" to NAVIGATION_BAR_STYLE,
        "SETTINGS: HIDE_STATUS_BAR" to HIDE_STATUS_BAR,
        "SETTINGS: STATUS_BAR_TRANSLUCENCY" to STATUS_BAR_TRANSLUCENCY,
        "SETTINGS: RESTORE_OLD_SETTINGS_MENUS" to RESTORE_OLD_SETTINGS_MENUS,
        "SETTINGS: HIDE_SETTINGS_MENU_FILTER" to HIDE_SETTINGS_MENU_FILTER,
        "SETTINGS: SNACK_BAR_COMPONENTS" to SNACK_BAR_COMPONENTS,
        "SETTINGS: TOOLBAR_COMPONENTS" to TOOLBAR_COMPONENTS,
        "SETTINGS: ENABLE_WIDE_SEARCH_BAR" to ENABLE_WIDE_SEARCH_BAR,
        "SETTINGS: HIDE_IMAGE_SEARCH_BUTTON" to HIDE_IMAGE_SEARCH_BUTTON,
        "SETTINGS: SHOW_TOOLBAR_SETTINGS_BUTTON" to SHOW_TOOLBAR_SETTINGS_BUTTON,
        "SETTINGS: HIDE_YOU_MAY_LIKE_SECTION" to HIDE_YOU_MAY_LIKE_SECTION,
        "SETTINGS: CHANGE_START_PAGE" to CHANGE_START_PAGE,
        "SETTINGS: FORCE_ORIGINAL_AUDIO" to FORCE_ORIGINAL_AUDIO,
        "SETTINGS: PREFERRED_CAPTION_LANGUAGE" to PREFERRED_CAPTION_LANGUAGE,
        "SETTINGS: AUTO_CAPTIONS_STYLE" to AUTO_CAPTIONS_STYLE,
        "SETTINGS: DISABLE_AUTO_CAPTIONS" to DISABLE_AUTO_CAPTIONS,
        "SETTINGS: AUTO_TRANSLATE_ADDITIONAL_LANGUAGES" to AUTO_TRANSLATE_ADDITIONAL_LANGUAGES,
        "SETTINGS: DISABLE_SIGN_IN_TO_TV_POPUP" to DISABLE_SIGN_IN_TO_TV_POPUP,
        "SETTINGS: ENABLE_GRADIENT_LOADING_SCREEN" to ENABLE_GRADIENT_LOADING_SCREEN,
        "SETTINGS: REMOVE_VIEWER_DISCRETION_DIALOG" to REMOVE_VIEWER_DISCRETION_DIALOG,
        "SETTINGS: SET_TRANSCRIPT_COOKIES" to SET_TRANSCRIPT_COOKIES,
        "SETTINGS: SEARCH_COMMENTS" to SEARCH_COMMENTS,
        "SETTINGS: COPY_TEXT" to COPY_TEXT,
        "SETTINGS: FIX_TRANSCRIPT" to FIX_TRANSCRIPT,
        "SETTINGS: UNLOCK_QUEUE" to UNLOCK_QUEUE,
        "SETTINGS: DISABLE_BOLD_ICONS" to DISABLE_BOLD_ICONS,
        "SETTINGS: DISABLE_LAYOUT_UPDATES" to DISABLE_LAYOUT_UPDATES,
        "SETTINGS: FIX_HYPE_BUTTON_ICON" to FIX_HYPE_BUTTON_ICON,
        "SETTINGS: CHANGE_FORM_FACTOR" to CHANGE_FORM_FACTOR,
        "SETTINGS: SPOOF_APP_VERSION" to SPOOF_APP_VERSION,
        "PREFERENCE_SCREEN: ADS" to SCREEN_ADS,
        "SETTINGS: DEARROW" to DEARROW,
        "SETTINGS: BYPASS_IMAGE_REGION_RESTRICTIONS" to BYPASS_IMAGE_REGION_RESTRICTIONS,
        "SETTINGS: HIDE_FEED_COMPONENTS" to HIDE_FEED_COMPONENTS,
        "SETTINGS: HIDE_FEED_FLYOUT_MENU" to HIDE_FEED_FLYOUT_MENU,
        "SETTINGS: PLAYBACK_IN_FEEDS" to PLAYBACK_IN_FEEDS,
        "SETTINGS: UNGROUP_NOTIFICATIONS" to UNGROUP_NOTIFICATIONS,
        "SETTINGS: DISABLE_AUTO_FEED_REFRESH" to DISABLE_AUTO_FEED_REFRESH,
        "SETTINGS: HIDE_EXPANDABLE_CARD" to HIDE_EXPANDABLE_CARD,
        "SETTINGS: LEGACY_HIDE_EXPANDABLE_CARD" to LEGACY_HIDE_EXPANDABLE_CARD,
        "SETTINGS: OPEN_CHANNEL_OF_LIVE_AVATAR" to OPEN_CHANNEL_OF_LIVE_AVATAR,
        "SETTINGS: RESTORE_ORIGINAL_TITLES" to RESTORE_ORIGINAL_TITLES,
        "SETTINGS: FEED_VIDEO_ACTIONS" to FEED_VIDEO_ACTIONS,
        "SETTINGS: PLAYLIST_IMPROVEMENTS" to PLAYLIST_IMPROVEMENTS,
        "SETTINGS: PLAYLIST_LONG_PRESS_DRAG" to PLAYLIST_LONG_PRESS_DRAG,
        "SETTINGS: HIDE_PLAYER_BUTTONS" to HIDE_PLAYER_BUTTONS,
        "SETTINGS: PICTURE_IN_PICTURE_OVERLAY_BUTTON" to PICTURE_IN_PICTURE_OVERLAY_BUTTON,
        "SETTINGS: RELOAD_VIDEO" to RELOAD_VIDEO,
        "SETTINGS: SAVE_TO_WATCH_LATER" to SAVE_TO_WATCH_LATER,
        "SETTINGS: RESTORE_OLD_PLAYER_BUTTONS" to RESTORE_OLD_PLAYER_BUTTONS,
        "SETTINGS: OVERLAY_BUTTONS" to OVERLAY_BUTTONS,
        "SETTINGS: FULLSCREEN_VIDEO_SCALE" to FULLSCREEN_VIDEO_SCALE,
        "SETTINGS: VIDEO_ACTION_BAR_LAYOUT" to VIDEO_ACTION_BAR_LAYOUT,
        "SETTINGS: HIDE_ACTION_BUTTONS" to HIDE_ACTION_BUTTONS,
        "SETTINGS: AMBIENT_MODE_CONTROLS" to AMBIENT_MODE_CONTROLS,
        "SETTINGS: BILINGUAL_CAPTIONS" to BILINGUAL_CAPTIONS,
        "SETTINGS: PLAYER_COMPONENTS" to PLAYER_COMPONENTS,
        "SETTINGS: HIDE_COMMENTS_COMPONENTS" to HIDE_COMMENTS_COMPONENTS,
        "SETTINGS: PICTURE_IN_PICTURE_FLYOUT_BUTTON" to PICTURE_IN_PICTURE_FLYOUT_BUTTON,
        "SETTINGS: CHANGE_PLAYER_FLYOUT_MENU_TOGGLE" to CHANGE_PLAYER_FLYOUT_MENU_TOGGLE,
        "SETTINGS: HIDE_PLAYER_FLYOUT_MENU" to HIDE_PLAYER_FLYOUT_MENU,
        "SETTINGS: HIDE_SLEEP_TIMER_MENU" to HIDE_SLEEP_TIMER_MENU,
        "SETTINGS: FULLSCREEN_COMPONENTS" to FULLSCREEN_COMPONENTS,
        "SETTINGS: KEEP_LANDSCAPE_MODE" to KEEP_LANDSCAPE_MODE,
        "SETTINGS: DISABLE_HAPTIC_FEEDBACK" to DISABLE_HAPTIC_FEEDBACK,
        "SETTINGS: TRANSLATE_LIVE_CHAT" to TRANSLATE_LIVE_CHAT,
        "SETTINGS: MINIPLAYER_TYPE_19_14" to MINIPLAYER_TYPE_19_14,
        "SETTINGS: MINIPLAYER_TYPE_19_16" to MINIPLAYER_TYPE_19_16,
        "SETTINGS: MINIPLAYER_TYPE_19_43" to MINIPLAYER_TYPE_19_43,
        "SETTINGS: MINIPLAYER_TYPE_20_03" to MINIPLAYER_TYPE_20_03,
        "SETTINGS: MINIPLAYER_TYPE_20_37" to MINIPLAYER_TYPE_20_37,
        "SETTINGS: MINIPLAYER_TYPE_21_29" to MINIPLAYER_TYPE_21_29,
        "SETTINGS: MINIPLAYER_DOUBLE_TAP_ACTION" to MINIPLAYER_DOUBLE_TAP_ACTION,
        "SETTINGS: MINIPLAYER_DRAG_AND_DROP" to MINIPLAYER_DRAG_AND_DROP,
        "SETTINGS: MINIPLAYER_HORIZONTAL_DRAG" to MINIPLAYER_HORIZONTAL_DRAG,
        "SETTINGS: MINIPLAYER_DISABLE_HORIZONTAL_DRAG_PLAYBACK" to MINIPLAYER_DISABLE_HORIZONTAL_DRAG_PLAYBACK,
        "SETTINGS: MINIPLAYER_DISABLE_HORIZONTAL_REPOSITION" to MINIPLAYER_DISABLE_HORIZONTAL_REPOSITION,
        "SETTINGS: MINIPLAYER_ROUNDED_CORNERS" to MINIPLAYER_ROUNDED_CORNERS,
        "SETTINGS: MINIPLAYER_OVERLAY_BUTTONS_19_25" to MINIPLAYER_OVERLAY_BUTTONS_19_25,
        "SETTINGS: MINIPLAYER_OVERLAY_BUTTONS_19_26" to MINIPLAYER_OVERLAY_BUTTONS_19_26,
        "SETTINGS: MINIPLAYER_REWIND_FORWARD" to MINIPLAYER_REWIND_FORWARD,
        "SETTINGS: MINIPLAYER_TYPE_MODERN" to MINIPLAYER_TYPE_MODERN,
        "SETTINGS: MINIPLAYER_HIDE_TITLE" to MINIPLAYER_HIDE_TITLE,
        "SETTINGS: MINIPLAYER_WIDTH_DIP" to MINIPLAYER_WIDTH_DIP,
        "SETTINGS: SEEKBAR_COMPONENTS" to SEEKBAR_COMPONENTS,
        "SETTINGS: CUSTOM_SEEKBAR_COLOR_ACCENT" to CUSTOM_SEEKBAR_COLOR_ACCENT,
        "SETTINGS: LIVESTREAM_DVR" to LIVESTREAM_DVR,
        "SETTINGS: DISABLE_ROLLING_NUMBER_ANIMATIONS" to DISABLE_ROLLING_NUMBER_ANIMATIONS,
        "SETTINGS: DESCRIPTION_COMPONENTS" to DESCRIPTION_COMPONENTS,
        "SETTINGS: DESCRIPTION_INTERACTION" to DESCRIPTION_INTERACTION,
        "SETTINGS: DISABLE_PLAYLIST_AUTOPLAY" to DISABLE_PLAYLIST_AUTOPLAY,
        "SETTINGS: SHORTS_COMPONENTS" to SHORTS_COMPONENTS,
        "SETTINGS: SHORTS_PLAY_PAUSE_BUTTON_BACKGROUND" to SHORTS_PLAY_PAUSE_BUTTON_BACKGROUND,
        "SETTINGS: SHORTS_CUSTOM_ACTIONS_FLYOUT_MENU" to SHORTS_CUSTOM_ACTIONS_FLYOUT_MENU,
        "SETTINGS: SHORTS_CUSTOM_ACTIONS_TOOLBAR" to SHORTS_CUSTOM_ACTIONS_TOOLBAR,
        "SETTINGS: SHORTS_CUSTOM_ACTIONS_SHARED" to SHORTS_CUSTOM_ACTIONS_SHARED,
        "SETTINGS: SHORTS_TIME_STAMP" to SHORTS_TIME_STAMP,
        "SETTINGS: SHORTS_HIDE_TOOLBAR" to SHORTS_HIDE_TOOLBAR,
        "SETTINGS: RESTORE_SHORTS_OLD_PLAYER_LAYOUT" to RESTORE_SHORTS_OLD_PLAYER_LAYOUT,
        "SETTINGS: DISABLE_SHORTS_BACKGROUND_PLAYBACK" to DISABLE_SHORTS_BACKGROUND_PLAYBACK,
        "SETTINGS: DISABLE_RESUMING_SHORTS_PLAYER" to DISABLE_RESUMING_SHORTS_PLAYER,
        "PREFERENCE_SCREEN: SWIPE_CONTROLS" to SCREEN_SWIPE_CONTROLS,
        "SETTINGS: PLAYER_FULLSCREEN_SWIPE_GESTURES" to PLAYER_FULLSCREEN_SWIPE_GESTURES,
        "SETTINGS: VOLUME_BOOST" to VOLUME_BOOST,
        "SETTINGS: DISABLE_HDR_BRIGHTNESS" to DISABLE_HDR_BRIGHTNESS,
        "SETTINGS: DISABLE_SWIPE_TO_ENTER_FULLSCREEN_MODE_BELOW_THE_PLAYER" to DISABLE_SWIPE_TO_ENTER_FULLSCREEN_MODE_BELOW_THE_PLAYER,
        "SETTINGS: ENABLE_SWIPE_TO_SWITCH_VIDEO" to ENABLE_SWIPE_TO_SWITCH_VIDEO,
        "PREFERENCE_SCREEN: VIDEO" to SCREEN_VIDEO,
        "SETTINGS: REMEMBER_LIVESTREAM_POSITION" to REMEMBER_LIVESTREAM_POSITION,
        "SETTINGS: PLAYBACK_BUFFER" to PLAYBACK_BUFFER,
        "SETTINGS: SKIP_SILENCE" to SKIP_SILENCE,
        "PREFERENCE_SCREEN: RETURN_YOUTUBE_DISLIKE" to SCREEN_RETURN_YOUTUBE_DISLIKE,
        "PREFERENCE_SCREEN: RETURN_YOUTUBE_USERNAME" to SCREEN_RETURN_YOUTUBE_USERNAME,
        "PREFERENCE_SCREEN: SPONSOR_BLOCK" to SCREEN_SPONSOR_BLOCK,
        "PREFERENCE_SCREEN: GEMINI" to SCREEN_GEMINI,
        "PREFERENCE_SCREEN: VOICE_OVER_TRANSLATION" to SCREEN_VOICE_OVER_TRANSLATION,
        "SETTINGS: POTOKEN_PROVIDER" to POTOKEN_PROVIDER,
        "SETTINGS: SPOOF_VIDEO_STREAMS" to SPOOF_VIDEO_STREAMS,
        "SETTINGS: DEBUGGING" to DEBUGGING,
        "SETTINGS: WATCH_NEXT_PROCESSING_DELAY" to WATCH_NEXT_PROCESSING_DELAY,
        "SETTINGS: WATCH_HISTORY" to WATCH_HISTORY,
        "SETTINGS: APP_REFRESH_RATE" to APP_REFRESH_RATE,
        "SETTINGS: AUTO_PAUSE_ON_SCREEN_LOCK" to AUTO_PAUSE_ON_SCREEN_LOCK,
        "SETTINGS: BYPASS_URL_REDIRECTS" to BYPASS_URL_REDIRECTS,
        "SETTINGS: DISABLE_QUIC_PROTOCOL" to DISABLE_QUIC_PROTOCOL,
        "SETTINGS: DISABLE_SCROLLING_SPEED_LIMIT" to DISABLE_SCROLLING_SPEED_LIMIT,
        "SETTINGS: OPEN_LINKS_EXTERNALLY" to OPEN_LINKS_EXTERNALLY,
        "SETTINGS: SANITIZE_SHARING_LINKS" to SANITIZE_SHARING_LINKS,
        "SETTINGS: CHANGE_SHARE_SHEET" to CHANGE_SHARE_SHEET,
    )
}
