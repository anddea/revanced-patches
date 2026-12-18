/* SPDX-License-Identifier: GPL-3.0-only */
package app.morphe.extension.youtube.patches.voiceovertranslation;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import org.junit.Test;
import static org.junit.Assert.*;

public class TtsCacheTest {
    @Test public void completingTheRequestWakesTheRendererWithExactlyItsOwnSpeech() throws Exception {
        String id = "cache-event-" + System.nanoTime();
        byte[] expected = {2, 3, 4};
        CountDownLatch waiting = new CountDownLatch(1);
        FutureTask<byte[]> pending = new FutureTask<>(() -> {
            synchronized (TtsCache.class) {
                waiting.countDown();
                for (;;) {
                    byte[] data = TtsCache.get(id, 3, "voice", "ru", "desired");
                    if (data != null) return data;
                    TtsCache.class.wait();
                }
            }
        });
        Thread consumer = new Thread(pending);
        consumer.start();
        try {
            assertTrue(waiting.await(2, TimeUnit.SECONDS));
            TtsCache.put(id, 3, "voice", "ru", "outdated", new byte[]{1});
            TtsCache.put(id, 2, "voice", "ru", "desired", new byte[]{1});
            TtsCache.put(id, 3, "other", "ru", "desired", new byte[]{1});
            assertNull(TtsCache.get(id, 3, "voice", "ru", "desired"));
            TtsCache.put(id, 3, "voice", "ru", "desired", expected);
            assertArrayEquals(expected, pending.get(2, TimeUnit.SECONDS));
        } finally {
            pending.cancel(true);
            consumer.join(2000);
            assertFalse(consumer.isAlive());
        }
    }
}
