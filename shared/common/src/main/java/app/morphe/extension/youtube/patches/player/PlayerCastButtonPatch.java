package app.morphe.extension.youtube.patches.player;

import app.morphe.extension.youtube.settings.PlayerButtonsSettings;
import android.view.View;

import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.ResourceUtils;
import app.morphe.extension.shared.utils.Utils;
import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public final class PlayerCastButtonPatch {

    private PlayerCastButtonPatch() {
    }

    /**
     * Injection point.
     */
    @Export(name = "hideCastButtonVisibility")
    public static int hideCastButton(int original) {
        return PlayerButtonsSettings.hidePlayerCastButton.getValue() ? View.GONE : original;
    }

    /**
     * Injection point. Removes cast buttons whose visibility is reset by the player layout.
     */
    @Export(name = "hideCastButtonView")
    public static void hideCastButton(View parentView) {
        if (!PlayerButtonsSettings.hidePlayerCastButton.getValue()) {
            return;
        }

        int resourceId = ResourceUtils.getIdIdentifier("media_route_button");
        Utils.runOnMainThread(() -> {
            View castButton = parentView.findViewById(resourceId);
            if (castButton == null) {
                Logger.printException(() -> "Could not find player button: R.id.media_route_button");
                return;
            }

            Utils.hideViewByRemovingFromParentUnderCondition(true, castButton);
        });
    }

    /**
     * Injection point.
     */
    @Export
    public static boolean getCastButtonOverride(boolean original) {
        if (PlayerButtonsSettings.hidePlayerCastButton.getValue()) {
            return false;
        }

        return original;
    }
}
