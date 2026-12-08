package app.morphe.extension.youtube.patches.utils;

import app.morphe.extension.youtube.settings.PlayerButtonsSettings;

import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.shared.VideoInformation;
import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public class AlwaysRepeatPatch extends Utils {

    /**
     * Injection point.
     *
     * @return video is repeated.
     */
    @Export(name = "alwaysRepeatWithStatus")
    public static boolean alwaysRepeat(Enum<?> status) {
        return status != null && "ENDED".equals(status.name()) && alwaysRepeat();
    }

    /**
     * Injection point for targets below 21.13.
     *
     * @return video is repeated.
     */
    @Export
    public static boolean alwaysRepeat() {
        if (!alwaysRepeatEnabled() || !VideoInformation.overrideVideoTime(0)) return false;

        pauseAfterRepeat();
        return true;
    }

    public static boolean alwaysRepeatEnabled() {
        return PlayerButtonsSettings.alwaysRepeat.getValue()
                && (!PlayerButtonsSettings.alwaysRepeatPause.getValue()
                    || VideoInformation.isPauseVideoSupported());
    }

    public static void pauseAfterRepeat() {
        if (alwaysRepeatEnabled() && PlayerButtonsSettings.alwaysRepeatPause.getValue()) {
            VideoInformation.pauseVideo();
        }
    }
}
