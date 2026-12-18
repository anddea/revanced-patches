/*
 * Copyright (C) 2026 lavinhoque33
 * Licensed under the GNU General Public License v3.0.
 * Written by lavinhoque33, 2026-12-05.
 */

package app.morphe.extension.shared.patches.glassmenus;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;


import org.junit.Test;

public class GlassBackendTest {
    private static GlassBackend select(boolean powerSaver, boolean systemBlur, boolean samsung, boolean fits,
                                       boolean liveReady, boolean inSourceWindow) {
        return GlassBackend.select(powerSaver, systemBlur, samsung, fits, liveReady, inSourceWindow);
    }

    @Test
    public void batterySaverShowsAFlatTintWhateverElseIsAvailable() {
        assertEquals(GlassBackend.FLAT_TINT, select(true, true, true, true, true, false));
        assertEquals(GlassBackend.FLAT_TINT, select(true, false, false, false, false, true));
    }

    @Test
    public void aPanelThatFillsItsWindowUsesTheWindowBlurOnlyWhileTheSystemAllowsBlur() {
        assertEquals(GlassBackend.WINDOW, select(false, true, false, true, true, false));
        assertEquals(GlassBackend.WINDOW, select(false, true, false, true, false, false));
        // Blur turned off: the window blur is not an option, and a snapshot blurs the picture instead.
        assertEquals(GlassBackend.SNAPSHOT, select(false, false, false, true, true, false));
    }

    @Test
    public void aPartialPanelInItsOwnWindowUsesTheLiveBlur() {
        assertEquals(GlassBackend.LIVE, select(false, true, false, false, true, false));
    }

    @Test
    public void samsungBlursBehindTheDrawableWhileAndroidReportsTheBlurOff() {
        assertEquals(GlassBackend.LIVE, select(false, false, true, false, true, false));
        assertEquals(GlassBackend.SNAPSHOT, select(false, false, true, false, false, false));
    }

    @Test
    public void aPanelInTheWindowOfTheAppIsNeverBlurredByTheCompositor() {
        assertEquals(GlassBackend.SNAPSHOT, select(false, true, false, false, true, true));
        assertEquals(GlassBackend.SNAPSHOT, select(false, false, true, false, true, true));
    }

    @Test
    public void withoutAnySystemBlurAOneSidedSnapshotBlursThePicture() {
        assertEquals(GlassBackend.SNAPSHOT, select(false, false, false, false, true, false));
        assertEquals(GlassBackend.SNAPSHOT, select(false, true, false, false, false, false));
    }

}
