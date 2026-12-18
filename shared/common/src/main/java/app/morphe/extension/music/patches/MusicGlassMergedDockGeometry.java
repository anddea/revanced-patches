/*
 * Copyright 2026 Morphe.
 * Copyright (C) 2026 lavinhoque33
 * https://github.com/MorpheApp/morphe-patches/pull/5893
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 * Licensed under the GNU General Public License v3.0.
 * Written by lavinhoque33, 2026-12-04.
 */

package app.morphe.extension.music.patches;

import app.morphe.extension.shared.ui.glass.GlassCapsuleGeometry;

/**
 * The rules of the card the glass miniplayer and the glass navigation bar share while the miniplayer rests on the
 * bar. Everything is in pixels of one coordinate space and free of views, so each rule can be tested alone.
 */
final class MusicGlassMergedDockGeometry {
    /**
     * The miniplayer is only taken for a collapsed one from this opacity on. It fades out while the player opens.
     */
    static final float MIN_MINIPLAYER_ALPHA = 0.85f;

    /**
     * The bar slides away while the player opens. It rests on the screen within this many pixels.
     */
    static final float MAX_BAR_TRANSLATION = 1f;

    private MusicGlassMergedDockGeometry() {
    }

    /**
     * @return If both glass styles and the merge are on and the glass bar is laid out.
     */
    static boolean isEligible(boolean supported, boolean miniplayerGlass, boolean barGlassActive,
                              boolean mergeSetting) {
        return supported && miniplayerGlass && barGlassActive && mergeSetting;
    }

    /**
     * @return If the miniplayer is collapsed, shown and solid enough to be styled as a card.
     */
    static boolean isCollapsedMiniplayer(boolean shown, float alpha, int height) {
        return shown && alpha >= MIN_MINIPLAYER_ALPHA && height > 0;
    }

    /**
     * @param gap The room between the bottom of the miniplayer, where the app lays it out, and the top of the
     *            capsule of the bar. Negative if they overlap.
     * @return If the collapsed miniplayer rests on the bar, close enough to be moved onto its capsule. A player
     *         pinned at the top, a hidden bar or a bar that slides away leave the two cards separate.
     */
    static boolean isDocked(boolean barShown, float barTranslationY, boolean miniplayerCollapsed,
                            boolean miniplayerAtBottom, float gap, float minGap, float maxGap) {
        return barShown && Math.abs(barTranslationY) <= MAX_BAR_TRANSLATION
                && miniplayerCollapsed && miniplayerAtBottom
                && gap >= minGap && gap <= maxGap;
    }

    /**
     * @return How far the miniplayer is moved down so its bottom meets the capsule of the bar. Never up.
     */
    static float getOffset(float gap) {
        return Math.max(0, gap);
    }

    /**
     * @return The top of the shared card, which is the top of the miniplayer after it moved down.
     */
    static float getCardTop(float stockMiniplayerBottom, float miniplayerHeight, float offset) {
        return stockMiniplayerBottom - miniplayerHeight + offset;
    }

    /**
     * @return The start of the shared card: the start of the bar capsule, at least a margin from the edge.
     */
    static float getCardLeft(float capsuleLeft, float margin) {
        return Math.max(capsuleLeft, margin);
    }

    /**
     * @return The end of the shared card: the end of the bar capsule, at most a margin from the edge,
     *         and never before its start.
     */
    static float getCardRight(float capsuleRight, float width, float margin, float cardLeft) {
        return Math.max(cardLeft, Math.min(capsuleRight, width - margin));
    }

    /**
     * @param cornerRadius The corner radius of the miniplayer style, raised to the least a tall card looks right
     *                     with and lowered to half the height of the card.
     */
    static float getCornerRadius(float cornerRadius, float minRadius, float cardHeight) {
        return GlassCapsuleGeometry.cornerRadius(Math.max(cornerRadius, minRadius), cardHeight);
    }

    /**
     * @return The room between the ends of the progress bar and the ends of the miniplayer. The progress bar
     *         lies along the seam of the card, so it stays near the edges instead of the rounded corners.
     */
    static float getProgressInset(float horizontalInset, float cardRadius, boolean merged, float mergedInset) {
        return horizontalInset + (merged ? mergedInset : cardRadius);
    }

    /**
     * @return The bottom of the player, which is cut below the miniplayer. The merged miniplayer keeps a little
     *         room there for its progress bar and shadow. Saturates, as no bottom is {@link Integer#MAX_VALUE}.
     */
    static int getPlayerBottom(int miniplayerBottom, boolean merged, int mergedRoom) {
        return merged ? (int) Math.min(Integer.MAX_VALUE, (long) miniplayerBottom + mergedRoom) : miniplayerBottom;
    }
}
