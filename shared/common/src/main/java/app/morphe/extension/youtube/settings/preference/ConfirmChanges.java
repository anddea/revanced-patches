package app.morphe.extension.youtube.settings.preference;

import android.app.Activity;
import app.morphe.extension.shared.settings.BaseAppSettings;
import app.morphe.extension.shared.settings.YouTubeSharedSettings;
import app.morphe.extension.shared.ui.ConfirmChangeDialog;
import app.morphe.extension.youtube.settings.CaptionsSettings;
import app.morphe.extension.youtube.settings.FeedVideoActionsSettings;
import app.morphe.extension.youtube.settings.GeneralNavigationBarSettings;
import app.morphe.extension.youtube.settings.GeneralOverrideButtonsSettings;
import app.morphe.extension.youtube.settings.GeneralSettings;
import app.morphe.extension.youtube.settings.GeneralSnackBarSettings;
import app.morphe.extension.youtube.settings.GeneralToolbarSettings;
import app.morphe.extension.youtube.settings.LiveChatTranslationSettings;
import app.morphe.extension.youtube.settings.MiscellaneousSettings;
import app.morphe.extension.youtube.settings.PlayerActionButtonsSettings;
import app.morphe.extension.youtube.settings.PlayerCommentsSettings;
import app.morphe.extension.youtube.settings.PlayerSettings;
import app.morphe.extension.youtube.settings.VideoCodecSettings;
import app.morphe.extension.youtube.settings.VideoQualitySettings;
import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;
import app.reseam.runtime.Export;

public final class ConfirmChanges {

    @Export
    public static void forceAvcCodec(Activity activity, String previous) {
        ConfirmChangeDialog.toggle(activity, LiveChatTranslationSettings.forceAvcCodec, previous, "revanced_force_avc_codec_user_dialog_message");
    }

    @Export
    public static void navigationBarStyle(Activity activity, String previous) {
        ConfirmChangeDialog.choice(activity, GeneralNavigationBarSettings.navigationBarStyle, previous, YouTubeSettingsStrings.INSTANCE.getRevancedNavigationBarStyleUserDialogMessage());
    }

    @Export
    public static void potokenProvider(Activity activity, String previous) {
        ConfirmChangeDialog.toggle(activity, YouTubeSharedSettings.potokenProvider, previous, YouTubeSettingsStrings.INSTANCE.getRevancedExternalPotokenProviderUserDialogMessage());
    }

    @Export
    public static void rememberLivestreamPosition(Activity activity, String previous) {
        ConfirmChangeDialog.toggle(activity, VideoQualitySettings.rememberLivestreamPosition, previous, YouTubeSettingsStrings.INSTANCE.getRevancedRememberLivestreamPositionUserDialogMessage());
    }

    @Export
    public static void spoofVideoStreams(Activity activity, String previous) {
        ConfirmChangeDialog.toggle(activity, YouTubeSharedSettings.spoofVideoStreams, previous, YouTubeSettingsStrings.INSTANCE.getRevancedSpoofVideoStreamsUserDialogMessage());
    }

    @Export
    public static void spoofVideoStreamsAv1(Activity activity, String previous) {
        ConfirmChangeDialog.toggle(activity, CaptionsSettings.spoofVideoStreamsAv1, previous, YouTubeSettingsStrings.INSTANCE.getRevancedSpoofVideoStreamsAv1UserDialogMessage());
    }

    @Export
    public static void videoActionBarLayout(Activity activity, String previous) {
        ConfirmChangeDialog.choice(activity, PlayerActionButtonsSettings.videoActionBarLayout, previous, YouTubeSettingsStrings.INSTANCE.getRevancedVideoActionBarLayoutUserDialogMessage());
    }

    @Export
    public static void videoQualityPrioritize(Activity activity, String previous) {
        ConfirmChangeDialog.toggle(activity, LiveChatTranslationSettings.videoQualityPrioritize, previous, YouTubeSettingsStrings.INSTANCE.getRevancedVideoQualityPrioritizeDialog());
    }

    @Export
    public static void changeFormFactor(Activity activity, String previous) {
        ConfirmChangeDialog.choice(activity, GeneralSettings.changeFormFactor, previous, YouTubeSettingsStrings.INSTANCE.getRevancedChangeFormFactorUserDialogMessage());
    }

    @Export
    public static void changeServerSideSnackBarBackground(Activity activity, String previous) {
        ConfirmChangeDialog.toggle(activity, GeneralSnackBarSettings.changeServerSideSnackBarBackground, previous, YouTubeSettingsStrings.INSTANCE.getRevancedChangeServerSideSnackBarBackgroundUserDialogMessage());
    }

