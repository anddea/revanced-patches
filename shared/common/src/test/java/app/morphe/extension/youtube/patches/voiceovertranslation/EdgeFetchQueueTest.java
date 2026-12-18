/* SPDX-License-Identifier: GPL-3.0-only */
package app.morphe.extension.youtube.patches.voiceovertranslation;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class EdgeFetchQueueTest {
    private final EdgeFetchQueue queue = new EdgeFetchQueue(10000);
    private final EdgeFetchQueue.Job old = job(0, 0);
    private final EdgeFetchQueue.Job seek = job(50, 120000);

    private static EdgeFetchQueue.Job job(int index, long position) {
        return new EdgeFetchQueue.Job(1, "a", index, position, "voice", "ru", "hello");
    }

    @Test public void aPendingSeekMustMatchEveryFieldOfTheActiveRequest() {
        assertEquals(false, queue.fetching(old));
        assertEquals(0, queue.claim(old, false, 100));
        assertEquals(1, queue.claim(seek, true, 300));
        assertEquals(true, queue.fetching(job(0, 0)));
        assertEquals(true, queue.fetching(job(50, 120000)));
        assertEquals(false, queue.fetching(new EdgeFetchQueue.Job(2, "a", 0, 0, "voice", "ru", "hello")));
        assertEquals(false, queue.fetching(job(0, 1)));
        assertEquals(false, queue.fetching(new EdgeFetchQueue.Job(1, "a", 0, 0, "voice", "ru", "changed")));
        queue.complete(1, seek, 450);
        assertEquals(false, queue.fetching(seek));
        assertEquals(true, queue.fetching(old));
    }

    @Test public void cannotStartTwoSpeculativeRequests() {
        assertEquals(0, queue.claim(old, false, 100));
        assertEquals(-1, queue.claim(seek, false, 500));
        assertEquals(1, queue.claim(seek, true, 500));
    }

    @Test public void retriesAndAdjacentCuesUseOneConnection() {
        assertEquals(0, queue.claim(old, false, 100));
        assertEquals(-1, queue.claim(job(0, 0), true, 300));
        // A transcript can receive another translated page while this
        // same line is in flight. Do not send the sentence twice.
        var refresh = new EdgeFetchQueue.Job(2, "a", 0, 0, "voice", "ru", "hello");
        assertEquals(-1, queue.claim(refresh, true, 300));
        assertEquals(-1, queue.claim(job(0, 35000), true, 300));
        assertEquals(-1, queue.claim(job(1, 9999), true, 300));
        assertEquals(1, queue.claim(job(1, 10000), true, 300));
    }

    @Test public void admissionIsBoundedDuringRepeatedSeeks() {
        assertEquals(0, queue.claim(old, false, 100));
        assertEquals(1, queue.claim(seek, true, 300));
        EdgeFetchQueue.Job third = job(111, 270000);
        assertEquals(-1, queue.claim(third, true, 600));
        queue.complete(0, old, 800);
        assertEquals(-1, queue.claim(third, false, 1000));
        assertEquals(-1, queue.claim(seek, true, 1000));
        assertEquals(0, queue.claim(third, true, 1000));
    }

    @Test public void aLateCompletionCannotFreeAnotherRequest() {
        assertEquals(0, queue.claim(old, true, 100));
        queue.complete(0, job(0, 0), 500);
        assertEquals(-1, queue.claim(seek, false, 700));
        queue.complete(0, old, 800);
        assertEquals(0, queue.claim(seek, false, 1000));
        queue.complete(0, old, 1500);
        assertEquals(-1, queue.claim(old, false, 2000));
    }

    @Test public void throttleIncludesBothStartsAndCompletions() {
        assertEquals(0, queue.waitMs(0, 200));
        assertEquals(0, queue.claim(old, false, 3000));
        assertEquals(1, queue.waitMs(3199, 200));
        assertEquals(0, queue.waitMs(3200, 200));
        assertEquals(1, queue.claim(seek, true, 3200));
        assertEquals(200, queue.waitMs(3200, 200));
        queue.complete(1, seek, 3400);
        assertEquals(4999, queue.waitMs(3401, 5000));
        queue.complete(0, old, 3700);
        assertEquals(1, queue.waitMs(8699, 5000));
        assertEquals(0, queue.waitMs(8700, 5000));
        assertEquals(0, queue.claim(job(3, 3000), false, 8700));
    }

    @Test public void changedVoiceLanguageOrVideoIsNotTheSameJob() {
        assertEquals(0, queue.claim(old, true, 100));
        for (EdgeFetchQueue.Job next : new EdgeFetchQueue.Job[] {
                new EdgeFetchQueue.Job(2, "b", 0, 0, "voice", "ru", "hello"),
                new EdgeFetchQueue.Job(1, "a", 0, 0, "other", "ru", "hello"),
                new EdgeFetchQueue.Job(1, "a", 0, 0, "voice", "en", "hello")
        }) {
            assertEquals(1, queue.claim(next, true, 300));
            queue.complete(1, next, 400);
        }
    }

    @Test public void aFailedTurnCannotBeResubmittedByPlaybackOrADistantSeek() {
        assertEquals(0, queue.claim(old, false, 10));
        queue.fail(0, job(0, 0));
        assertEquals(false, queue.unavailable(1, "a", "voice", "ru"));
        queue.fail(0, old);
        queue.complete(0, old, 11);
        assertEquals(true, queue.unavailable(1, "a", "voice", "ru"));
        assertEquals(-1, queue.claim(old, false, 20000));
        assertEquals(-1, queue.claim(seek, true, 80000));
        assertEquals(false, queue.unavailable(1, "b", "voice", "ru"));
        assertEquals(false, queue.unavailable(1, "a", "other", "ru"));
        assertEquals(false, queue.unavailable(1, "a", "voice", "en"));
        var retry = new EdgeFetchQueue.Job(2, "a", 0, 0, "voice", "ru", "hello");
        assertEquals(0, queue.claim(retry, false, 81000));
        queue.fail(0, old);
        assertEquals(false, queue.unavailable(2, "a", "voice", "ru"));
    }

    @Test public void throttleExpiresAndNearbyPositivePositionsShareASlot() {
        assertEquals(0, queue.claim(job(7, 63000), false, 100));
        assertEquals(0, queue.waitMs(5100, 200));
        assertEquals(-1, queue.claim(job(5, 53001), true, 5100));
        assertEquals(1, queue.claim(job(9, 73000), true, 5100));
    }
}
