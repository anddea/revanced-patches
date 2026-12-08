/*
 * Copyright (C) 2026 lavinhoque33
 * Licensed under the GNU General Public License v3.0.
 * Written by lavinhoque33, 2026-12-05.
 */

package app.morphe.extension.shared.patches.glassmenus;

import android.graphics.Rect;
import android.view.View;
import android.view.ViewOutlineProvider;

/**
 * Keeps what a glass panel contains inside the rounded corners of its glass. The glass rounds a panel whose stock
 * fill has square corners, such as the popup of the Sort comments menu, but its rows were laid out for the square
 * panel: the highlight of the selected row is a square fill that reaches into the corners, and unclipped it shows as
 * a square rectangle beyond the round glass. The view clips its content to its outline, and the outline of a glass
 * panel is the panel itself, so the corners then stay clear.
 */
final class ContentClip {
    private final View view;
    private boolean clipping;

    ContentClip(View view) {
        this.view = view;
    }

    /**
     * Whether the content of a glass panel is clipped by clipping its view. Only a panel that fills its view with
     * rounded corners on every side qualifies: the view has nothing else to show, and a rounded rectangle is the one
     * outline that every Android version of the glass can clip to. The other kinds of panel own their outline, or
     * are part of a larger view.
     */
    static boolean isWanted(GlassSurface.Shape shape, Rect panel, int viewWidth, int viewHeight, float radius,
                            boolean roundBottom) {
        boolean clippable = shape == GlassSurface.Shape.POPUP || shape == GlassSurface.Shape.ROUNDED
                || shape == GlassSurface.Shape.BOTTOM_SHEET;
        boolean fillsView = panel.left == 0 && panel.top == 0 && panel.right == viewWidth
                && panel.bottom == viewHeight;
        return clippable && roundBottom && radius > 0 && fillsView;
    }

    /**
     * Starts or stops clipping the content of the view to its outline. A view that clips to an outline of its own,
     * or to the outline of its background before the glass came, is left as it is.
     */
    void update(boolean wanted) {
        if (!wanted) {
            release();
        } else if (!clipping && !view.getClipToOutline()
                && view.getOutlineProvider() == ViewOutlineProvider.BACKGROUND) {
            view.setClipToOutline(true);
            clipping = true;
        }
    }

    /** Gives the view back its stock clip, which is none: a view that clipped before is never touched. */
    void release() {
        if (!clipping) return;

        clipping = false;
        view.setClipToOutline(false);
    }
}
