/*
 * Copyright (C) 2026 lavinhoque33
 * Licensed under the GNU General Public License v3.0 or later.
 * Written by lavinhoque33, 2026-11-16.
 * Modified by lavinhoque33.
 */
package app.morphe.extension.youtube.patches.player;

import static org.junit.Assert.*;

import android.graphics.Point;
import android.graphics.Rect;
import android.view.MotionEvent;
import android.view.View;

import org.junit.Test;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import app.morphe.extension.youtube.patches.player.PlayerPatch.TimestampClickListener;

public class TimestampClickListenerTest {
    private static final class TimestampView extends View {
        OnClickListener listener;
        Runnable pending;

        TimestampView() {
            super(null);
        }

        @Override
        public void setOnClickListener(OnClickListener listener) {
            this.listener = listener;
        }

        @Override
        public boolean performClick() {
            if (listener == null) return false;
            listener.onClick(this);
            return true;
        }

        @Override
        public boolean getGlobalVisibleRect(Rect bounds, Point offset) {
            bounds.left = 20;
            bounds.top = 80;
            bounds.right = 180;
            bounds.bottom = 100;
            return true;
        }

        @Override
        public View getRootView() {
            return this;
        }

        @Override
        public void getLocationOnScreen(int[] location) {
            location[0] = 0;
            location[1] = 20;
        }

        @Override
        public void setTag(int key, Object value) {
            throw new AssertionError("Timestamp binding must not depend on resource tag keys");
        }

        @Override
        public Object getTag(int key) {
            throw new AssertionError("Timestamp lookup must not depend on resource tag keys");
        }

        @Override
        public boolean postDelayed(Runnable action, long delayMillis) {
            pending = action;
            return true;
        }

        @Override
        public boolean removeCallbacks(Runnable action) {
            assertSame(pending, action);
            pending = null;
            return true;
        }
    }

    @Test
    public void bindsBeforeAnyContextOrResourcesAreAvailable() {
        TimestampView view = new TimestampView();
        AtomicReference<View> clicked = new AtomicReference<>();

        TimestampClickListener.bind(view, clicked::set, true);

        assertSame(view.listener, TimestampClickListener.find(view));
        view.listener.onClick(view);
        assertSame(view, clicked.get());
    }

    @Test
    public void disabledAndNullBindingsRemoveRetainedListeners() {
        TimestampView view = new TimestampView();
        View.OnClickListener original = clicked -> {};
        TimestampClickListener.bind(view, original, true);

        TimestampClickListener.bind(view, original, false);
        assertNull(TimestampClickListener.find(view));
        assertSame(original, view.listener);

        TimestampClickListener.bind(view, original, true);
        TimestampClickListener.bind(view, null, true);
        assertNull(TimestampClickListener.find(view));
        assertNull(view.listener);
    }

    @Test
    public void separateTimestampViewsKeepTheirOwnNativeActions() {
        TimestampView first = new TimestampView();
        TimestampView second = new TimestampView();
        AtomicInteger clicks = new AtomicInteger();
        TimestampClickListener.bind(first, view -> clicks.addAndGet(1), true);
        TimestampClickListener.bind(second, view -> clicks.addAndGet(10), true);

        TimestampClickListener.find(first).onClick(first);
        TimestampClickListener.find(second).onClick(second);
        assertEquals(11, clicks.get());
    }

    @Test
    public void progressLineTouchIsConsumedUntilReleaseEvenWhenMovedOntoTimestamp() {
        TimestampView view = new TimestampView();
        TimestampClickListener.bind(view, clicked -> fail("Unexpected native click"), true);
        TimestampClickListener listener = TimestampClickListener.find(view);

        assertTrue(listener.consumeTouch(MotionEvent.ACTION_DOWN, 120, 100, 120));
        assertTrue(listener.consumeTouch(MotionEvent.ACTION_MOVE, 110, 100, 120));
        assertTrue(listener.consumeTouch(MotionEvent.ACTION_UP, 110, 100, 120));
        assertNull(view.pending);

        assertFalse(listener.consumeTouch(MotionEvent.ACTION_DOWN, 110, 100, 120));
        assertFalse(listener.consumeTouch(MotionEvent.ACTION_UP, 110, 100, 120));
    }

