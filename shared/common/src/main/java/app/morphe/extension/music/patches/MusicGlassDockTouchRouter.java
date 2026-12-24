/*
 * Copyright (C) 2026 lavinhoque33
 * Licensed under the GNU General Public License v3.0.
 * Written by lavinhoque33, 2026-12-04.
 */

package app.morphe.extension.music.patches;

import android.graphics.RectF;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.Nullable;

/**
 * Hands the touches that land on the glass card of the merged miniplayer to the views the app drew there.
 * <p>
 * The merge draws the miniplayer lower than the app laid it out, so the layout the app routes touches by
 * does not always reach it where it is drawn. A gesture that starts in the area of the card, and that no view of
 * the app took, is given to the group the miniplayer is in instead: the whole stream of it, in the coordinates
 * of that group. The group finds the view under each touch as it is drawn, with its translation, so the buttons,
 * the body of the miniplayer and the swipe of the songs get the gesture they would get without the merge, with
 * the down, the moves, the up and the cancel of it. Which view takes the gesture is left to the views, so nothing
 * here knows a button.
 * <p>
 * A gesture in the area that no view takes is swallowed, so it does not reach the page behind the card.
 * The gesture of the card is the one of the view the touches come to, so it ends when the app takes it over,
 * such as to drag the player, and when {@link #cancel()} is called.
 */
final class MusicGlassDockTouchRouter {
    /**
     * The group of views that took the gesture in progress.
     */
    @Nullable
    private ViewGroup target;

    /**
     * If a gesture in the area is in progress that no view took.
     */
    private boolean swallowing;

    private long downTime;

    /**
     * Where the last touch was in the coordinates of the target, for the cancel.
     */
    private float lastX;
    private float lastY;

    private final int[] viewLocation = new int[2];
    private final int[] targetLocation = new int[2];

    /**
     * @return The group that took the gesture in progress, or null if no view took it.
     */
    @Nullable
    ViewGroup getTarget() {
        return target;
    }

    /**
     * Handles one touch the view got.
     *
     * @param view  The view the touch comes to.
     * @param area  The area, in the window, where a gesture is taken.
     * @param group The group of views to give the gesture to, or null if there is none.
     * @return If the gesture is the one of the card, which keeps the touches of it coming to the view.
     */
    boolean route(View view, MotionEvent event, RectF area, @Nullable ViewGroup group) {
        final int action = event.getActionMasked();
        if (target == null && !swallowing) {
            if (action != MotionEvent.ACTION_DOWN || group == null || !isInside(view, event, area)) return false;

            begin(view, event, group);
            return true;
        }

        if (target != null) dispatch(view, event, target);
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) end();
        return true;
    }

    /**
     * Ends the gesture in progress: the views that took it get a cancel, as if the app took it from them.
     */
    void cancel() {
        ViewGroup group = target;
        end();
        if (group == null) return;

        MotionEvent cancel = MotionEvent.obtain(
                downTime, SystemClock.uptimeMillis(), MotionEvent.ACTION_CANCEL, lastX, lastY, 0);
        try {
            group.dispatchTouchEvent(cancel);
        } finally {
            cancel.recycle();
        }
    }

    private void begin(View view, MotionEvent event, ViewGroup group) {
        downTime = event.getDownTime();
        if (dispatch(view, event, group)) {
            target = group;
        } else {
            swallowing = true;
        }
    }

    private void end() {
        target = null;
        swallowing = false;
    }

    private boolean isInside(View view, MotionEvent event, RectF area) {
        view.getLocationInWindow(viewLocation);
        return area.contains(event.getX() + viewLocation[0], event.getY() + viewLocation[1]);
    }

    /**
     * Gives the touch to the group in its own coordinates, where the view and the group are in the window.
     */
    private boolean dispatch(View view, MotionEvent event, ViewGroup group) {
        view.getLocationInWindow(viewLocation);
        group.getLocationInWindow(targetLocation);

        MotionEvent local = MotionEvent.obtain(event);
        local.offsetLocation(viewLocation[0] - targetLocation[0], viewLocation[1] - targetLocation[1]);
        lastX = local.getX();
        lastY = local.getY();
        try {
            return group.dispatchTouchEvent(local);
        } finally {
            local.recycle();
        }
    }
}
