/*
 * Copyright (C) 2026 lavinhoque33
 * Licensed under the GNU General Public License v3.0.
 * Written by lavinhoque33, 2026-12-04.
 */

package app.morphe.extension.shared.patches.glassmenus;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.os.SystemClock;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.PopupWindow;

import androidx.annotation.Nullable;

import java.lang.ref.WeakReference;
import java.util.WeakHashMap;

import app.morphe.extension.shared.utils.Logger;

/**
 * Fades and zooms a floating menu in when it is shown. The menu starts invisible and slightly small, then eases to
 * its stock alpha and scale.
 *
 * <p>The entrance runs on the topmost view of the popup, the view that fills the popup window, and never on the view
 * of a glass panel. It starts on the frame after the first one that the menu is drawn, and only when no glass hold
 * is waiting for a blur. {@link SnapshotHold} hides the glass panel until the first copy of the window behind it has
 * landed, and a menu that zoomed in meanwhile would be done by the time its blur arrived and then pop in. The hold
 * parks the entrance instead: the entrance keeps the whole menu invisible and starts the moment the hold ends, so
 * the menu fades in together with its blur. A menu without glass starts right after its first frame.
 *
 * <p>The entrance restores the stock alpha and scale of the view when it ends, is cancelled, or when the view is
 * detached, so a popup that the app keeps and shows again starts clean. The exit is the window animation of the
 * popup, which the system plays after the views are gone.
 */
public final class FloatingMenuEntrance {
    static final long DURATION_MS = 200;
    static final float START_SCALE = 0.9f;

    private static final WeakHashMap<View, WeakReference<FloatingMenuEntrance>> ENTRANCES = new WeakHashMap<>();

    enum State {
        /** Start state applied, waiting for the first frame and for the glass holds to end. */
        ARMED,
        RUNNING,
        DONE
    }

    /** Plays the entrance. Replaced by a fake in tests, which have no real frames. */
    interface Motion {
        /**
         * Animates the view from its start state to the stock values.
         *
         * @param onEnd called when the motion ends, or when it is cancelled
         */
        void play(View target, float alpha, float scaleX, float scaleY, Runnable onEnd);

        void cancel();
    }

    private final View target;
    private final Motion motion;
    private final float stockAlpha;
    private final float stockScaleX;
    private final float stockScaleY;
    private final Runnable frameCheck = this::onFrameChecked;
    private final View.OnAttachStateChangeListener attachListener = new View.OnAttachStateChangeListener() {
        @Override
        public void onViewAttachedToWindow(View view) {
            onAttached();
        }

        @Override
        public void onViewDetachedFromWindow(View view) {
            onDetached();
        }
    };
    private State state = State.ARMED;
    private boolean frameSeen;
    private int holds;

    private FloatingMenuEntrance(View target, Motion motion) {
        this.target = target;
        this.motion = motion;
        stockAlpha = target.getAlpha();
        stockScaleX = target.getScaleX();
        stockScaleY = target.getScaleY();
    }

    /**
     * Prepares the entrance of a popup window that was just shown. Does nothing for a popup that is already on
     * screen, which a second show call leaves as it is.
     */
    public static void arm(PopupWindow popup) {
        try {
            View content = popup.getContentView();
            if (content == null || !popup.isShowing()) return;

            View target = entranceTarget(content);
            if (target.isAttachedToWindow()) return;

            arm(target, new AnimatorMotion());
            Logger.printDebug(() -> "Floating menu entrance armed on " + target.getClass().getSimpleName());
        } catch (Exception ex) {
            Logger.printException(() -> "Could not arm the floating menu entrance", ex);
        }
    }

    /**
     * The view that the entrance animates: the topmost view of the popup, below the decor view that the window
     * owns. It is the content view of a popup without a background, and the background wrapper otherwise.
     */
    static View entranceTarget(View content) {
        View target = content;
        while (target.getParent() instanceof View parent && parent.getParent() instanceof View) {
            target = parent;
        }
        return target;
    }

    /** Starts the entrance of a view that is not drawn yet, hiding it so that its first frame is not shown. */
    static FloatingMenuEntrance arm(View target, Motion motion) {
        // A popup that was dismissed before its first frame left an entrance behind. Settle it before reading the
        // stock values, which it would otherwise hand over as its start state.
        FloatingMenuEntrance stale = lookup(target);
        if (stale != null) stale.finish();

        FloatingMenuEntrance entrance = new FloatingMenuEntrance(target, motion);
        ENTRANCES.put(target, new WeakReference<>(entrance));
        target.addOnAttachStateChangeListener(entrance.attachListener);

        target.setAlpha(0f);
        target.setScaleX(START_SCALE * entrance.stockScaleX);
        target.setScaleY(START_SCALE * entrance.stockScaleY);
        return entrance;
    }

