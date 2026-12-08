package app.morphe.extension.youtube.patches.utils;

import app.morphe.extension.youtube.settings.PlayerButtonsSettings;
import static app.morphe.extension.youtube.utils.VideoUtils.pauseMedia;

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
        return alwaysRepeatEnabled() && VideoInformation.overrideVideoTime(0);
    }

    public static boolean alwaysRepeatEnabled() {
        final boolean alwaysRepeat = PlayerButtonsSettings.alwaysRepeat.getValue();
        final boolean alwaysRepeatPause = PlayerButtonsSettings.alwaysRepeatPause.getValue();

        if (alwaysRepeat && alwaysRepeatPause) pauseMedia();
        return alwaysRepeat;
    }

}
