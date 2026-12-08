/*
 * Copyright (C) 2026 lavinhoque33
 * Licensed under the GNU General Public License v3.0.
 * Written by lavinhoque33, 2026-11-30.
 * Modified by lavinhoque33, 2026-12-05.
 */

package app.morphe.extension.shared.patches.glassmenus;

import android.content.Context;
import android.graphics.Point;
import android.graphics.Rect;
import android.view.SurfaceView;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import app.morphe.extension.shared.utils.Utils;

/**
 * The video that plays behind a menu's panel. A player draws it into a SurfaceView, which a copy of the window
 * leaves out, or into a TextureView, which the copy already contains. The watch page's player view is
 * {@code player_view}, but the Shorts player is a different view, {@code reel_watch_player}, so every shown player
 * view is searched and the video under the panel wins.
 */
final class PlayerVideo {
    /** The ids of the views that hold a player: the watch page's and the Shorts player's. */
    private static final String[] PLAYER_VIEW_NAMES = {"player_view", "reel_watch_player"};

    /** The player's SurfaceView, to be copied on its own; null when the video is a TextureView in the window. */
    @Nullable final SurfaceView surface;
    /** Where the video view is, and the part of it that shows, both in the owner window's coordinates. */
    final Rect bounds;
    final Rect visible;

    private PlayerVideo(@Nullable SurfaceView surface, Rect bounds, Rect visible) {
        this.surface = surface;
        this.bounds = bounds;
        this.visible = visible;
    }

    /** The resource ids of the player views in this app version; a name that the app does not have is left out. */
    static int[] playerViewIds(Context context) {
        int[] ids = new int[PLAYER_VIEW_NAMES.length];
        int count = 0;
        for (String name : PLAYER_VIEW_NAMES) {
            int id = Utils.getResourceIdentifier(context, name, "id");
            if (id != 0) ids[count++] = id;
        }
        return Arrays.copyOf(ids, count);
    }

    /** True when a video plays in the window of {@code decor}, wherever it shows. */
    static boolean isShown(View decor) {
        Rect window = new Rect(0, 0, decor.getWidth(), decor.getHeight());
        return find(decor, playerViewIds(decor.getContext()), window) != null;
    }

    /** The shown video that covers most of {@code sample}, or null when no video plays under it. */
    @Nullable
    static PlayerVideo find(View decor, int[] playerIds, Rect sample) {
        List<View> views = new ArrayList<>(4);
        collectVideoViews(decor, playerIds, false, views);

        PlayerVideo best = null;
        long bestArea = 0;
        for (View view : views) {
            PlayerVideo candidate = measure(decor, view);
            if (candidate == null || !candidate.visible.intersect(sample)) continue;

            long area = (long) candidate.visible.width() * candidate.visible.height();
            if (area > bestArea) {
                bestArea = area;
                best = candidate;
            }
        }
        return best;
    }

    /**
     * Collects the video views inside any player view. A plain SurfaceView is the player's; a subclass belongs
     * to something else drawn beside the video, such as the ambient light.
     */
    static void collectVideoViews(View view, int[] playerIds, boolean insidePlayer, List<View> videoViews) {
        if (view.getVisibility() != View.VISIBLE) return;

        // A page that fades its player in or out has no steady picture to copy; a dimmed ancestor does not matter.
        boolean inPlayer = insidePlayer || isPlayerView(view, playerIds);
        if (inPlayer && view.getAlpha() != 1f) return;

        if (inPlayer && (view.getClass() == SurfaceView.class || view instanceof TextureView)) {
            videoViews.add(view);
        } else if (view instanceof ViewGroup group) {
            for (int index = 0, count = group.getChildCount(); index < count; index++) {
                collectVideoViews(group.getChildAt(index), playerIds, inPlayer, videoViews);
            }
        }
    }

    private static boolean isPlayerView(View view, int[] playerIds) {
        int id = view.getId();
        for (int playerId : playerIds) {
            if (playerId == id) return true;
        }
        return false;
    }

    @Nullable
    private static PlayerVideo measure(View decor, View view) {
        if (view.getWidth() <= 0 || view.getHeight() <= 0) return null;

        SurfaceView surface = view instanceof SurfaceView found ? found : null;
        if (surface != null && !canCopy(surface, decor)) return null;
        if (view instanceof TextureView texture && !texture.isAvailable()) return null;

        Rect visible = new Rect();
        Point globalOrigin = new Point();
        if (!view.getGlobalVisibleRect(visible, globalOrigin)) return null;

        int[] decorLocation = new int[2];
        int[] viewLocation = new int[2];
        decor.getLocationOnScreen(decorLocation);
        view.getLocationOnScreen(viewLocation);
        int left = viewLocation[0] - decorLocation[0];
        int top = viewLocation[1] - decorLocation[1];
        visible.offset(left - globalOrigin.x, top - globalOrigin.y);
        return new PlayerVideo(surface, new Rect(left, top, left + view.getWidth(), top + view.getHeight()), visible);
    }

    private static boolean canCopy(SurfaceView surface, View decor) {
        return surface.getHolder().getSurface().isValid()
                && !surface.getHolder().getSurfaceFrame().isEmpty()
                && hasUntransformedBounds(surface, decor);
    }

    /** A transformed ancestor would move the video away from the rectangle that its bounds describe. */
    private static boolean hasUntransformedBounds(View view, View decor) {
        for (Object node = view; node instanceof View current; node = current.getParent()) {
            if (!current.getMatrix().isIdentity()) return false;
            if (current == decor) return true;
        }
        return false;
    }
}
