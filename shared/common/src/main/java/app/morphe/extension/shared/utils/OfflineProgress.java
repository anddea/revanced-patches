/*
 * Licensed under the GNU General Public License v3.0.
 * Modified by lavin33, 2026-12-04.
 */
package app.morphe.extension.shared.utils;

import java.util.Locale;

/** Measures committed media across all workers. Pauses and reconnections start a fresh sample. */
public final class OfflineProgress {
    private long previousBytes;
    private long previousTime;
    private volatile long speed;

    public synchronized void reset(long bytes, long now) {
        previousBytes = bytes;
        previousTime = now;
        speed = 0;
    }

    public synchronized void sample(long bytes, long now) {
        long elapsed = now - previousTime;
        if (elapsed <= 0) return;
        speed = Math.round((bytes - previousBytes) * 1e9 / elapsed);
        previousBytes = bytes;
        previousTime = now;
    }

    public String text(long done, long total, int percent, String etaLabel) {
        long rate = speed;
        String size = mb(done);
        if (total >= done && total > 0) size += " / " + mb(total) + " (" + percent + "%)";
        String throughput = rate >= 1_000_000 ? String.format(Locale.getDefault(), "%.1f MB/s", rate / 1e6)
                : Math.round(rate / 1000.0) + " KB/s";
        String text = size + " · " + throughput;
        if (rate <= 0 || total <= done) return text;
        long seconds = 1 + (total - done - 1) / rate;
        return text + " · " + etaLabel + ": " + duration(seconds);
    }

    private static String mb(long bytes) {
        if (bytes < 10_000_000) return String.format(Locale.getDefault(), "%.2f MB", bytes / 1e6);
        return bytes / 1_000_000 + " MB";
    }

    public static String duration(long seconds) {
        if (seconds < 60) return seconds + "s";
        if (seconds < 3600) return seconds / 60 + "min " + seconds % 60 + "s";
        return seconds / 3600 + "h " + seconds / 60 % 60 + "min";
    }
}
