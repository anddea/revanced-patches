package app.morphe.extension.shared.patches;

import org.junit.Test;

import static org.junit.Assert.*;

public class CastRequestGuardTest {
    @Test public void burstDoesNotExtendCooldownOrBlockOtherClients() {
        CastRequestGuard guard = new CastRequestGuard();
        Object client = new Object();
        assertTrue(guard.allow(client, 0));
        for (int i = 0; i < 51200; i++) assertFalse(guard.allow(client, i / 11));
        assertTrue(guard.allow(new Object(), 4900));
        assertTrue(guard.allow(client, 5000));
        assertTrue(guard.allow(client, 15000));
    }

    @Test public void failedGmsCoreClientSkipsQueuedRetriesAndRouteEvents() {
        CastRequestGuard guard = new CastRequestGuard();
        Object client = new Object();
        assertTrue(guard.allow(client, 0));
        assertEquals(4, guard.failed(client, 4, true));
        assertFalse(guard.allow(client, 10000));
        assertFalse(guard.allow(client, 1280000));
        assertTrue(guard.allow(new Object(), 10000));
    }

    @Test public void nativeRetriesRemainAvailableWithBoundedDelay() {
        CastRequestGuard guard = new CastRequestGuard();
        Object client = new Object();
        long multiplier = 2;
        long now = 0;
        for (long expected : new long[]{4, 16, 256, 256, 256, 256, 256, 256}) {
            assertTrue(guard.allow(client, now));
            now += multiplier * 5000;
            multiplier = guard.failed(client, multiplier * multiplier, false);
            assertEquals(expected, multiplier);
        }
        assertEquals(256, guard.failed(client, 0, false));
    }
}
