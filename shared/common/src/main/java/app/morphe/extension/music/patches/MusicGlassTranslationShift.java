/*
 * Copyright (C) 2026 lavinhoque33
 * Licensed under the GNU General Public License v3.0.
 * Written by lavinhoque33, 2026-12-04.
 */

package app.morphe.extension.music.patches;

/**
 * Moves one view down on top of the vertical translation the app gives it, and puts it back.
 * <p>
 * The app may set the translation of the view again at any time, such as while the player moves. The move is then
 * lost, so it is made again from the new translation, and is never taken away from a translation it did not make.
 * Free of views: the caller passes the translation the view has and sets the translation this returns.
 */
final class MusicGlassTranslationShift {
    /**
     * The translation of the app, without the move.
     */
    private float base;

    /**
     * How far the view is moved.
     */
    private float shift;

    /**
     * The translation this left on the view, to tell if the app set it again.
     */
    private float written;

    private boolean active;

    /**
     * @param current The translation the view has.
     * @param offset  How far the view is moved down, from the translation of the app.
     * @return The translation to set.
     */
    float shift(float current, float offset) {
        if (!active || current != written) {
            base = current;
        }
        active = true;
        shift = offset;
        written = base + offset;
        return written;
    }

    /**
     * @param current The translation the view has.
     * @return The translation to set, which is that of the app if the move is still on the view,
     *         and the translation the view has if the app set its own since.
     */
    float restore(float current) {
        if (!active) return current;

        active = false;
        return current == written ? base : current;
    }

    /**
     * @param current The translation the view has.
     * @return How far the view is moved down right now, 0 if the app set its translation since.
     */
    float getShift(float current) {
        return active && current == written ? shift : 0;
    }
}
