/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2628
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.youtube.patches;

import app.reseam.runtime.Export;

import app.morphe.extension.youtube.settings.PlayerSettings;

@SuppressWarnings("unused")
public class DisablePlaylistAutoplayPatch {

    /**
     * Injection point.
     */
    @Export
    public static boolean shouldSkipPlaylistAutoplay(Enum<?> navigationIntent) {
        return PlayerSettings.disablePlaylistAutoplay.getValue() && "AUTOPLAY".equals(navigationIntent.name());
    }
}
