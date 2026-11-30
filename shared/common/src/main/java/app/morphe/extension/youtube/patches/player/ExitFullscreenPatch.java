package app.morphe.extension.youtube.patches.player;

import app.morphe.extension.youtube.settings.PlayerFullscreenSettings;
import app.morphe.extension.shared.settings.SettingValues;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.shared.PlayerType;
import app.morphe.extension.youtube.utils.VideoUtils;
import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public class ExitFullscreenPatch {

    public enum FullscreenMode {
        DISABLED,
        PORTRAIT,
        LANDSCAPE,
        PORTRAIT_LANDSCAPE,
    }

    /**
     * Injection point.
     */
    @Export(name = "endOfVideoReachedStatus")
    public static void endOfVideoReached(Enum<?> status) {
        if (status == null || !"ENDED".equals(status.name())) {
            return;
        }
        endOfVideoReached();
    }

    /**
     * Injection point for targets below 21.13.
     */
    @Export
    public static void endOfVideoReached() {
        try {
            FullscreenMode mode = SettingValues.enumValue(PlayerFullscreenSettings.exitFullscreen, FullscreenMode.class);
            if (mode == FullscreenMode.DISABLED) {
                return;
            }

            if (PlayerType.getCurrent() == PlayerType.WATCH_WHILE_FULLSCREEN) {
                if (mode != FullscreenMode.PORTRAIT_LANDSCAPE) {
                    if (Utils.isLandscapeOrientation()) {
                        if (mode == FullscreenMode.PORTRAIT) {
                            return;
                        }
                    } else if (mode == FullscreenMode.LANDSCAPE) {
                        return;
                    }
                }

                Utils.runOnMainThread(VideoUtils::exitFullscreenMode);
            }
        } catch (Exception ex) {
            Logger.printException(() -> "endOfVideoReached failure", ex);
        }
    }
}
