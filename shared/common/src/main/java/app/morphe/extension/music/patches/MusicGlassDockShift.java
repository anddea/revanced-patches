/*
 * Copyright (C) 2026 lavinhoque33
 * Licensed under the GNU General Public License v3.0.
 * Written by lavinhoque33, 2026-12-08.
 */

package app.morphe.extension.music.patches;

import android.view.View;
import android.view.ViewParent;

import androidx.annotation.Nullable;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Moves the merged miniplayer down onto the navigation bar, and puts it back.
 * <p>
 * What is moved is the section of views the miniplayer is in, as a whole, and not the miniplayer: the section
 * also has the progress bar and the pager of the songs that can be swiped to, which are drawn along with it.
 * The layout of the app reads the position of the miniplayer in its section at every measure to find where
 * the artwork of the collapsed player goes, so a move of the miniplayer itself is read as part of that target,
 * and the move made to the artwork on top of it is then made twice. The position in the section is not changed by
 * a move of the section, so the target the app finds is the same docked or not.
 * <p>
 * The artwork (the player) is not in the section, and is moved on its own, by the same offset. It is only moved
 * on its own if no ancestor of it is moved, so no view is moved twice.
 */
final class MusicGlassDockShift {
    /**
     * The views moved down, each on top of the translation the app gives it.
     */
    private final Map<View, MusicGlassTranslationShift> shifts = new WeakHashMap<>();

    /**
     * Moves the section of the miniplayer and the artwork down on top of the translation the app gives them,
     * or puts them back if the offset is 0.
     *
     * @param artwork The artwork of the player, or null if it is not there.
     */
    void apply(View miniplayer, @Nullable View artwork, float offset) {
        if (offset == 0) {
            restore();
            return;
        }

        View section = getSection(miniplayer);
        shiftDown(section, offset);
        if (artwork != null && !isInside(artwork, section)) shiftDown(artwork, offset);
    }

    /**
     * @return How far the section of the miniplayer is moved down right now, and with it everything in it.
     */
    float getApplied(View miniplayer) {
        View section = getSection(miniplayer);
        MusicGlassTranslationShift shift = section == null ? null : shifts.get(section);
        return shift == null ? 0 : shift.getShift(section.getTranslationY());
    }

    /**
     * Puts the views back to the translation the app gave them.
     */
    void restore() {
        for (Map.Entry<View, MusicGlassTranslationShift> entry : shifts.entrySet()) {
            View view = entry.getKey();
            final float current = view.getTranslationY();
            final float target = entry.getValue().restore(current);
            if (target != current) view.setTranslationY(target);
        }
        shifts.clear();
    }

    @Nullable
    private static View getSection(View miniplayer) {
        return miniplayer.getParent() instanceof View section ? section : null;
    }

    private static boolean isInside(View view, @Nullable View ancestor) {
        for (ViewParent parent = view.getParent(); parent != null; parent = parent.getParent()) {
            if (parent == ancestor) return true;
        }
        return false;
    }

    private void shiftDown(@Nullable View view, float offset) {
        if (view == null) return;

        MusicGlassTranslationShift shift = shifts.get(view);
        if (shift == null) {
            shift = new MusicGlassTranslationShift();
            shifts.put(view, shift);
        }

        final float current = view.getTranslationY();
        final float target = shift.shift(current, offset);
        if (target != current) view.setTranslationY(target);
    }
}
