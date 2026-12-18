/* SPDX-License-Identifier: GPL-3.0-only */
package app.morphe.extension.youtube.patches.voiceovertranslation;

/**
 * Admission for Edge requests. Called under the prefetch lock. Normal playback
 * uses one connection. A distant seek need not wait on an unrelated response.
 */
final class EdgeFetchQueue {
    record Job(long revision, String videoId, int index, long startMs, String voice, String lang, String text) {}

    private final Job[] active = new Job[2];
    private final long distance;
    private Job failed;
    private long lastRequest;
    private boolean started;

    EdgeFetchQueue(long distance) {
        this.distance = distance;
    }

    long waitMs(long now, int interval) {
        return started ? Math.max(0, interval - (now - lastRequest)) : 0;
    }

    // A later transcript page or a seek must not resubmit a failed
    // synthesis. Only a new session, video or voice may try again.
    boolean unavailable(long revision, String videoId, String voice, String lang) {
        return failed != null && revision == failed.revision && videoId.equals(failed.videoId)
                && voice.equals(failed.voice) && lang.equals(failed.lang);
    }

    void fail(int slot, Job job) {
        if (active[slot] == job) failed = job;
    }

    int claim(Job job, boolean requested, long now) {
        if (unavailable(job.revision, job.videoId, job.voice, job.lang)) return -1;
        int free = -1;
        for (int i = 0; i < active.length; i++) {
            Job other = active[i];
            if (other == null) {
                if (free < 0) free = i;
            } else if (!requested || (other.videoId.equals(job.videoId)
                    && other.voice.equals(job.voice) && other.lang.equals(job.lang)
                    && (other.index == job.index || Math.abs(other.startMs - job.startMs) < distance))) {
                return -1;
            }
        }
        if (free >= 0) {
            active[free] = job;
            started = true;
            lastRequest = now;
        }
        return free;
    }

    boolean fetching(Job job) {
        for (Job current : active) if (job.equals(current)) return true;
        return false;
    }

    void complete(int slot, Job job, long now) {
        if (active[slot] != job) return;
        active[slot] = null;
        lastRequest = now;
    }
}
