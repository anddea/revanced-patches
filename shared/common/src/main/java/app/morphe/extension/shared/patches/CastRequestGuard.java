package app.morphe.extension.shared.patches;

import java.util.WeakHashMap;

/** Limit duplicate CastContext initialization without retaining the SDK client or its activity. */
final class CastRequestGuard {
    // The SDK normally waits at least ten seconds. Its retry multiplier can wrap to zero.
    private static final long MIN_INTERVAL_MS = 5_000;
    private static final long MAX_MULTIPLIER = 256;
    private static final long DISABLED = -1;
    private final WeakHashMap<Object, Long> attempts = new WeakHashMap<>();

    synchronized boolean allow(Object client, long now) {
        Long previous = attempts.get(client);
        if (previous != null && (previous == DISABLED || now - previous < MIN_INTERVAL_MS)) return false;
        attempts.put(client, now);
        return true;
    }

    synchronized long failed(Object client, long squaredMultiplier, boolean usesGmsCore) {
        // Some providers advertise the controller but lack the Cast framework module.
        // Suppress both the queued retry and new route events for this failed client.
        if (usesGmsCore) attempts.put(client, DISABLED);
        return squaredMultiplier <= 0 ? MAX_MULTIPLIER : Math.min(squaredMultiplier, MAX_MULTIPLIER);
    }
}
