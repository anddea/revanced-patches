/* SPDX-License-Identifier: GPL-3.0-only */
package app.morphe.extension.youtube.patches.voiceovertranslation;

import static org.junit.Assert.*;

import org.junit.Test;

public class TranscriptTranslatorTest {
    @Test public void onlyTheLatestSeekOverridesTheStaleClock() {
        var batches = new TranscriptTranslator.GoogleBatches();
        assertEquals(711, batches.nextPosition(711));
        batches.seek(1940340);
        batches.seek(880100);
        assertEquals(880100, batches.nextPosition(821));
        assertEquals(885000, batches.nextPosition(885000));
    }

    @Test public void aSeekToZeroIsValidAndCannotLeakToAnotherVideo() {
        var batches = new TranscriptTranslator.GoogleBatches();
        batches.seek(0);
        batches.seek(-1);
        assertEquals(1580, new TranscriptTranslator.GoogleBatches().nextPosition(1580));
        assertEquals(0, batches.nextPosition(7770));
    }

    @Test public void aRejectedMethodStopsTheQueueButATransientFailureDoesNot() {
        for (int code : new int[] {401, 402, 403, 405, 429}) {
            assertTrue(TranscriptTranslator.GoogleBatches.rejected(code));
        }
        for (int code : new int[] {200, 400, 404, 406, 408, 500, 503}) {
            assertFalse(TranscriptTranslator.GoogleBatches.rejected(code));
        }
    }

    @Test public void redirectsAreTerminalAndDistinctFromHttpErrors() {
        for (int code : new int[] {300, 301, 302, 303, 307, 308}) {
            assertTrue(TranscriptTranslator.GoogleBatches.redirect(code));
            assertTrue(TranscriptTranslator.GoogleBatches.rejected(code));
        }
        for (int code : new int[] {200, 299, 304, 305, 306, 309, 405, 429, 500}) {
            assertFalse(TranscriptTranslator.GoogleBatches.redirect(code));
        }
    }

    @Test public void paceOnlyDistantOrExpiredText() {
        assertFalse(TranscriptTranslator.GoogleBatches.distant(10000, 10000, 70000));
        assertFalse(TranscriptTranslator.GoogleBatches.distant(10000, 70000, 82000));
        assertTrue(TranscriptTranslator.GoogleBatches.distant(10000, 70001, 82000));
        assertTrue(TranscriptTranslator.GoogleBatches.distant(10000, 0, 10000));
        assertFalse(TranscriptTranslator.GoogleBatches.distant(10000, 0, 10001));
    }

    @Test(timeout = 3000) public void pendingDemandCannotMissTheWakeup() throws Exception {
        var batch = new TranscriptTranslator.GoogleBatches();
        batch.seek(0);
        batch.pace();
        assertEquals(0, batch.nextPosition(441));
        batch.stop();
        batch.pace();
    }

    @Test(timeout = 5000) public void seekingAndClosingWakeTheBackgroundQueue() throws Exception {
        for (boolean stop : new boolean[]{false, true}) {
            var batch = new TranscriptTranslator.GoogleBatches();
            var ready = new java.util.concurrent.CountDownLatch(1);
            var task = new java.util.concurrent.FutureTask<>(() -> {
                synchronized (batch) {
                    ready.countDown();
                    batch.pace();
                    return batch.nextPosition(333);
                }
            });
            var worker = new Thread(task);
            worker.start();
            try {
                assertTrue(ready.await(1, java.util.concurrent.TimeUnit.SECONDS));
                if (stop) batch.stop();
                else batch.seek(90000);
                assertEquals(stop ? 333 : 90000, task.get(1, java.util.concurrent.TimeUnit.SECONDS).longValue());
            } finally {
                worker.interrupt();
                worker.join(500);
            }
        }
    }

    @Test public void stoppingDisconnectsOnlyTheCurrentPostAndPreventsNewWrites() {
        var queue = new TranscriptTranslator.GoogleBatches();
        class Connection extends java.net.HttpURLConnection {
            int closes;
            Connection() { super(null); }
            @Override public void connect() { fail(); }
            @Override public boolean usingProxy() { return false; }
            @Override public void disconnect() { closes++; }
        }
        var old = new Connection();
        var live = new Connection();
        assertTrue(queue.begin(old));
        queue.finish(old);
        assertTrue(queue.begin(live));
        queue.finish(old);
        queue.seek(1200);
        assertEquals(0, live.closes);
        queue.stop();
        queue.stop();
        assertEquals(1, live.closes);
        assertEquals(0, old.closes);
        assertFalse(queue.begin(old));
    }
}
