/*
 * Licensed under the GNU General Public License v3.0.
 * Modified by lavin33, 2026-12-04.
 */
package app.morphe.extension.youtube.patches.general.offline;

import app.morphe.extension.shared.utils.OfflineProgress;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class OfflineProgressTest {
    @Test
    public void sharedBudgetChangesDuringTransferAndDoesNotBankIdleTime() {
        var budget = new OfflineTransferControl.Budget();
        assertEquals(65536, budget.take(65536, 1000, 0));
        assertEquals(34464, budget.take(65536, 1000, 1));
        assertEquals(0, budget.take(65536, 1000, 99_999_999));
        assertEquals(100, budget.take(65536, 1, 100_000_000));
        assertEquals(100, budget.take(65536, 1, 9_000_000_000L));
        assertEquals(20000, budget.take(65536, 200, 9_000_000_001L));
        assertEquals(65536, budget.take(65536, 0, 9_000_000_002L));
    }

    @Test
    public void measuresElapsedTimeAndDiscardsStallsAndPauseTime() {
        OfflineProgress meter = new OfflineProgress();
        meter.reset(329_000_000, 0);
        meter.sample(330_000_000, 2_000_000_000L);
        assertEquals("330 MB / 2515 MB (13%) · 500 KB/s · ETA: 1h 12min",
                meter.text(330_000_000, 2_515_000_000L, 13, "ETA"));
        meter.sample(330_000_000, 3_000_000_000L);
        assertEquals("330 MB · 0 KB/s", meter.text(330_000_000, 0, -1, "ETA"));
        meter.reset(330_000_000, 90_000_000_000L);
        meter.sample(332_000_000, 91_000_000_000L);
        assertTrue(meter.text(332_000_000, 335_000_000, 99, "ETA").endsWith("MB/s · ETA: 2s"));
    }

    @Test
    public void etaBoundaries() {
        assertEquals("59s", OfflineProgress.duration(59));
        assertEquals("1min 0s", OfflineProgress.duration(60));
        assertEquals("59min 59s", OfflineProgress.duration(3599));
        assertEquals("1h 0min", OfflineProgress.duration(3600));
    }
}
