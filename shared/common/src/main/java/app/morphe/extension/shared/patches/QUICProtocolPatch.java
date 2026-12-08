package app.morphe.extension.shared.patches;

import app.morphe.extension.shared.settings.BaseAppSettings;
import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public class QUICProtocolPatch {

    @Export
    public static boolean disableQUICProtocol(boolean original) {
        return !BaseAppSettings.disableQuicProtocol.getValue() && original;
    }
}
