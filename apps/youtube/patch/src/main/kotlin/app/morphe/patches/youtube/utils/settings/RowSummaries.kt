package app.morphe.patches.youtube.utils.settings

import app.morphe.extension.shared.settings.BaseAppSettings
import app.morphe.extension.shared.settings.YouTubeSharedSettings
import app.morphe.extension.shared.spoof.bindings.SpoofVideoStreamsPatch
import app.morphe.extension.youtube.settings.AdsSettings
import app.morphe.extension.youtube.settings.AisListSettings
import app.morphe.extension.youtube.settings.AlternativeThumbnailsSettings
import app.morphe.extension.youtube.settings.CaptionsSettings
import app.morphe.extension.youtube.settings.FeedCarouselShelfSettings
import app.morphe.extension.youtube.settings.FeedCategoryBarSettings
import app.morphe.extension.youtube.settings.FeedChannelPageSettings
import app.morphe.extension.youtube.settings.FeedCommunityPostsSettings
import app.morphe.extension.youtube.settings.FeedFlyoutMenuSettings
import app.morphe.extension.youtube.settings.FeedSettings
import app.morphe.extension.youtube.settings.FeedVideoFilterSettings
import app.morphe.extension.youtube.settings.GeminiSettings
import app.morphe.extension.youtube.settings.GeneralAccountMenuSettings
import app.morphe.extension.youtube.settings.GeneralCustomFilterSettings
import app.morphe.extension.youtube.settings.GeneralNavigationBarSettings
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
import app.morphe.extension.youtube.settings.preference.bindings.SpoofVideoStreamsSideEffects
import app.morphe.extension.youtube.settings.preference.bindings.WatchHistoryStatus
import app.reseam.patch.settings.onSummary

/** The rows whose summary RVX picked by their value. */
internal fun summariseRowsLikeRvx() {
    onSummary(LiveChatTranslationSettings.spoofVideoStreamsAbout) { returnValue(SpoofVideoStreamsSideEffects.summary()) }
    onSummary(MiscellaneousSettings.watchHistoryAbout) { returnValue(WatchHistoryStatus.summary()) }
    onSummary(YouTubeSharedSettings.livestreamDvr) {
        returnValue(SpoofVideoStreamsSideEffects.livestreamDvrSummary())
    }
    onSummary(YouTubeSharedSettings.expandLivestreamDvrDuration) {
        returnValue(SpoofVideoStreamsSideEffects.expandLivestreamDvrDurationSummary())
    }
    onSummary(PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuAudioTrack) {
        returnValue(SpoofVideoStreamsPatch.audioTrackMenuUnavailable())
    }
}
