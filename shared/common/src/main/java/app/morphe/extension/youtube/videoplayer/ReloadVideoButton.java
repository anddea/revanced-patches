package app.morphe.extension.youtube.videoplayer;

import app.reseam.runtime.Export;

import app.morphe.extension.youtube.settings.PlayerMoreButtonsSettings;
import android.view.View;

import androidx.annotation.Nullable;

import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.youtube.patches.ReloadVideoPatch;
import app.morphe.extension.youtube.shared.PlayerControlButton;
import app.morphe.extension.youtube.shared.RootView;

@SuppressWarnings("unused")
public class ReloadVideoButton {
    @Nullable
    private static PlayerControlButton instance;

    /**
     * Injection point.
     */
    @Export
    public static void initializeButton(View controlsView) {
        try {
            instance = new PlayerControlButton(
                    controlsView,
                    "revanced_reload_video_button",
                    false,
                    () -> PlayerMoreButtonsSettings.reloadVideo.getValue() && !RootView.isAdProgressTextVisible(),
                    v -> ReloadVideoPatch.reloadVideo(),
                    null
            );
            instance.setIcon("revanced_reload_video");
        } catch (Exception ex) {
            Logger.printException(() -> "initialize failure", ex);
        }
    }

    /**
     * Injection point.
     */
    @Export
    public static void setVisibilityNegatedImmediate() {
        if (instance != null) instance.setVisibilityNegatedImmediate();
    }

    /**
     * Injection point.
     */
    @Export
    public static void setVisibilityImmediate(boolean visible) {
        if (instance != null) instance.setVisibilityImmediate(visible);
    }

    /**
     * Injection point.
     */
    @Export
    public static void setVisibility(boolean visible, boolean animated) {
        if (instance != null) instance.setVisibility(visible, animated);
    }
}
