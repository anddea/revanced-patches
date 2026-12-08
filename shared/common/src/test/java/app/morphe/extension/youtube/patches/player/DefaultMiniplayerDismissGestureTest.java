package app.morphe.extension.youtube.patches.player;

import static org.junit.Assert.*;

import android.content.res.Resources;
import android.util.DisplayMetrics;
import android.view.View;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;

import app.morphe.extension.youtube.shared.PlayerType;

public class DefaultMiniplayerDismissGestureTest {
    private final Map<Field, Object> saved = new LinkedHashMap<>();
    private final TestView watch = new TestView();
    private final TestView close = new TestView();

    private static final class TestView extends View {
        Runnable pending;
        int clicks;
        boolean attached = true;
        final DisplayMetrics metrics = new DisplayMetrics();
        final Resources resources = new Resources(null, null, null) {
            @Override public DisplayMetrics getDisplayMetrics() { return metrics; }
        };

        @Override public Resources getResources() { return resources; }
        TestView() { super(null); }
        @Override public boolean post(Runnable action) { pending = action; return true; }
        @Override public boolean isAttachedToWindow() { return attached; }
        @Override public boolean performClick() { clicks++; return true; }
    }

    private void state(Class<?> owner, String name, Object value) throws Exception {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        if (!saved.containsKey(field)) saved.put(field, field.get(null));
        field.set(null, value);
    }

    @Before
    public void startMinimizedSwipe() throws Exception {
        watch.metrics.density = 1f;
        state(PlayerType.class, "currentPlayerType", PlayerType.WATCH_WHILE_MINIMIZED);
        WeakReference<View> target = new WeakReference<>(close);
        state(DefaultMiniplayerDismissGesture.class, "modernClose", target);
        state(DefaultMiniplayerDismissGesture.class, "swipeTarget", target);
        state(DefaultMiniplayerDismissGesture.class, "downX", 0f);
        state(DefaultMiniplayerDismissGesture.class, "downY", 0f);
    }

    @After
    public void restoreState() throws Exception {
        for (Map.Entry<Field, Object> entry : saved.entrySet()) entry.getKey().set(null, entry.getValue());
    }

    private void finish(float x, float y) throws Exception {
        Method finish = DefaultMiniplayerDismissGesture.class.getDeclaredMethod(
                "finishSwipe", View.class, float.class, float.class);
        finish.setAccessible(true);
        finish.invoke(null, watch, x, y);
    }

    @Test
    public void downwardSwipeDefersNativeCloseUntilAfterDispatch() throws Exception {
        finish(0, 40);
        assertEquals(0, close.clicks);
        assertNotNull(watch.pending);
        watch.pending.run();
        assertEquals(1, close.clicks);
    }

    @Test
    public void nativeDismissalBeforeCallbackDoesNotCloseAgain() throws Exception {
        finish(0, 40);
        state(PlayerType.class, "currentPlayerType", PlayerType.WATCH_WHILE_SLIDING_MINIMIZED_DISMISSED);
        watch.pending.run();
        assertEquals(0, close.clicks);
    }

    @Test
    public void horizontalShortAndUpwardGesturesDoNotClose() throws Exception {
        for (float[] point : new float[][]{{40, 40}, {0, 20}, {0, -50}}) {
            startMinimizedSwipe();
            finish(point[0], point[1]);
            assertNull(watch.pending);
        }
    }

    @Test
    public void gestureThresholdUsesWatchWindowDensity() throws Exception {
        watch.metrics.density = 2f;
        finish(0, 40);
        assertNull(watch.pending);
        startMinimizedSwipe();
        watch.metrics.density = 2f;
        finish(0, 70);
        assertNotNull(watch.pending);
    }

    @Test
    public void detachedWatchLayoutDoesNotClose() throws Exception {
        finish(0, 40);
        watch.attached = false;
        watch.pending.run();
        assertEquals(0, close.clicks);
    }

    @Test
    public void replacingControlsBeforeCallbackDoesNotClickStaleButton() throws Exception {
        finish(0, 40);
        state(DefaultMiniplayerDismissGesture.class, "modernClose", new WeakReference<>(new TestView()));
        watch.pending.run();
        assertEquals(0, close.clicks);
    }
}
