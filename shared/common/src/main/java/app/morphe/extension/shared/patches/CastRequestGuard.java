package app.morphe.extension.shared.patches;

import java.util.WeakHashMap;

/** Limit duplicate CastContext initialization without retaining the SDK client or its activity. */
final class CastRequestGuard {
    // The SDK normally waits at least ten seconds. Its retry multiplier can wrap to zero.
    private static final long MIN_INTERVAL_MS = 5_000;
    private final WeakHashMap<Object, Long> attempts = new WeakHashMap<>();

    synchronized boolean allow(Object client, long now) {
        Long previous = attempts.get(client);
        if (previous != null && now - previous < MIN_INTERVAL_MS) return false;
        attempts.put(client, now);
        return true;
    }
}
