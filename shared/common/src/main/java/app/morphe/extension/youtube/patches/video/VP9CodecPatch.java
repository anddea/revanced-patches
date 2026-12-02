package app.morphe.extension.youtube.patches.video;

import app.morphe.extension.youtube.settings.VideoCodecSettings;
import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public class VP9CodecPatch {

    @Export
    public static boolean disableVP9Codec() {
        return !VideoCodecSettings.disableVp9Codec.getValue();
    }
}