    /**
     * Makes the entrance of the menu wait until {@link #unpark()}. The entrance keeps the menu invisible, so the
     * glass panel inside needs no alpha of its own.
     *
     * @param panel the view that a glass hold wants to hide
     * @return the entrance that waits, or null if no entrance is waiting to start above the panel
     */
    @Nullable
    static FloatingMenuEntrance park(View panel) {
        if (ENTRANCES.isEmpty()) return null;

        for (View view = panel; view != null; view = view.getParent() instanceof View parent ? parent : null) {
            FloatingMenuEntrance entrance = lookup(view);
            if (entrance != null && entrance.state == State.ARMED) {
                entrance.holds++;
                return entrance;
            }
        }
        return null;
    }

    /**
     * Ends the running entrance of a view whose alpha a glass hold is about to take over, so that both do not write
     * the same property. The view then shows its stock alpha, which the hold hides at once.
     */
    static void settleRunning(View view) {
        FloatingMenuEntrance entrance = lookup(view);
        if (entrance != null && entrance.state == State.RUNNING) entrance.finish();
    }

    /** The glass hold that parked the entrance has ended. */
    void unpark() {
        if (holds > 0) holds--;
        startIfReady();
    }

    State getState() {
        return state;
    }

    int getHolds() {
        return holds;
    }

    void onAttached() {
        if (state == State.ARMED) target.postOnAnimation(frameCheck);
    }

    void onDetached() {
        finish();
    }

    /**
     * The first frame of the menu has been drawn. A glass hold takes its turn on that frame, so the holds that
     * the menu needs are known from here on.
     */
    void onFrameChecked() {
        if (state != State.ARMED) return;

        frameSeen = true;
        startIfReady();
    }

    private void startIfReady() {
        if (state != State.ARMED || !frameSeen || holds > 0) return;

        state = State.RUNNING;
        try {
            motion.play(target, stockAlpha, stockScaleX, stockScaleY, this::onMotionEnd);
        } catch (RuntimeException ex) {
            Logger.printException(() -> "Could not play the floating menu entrance", ex);
            finish();
        }
    }

    /** The motion reached its end, or was cancelled by whoever else ended the entrance. */
    private void onMotionEnd() {
        if (state == State.RUNNING) end(false);
    }

    /** Ends the entrance for good and gives the view its stock alpha and scale back. */
    private void finish() {
        end(state == State.RUNNING);
    }

    private void end(boolean cancelMotion) {
        if (state == State.DONE) return;

        state = State.DONE;
        target.removeOnAttachStateChangeListener(attachListener);
        target.removeCallbacks(frameCheck);
        WeakReference<FloatingMenuEntrance> registered = ENTRANCES.get(target);
        if (registered != null && registered.get() == this) ENTRANCES.remove(target);

        if (cancelMotion) motion.cancel();
        target.setAlpha(stockAlpha);
        target.setScaleX(stockScaleX);
        target.setScaleY(stockScaleY);
    }

    @Nullable
    private static FloatingMenuEntrance lookup(View view) {
        WeakReference<FloatingMenuEntrance> reference = ENTRANCES.get(view);
        return reference != null ? reference.get() : null;
    }

    private static final class AnimatorMotion implements Motion {
        private final long armedAtMs = SystemClock.uptimeMillis();
        @Nullable
        private ObjectAnimator animator;

        @Override
        public void play(View target, float alpha, float scaleX, float scaleY, Runnable onEnd) {
            ObjectAnimator running = ObjectAnimator.ofPropertyValuesHolder(
                    target,
                    PropertyValuesHolder.ofFloat(View.ALPHA, 0f, alpha),
                    PropertyValuesHolder.ofFloat(View.SCALE_X, START_SCALE * scaleX, scaleX),
                    PropertyValuesHolder.ofFloat(View.SCALE_Y, START_SCALE * scaleY, scaleY)
            );
            running.setDuration(DURATION_MS);
            running.setInterpolator(new DecelerateInterpolator());
            running.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    onEnd.run();
                }
            });
            animator = running;

            Logger.printDebug(() -> "Floating menu entrance playing after "
                    + (SystemClock.uptimeMillis() - armedAtMs) + " ms");
            running.start();
        }

        @Override
        public void cancel() {
            if (animator != null) animator.cancel();
        }
    }
}
