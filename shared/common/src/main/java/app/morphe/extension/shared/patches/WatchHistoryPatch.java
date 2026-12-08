package app.morphe.extension.shared.patches;

import app.morphe.extension.shared.settings.SettingValues;
import app.morphe.extension.shared.settings.BaseAppSettings;
import android.net.Uri;

import app.morphe.extension.shared.utils.Logger;
import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public final class WatchHistoryPatch {

    public enum WatchHistoryType {
        ORIGINAL,
        REPLACE,
        BLOCK
    }

    private static final Uri INTERNET_CONNECTION_CHECK_URI = Uri.parse("https://www.youtube.com/gen_204");
    private static final String WWW_TRACKING_URL_AUTHORITY = "www.youtube.com";

    @Export
    public static Uri replaceTrackingUrl(Uri trackingUrl) {
        final WatchHistoryType watchHistoryType = SettingValues.enumValue(BaseAppSettings.watchHistoryType, WatchHistoryType.class);
        if (watchHistoryType != WatchHistoryType.ORIGINAL) {
            try {
                if (watchHistoryType == WatchHistoryType.REPLACE) {
                    return trackingUrl.buildUpon().authority(WWW_TRACKING_URL_AUTHORITY).build();
                } else if (watchHistoryType == WatchHistoryType.BLOCK) {
                    return INTERNET_CONNECTION_CHECK_URI;
                }
            } catch (Exception ex) {
                Logger.printException(() -> "replaceTrackingUrl failure", ex);
            }
        }

        return trackingUrl;
    }

}
