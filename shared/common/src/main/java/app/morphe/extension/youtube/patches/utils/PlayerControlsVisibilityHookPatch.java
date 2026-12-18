package app.morphe.extension.youtube.patches.utils;

import androidx.annotation.Nullable;

import app.morphe.extension.youtube.shared.PlayerControlsVisibility;
import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public class PlayerControlsVisibilityHookPatch {
    /**
     * Injection point.
     */
    @Export
    public static void setPlayerControlsVisibility(@Nullable Enum<?> youTubePlayerControlsVisibility) {
        if (youTubePlayerControlsVisibility == null) return;

        PlayerControlsVisibility.setFromString(youTubePlayerControlsVisibility.name());
    }
}

