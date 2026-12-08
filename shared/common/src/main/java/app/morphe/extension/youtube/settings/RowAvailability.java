package app.morphe.extension.youtube.settings;

import android.os.Build;

import java.util.Set;
import java.util.function.Predicate;

import app.morphe.extension.shared.patches.PoTokenProviderPatch;
import app.morphe.extension.shared.patches.spoof.SpoofStreamingDataPatch;
import app.morphe.extension.shared.settings.BaseAppSettings;
import app.morphe.extension.shared.settings.SettingValues;
import app.morphe.extension.shared.settings.YouTubeSharedSettings;
import app.morphe.extension.shared.spoof.ClientType;
import app.morphe.extension.shared.spoof.SpoofVideoStreamsPatch;
import app.morphe.extension.youtube.patches.LiveChatTranslatePatch.TranslationProvider;
import app.morphe.extension.youtube.patches.PictureinPictureButtonPatch;
import app.morphe.extension.youtube.patches.dearrow.DeArrowPatch;
import app.morphe.extension.youtube.patches.player.MiniplayerPatch;
import app.morphe.extension.youtube.patches.player.MiniplayerPatch.MiniplayerType;
import app.morphe.extension.youtube.patches.utils.PatchStatus;
import app.morphe.extension.youtube.patches.video.VP9CodecPatch;
import app.morphe.extension.youtube.patches.voiceovertranslation.TranscriptTranslator;
import app.morphe.extension.youtube.swipecontrols.SwipeControlsConfigurationProvider.SwipeOverlayStyle;
import app.morphe.extension.youtube.swipecontrols.SwipeControlsConfigurationProvider.SwipeZoneAction;
import app.reseam.runtime.ChoiceValue;
import app.reseam.runtime.Export;

/**
 * Whether a settings row takes changes, as RVX decided it from other settings and the device.
 */
@SuppressWarnings("unused")
public final class RowAvailability {

    private static final boolean MULTI_AUDIO_TRACK_ON_LAUNCH = SpoofStreamingDataPatch.multiAudioTrackAvailable();

