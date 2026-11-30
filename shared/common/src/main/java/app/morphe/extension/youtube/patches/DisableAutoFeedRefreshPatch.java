/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3387
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.youtube.patches;

import app.reseam.runtime.Export;

import app.morphe.extension.youtube.settings.FeedSettings;
import java.util.concurrent.TimeUnit;


@SuppressWarnings("unused")
public class DisableAutoFeedRefreshPatch {

    private static final long DELAY_MILLIS = TimeUnit.DAYS.toMillis(365);

    /**
     * Injection point.
     */
    @Export
    public static long getFeedExpirationTime(long expirationTime) {
        if (FeedSettings.disableAutoFeedRefresh.getValue()) {
            return expirationTime + DELAY_MILLIS;
        }

        return expirationTime;
    }
}