    @Test
    public void timestampGestureRemainsAcceptedWhenMovingOutsideText() {
        TimestampView view = new TimestampView();
        TimestampClickListener.bind(view, clicked -> {}, true);
        TimestampClickListener listener = TimestampClickListener.find(view);

        assertNotNull(listener);
        assertFalse(listener.consumeTouch(MotionEvent.ACTION_DOWN, 100, 100, 120));
        assertFalse(listener.consumeTouch(MotionEvent.ACTION_MOVE, 125, 100, 120));
        assertFalse(listener.consumeTouch(MotionEvent.ACTION_UP, 125, 100, 120));

        assertTrue(listener.consumeTouch(MotionEvent.ACTION_DOWN, 99, 100, 120));
        assertTrue(listener.consumeTouch(MotionEvent.ACTION_CANCEL, 99, 100, 120));
        assertFalse(listener.consumeTouch(MotionEvent.ACTION_DOWN, 119, 100, 120));
    }

    @Test
    public void forwardedProgressLineClickCannotOpenMenuOrInvokeNativeAction() {
        TimestampView view = new TimestampView();
        TimestampClickListener.bind(view, clicked -> fail("Unexpected native click"), true);
        TimestampClickListener.find(view).setMenuText(view);

        TimestampClickListener.onSeekbarTouch(MotionEvent.ACTION_DOWN, 125);
        TimestampClickListener.onSeekbarTouch(MotionEvent.ACTION_UP, 125);
        assertFalse(TimestampClickListener.performSeekbarClick(view));
        assertNull(view.pending);

        // Moving onto the timestamp before releasing must not turn a seekbar tap into a menu tap.
        TimestampClickListener.onSeekbarTouch(MotionEvent.ACTION_DOWN, 125);
        TimestampClickListener.onSeekbarTouch(MotionEvent.ACTION_UP, 110);
        assertFalse(TimestampClickListener.performSeekbarClick(view));
        assertNull(view.pending);
    }

    @Test
    public void forwardedTimestampTapOpensMenuAndDoubleTapInvokesNativeAction() {
        TimestampView view = new TimestampView();
        AtomicInteger clicks = new AtomicInteger();
        TimestampClickListener.bind(view, clicked -> clicks.incrementAndGet(), true);
        TimestampClickListener.find(view).setMenuText(view);

        TimestampClickListener.onSeekbarTouch(MotionEvent.ACTION_DOWN, 110);
        TimestampClickListener.onSeekbarTouch(MotionEvent.ACTION_UP, 110);
        assertTrue(TimestampClickListener.performSeekbarClick(view));
        Runnable pending = view.pending;
        assertNotNull(pending);
        assertEquals(0, clicks.get());

        TimestampClickListener.onSeekbarTouch(MotionEvent.ACTION_DOWN, 125);
        TimestampClickListener.onSeekbarTouch(MotionEvent.ACTION_UP, 125);
        assertFalse(TimestampClickListener.performSeekbarClick(view));
        assertSame(pending, view.pending);

        TimestampClickListener.onSeekbarTouch(MotionEvent.ACTION_DOWN, 110);
        TimestampClickListener.onSeekbarTouch(MotionEvent.ACTION_UP, 110);
        assertTrue(TimestampClickListener.performSeekbarClick(view));
        assertNull(view.pending);
        assertEquals(1, clicks.get());
    }

    @Test
    public void forwardedClicksOnUnmodifiedControlsKeepNativeBehavior() {
        TimestampView view = new TimestampView();
        AtomicInteger clicks = new AtomicInteger();
        TimestampClickListener.bind(view, clicked -> clicks.incrementAndGet(), true);

        TimestampClickListener.onSeekbarTouch(MotionEvent.ACTION_DOWN, 125);
        TimestampClickListener.onSeekbarTouch(MotionEvent.ACTION_UP, 125);
        assertTrue(TimestampClickListener.performSeekbarClick(view));
        assertEquals(1, clicks.get());

        TimestampClickListener.bind(view, clicked -> clicks.incrementAndGet(), false);
        assertTrue(TimestampClickListener.performSeekbarClick(view));
        assertEquals(2, clicks.get());
    }

    @Test
    public void forwardedTimestampClickRequiresReleaseInsideTextAndAnUncancelledGesture() {
        TimestampView view = new TimestampView();
        TimestampClickListener.bind(view, clicked -> fail("Unexpected native click"), true);
        TimestampClickListener.find(view).setMenuText(view);

        TimestampClickListener.onSeekbarTouch(MotionEvent.ACTION_DOWN, 110);
        TimestampClickListener.onSeekbarTouch(MotionEvent.ACTION_UP, 125);
        assertFalse(TimestampClickListener.performSeekbarClick(view));

        TimestampClickListener.onSeekbarTouch(MotionEvent.ACTION_DOWN, 110);
        TimestampClickListener.onSeekbarTouch(MotionEvent.ACTION_CANCEL, 110);
        assertFalse(TimestampClickListener.performSeekbarClick(view));
        assertNull(view.pending);
    }
}
