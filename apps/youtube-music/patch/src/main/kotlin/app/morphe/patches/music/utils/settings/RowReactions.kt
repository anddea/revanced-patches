package app.morphe.patches.music.utils.settings

import app.morphe.extension.music.patches.player.bindings.PlayerPatch
import app.morphe.extension.music.patches.utils.bindings.ReturnYouTubeDislikePatch
import app.morphe.extension.music.returnyoutubedislike.bindings.ReturnYouTubeDislike
import app.morphe.extension.music.settings.GeneralSettings
import app.morphe.extension.music.settings.LyricsSettings
import app.morphe.extension.music.settings.MiscellaneousSettings
import app.morphe.extension.music.settings.NavigationBarSettings
import app.morphe.extension.music.settings.PlayerSettings
import app.morphe.extension.music.settings.ReturnYouTubeDislikeSettings
import app.morphe.extension.music.settings.SbSettings
import app.morphe.extension.music.settings.preference.bindings.ExternalDownloaderPreference
import app.morphe.extension.music.settings.preference.bindings.LyricsAiSectionToggle
import app.morphe.extension.music.settings.preference.bindings.LyricsLanguageDialog
import app.morphe.extension.music.settings.preference.bindings.LyricsMiniDialogs
import app.morphe.extension.music.settings.preference.bindings.LyricsProvidersList
import app.morphe.extension.shared.patches.bindings.PoTokenProviderPatch
import app.morphe.extension.shared.settings.BaseAppSettings
import app.morphe.extension.shared.settings.YouTubeSharedSettings
import app.morphe.extension.shared.settings.preference.bindings.MwebSignInDialog
import app.morphe.extension.shared.settings.preference.bindings.OAuth2SignInDialog
import app.morphe.extension.music.settings.preference.bindings.ConfirmChanges
import app.reseam.patch.settings.onAction
import app.reseam.patch.settings.onChange
import app.reseam.patch.settings.onEnabled
import app.reseam.patch.settings.onSummary
import app.reseam.patch.settings.onValidate
import app.reseam.patch.settings.onView

/** The summaries, checks and follow-ups that RVX's own preference rows had. */
internal fun reactLikeRvxRows() {
    onSummary(YouTubeSharedSettings.spoofVideoStreamsSignInAndroidVrAbout) { returnValue(OAuth2SignInDialog.summary()) }
    onSummary(YouTubeSharedSettings.spoofVideoStreamsSignInMwebAbout) { returnValue(MwebSignInDialog.summary()) }
    onEnabled(YouTubeSharedSettings.spoofVideoStreamsSignInMwebAbout) { returnValue(MwebSignInDialog.isEnabled()) }
    onSummary(YouTubeSharedSettings.potokenProvider) { returnValue(PoTokenProviderPatch.summary()) }
    onSummary(LyricsSettings.lyricsTranslationLanguageDialog) { returnValue(LyricsLanguageDialog.summary(bool(true))) }
    onSummary(LyricsSettings.lyricsRomanizeLanguageDialog) { returnValue(LyricsLanguageDialog.summary(bool(false))) }
    onChange(PlayerSettings.restoreOldPlayerLayout) { PlayerPatch.onRestoreOldPlayerLayoutChanged() }
    onChange(LyricsSettings.lyricsUseAiSection) { LyricsAiSectionToggle.onChanged(activity, previous) }
    onChange(ReturnYouTubeDislikeSettings.rydEnabled) {
        ReturnYouTubeDislikePatch.onRydEnabledChanged()
    }
    onChange(ReturnYouTubeDislikeSettings.rydDislikePercentage) { ReturnYouTubeDislike.clearAllUICaches() }
    onChange(ReturnYouTubeDislikeSettings.rydCompactLayout) { ReturnYouTubeDislike.clearAllUICaches() }
    onChange(MiscellaneousSettings.playAlbumSongs) { ConfirmChanges.playAlbumSongs() }
    onChange(MiscellaneousSettings.disableMusicVideoInAlbum) { ConfirmChanges.albumVideoRedirect() }
    onChange(MiscellaneousSettings.inAppDownloads) { ConfirmChanges.inAppDownloads(activity, previous) }
    onChange(YouTubeSharedSettings.potokenProvider) { ConfirmChanges.potokenProvider(activity, previous) }
    onChange(YouTubeSharedSettings.spoofVideoStreams) { ConfirmChanges.spoofVideoStreams(activity, previous) }
    onChange(GeneralSettings.spoofAppVersion) { ConfirmChanges.spoofAppVersion(activity, previous) }
    onChange(BaseAppSettings.spoofStreamingData) { ConfirmChanges.spoofStreamingData(activity, previous) }
    onChange(BaseAppSettings.spoofStreamingDataUseJs) { ConfirmChanges.spoofStreamingDataUseJs(activity, previous) }
    onAction(MiscellaneousSettings.externalDownloaderPackageNameDialog) { ExternalDownloaderPreference.showDialog(activity) }
    onAction(LyricsSettings.lyricsTranslationLanguageDialog) { LyricsLanguageDialog.show(activity, bool(true)) }
    onAction(LyricsSettings.lyricsMiniTrackFormatDialog) { LyricsMiniDialogs.showTrackFormat(activity) }
    onAction(LyricsSettings.lyricsMiniCharLimitDialog) { LyricsMiniDialogs.showLineLimits(activity) }
    onAction(LyricsSettings.lyricsRomanizeLanguageDialog) { LyricsLanguageDialog.show(activity, bool(false)) }
    onAction(LyricsSettings.lyricsSourceDialog) { LyricsProvidersList.confirmReset(activity, string("revanced_music_lyrics_source")) }
    onSummary(LyricsSettings.lyricsSourceDialog) { returnValue(LyricsProvidersList.summary(string("revanced_music_lyrics_source"))) }
    onView(LyricsSettings.lyricsSourceDialog) { returnValue(LyricsProvidersList.create(context, string("revanced_music_lyrics_source"))) }
    onAction(LyricsSettings.lyricsTranslationProvidersDialog) { LyricsProvidersList.confirmReset(activity, string("revanced_music_lyrics_translation_provider")) }
    onSummary(LyricsSettings.lyricsTranslationProvidersDialog) { returnValue(LyricsProvidersList.summary(string("revanced_music_lyrics_translation_provider"))) }
    onView(LyricsSettings.lyricsTranslationProvidersDialog) { returnValue(LyricsProvidersList.create(context, string("revanced_music_lyrics_translation_provider"))) }
    onAction(LyricsSettings.lyricsRomanizationProvidersDialog) { LyricsProvidersList.confirmReset(activity, string("revanced_music_lyrics_romanization_provider")) }
    onSummary(LyricsSettings.lyricsRomanizationProvidersDialog) { returnValue(LyricsProvidersList.summary(string("revanced_music_lyrics_romanization_provider"))) }
    onView(LyricsSettings.lyricsRomanizationProvidersDialog) { returnValue(LyricsProvidersList.create(context, string("revanced_music_lyrics_romanization_provider"))) }
}
