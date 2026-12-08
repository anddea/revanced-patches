package app.morphe.extension.shared.settings;


import app.morphe.extension.shared.settings.SharedSettingsStrings;
import app.morphe.extension.music.settings.NavigationBarSettings;
import app.morphe.extension.shared.settings.SeekBarRanges;
import app.morphe.extension.shared.settings.SeekBarRanges.SeekBarConfig;
import app.morphe.extension.youtube.patches.LiveChatTranslatePatch;
import app.morphe.extension.youtube.settings.CoreSettings;
import app.morphe.extension.youtube.settings.GeneralNavigationBarSettings;
import app.morphe.extension.shared.settings.GlassMenusSettings;
import app.morphe.extension.youtube.settings.LiveChatTranslationSettings;
import app.morphe.extension.youtube.settings.PlayerAmbientModeSettings;
import app.morphe.extension.youtube.settings.PlayerButtonsSettings;
import app.morphe.extension.youtube.settings.PlayerMiniplayerSettings;
import app.morphe.extension.youtube.settings.SwipeControlsSettings;
import app.morphe.extension.youtube.settings.VoiceOverTranslationGoogleSettings;

/**
 * Ranges of the integer settings that code clamps with {@link SeekBarRanges#clampToRange} or shows on
 * a seek bar. They are the slider ranges the RVX setting declarations carried.
 */
public final class SliderRanges {
    private SliderRanges() {
    }

    public static void registerAll() {
        // YouTube
        SeekBarRanges.register(new SeekBarConfig(GlassMenusSettings.glassMenusOpacity, 0, 100, 5, "%"));
        SeekBarRanges.register(new SeekBarConfig(GlassMenusSettings.glassMenusBlur, 4, 60, 2, "dp"));
        SeekBarRanges.register(new SeekBarConfig(GlassMenusSettings.glassMenusDim, 0, 80, 5, "%"));
        SeekBarRanges.register(new SeekBarConfig(GeneralNavigationBarSettings.navigationBarGlassHeight, 60, 160, 5, "%"));
        SeekBarRanges.register(new SeekBarConfig(GeneralNavigationBarSettings.navigationBarGlassWidth, 50, 100, 5, "%"));
        SeekBarRanges.register(new SeekBarConfig(GeneralNavigationBarSettings.navigationBarGlassButtonSpacing, 8, 96, 4, "dp"));
        SeekBarRanges.register(new SeekBarConfig(GeneralNavigationBarSettings.navigationBarGlassBottomSpacing, 0, 96, 2, "dp"));
        SeekBarRanges.register(new SeekBarConfig(GeneralNavigationBarSettings.navigationBarGlassOpacity, 0, 100, 1, "%"));
        SeekBarRanges.register(new SeekBarConfig(PlayerAmbientModeSettings.enhancedAmbientModeStrength, 10, 100, 5, "%"));
        SeekBarRanges.register(new SeekBarConfig(PlayerAmbientModeSettings.enhancedAmbientModeSmoothing, 0, 30, 1, "s", 10));
        SeekBarRanges.register(new SeekBarConfig(PlayerAmbientModeSettings.enhancedAmbientModeBlur, 0, 100, 5, "%"));
        SeekBarRanges.register(new SeekBarConfig(PlayerAmbientModeSettings.enhancedAmbientModeDimDuration, 0, 10, 1, "s"));
        SeekBarRanges.register(new SeekBarConfig(CoreSettings.captionScale, 30, 150, 5, "%"));
        SeekBarRanges.register(new SeekBarConfig(LiveChatTranslationSettings.liveChatTranslateMaxLength,
                20, LiveChatTranslatePatch.MAX_LENGTH_NO_LIMIT, 20, "", 1,
                SharedSettingsStrings.INSTANCE::getRevancedLiveChatTranslateMaxLengthNoLimit));
        SeekBarRanges.register(new SeekBarConfig(VoiceOverTranslationGoogleSettings.googleVotOriginalAudioVolume, 0, 100, 10, "%"));
        SeekBarRanges.register(new SeekBarConfig(VoiceOverTranslationGoogleSettings.googleVotTranslationVolume, 0, 100, 10, "%"));
        SeekBarRanges.register(new SeekBarConfig(PlayerMiniplayerSettings.miniplayerGlassBottomSpacing, 0, 96, 1, "dp"));
        SeekBarRanges.register(new SeekBarConfig(PlayerMiniplayerSettings.miniplayerOpacity, 0, 100, 1, "%"));
        SeekBarRanges.register(new SeekBarConfig(PlayerButtonsSettings.playerControlButtonsBackgroundOpacity, 0, 100, 1, "%"));
        SeekBarRanges.register(new SeekBarConfig(SwipeControlsSettings.swipeOverlayOpacity, 0, 100, 1, "%"));
        SeekBarRanges.register(new SeekBarConfig(SwipeControlsSettings.swipeOverlayTextSize, 1, 30, 1, "sp"));

        // YouTube Music
        SeekBarRanges.register(new SeekBarConfig(NavigationBarSettings.navigationBarGlassOpacity, 0, 100, 1, "%"));
        SeekBarRanges.register(new SeekBarConfig(NavigationBarSettings.navigationBarGlassBlur, 0, 40, 1, "dp"));
        SeekBarRanges.register(new SeekBarConfig(NavigationBarSettings.navigationBarGlassRim, 0, 100, 5, "%"));
        SeekBarRanges.register(new SeekBarConfig(NavigationBarSettings.navigationBarGlassHeight, 60, 160, 5, "%"));
        SeekBarRanges.register(new SeekBarConfig(NavigationBarSettings.navigationBarGlassWidth, 50, 100, 5, "%"));
        SeekBarRanges.register(new SeekBarConfig(NavigationBarSettings.navigationBarGlassButtonSpacing, 8, 96, 4, "dp"));
        SeekBarRanges.register(new SeekBarConfig(NavigationBarSettings.navigationBarGlassBottomSpacing, 0, 96, 2, "dp"));
        SeekBarRanges.register(new SeekBarConfig(app.morphe.extension.music.settings.PlayerSettings.miniplayerGlassOpacity, 0, 100, 1, "%"));
        SeekBarRanges.register(new SeekBarConfig(app.morphe.extension.music.settings.PlayerSettings.miniplayerGlassBlur, 0, 40, 1, "dp"));
        SeekBarRanges.register(new SeekBarConfig(app.morphe.extension.music.settings.PlayerSettings.miniplayerGlassRim, 0, 100, 5, "%"));
        SeekBarRanges.register(new SeekBarConfig(app.morphe.extension.music.settings.PlayerSettings.miniplayerGlassCornerRadius, 8, 32, 1, "dp"));
        SeekBarRanges.register(new SeekBarConfig(app.morphe.extension.music.settings.PlayerSettings.miniplayerGlassBottomSpacing, 0, 96, 2, "dp"));
        SeekBarRanges.register(new SeekBarConfig(app.morphe.extension.music.settings.PlayerSettings.miniplayerGlassArtworkPadding, 4, 14, 1, "dp"));

        // Shared
        SeekBarRanges.register(new SeekBarConfig(YouTubeSharedSettings.settingsNewIndicatorDays, 0, 30, 1, "", 1,
                SharedSettingsStrings.INSTANCE::getRevancedPlaybackInFeedsEntryOff, null));
    }
}
