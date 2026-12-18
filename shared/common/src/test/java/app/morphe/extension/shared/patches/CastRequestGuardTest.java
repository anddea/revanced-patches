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
}