    @Export
    public static boolean isEnabled(String key) {
        return switch (key) {
            case "revanced_custom_branding_splash_animation_size" -> !YouTubeSharedSettings.customBrandingUseAsSystemSplash.getValue();
            case "revanced_dark_theme_custom_color" -> Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && "custom".equals(GeneralSettings.darkTheme.getValue());
            case "revanced_dearrow_casual_mode_min_votes" -> AlternativeThumbnailsSettings.dearrowTitles.getValue() && AlternativeThumbnailsSettings.dearrowCasualMode.getValue();
            case "revanced_dearrow_clean_up_titles" -> AlternativeThumbnailsSettings.dearrowTitles.getValue() || LiveChatTranslationSettings.restoreOriginalTitles.getValue();
            case "revanced_disable_auto_hide_navigation_bar", "revanced_disable_icon_only_navigation_buttons",
                 "revanced_navigation_bar_style", "revanced_show_watch_later_button",
                 "revanced_navigation_bar_animations", "revanced_navigation_bar_order", "revanced_show_search_button",
                 "revanced_show_settings_button" -> !GeneralNavigationBarSettings.hideNavigationBar.getValue();
            case "revanced_enhanced_ambient_mode", "revanced_secondary_caption_language", "revanced_stable_caption_blocks" -> Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q;
            case "revanced_enhanced_ambient_mode_dim_duration" -> PlayerAmbientModeSettings.enhancedAmbientMode.getValue() && PlayerAmbientModeSettings.enhancedAmbientModeDimWhileScrolling.getValue();
            case "revanced_hide_courses_menu", "revanced_hide_fashion_menu", "revanced_hide_gaming_menu",
                 "revanced_hide_hype_menu", "revanced_hide_learning_menu", "revanced_hide_live_menu",
                 "revanced_hide_memberships_menu", "revanced_hide_movies_menu", "revanced_hide_music_menu",
                 "revanced_hide_news_menu", "revanced_hide_playables_menu", "revanced_hide_podcasts_menu",
                 "revanced_hide_privacy_tos_footer", "revanced_hide_shopping_menu", "revanced_hide_sports_menu",
                 "revanced_hide_youtube_create_menu", "revanced_hide_youtube_kids_menu", "revanced_hide_youtube_music_menu",
                 "revanced_hide_youtube_premium_menu", "revanced_hide_youtube_studio_menu",
                 "revanced_hide_youtube_works_menu" -> !ExploreMenuComponentsSettings.hideExploreButton.getValue();
            case "revanced_hide_post_dislike_button" -> !FeedSettings.hidePostLikeDislikeButtons.getValue();
            case "revanced_light_theme_custom_color" -> Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && "custom".equals(GeneralSettings.lightTheme.getValue());
            case "revanced_live_chat_translate_color" -> LiveChatTranslationSettings.liveChatTranslate.getValue() && LiveChatTranslationSettings.liveChatTranslateUseColor.getValue();
            case "revanced_live_chat_translate_deepl_api_key" -> LiveChatTranslationSettings.liveChatTranslate.getValue() && SettingValues.enumValue(LiveChatTranslationSettings.liveChatTranslateProvider, TranslationProvider.class) == TranslationProvider.DEEPL;
            case "revanced_miniplayer_glass" -> app.morphe.extension.youtube.patches.player.GlassMinimalMiniplayer.isAvailable(miniplayer(),
                    app.morphe.extension.youtube.patches.player.GlassMinimalMiniplayer.isSupported(),
                    app.morphe.extension.youtube.patches.general.GlassNavigationBar.isEnabledInSettings());
            case "revanced_miniplayer_glass_bottom_spacing" -> PlayerMiniplayerSettings.miniplayerGlass.getValue() && (app.morphe.extension.youtube.patches.player.GlassMinimalMiniplayer.isAvailable(miniplayer(),
                    app.morphe.extension.youtube.patches.player.GlassMinimalMiniplayer.isSupported(),
                    app.morphe.extension.youtube.patches.general.GlassNavigationBar.isEnabledInSettings()));
            case "revanced_navigation_bar_glass" -> !GeneralNavigationBarSettings.hideNavigationBar.getValue() && (!"OPAQUE".equals(GeneralNavigationBarSettings.navigationBarStyle.getValue()));
            case "revanced_navigation_bar_glass_bottom_spacing", "revanced_navigation_bar_glass_button_spacing",
                 "revanced_navigation_bar_glass_edge", "revanced_navigation_bar_glass_height",
                 "revanced_navigation_bar_glass_opacity", "revanced_navigation_bar_glass_round",
                 "revanced_navigation_bar_glass_width" -> GeneralNavigationBarSettings.navigationBarGlass.getValue() && !GeneralNavigationBarSettings.hideNavigationBar.getValue() && (!"OPAQUE".equals(GeneralNavigationBarSettings.navigationBarStyle.getValue()));
            case "revanced_notification_dot_color" -> !GeneralSettings.darkTheme.getValue().startsWith("material_you_") && !GeneralSettings.lightTheme.getValue().startsWith("material_you_");
            case "revanced_pip_button_flyout", "revanced_pip_button_overlay" -> PictureinPictureButtonPatch.isPipSupported();
            case "revanced_player_control_buttons_background_opacity" -> !PlayerButtonsSettings.hidePlayerControlButtonsBackground.getValue();
            case "revanced_potoken_provider" -> PoTokenProviderPatch.isPoTokenProviderAvailable();
            case "revanced_spoof_video_streams" -> SpoofVideoStreamsPatch.isSpoofingAvailable();
            case "revanced_spoof_video_streams_av1" -> YouTubeSharedSettings.spoofVideoStreams.getValue() && Set.of(ClientType.ANDROID_VR_DASH, ClientType.ANDROID_VR_SABR, ClientType.ANDROID_VR_EXPERIMENTAL, ClientType.VISIONOS_1_02, ClientType.VISIONOS_1_06).contains(SettingValues.enumValue(LiveChatTranslationSettings.spoofVideoStreamsClientType, ClientType.class));
            case "revanced_spoof_video_streams_player_js_variant" -> SpoofVideoStreamsPatch.isJavaScriptVariantAvailable();
            case "revanced_theme_color_change_foreground" -> !GeneralSettings.darkTheme.getValue().equals(GeneralSettings.darkTheme.getDefault()) || !GeneralSettings.lightTheme.getValue().equals(GeneralSettings.lightTheme.getDefault());
            case "revanced_volume_boost", "revanced_swipe_volume_distance", "revanced_swipe_volumes_sensitivity" -> anyZone(a -> a == SwipeZoneAction.VOLUME, SwipeControlsSettings.swipeLeftZone, SwipeControlsSettings.swipeRightZone, SwipeControlsSettings.swipeTopZone, SwipeControlsSettings.swipeBottomZone);
            case "revanced_vot_mymemory_email" -> TranscriptTranslator.TRANSLATION_SERVICE_MY_MEMORY.equals(VoiceOverTranslationGoogleSettings.googleVotTranslationService.getValue());
            case "revanced_vot_openrouter_api_key", "revanced_vot_openrouter_model" -> TranscriptTranslator.TRANSLATION_SERVICE_OPENROUTER.equals(VoiceOverTranslationGoogleSettings.googleVotTranslationService.getValue());
            case "revanced_alt_thumbnail_dearrow_api_url" -> DeArrowPatch.usingDeArrowThumbnailsAnywhere();
            case "revanced_alt_thumbnail_dearrow_connection_toast" -> AlternativeThumbnailsSettings.dearrowTitles.getValue() || DeArrowPatch.usingDeArrowThumbnailsAnywhere();
            case "revanced_alt_thumbnail_stills_time" -> DeArrowPatch.usingStillImagesAnywhere();
            case "revanced_bypass_ambient_mode_restrictions" -> !PlayerAmbientModeSettings.disableAmbientMode.getValue();
            case "revanced_change_start_page_type" -> !"DEFAULT".equals(GeneralSettings.changeStartPage.getValue());
            case "revanced_disable_ambient_mode" -> !PlayerAmbientModeSettings.enhancedAmbientMode.getValue();
            case "revanced_disable_ambient_mode_in_fullscreen" -> PlayerAmbientModeSettings.enhancedAmbientMode.getValue() || !PlayerAmbientModeSettings.disableAmbientMode.getValue();
            case "revanced_disable_hdr_auto_brightness", "revanced_swipe_brightness_distance",
                 "revanced_swipe_lowest_value_enable_auto_brightness", "revanced_swipe_save_and_restore_brightness" -> anyZone(a -> a == SwipeZoneAction.BRIGHTNESS, SwipeControlsSettings.swipeLeftZone, SwipeControlsSettings.swipeRightZone, SwipeControlsSettings.swipeTopZone, SwipeControlsSettings.swipeBottomZone);
            case "revanced_enable_narrow_navigation_buttons" -> !GeneralNavigationBarSettings.hideNavigationBar.getValue() && !GeneralNavigationBarSettings.navigationBarGlass.getValue();
            case "revanced_enable_shorts_custom_actions_flyout_menu", "revanced_enable_shorts_custom_actions_toolbar" -> ShortsPlayerComponentsCustomActionsSettings.shortsCustomActionsCopyVideoUrl.getValue() || ShortsPlayerComponentsCustomActionsSettings.shortsCustomActionsCopyVideoUrlTimestamp.getValue() || ShortsPlayerComponentsCustomActionsSettings.shortsCustomActionsExternalDownloader.getValue() || ShortsPlayerComponentsCustomActionsSettings.shortsCustomActionsOpenVideo.getValue() || ShortsPlayerComponentsCustomActionsSettings.shortsCustomActionsSpeedDialog.getValue() || GeminiSettings.shortsCustomActionsGemini.getValue() || ShortsPlayerComponentsCustomActionsSettings.shortsCustomActionsVoiceOverTranslation.getValue() || ShortsPlayerComponentsCustomActionsSettings.shortsCustomActionsRepeatState.getValue();
            case "revanced_external_downloader_package_name_video" -> !GeneralOverrideButtonsSettings.inAppDownloader.getValue();
            case "revanced_fix_swipe_tap_and_hold_speed", "revanced_swipe_vertical_zone" -> anyZone(a -> a != SwipeZoneAction.OFF, SwipeControlsSettings.swipeLeftZone, SwipeControlsSettings.swipeRightZone);
            case "revanced_disable_vp9_codec" -> !VP9CodecPatch.preferVP9();
            case "revanced_force_hdr_video" -> !VideoCodecSettings.disableHdrVideo.getValue();
            case "revanced_gemini_google_search" -> GeminiSettings.overlayButtonGemini.getValue() || GeminiSettings.shortsCustomActionsGemini.getValue();
            case "revanced_gemini_highlight_words" -> GeminiSettings.overlayButtonGemini.getValue() || GeminiSettings.shortsCustomActionsGemini.getValue();
            case "revanced_gemini_models", "revanced_overlay_button_gemini_summarize_api_key" -> GeminiSettings.overlayButtonGemini.getValue() || GeminiSettings.shortsCustomActionsGemini.getValue() || GeminiSettings.geminiSettingsSearch.getValue();
            case "revanced_gemini_transcribe_subtitles_font_size" -> GeminiSettings.overlayButtonGemini.getValue() || GeminiSettings.shortsCustomActionsGemini.getValue();
            case "revanced_hide_action_button_index" -> !PlayerActionButtonsSettings.hideActionBar.getValue();
            case "revanced_hide_ask_button" -> !PlayerActionButtonsSettings.hideActionBar.getValue();
            case "revanced_hide_clip_button" -> !PlayerActionButtonsSettings.hideActionBar.getValue();
            case "revanced_hide_comments_button" -> !PlayerActionButtonsSettings.hideActionBar.getValue();
            case "revanced_hide_connect_button" -> !PlayerActionButtonsSettings.hideActionBar.getValue();
            case "revanced_hide_dislike_button" -> !PlayerActionButtonsSettings.hideActionBar.getValue();
            case "revanced_hide_download_button" -> !PlayerActionButtonsSettings.hideActionBar.getValue();
            case "revanced_hide_explore_course_section" -> !PlayerVideoDescriptionSettings.hideExploreSection.getValue();
            case "revanced_hide_featured_channels_section" -> !PlayerVideoDescriptionSettings.hideInfoCardsSection.getValue();
            case "revanced_hide_featured_links_section" -> !PlayerVideoDescriptionSettings.hideInfoCardsSection.getValue();
            case "revanced_hide_featured_playlists_section" -> !PlayerVideoDescriptionSettings.hideInfoCardsSection.getValue();
            case "revanced_hide_featured_videos_section" -> !PlayerVideoDescriptionSettings.hideInfoCardsSection.getValue();
            case "revanced_hide_hype_button" -> !PlayerActionButtonsSettings.hideActionBar.getValue();
            case "revanced_hide_keyword_content_phrases", "revanced_hide_keyword_content_use_and_operator" -> FeedVideoFilterSettings.hideKeywordContentHome.getValue() || FeedVideoFilterSettings.hideKeywordContentSearch.getValue() || FeedVideoFilterSettings.hideKeywordContentSubscriptions.getValue() || FeedVideoFilterSettings.hideKeywordContentComments.getValue();
            case "revanced_hide_like_button" -> !PlayerActionButtonsSettings.hideActionBar.getValue();
            case "revanced_hide_like_dislike_button" -> !PlayerActionButtonsSettings.hideActionBar.getValue();
            case "revanced_hide_more_button" -> !PlayerActionButtonsSettings.hideActionBar.getValue();
            case "revanced_hide_navigation_create_button" -> !GeneralNavigationBarSettings.switchCreateWithNotificationsButton.getValue();
            case "revanced_hide_player_flyout_menu_audio_track" -> MULTI_AUDIO_TRACK_ON_LAUNCH && SpoofStreamingDataPatch.multiAudioTrackAvailable();
            case "revanced_hide_player_flyout_menu_captions_footer" -> !PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuCaptions.getValue();
            case "revanced_hide_player_flyout_menu_quality_footer" -> !PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuQuality.getValue();
            case "revanced_hide_player_flyout_menu_quality_header" -> !PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuQuality.getValue();
            case "revanced_hide_playlist_button" -> !PlayerActionButtonsSettings.hideActionBar.getValue();
            case "revanced_hide_promote_button" -> !PlayerActionButtonsSettings.hideActionBar.getValue();
            case "revanced_hide_quick_actions" -> !PlayerFullscreenSettings.disableEngagementPanel.getValue();
            case "revanced_hide_quick_actions_comment_button" -> !(PlayerFullscreenSettings.disableEngagementPanel.getValue() || PlayerFullscreenSettings.hideQuickActions.getValue());
            case "revanced_hide_quick_actions_dislike_button" -> !(PlayerFullscreenSettings.disableEngagementPanel.getValue() || PlayerFullscreenSettings.hideQuickActions.getValue());
            case "revanced_hide_quick_actions_like_button" -> !(PlayerFullscreenSettings.disableEngagementPanel.getValue() || PlayerFullscreenSettings.hideQuickActions.getValue());
            case "revanced_hide_quick_actions_live_chat_button" -> !(PlayerFullscreenSettings.disableEngagementPanel.getValue() || PlayerFullscreenSettings.hideQuickActions.getValue());
            case "revanced_hide_quick_actions_more_button" -> !(PlayerFullscreenSettings.disableEngagementPanel.getValue() || PlayerFullscreenSettings.hideQuickActions.getValue());
            case "revanced_hide_quick_actions_open_mix_playlist_button" -> !(PlayerFullscreenSettings.disableEngagementPanel.getValue() || PlayerFullscreenSettings.hideQuickActions.getValue());
            case "revanced_hide_quick_actions_open_playlist_button" -> !(PlayerFullscreenSettings.disableEngagementPanel.getValue() || PlayerFullscreenSettings.hideQuickActions.getValue());
            case "revanced_hide_quick_actions_save_to_playlist_button" -> !(PlayerFullscreenSettings.disableEngagementPanel.getValue() || PlayerFullscreenSettings.hideQuickActions.getValue());
            case "revanced_hide_quick_actions_share_button" -> !(PlayerFullscreenSettings.disableEngagementPanel.getValue() || PlayerFullscreenSettings.hideQuickActions.getValue());
            case "revanced_hide_remix_button" -> !PlayerActionButtonsSettings.hideActionBar.getValue();
            case "revanced_hide_report_button" -> !PlayerActionButtonsSettings.hideActionBar.getValue();
            case "revanced_hide_rewards_button" -> !PlayerActionButtonsSettings.hideActionBar.getValue();
            case "revanced_hide_share_button" -> !PlayerActionButtonsSettings.hideActionBar.getValue();
            case "revanced_hide_shop_button" -> !PlayerActionButtonsSettings.hideActionBar.getValue();
            case "revanced_hide_stop_ads_button" -> !PlayerActionButtonsSettings.hideActionBar.getValue();
            case "revanced_hide_subscribe_button" -> !PlayerVideoDescriptionSettings.hideInfoCardsSection.getValue();
            case "revanced_hide_thanks_button" -> !PlayerActionButtonsSettings.hideActionBar.getValue();
            case "revanced_hide_video_view_counts_greater_than", "revanced_hide_video_view_counts_less_than",
                 "revanced_hide_video_view_counts_multiplier" -> AisListSettings.hideVideoByViewCountsHome.getValue() || AisListSettings.hideVideoByViewCountsSearch.getValue() || AisListSettings.hideVideoByViewCountsSubscriptions.getValue();
            case "revanced_miniplayer_disable_horizontal_drag_playback" -> MiniplayerPatch.isDraggableMiniplayer() && PlayerMiniplayerSettings.miniplayerDragAndDrop.getValue();
            case "revanced_miniplayer_disable_horizontal_reposition" -> MiniplayerPatch.isDraggableMiniplayer() && PlayerMiniplayerSettings.miniplayerDragAndDrop.getValue();
            case "revanced_miniplayer_double_tap_action", "revanced_miniplayer_rounded_corners",
                 "revanced_miniplayer_width_dip" -> miniplayer().isModern();
            case "revanced_miniplayer_drag_and_drop" -> MiniplayerPatch.isDraggableMiniplayer();
            case "revanced_miniplayer_hide_overlay_buttons" -> MiniplayerPatch.isHideOverlayButtonsAvailable();
            case "revanced_miniplayer_hide_rewind_forward" -> miniplayer() == MiniplayerType.MODERN_1;
            case "revanced_miniplayer_hide_subtext" -> miniplayer() == MiniplayerType.MODERN_3 || miniplayer() == MiniplayerType.MODERN_4;
            case "revanced_miniplayer_hide_title" -> miniplayer() == MiniplayerType.MINIMAL_BAR_2;
            case "revanced_miniplayer_horizontal_drag" -> MiniplayerPatch.isDraggableMiniplayer() && PlayerMiniplayerSettings.miniplayerDragAndDrop.getValue();
            case "revanced_miniplayer_opacity" -> miniplayer() == MiniplayerType.MODERN_1;
            case "revanced_playback_audio_time_stretching" -> VideoPlaybackSpeedSettings.enableCustomPlaybackSpeed.getValue() && VideoPlaybackSpeedSettings.enablePlaybackAudioPitch.getValue();
            case "revanced_shorts_custom_actions_speed_dialog" -> speedDialogAvailable();
            case "revanced_search_in_channel_use_webview" -> !GeneralToolbarSettings.hideToolbarSearchButton.getValue();
            case "revanced_speed_overlay_value" -> !PlayerSettings.disableSpeedOverlay.getValue();
            case "revanced_spoof_streaming_data_use_js" -> BaseAppSettings.spoofStreamingData.getValue() && SpoofStreamingDataPatch.isJavaScriptEngineAvailable();
            case "revanced_swipe_delay", "revanced_swipe_gestures_lock_mode", "revanced_swipe_haptic_feedback",
                 "revanced_swipe_overlay_background_opacity", "revanced_swipe_overlay_style",
                 "revanced_swipe_overlay_timeout", "revanced_swipe_press_to_engage",
                 "revanced_swipe_text_overlay_size", "revanced_swipe_threshold" -> anyZone(a -> a != SwipeZoneAction.OFF, SwipeControlsSettings.swipeLeftZone, SwipeControlsSettings.swipeRightZone, SwipeControlsSettings.swipeTopZone, SwipeControlsSettings.swipeBottomZone);
            case "revanced_swipe_horizontal_zone" -> anyZone(a -> a != SwipeZoneAction.OFF, SwipeControlsSettings.swipeTopZone, SwipeControlsSettings.swipeBottomZone);
            case "revanced_swipe_overlay_progress_brightness_color" -> anyZone(a -> a == SwipeZoneAction.BRIGHTNESS, SwipeControlsSettings.swipeLeftZone, SwipeControlsSettings.swipeRightZone, SwipeControlsSettings.swipeTopZone, SwipeControlsSettings.swipeBottomZone) && !SettingValues.enumValue(SwipeControlsSettings.swipeOverlayStyle, SwipeOverlayStyle.class).isLegacy();
            case "revanced_swipe_overlay_progress_seek_color" -> anyZone(a -> a == SwipeZoneAction.SEEK, SwipeControlsSettings.swipeLeftZone, SwipeControlsSettings.swipeRightZone, SwipeControlsSettings.swipeTopZone, SwipeControlsSettings.swipeBottomZone) && !SettingValues.enumValue(SwipeControlsSettings.swipeOverlayStyle, SwipeOverlayStyle.class).isLegacy();
            case "revanced_swipe_overlay_progress_speed_color" -> anyZone(a -> a == SwipeZoneAction.SPEED, SwipeControlsSettings.swipeLeftZone, SwipeControlsSettings.swipeRightZone, SwipeControlsSettings.swipeTopZone, SwipeControlsSettings.swipeBottomZone) && !SettingValues.enumValue(SwipeControlsSettings.swipeOverlayStyle, SwipeOverlayStyle.class).isLegacy();
            case "revanced_swipe_overlay_progress_volume_color" -> anyZone(a -> a == SwipeZoneAction.VOLUME, SwipeControlsSettings.swipeLeftZone, SwipeControlsSettings.swipeRightZone, SwipeControlsSettings.swipeTopZone, SwipeControlsSettings.swipeBottomZone) && !SettingValues.enumValue(SwipeControlsSettings.swipeOverlayStyle, SwipeOverlayStyle.class).isLegacy();
            case "revanced_swipe_seek_distance" -> anyZone(a -> a == SwipeZoneAction.SEEK, SwipeControlsSettings.swipeLeftZone, SwipeControlsSettings.swipeRightZone, SwipeControlsSettings.swipeTopZone, SwipeControlsSettings.swipeBottomZone);
            case "revanced_swipe_speed_distance" -> anyZone(a -> a == SwipeZoneAction.SPEED, SwipeControlsSettings.swipeLeftZone, SwipeControlsSettings.swipeRightZone, SwipeControlsSettings.swipeTopZone, SwipeControlsSettings.swipeBottomZone);
            case "revanced_yandex_transcribe_subtitles" -> GeminiSettings.overlayButtonGemini.getValue() || GeminiSettings.shortsCustomActionsGemini.getValue();
            case "revanced_yandex_transcribe_subtitles_language" -> GeminiSettings.overlayButtonGemini.getValue() || GeminiSettings.shortsCustomActionsGemini.getValue();
            case "sb_private_user_id_Do_Not_Share" -> SbSettings.sbEnabled.getValue() || AlternativeThumbnailsSettings.dearrowVoteButton.getValue();
            case "sb_toast_on_skip_duration" -> SbSettings.sbEnabled.getValue() && SbSettings.sbToastOnSkip.getValue();
            default -> true;
        };
    }

    private static boolean anyZone(Predicate<SwipeZoneAction> test, ChoiceValue... zones) {
        for (ChoiceValue zone : zones) {
            if (test.test(SettingValues.enumValue(zone, SwipeZoneAction.class))) return true;
        }
        return false;
    }
    /**
     * The Shorts speed dialog needs the Video playback patch. Without it RVX also turned the
     * action off each time settings opened.
     */
    private static boolean speedDialogAvailable() {
        if (PatchStatus.VideoPlayback()) return true;
        if (ShortsPlayerComponentsCustomActionsSettings.shortsCustomActionsSpeedDialog.getValue()) {
            ShortsPlayerComponentsCustomActionsSettings.shortsCustomActionsSpeedDialog.setValue(false);
        }
        return false;
    }

    private static MiniplayerType miniplayer() {
        return SettingValues.enumValue(PlayerMiniplayerSettings.miniplayerType, MiniplayerType.class);
    }
}
