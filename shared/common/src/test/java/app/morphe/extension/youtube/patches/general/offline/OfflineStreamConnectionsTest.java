package app.morphe.extension.youtube.patches.general.offline;

import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Field;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import org.junit.Test;

public class OfflineStreamConnectionsTest {
    @Test
    public void saturatedServerRejectsExtraWorkInsteadOfQueuingOrCreatingMoreThreads() throws Exception {
        Field field = OfflineStreamSource.class.getDeclaredField("CONNECTIONS");
        field.setAccessible(true);
        ThreadPoolExecutor workers = (ThreadPoolExecutor) field.get(null);
        CountDownLatch started = new CountDownLatch(8);
        CountDownLatch release = new CountDownLatch(1);
        CountDownLatch finished = new CountDownLatch(8);
        try {
            for (int i = 0; i < 8; i++) {
                workers.execute(() -> {
                    started.countDown();
                    try {
                        release.await();
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                    } finally {
                        finished.countDown();
                    }
                });
            }
            assertTrue(started.await(5, TimeUnit.SECONDS));
            assertThrows(RejectedExecutionException.class, () -> workers.execute(() -> {}));
            assertTrue(workers.getQueue().isEmpty());
        } finally {
            release.countDown();
            assertTrue(finished.await(5, TimeUnit.SECONDS));
        }
    }
}
