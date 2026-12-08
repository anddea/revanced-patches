package app.morphe.extension.music.settings;

import android.os.Build;

import app.morphe.extension.music.patches.CrossfadeManager;
import app.morphe.extension.shared.patches.PoTokenProviderPatch;
import app.morphe.extension.shared.patches.spoof.SpoofStreamingDataPatch;
import app.morphe.extension.shared.settings.BaseAppSettings;
import app.morphe.extension.shared.settings.YouTubeSharedSettings;
import app.morphe.extension.shared.spoof.SpoofVideoStreamsPatch;
import app.reseam.runtime.Export;

/**
 * Whether a settings row takes changes, as RVX decided it from other settings and the device.
 */
public final class RowAvailability {

    @Export
    public static boolean isEnabled(String key) {
        return switch (key) {
            case "revanced_music_miniplayer_glass_merge_navigation_bar" -> PlayerSettings.miniplayerGlass.getValue()
                    && NavigationBarSettings.navigationBarGlass.getValue()
                    && !NavigationBarSettings.hideNavigationBar.getValue()
                    && app.morphe.extension.shared.utils.PackageUtils.isVersionOrGreater("9.39.00");
            case "revanced_custom_branding_splash_animation_size" -> !YouTubeSharedSettings.customBrandingUseAsSystemSplash.getValue();
            case "revanced_dark_theme_custom_color" -> Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && "custom".equals(GeneralSettings.darkTheme.getValue());
            case "revanced_music_crossfade_curve" -> CrossfadeManager.isCrossfadeAvailable() && PlayerSettings.crossfadeEnabled.getValue();
            case "revanced_music_crossfade_duration" -> CrossfadeManager.isCrossfadeAvailable() && PlayerSettings.crossfadeEnabled.getValue();
            case "revanced_music_crossfade_on_auto_advance" -> CrossfadeManager.isCrossfadeAvailable() && PlayerSettings.crossfadeEnabled.getValue();
            case "revanced_music_crossfade_on_skip" -> CrossfadeManager.isCrossfadeAvailable() && PlayerSettings.crossfadeEnabled.getValue();
            case "revanced_music_crossfade_session_control" -> CrossfadeManager.isCrossfadeAvailable() && PlayerSettings.crossfadeEnabled.getValue();
            case "revanced_music_lyrics_allow_transliteration" -> LyricsSettings.lyricsEnabled.getValue() && LyricsSettings.lyricsShowRomanizeButton.getValue();
            case "revanced_music_lyrics_blur_inactive" -> LyricsSettings.lyricsEnabled.getValue() && (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S);
            case "revanced_music_lyrics_duet_opposite_side" -> LyricsSettings.lyricsEnabled.getValue() && !LyricsSettings.lyricsForceCenter.getValue();
            case "revanced_music_lyrics_dynamic_background_animated" -> LyricsSettings.lyricsDynamicBackground.getValue() && LyricsSettings.lyricsEnabled.getValue();
            case "revanced_music_lyrics_line_scale" -> LyricsSettings.lyricsEnabled.getValue() && !(LyricsSettings.lyricsSpringScroll.getValue() && LyricsSettings.lyricsRelaxScroll.getValue());
            case "revanced_music_lyrics_local_dictionaries" -> LyricsSettings.lyricsEnabled.getValue() && LyricsSettings.lyricsShowRomanizeButton.getValue();
            case "revanced_music_lyrics_mini_char_limit" -> LyricsSettings.lyricsEnabled.getValue() && (LyricsSettings.lyricsMiniplayer.getValue() || LyricsSettings.lyricsMediasession.getValue());
            case "revanced_music_lyrics_mini_encapsulation" -> LyricsSettings.lyricsEnabled.getValue() && (LyricsSettings.lyricsMiniplayer.getValue() || LyricsSettings.lyricsMediasession.getValue());
            case "revanced_music_lyrics_mini_instrumental" -> LyricsSettings.lyricsEnabled.getValue() && (LyricsSettings.lyricsMiniplayer.getValue() || LyricsSettings.lyricsMediasession.getValue());
            case "revanced_music_lyrics_mini_next_offset_ms" -> LyricsSettings.lyricsEnabled.getValue() && (LyricsSettings.lyricsMiniplayer.getValue() || LyricsSettings.lyricsMediasession.getValue());
            case "revanced_music_lyrics_mini_track_format" -> LyricsSettings.lyricsEnabled.getValue() && (LyricsSettings.lyricsMiniplayer.getValue() || LyricsSettings.lyricsMediasession.getValue());
            case "revanced_music_lyrics_relax_scroll" -> LyricsSettings.lyricsEnabled.getValue() && LyricsSettings.lyricsSpringScroll.getValue();
            case "revanced_music_lyrics_rime_builtin_selected" -> LyricsSettings.lyricsEnabled.getValue() && LyricsSettings.lyricsShowRomanizeButton.getValue();
            case "revanced_music_lyrics_romanization_provider" -> LyricsSettings.lyricsEnabled.getValue() && LyricsSettings.lyricsShowRomanizeButton.getValue();
            case "revanced_music_lyrics_romanize_language" -> LyricsSettings.lyricsEnabled.getValue() && LyricsSettings.lyricsShowRomanizeButton.getValue();
            case "revanced_music_lyrics_swap_trans_roma" -> LyricsSettings.lyricsEnabled.getValue() && (LyricsSettings.lyricsShowTranslateButton.getValue() || LyricsSettings.lyricsShowRomanizeButton.getValue());
            case "revanced_music_lyrics_translation_language" -> LyricsSettings.lyricsEnabled.getValue() && LyricsSettings.lyricsShowTranslateButton.getValue();
            case "revanced_music_lyrics_translation_provider" -> LyricsSettings.lyricsEnabled.getValue() && LyricsSettings.lyricsShowTranslateButton.getValue();
            case "revanced_music_lyrics_use_ai_section" -> LyricsSettings.lyricsEnabled.getValue() && LyricsSettings.lyricsShowSection.getValue();
            case "revanced_music_lyrics_word_smooth_sweep" -> LyricsSettings.lyricsEnabled.getValue() && LyricsSettings.lyricsWordSync.getValue();
            case "revanced_music_navigation_bar_glass" -> !NavigationBarSettings.hideNavigationBar.getValue();
            case "revanced_music_navigation_bar_glass_album_tint" -> NavigationBarSettings.navigationBarGlass.getValue() && !NavigationBarSettings.hideNavigationBar.getValue();
            case "revanced_music_navigation_bar_glass_blur" -> NavigationBarSettings.navigationBarGlass.getValue() && !NavigationBarSettings.hideNavigationBar.getValue();
            case "revanced_music_navigation_bar_glass_bottom_spacing" -> NavigationBarSettings.navigationBarGlass.getValue() && !NavigationBarSettings.hideNavigationBar.getValue();
            case "revanced_music_navigation_bar_glass_button_spacing" -> NavigationBarSettings.navigationBarGlass.getValue() && !NavigationBarSettings.hideNavigationBar.getValue();
            case "revanced_music_navigation_bar_glass_height" -> NavigationBarSettings.navigationBarGlass.getValue() && !NavigationBarSettings.hideNavigationBar.getValue();
            case "revanced_music_navigation_bar_glass_hide_indicator" -> NavigationBarSettings.navigationBarGlass.getValue() && !NavigationBarSettings.hideNavigationBar.getValue();
            case "revanced_music_navigation_bar_glass_light" -> NavigationBarSettings.navigationBarGlass.getValue() && !NavigationBarSettings.hideNavigationBar.getValue();
            case "revanced_music_navigation_bar_glass_opacity" -> NavigationBarSettings.navigationBarGlass.getValue() && !NavigationBarSettings.hideNavigationBar.getValue();
            case "revanced_music_navigation_bar_glass_rim" -> NavigationBarSettings.navigationBarGlass.getValue() && !NavigationBarSettings.hideNavigationBar.getValue();
            case "revanced_music_navigation_bar_glass_width" -> NavigationBarSettings.navigationBarGlass.getValue() && !NavigationBarSettings.hideNavigationBar.getValue();
            case "revanced_notification_dot_color" -> !GeneralSettings.darkTheme.getValue().startsWith("material_you_");
            case "revanced_potoken_provider" -> PoTokenProviderPatch.isPoTokenProviderAvailable();
            case "revanced_spoof_video_streams" -> SpoofVideoStreamsPatch.isSpoofingAvailable();
            case "revanced_spoof_video_streams_player_js_variant" -> SpoofVideoStreamsPatch.isJavaScriptVariantAvailable();
            case "revanced_change_miniplayer_color" -> !PlayerSettings.miniplayerGlass.getValue();
            case "revanced_music_change_navigation_bar_color" -> PlayerSettings.changeMiniplayerColor.getValue() && !NavigationBarSettings.navigationBarGlass.getValue();
            case "revanced_spoof_streaming_data_use_js" -> BaseAppSettings.spoofStreamingData.getValue() && SpoofStreamingDataPatch.isJavaScriptEngineAvailable();
            default -> true;
        };
    }
}
