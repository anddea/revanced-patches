/*
 * Copyright 2026 Morphe.
 * Adapted for the Reseam RVX workspace, 2026-12-10.
 * https://github.com/MorpheApp/morphe-patches/pull/5441
 * https://github.com/MorpheApp/morphe-patches/pull/5484
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.youtube.patches;

import app.morphe.extension.youtube.cast.CastMenuLounge;
import app.morphe.extension.youtube.settings.CastingSettings;

@SuppressWarnings("unused")
public final class CastingPatch {

    private static final boolean RESTORE_OLD_CAST_BEHAVIOR = CastingSettings.restoreOldBehavior.getValue();

    /**
     * Injection point.
     *
     * The flag is always off while casting without ads, so the app sends the newly selected video
     * to the device instead of playing it on the phone.
     *
     * @param original If the app disconnects the Cast session and plays a newly selected video on the phone.
     */
    @app.reseam.runtime.Export
    public static boolean disconnectCastOnVideoSelect(boolean original) {
        return original && !RESTORE_OLD_CAST_BEHAVIOR && !CastMenuLounge.isConnected();
    }

    /**
     * Injection point.
     *
     * @param original If the app disconnects the Cast session when the player is closed or minimized.
     */
    @app.reseam.runtime.Export
    public static boolean disconnectCastOnPlayerClose(boolean original) {
        return original && !RESTORE_OLD_CAST_BEHAVIOR;
    }

    /**
     * Injection point.
     *
     * @param original If swiping down the player while casting dismisses it, instead of minimizing it.
     */
    @app.reseam.runtime.Export
    public static boolean dismissPlayerOnSwipeWhileCasting(boolean original) {
        return original && !RESTORE_OLD_CAST_BEHAVIOR;
    }
}
