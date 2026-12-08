/*
 * Copyright (C) 2026 lavinhoque33
 * Licensed under the GNU General Public License v3.0.
 * Written by lavinhoque33, 2026-11-30.
 */

package app.morphe.extension.shared.patches.glassmenus;

import android.view.View;

/**
 * Keeps a floating menu invisible while the first copy of the window behind it is in flight, so the menu appears
 * together with its blur. Without the hold it shows its unblurred glass tint for those frames, which reads as a
 * transparent panel with the feed sharp behind it.
 *
 * <p>The hold has no timer of its own. A copy can take a second on a busy main thread (the first open of a
 * session), and a menu released early would show the sharp feed until the copy landed. It ends when a backdrop is
 * ready, or when {@link BlurRegion} gives the copy up after its own wait limit and the stock fill returns. It ends
 * for good then, and it gives back only the alpha that it set itself.
 */
final class SnapshotHold {
    /** Past the longest wait for a copy, so the wake-up finds that wait over and the stock fill returns. */
    static final long WAKE_DELAY_MS = BlurRegion.MAX_SNAPSHOT_WAIT_MS + 100;

    private final View view;
    private boolean held;
    private boolean finished;
    private float stockAlpha = 1f;

    SnapshotHold(View view) {
        this.view = view;
    }

    /**
     * @param copyInFlight  the first copy of the backdrop has been requested and has not landed or been given up
     * @param backdropReady a backdrop is ready to draw
     * @return true while the view is held hidden
     */
    boolean update(boolean copyInFlight, boolean backdropReady) {
        if (backdropReady || !copyInFlight) {
            giveUp();
            return false;
        }

        if (finished) return false;

        if (!held) hold();
        return true;
    }

    private void hold() {
        held = true;
        stockAlpha = view.getAlpha();
        view.setAlpha(0f);
        // The copy's own callback redraws the menu; this wakes the hold up if that callback never comes.
        view.postInvalidateDelayed(WAKE_DELAY_MS);
    }

    /** Shows the view again and never holds it again until the next {@link #reset()}. */
    void giveUp() {
        finished = true;
        release();
    }

    /** Shows the view again; a later {@link #update} may hold it once more while its copy is in flight. */
    void release() {
        if (!held) return;

        held = false;
        // A different alpha means the app has taken the property over meanwhile.
        if (view.getAlpha() == 0f) view.setAlpha(stockAlpha);
    }

    /** A menu that is shown again starts with a fresh hold. */
    void reset() {
        release();
        finished = false;
    }
}
