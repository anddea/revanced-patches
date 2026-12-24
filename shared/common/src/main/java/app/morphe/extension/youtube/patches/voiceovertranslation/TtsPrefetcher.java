/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Copyright (C) 2026 anddea
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - Morphe (https://github.com/MorpheApp)
 * - anddea (https://github.com/anddea)
 * - COOLak (https://github.com/COOLak)
 *
 * See the included NOTICE file for GPLv3 §7(b) and §7(c) terms that apply to this code.
 */

package app.morphe.extension.youtube.patches.voiceovertranslation;

import app.morphe.extension.youtube.settings.VoiceOverTranslationGoogleSettings;
import androidx.annotation.GuardedBy;
import androidx.annotation.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;

import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;

/**
 * Background prefetcher that synthesizes upcoming TTS audio into {@link TtsCache} ahead of
 * playback. Throttles by distance from the play head: aggressive for the next 30s, moderate
 * out to 60s, slow for everything further, with exponential backoff on server errors.
 */
final class TtsPrefetcher {

    // Adaptive delay tiers based on segment distance (time) from play head.
    private static final int DISTANCE_IMMEDIATE_MS = 30_000;
    private static final int DISTANCE_NEAR_MS      = 60_000;

    // Minimum distance of the nearest segment to the current time to skip prefetch waiting.
    private static final int DISTANCE_PREFETCH_IGNORE = 10_000;

    private static final int DELAY_IMMEDIATE_MS  = 200;
    private static final int DELAY_NEAR_MS       = 1_000;
    private static final int DELAY_BACKGROUND_MS = 4_000;
    private static final int DELAY_IDLE_MS       = 60_000;

    // Backoff constants for handling server-side rate limits/errors.
    private static final int BACKOFF_MIN_MS      = 5_000;
    private static final int BACKOFF_MAX_MS      = 60_000; // Cap at 1 minute.
    private static final float BACKOFF_FACTOR    = 1.5f;

    private static final Object lock = new Object();

    @GuardedBy("lock")
    private static String currentVideoId = "";
    @GuardedBy("lock")
    private static List<TranscriptSegment> currentSegments = Collections.emptyList();
    @GuardedBy("lock")
    private static long currentVideoTimeMs;
    @GuardedBy("lock")
    private static long revision;
    @GuardedBy("lock")
    private static long rescan;
    @GuardedBy("lock")
    private static boolean running;
    @GuardedBy("lock")
    private static boolean waiting;
    @GuardedBy("lock")
    private static int currentBackoffMs;
    @GuardedBy("lock")
    private static volatile CountDownLatch loadingLatch;

    @GuardedBy("lock")
    private static final EdgeFetchQueue requests = new EdgeFetchQueue(DISTANCE_PREFETCH_IGNORE);

    private record NextFetch(int index, int distance, TranscriptSegment seg) {}

    static void updateVideo(String videoId, List<TranscriptSegment> segments) {
        synchronized (lock) {
            if (!videoId.equals(currentVideoId)) {
                loadingLatch = new CountDownLatch(1);
                revision++;
                currentVideoTimeMs = 0;
                currentBackoffMs = 0;
            }
            // Later translation batches replace the list while the same
            // utterance is in flight. Keep its position and server backoff.
            rescan++;
            currentVideoId = videoId;
            currentSegments = Collections.unmodifiableList(segments);
            if (running) {
                lock.notifyAll();
            } else {
                startBackgroundThread();
            }
        }
    }

    static void clear() {
        synchronized (lock) {
            if (loadingLatch != null) {
                loadingLatch.countDown();
                loadingLatch = null;
            }
            revision++;
            rescan++;
            currentVideoId = "";
            currentSegments = Collections.emptyList();
            currentVideoTimeMs = 0;
            lock.notifyAll();
        }
    }

    static void updateTime(long timeMs) {
        synchronized (lock) {
            currentVideoTimeMs = timeMs;
            if (waiting) {
                lock.notifyAll();
            }
        }
    }

    static boolean fetching(String video, int index, long start, String voice, String lang, String text) {
        synchronized (lock) {
            return index >= 0 && index < currentSegments.size() && text.equals(currentSegments.get(index).text)
                    && requests.fetching(new EdgeFetchQueue.Job(revision, video, index, start, voice, lang, text));
        }
    }

    static boolean unavailable(String videoId, String voice, String lang) {
        synchronized (lock) {
            return requests.unavailable(revision, videoId, voice, lang);
        }
    }

    static void triggerRescan() {
        synchronized (lock) {
            rescan++;
            if (running) {
                lock.notifyAll();
            }
        }
    }

    @GuardedBy("lock")
    private static void startBackgroundThread() {
        running = true;
        Utils.runOnBackgroundThread(() -> {
            try {
                runPrefetchLoop();
            } finally {
                synchronized (lock) {
                    running = false;
                }
            }
        });
    }

    private static void runPrefetchLoop() {

        while (!Thread.currentThread().isInterrupted()) {
            String videoId;
            List<TranscriptSegment> segments;
            final long timeMs;
            final long requestRevision, scan;
            synchronized (lock) {
                videoId = currentVideoId;
                segments = currentSegments;
                timeMs = currentVideoTimeMs;
                requestRevision = revision;
                scan = rescan;
            }

            if (videoId.isEmpty() || segments.isEmpty()
                    || !VoiceOverTranslationGoogleSettings.googleVotEnabled.getValue()
                    || !VoiceOverTranslationGoogleSettings.googleVotSessionEnabled.getValue()
                    || VoiceOverTranslationGoogleSettings.googleVotUseNativeTts.getValue()) {
                if (waitOnLock(DELAY_IDLE_MS, scan)) return;
                continue;
            }

            String voiceLang = GoogleVoiceOverTranslationPatch.resolveTargetLang();
            String voice = VoiceCatalog.resolve(voiceLang, VoiceOverTranslationGoogleSettings.googleVotTtsVoiceType.getValue());

            if (voice == null) {
                if (waitOnLock(DELAY_IDLE_MS, scan)) return;
                continue;
            }

            NextFetch next = findNextToFetch(videoId, segments, timeMs, voice, voiceLang);
            if (next == null) {
                if (waitOnLock(DELAY_IDLE_MS, scan)) return;
            } else {
                EdgeFetchQueue.Job job = new EdgeFetchQueue.Job(requestRevision, videoId, next.index,
                        next.seg.startMs, voice, voiceLang, next.seg.text);
                final long remaining;
                final int slot;
                synchronized (lock) {
                    final int delay;
                    if (scan != rescan) continue;
                    boolean requested = GoogleSpeech.requestedIndex(videoId, segments, voice, voiceLang) == next.index;
                    final long distanceMs = requested ? 0 : Math.abs(next.seg.startMs - timeMs);
                    if (currentBackoffMs > 0) {
                        delay = currentBackoffMs;
                    } else if (distanceMs <= DISTANCE_IMMEDIATE_MS) {
                        delay = DELAY_IMMEDIATE_MS;
                    } else if (distanceMs <= DISTANCE_NEAR_MS) {
                        delay = DELAY_NEAR_MS;
                    } else {
                        delay = DELAY_BACKGROUND_MS;
                    }

                    if (loadingLatch != null) {
                        // If resuming a previously watched video from a prior app session
                        // (no in memory TTS), then this may use the wrong video time.
                        // But the prefetch will still block until at least the captions
                        // and translations are ready.
                        if (distanceMs > DISTANCE_PREFETCH_IGNORE) {
                            Logger.printDebug(() -> "Counting down prefetch latch early, " +
                                    "first segment distance: " + distanceMs);
                            loadingLatch.countDown();
                            loadingLatch = null;
                        }
                    }
                    long now = System.nanoTime() / 1_000_000;
                    remaining = requests.waitMs(now, delay);
                    boolean urgent = requested && currentBackoffMs == 0;
                    slot = remaining == 0 ? requests.claim(job, urgent, now) : -1;
                }
                if (slot < 0) {
                    // Completion and a new renderer demand both invalidate the scan.
                    if (waitOnLock(remaining > 0 ? remaining : DELAY_IDLE_MS, scan)) return;
                    continue;
                }
                Utils.runOnBackgroundThread(() -> runFetch(slot, job, next.seg));
            }
        }
    }

    @GuardedBy("lock")
    private static boolean current(EdgeFetchQueue.Job job, TranscriptSegment segment) {
        return job.revision() == revision && job.videoId().equals(currentVideoId)
                && job.index() < currentSegments.size() && segment.equals(currentSegments.get(job.index()));
    }

    private static void runFetch(int slot, EdgeFetchQueue.Job job, TranscriptSegment segment) {
        boolean success = false;
        try {
            synchronized (lock) {
                if (!current(job, segment) || unavailable(job.videoId(), job.voice(), job.lang())) return;
            }
            TtsEngine engine = slot == 0 ? TtsEngine.INSTANCE : TtsEngine.SEEK;
            success = fetch(engine, job, segment);
            if (!success) {
                synchronized (lock) {
                    if (!current(job, segment)) return;
                    requests.fail(slot, job);
                }
                Utils.runOnMainThread(() -> {
                    final TranscriptSegment failed;
                    synchronized (lock) {
                        if (!current(job, segment)) return;
                        failed = currentSegments.get(job.index());
                    }
                    GoogleVoiceOverTranslationPatch.onEdgeStartupFailure(job.videoId(), failed, job.voice(), job.lang());
                });
            }
        } finally {
            synchronized (lock) {
                requests.complete(slot, job, System.nanoTime() / 1_000_000);
                rescan++;
                lock.notifyAll();
                if (current(job, segment)) {
                    if (loadingLatch != null) {
                        loadingLatch.countDown();
                        loadingLatch = null;
                    }
                    if (success) {
                        currentBackoffMs = Math.max(0, currentBackoffMs - 500);
                    } else if (currentBackoffMs == 0) {
                        currentBackoffMs = BACKOFF_MIN_MS;
                    } else {
                        currentBackoffMs = (int) Math.min(BACKOFF_MAX_MS, currentBackoffMs * BACKOFF_FACTOR);
                    }
                }
            }
        }
    }

    /** @return true if interrupted (caller should stop the loop). */
    private static boolean waitOnLock(long millis, long scan) {
        synchronized (lock) {
            // A seek may request a specific line between the scan and wait.
            if (scan != rescan) return false;
            waiting = true;
            try {
                lock.wait(millis);
                return false;
            } catch (InterruptedException ex) {
                GoogleVoiceOverTranslationPatch.logError(() -> "Prefetch thread interrupted", ex);
                Thread.currentThread().interrupt();
                return true;
            } finally {
                waiting = false;
            }
        }
    }

    @Nullable
    private static NextFetch findNextToFetch(String videoId, List<TranscriptSegment> segments,
                                             long timeMs, String voice, String lang) {
        int wanted = GoogleSpeech.requestedIndex(videoId, segments, voice, lang);
        if (wanted >= 0) return new NextFetch(wanted, 0, segments.get(wanted));
        final int segmentsSize = segments.size();
        int firstFutureIndex = segmentsSize;

        // A seek can land inside the caption that is holding playback. Use the
        // same boundary as checkStartupReady so it cannot wait behind later lines.
        for (int i = 0; i < segmentsSize; i++) {
            TranscriptSegment seg = segments.get(i);
            if (seg.endMs > timeMs) {
                if (firstFutureIndex == segmentsSize) {
                    firstFutureIndex = i;
                }
                // A failed translation batch leaves segments in the source language; skip them
                // so we don't cache source-language TTS while the user expects the target language.
                if (TranscriptFetcher.isSpokenLanguageDifferent(lang, seg.lang)) continue;
                if (TtsCache.notCached(videoId, i, voice, lang, seg.text)) {
                    return new NextFetch(i, i - firstFutureIndex, seg);
                }
            }
        }

        // Priority 2: Past segments (for loops/seeks), closest to playhead first.
        for (int i = firstFutureIndex - 1; i >= 0; i--) {
            TranscriptSegment seg = segments.get(i);
            if (TranscriptFetcher.isSpokenLanguageDifferent(lang, seg.lang)) continue;
            if (TtsCache.notCached(videoId, i, voice, lang, seg.text)) {
                return new NextFetch(i, firstFutureIndex - i, seg);
            }
        }

        return null;
    }

    private static boolean fetch(TtsEngine engine, EdgeFetchQueue.Job job, TranscriptSegment seg) {
        String videoId = job.videoId(), voice = job.voice(), lang = job.lang();
        int index = job.index();
        try {
            final long start = System.currentTimeMillis();
            final byte[] data = engine.prefetch(seg.text, voice, lang);
            if (data.length > 0) {
                synchronized (lock) {
                    // Drop stale results; only the current transcript may receive cached audio.
                    if (!current(job, seg)
                            || !VoiceOverTranslationGoogleSettings.googleVotEnabled.getValue() || !VoiceOverTranslationGoogleSettings.googleVotSessionEnabled.getValue()
                            || VoiceOverTranslationGoogleSettings.googleVotUseNativeTts.getValue()
                            || !lang.equals(GoogleVoiceOverTranslationPatch.resolveTargetLang())
                            || !voice.equals(VoiceCatalog.resolve(lang, VoiceOverTranslationGoogleSettings.googleVotTtsVoiceType.getValue()))) {
                        return true; // Not a server failure: do not increase retry backoff.
                    }
                    TtsCache.put(videoId, index, voice, lang, seg.text, data);
                    currentSegments.get(index).durationMs = TtsEngine.mp3DurationMs(data.length);
                }
                final int textSubstringLength = 30;
                Logger.printDebug(() -> "prefetched TTS: " + videoId
                        + " segment: " + index + " fetchTime: "
                        + (System.currentTimeMillis() - start) + "ms text: "
                        + (seg.text.length() > textSubstringLength ? seg.text
                        .substring(0, textSubstringLength).concat("...") : seg.text));
                Utils.runOnMainThread(() -> {
                    if (videoId.equals(app.morphe.extension.youtube.shared.VideoInformation.getVideoId())) {
                        GoogleVoiceOverTranslationPatch.checkStartupReady();
                    }
                });
                return true;
            }
            return false;
        } catch (Exception ex) {
            GoogleVoiceOverTranslationPatch.logError(() -> "Prefetch failed for segment " + index, ex);
            return false;
        }
    }
}
