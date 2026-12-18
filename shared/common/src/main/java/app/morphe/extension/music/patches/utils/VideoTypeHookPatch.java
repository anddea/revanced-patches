package app.morphe.extension.music.patches.utils;

import app.reseam.runtime.Export;

import androidx.annotation.Nullable;

import app.morphe.extension.music.shared.VideoType;

@SuppressWarnings("unused")
public class VideoTypeHookPatch {
    /**
     * Injection point.
     */
    @Export
    public static void setVideoType(@Nullable Enum<?> musicVideoType) {
        if (musicVideoType == null)
            return;

        VideoType.setFromString(musicVideoType.name());
    }
}

