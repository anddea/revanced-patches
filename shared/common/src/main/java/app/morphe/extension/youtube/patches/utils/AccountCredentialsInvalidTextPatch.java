package app.morphe.extension.youtube.patches.utils;

import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;

import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public class AccountCredentialsInvalidTextPatch extends Utils {

    /**
     * Injection point.
     */
    @Export
    public static String getOfflineNetworkErrorString(String original) {
        try {
            if (isNetworkConnected()) {
                Logger.printDebug(() -> "Network appears to be online, but app is showing offline error");
                return '\n' + YouTubeSettingsStrings.INSTANCE.getGmsCoreOfflineAccountLoginError();
            }

            Logger.printDebug(() -> "Network is offline");
        } catch (Exception ex) {
            Logger.printException(() -> "getOfflineNetworkErrorString failure", ex);
        }

        return original;
    }
}