    @Export
    public static void disableAutoSwitchMixPlaylists(Activity activity, String previous) {
        ConfirmChangeDialog.toggle(activity, PlayerSettings.disableAutoSwitchMixPlaylists, previous, YouTubeSettingsStrings.INSTANCE.getRevancedDisableAutoSwitchMixPlaylistsUserDialogMessage());
    }

    @Export
    public static void disableLayoutUpdates(Activity activity, String previous) {
        ConfirmChangeDialog.toggle(activity, GeneralSettings.disableLayoutUpdates, previous, YouTubeSettingsStrings.INSTANCE.getRevancedDisableLayoutUpdatesUserDialogMessage());
    }

    @Export
    public static void enableWatchNextProcessingDelay(Activity activity, String previous) {
        ConfirmChangeDialog.toggle(activity, MiscellaneousSettings.enableWatchNextProcessingDelay, previous, YouTubeSettingsStrings.INSTANCE.getRevancedEnableWatchNextProcessingDelayUserDialogMessage());
    }

    @Export
    public static void enableWideSearchBarInYouTab(Activity activity, String previous) {
        ConfirmChangeDialog.toggle(activity, GeneralToolbarSettings.enableWideSearchBarInYouTab, previous, YouTubeSettingsStrings.INSTANCE.getRevancedEnableWideSearchBarInYouTabUserDialogMessage());
    }

    @Export
    public static void fixHypeButtonIcon(Activity activity, String previous) {
        ConfirmChangeDialog.toggle(activity, GeneralSettings.fixHypeButtonIcon, previous, YouTubeSettingsStrings.INSTANCE.getRevancedFixHypeButtonIconUserDialogMessage());
    }

    @Export
    public static void forceHdrVideo(Activity activity, String previous) {
        ConfirmChangeDialog.toggle(activity, VideoCodecSettings.forceHdrVideo, previous, YouTubeSettingsStrings.INSTANCE.getRevancedForceHdrVideoUserDialogMessage());
    }

    @Export
    public static void hideCommentsCarousel(Activity activity, String previous) {
        ConfirmChangeDialog.toggle(activity, PlayerCommentsSettings.hideCommentsCarousel, previous, YouTubeSettingsStrings.INSTANCE.getRevancedHideCommentsCarouselUserDialogMessage());
    }

    @Export
    public static void hideYoutubeDoodles(Activity activity, String previous) {
        ConfirmChangeDialog.toggle(activity, GeneralToolbarSettings.hideYoutubeDoodles, previous, YouTubeSettingsStrings.INSTANCE.getRevancedHideYoutubeDoodlesUserDialogMessage());
    }

    @Export
    public static void overlayButtonExternalDownloaderQueueManager(Activity activity, String previous) {
        ConfirmChangeDialog.toggle(activity, FeedVideoActionsSettings.overlayButtonExternalDownloaderQueueManager, previous, YouTubeSettingsStrings.INSTANCE.getRevancedQueueManagerUserDialogMessage());
    }

    @Export
    public static void overrideVideoDownloadButtonQueueManager(Activity activity, String previous) {
        ConfirmChangeDialog.toggle(activity, GeneralOverrideButtonsSettings.overrideVideoDownloadButtonQueueManager, previous, YouTubeSettingsStrings.INSTANCE.getRevancedQueueManagerUserDialogMessage());
    }

    @Export
    public static void setTranscriptCookies(Activity activity, String previous) {
        ConfirmChangeDialog.toggle(activity, GeneralSettings.setTranscriptCookies, previous, YouTubeSettingsStrings.INSTANCE.getRevancedSetTranscriptCookiesUserDialogMessage());
    }

    @Export
    public static void spoofAppVersion(Activity activity, String previous) {
        ConfirmChangeDialog.toggle(activity, GeneralSettings.spoofAppVersion, previous, YouTubeSettingsStrings.INSTANCE.getRevancedSpoofAppVersionUserDialogMessage());
    }

    @Export
    public static void spoofStreamingData(Activity activity, String previous) {
        ConfirmChangeDialog.toggle(activity, BaseAppSettings.spoofStreamingData, previous, YouTubeSettingsStrings.INSTANCE.getRevancedSpoofVideoStreamsUserDialogMessage());
    }

    @Export
    public static void spoofStreamingDataUseJs(Activity activity, String previous) {
        ConfirmChangeDialog.toggle(activity, BaseAppSettings.spoofStreamingDataUseJs, previous, YouTubeSettingsStrings.INSTANCE.getRevancedSpoofStreamingDataUseJsUserDialogMessage());
    }

    @Export
    public static void switchCreateWithNotificationsButton(Activity activity, String previous) {
        ConfirmChangeDialog.toggle(activity, GeneralNavigationBarSettings.switchCreateWithNotificationsButton, previous, YouTubeSettingsStrings.INSTANCE.getRevancedSwitchCreateWithNotificationsButtonUserDialogMessage());
    }
}
