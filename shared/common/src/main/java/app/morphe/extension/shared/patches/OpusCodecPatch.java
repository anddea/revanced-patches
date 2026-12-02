package app.morphe.extension.shared.patches;

import app.morphe.extension.shared.settings.BaseAppSettings;
import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public class OpusCodecPatch {

    @Export
    public static boolean enableOpusCodec() {
        return BaseAppSettings.enableOpusCodec.getValue();
    }
}
