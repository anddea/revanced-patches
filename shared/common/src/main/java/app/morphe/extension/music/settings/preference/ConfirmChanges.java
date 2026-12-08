package app.morphe.extension.music.settings.preference;

import android.app.Activity;
import app.morphe.extension.music.settings.GeneralSettings;
import app.morphe.extension.music.settings.MiscellaneousSettings;
import app.morphe.extension.music.settings.MusicSettingsStrings;
import app.morphe.extension.shared.settings.BaseAppSettings;
import app.morphe.extension.shared.settings.YouTubeSharedSettings;
import app.morphe.extension.shared.ui.ConfirmChangeDialog;
import app.reseam.runtime.Export;

public final class ConfirmChanges {

    @Export
    public static void playAlbumSongs() {
        if (MiscellaneousSettings.playAlbumSongs.getValue()) {
            MiscellaneousSettings.disableMusicVideoInAlbum.setValue(false);
        }
    }

    @Export
    public static void albumVideoRedirect() {
        if (MiscellaneousSettings.disableMusicVideoInAlbum.getValue()) {
            MiscellaneousSettings.playAlbumSongs.setValue(false);
        }
    }

    @Export
    public static void inAppDownloads(Activity activity, String previous) {
        ConfirmChangeDialog.toggle(activity, MiscellaneousSettings.inAppDownloads, previous, MusicSettingsStrings.INSTANCE.getRevancedMusicInAppDownloadsUserDialogMessage());
    }

    @Export
    public static void potokenProvider(Activity activity, String previous) {
        ConfirmChangeDialog.toggle(activity, YouTubeSharedSettings.potokenProvider, previous, MusicSettingsStrings.INSTANCE.getRevancedExternalPotokenProviderUserDialogMessage());
    }

    @Export
    public static void spoofVideoStreams(Activity activity, String previous) {
        ConfirmChangeDialog.toggle(activity, YouTubeSharedSettings.spoofVideoStreams, previous, MusicSettingsStrings.INSTANCE.getRevancedSpoofVideoStreamsUserDialogMessage());
    }

    @Export
    public static void spoofAppVersion(Activity activity, String previous) {
        ConfirmChangeDialog.toggle(activity, GeneralSettings.spoofAppVersion, previous, "revanced_spoof_app_version_user_dialog_message");
    }

    @Export
    public static void spoofStreamingData(Activity activity, String previous) {
        ConfirmChangeDialog.toggle(activity, BaseAppSettings.spoofStreamingData, previous, MusicSettingsStrings.INSTANCE.getRevancedSpoofVideoStreamsUserDialogMessage());
    }

    @Export
    public static void spoofStreamingDataUseJs(Activity activity, String previous) {
        ConfirmChangeDialog.toggle(activity, BaseAppSettings.spoofStreamingDataUseJs, previous, "revanced_spoof_streaming_data_use_js_user_dialog_message");
    }
}
