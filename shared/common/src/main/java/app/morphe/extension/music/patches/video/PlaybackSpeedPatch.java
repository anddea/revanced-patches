package app.morphe.extension.music.patches.video;

import app.morphe.extension.music.settings.MusicSettingsStrings;
import app.morphe.extension.shared.settings.SettingValues;
import app.morphe.extension.music.settings.VideoSettings;
import static app.morphe.extension.shared.utils.Utils.showToastShort;

import app.morphe.extension.shared.utils.Logger;
import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public class PlaybackSpeedPatch {

    @Export
    public static float getPlaybackSpeed(final float playbackSpeed) {
        try {
            return SettingValues.floatValue(VideoSettings.defaultPlaybackSpeed);
        } catch (Exception ex) {
            Logger.printException(() -> "Failed to getPlaybackSpeed", ex);
        }
        return playbackSpeed;
    }

    @Export
    public static void userSelectedPlaybackSpeed(final float playbackSpeed) {
        if (!VideoSettings.rememberPlaybackSpeedLastSelected.getValue())
            return;

        SettingValues.save(VideoSettings.defaultPlaybackSpeed, playbackSpeed);

        if (!VideoSettings.rememberPlaybackSpeedLastSelectedToast.getValue())
            return;

        showToastShort(MusicSettingsStrings.INSTANCE.revancedRememberPlaybackSpeedToast(playbackSpeed + "x"));
    }
}
