/*
 * Copyright (C) 2026 lavinhoque33
 * Licensed under the GNU General Public License v3.0.
 * Written by lavinhoque33, 2026-12-04.
 */

package app.morphe.extension.music.patches;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class MusicGlassMergedDockGeometryTest {
    private static final float MIN_GAP = -4f;
    private static final float MAX_GAP = 64f;

    private static boolean docked(float gap) {
        return MusicGlassMergedDockGeometry.isDocked(true, 0f, true, true, gap, MIN_GAP, MAX_GAP);
    }

    @Test
    public void everyPrerequisiteIsNeededToMerge() {
        assertTrue(MusicGlassMergedDockGeometry.isEligible(true, true, true, true));

        // Older version, no glass miniplayer, glass bar not laid out, merge setting off.
        assertFalse(MusicGlassMergedDockGeometry.isEligible(false, true, true, true));
        assertFalse(MusicGlassMergedDockGeometry.isEligible(true, false, true, true));
        assertFalse(MusicGlassMergedDockGeometry.isEligible(true, true, false, true));
        assertFalse(MusicGlassMergedDockGeometry.isEligible(true, true, true, false));
    }

    @Test
    public void miniplayerThatFadesOutOrHasNoHeightIsNotCollapsed() {
        assertTrue(MusicGlassMergedDockGeometry.isCollapsedMiniplayer(true, 1f, 168));
        assertTrue(MusicGlassMergedDockGeometry.isCollapsedMiniplayer(true, 0.85f, 168));
        assertFalse(MusicGlassMergedDockGeometry.isCollapsedMiniplayer(true, 0.84f, 168));
        assertFalse(MusicGlassMergedDockGeometry.isCollapsedMiniplayer(false, 1f, 168));
        assertFalse(MusicGlassMergedDockGeometry.isCollapsedMiniplayer(true, 1f, 0));
    }

    @Test
    public void miniplayerThatRestsOnTheBarIsDockedWithinTheGapRange() {
        assertTrue(docked(0f));
        assertTrue(docked(24f));
        assertTrue(docked(MIN_GAP));
        assertTrue(docked(MAX_GAP));
        assertFalse(docked(MIN_GAP - 1f));
        assertFalse(docked(MAX_GAP + 1f));
    }

    @Test
    public void miniplayerPinnedAtTheTopOrFarAboveTheBarIsNotDocked() {
        // The queue and the lyrics pin the miniplayer at the top: the gap is a screen high.
        assertFalse(docked(1800f));
        assertFalse(MusicGlassMergedDockGeometry.isDocked(true, 0f, true, false, 24f, MIN_GAP, MAX_GAP));
    }

    @Test
    public void hiddenOrSlidingBarAndFadingMiniplayerAreNotDocked() {
        assertFalse(MusicGlassMergedDockGeometry.isDocked(false, 0f, true, true, 24f, MIN_GAP, MAX_GAP));
        assertFalse(MusicGlassMergedDockGeometry.isDocked(true, 40f, true, true, 24f, MIN_GAP, MAX_GAP));
        assertFalse(MusicGlassMergedDockGeometry.isDocked(true, -40f, true, true, 24f, MIN_GAP, MAX_GAP));
        assertTrue(MusicGlassMergedDockGeometry.isDocked(true, 0.5f, true, true, 24f, MIN_GAP, MAX_GAP));
        assertFalse(MusicGlassMergedDockGeometry.isDocked(true, 0f, false, true, 24f, MIN_GAP, MAX_GAP));
    }

    @Test
    public void miniplayerMovesDownByTheGapAndNeverUp() {
        assertEquals(24f, MusicGlassMergedDockGeometry.getOffset(24f), 0f);
        assertEquals(0f, MusicGlassMergedDockGeometry.getOffset(0f), 0f);
        assertEquals(0f, MusicGlassMergedDockGeometry.getOffset(-3f), 0f);
    }

    @Test
    public void cardStartsAtTheMovedMiniplayerAndMeetsTheBarCapsule() {
        // The app laid the miniplayer out from 800 to 856, the capsule starts at 880: the card top follows the move.
        final float offset = MusicGlassMergedDockGeometry.getOffset(880f - 856f);

        assertEquals(824f, MusicGlassMergedDockGeometry.getCardTop(856f, 56f, offset), 0f);
        assertEquals(880f - 56f, MusicGlassMergedDockGeometry.getCardTop(856f, 56f, offset), 0f);

        // An overlap is not undone: the card keeps the top the app gave the miniplayer.
        final float overlapOffset = MusicGlassMergedDockGeometry.getOffset(-3f);
        assertEquals(804f, MusicGlassMergedDockGeometry.getCardTop(860f, 56f, overlapOffset), 0f);
    }

    @Test
    public void cardStaysAMarginAwayFromTheScreenEdges() {
        // A capsule wider than the screen allows is held at the margin on both sides.
        final float left = MusicGlassMergedDockGeometry.getCardLeft(4f, 48f);
        assertEquals(48f, left, 0f);
        assertEquals(1032f, MusicGlassMergedDockGeometry.getCardRight(1070f, 1080f, 48f, left), 0f);

        // A narrower one keeps its own ends.
        assertEquals(120f, MusicGlassMergedDockGeometry.getCardLeft(120f, 48f), 0f);
        assertEquals(960f, MusicGlassMergedDockGeometry.getCardRight(960f, 1080f, 48f, 120f), 0f);
    }

    @Test
    public void cardWidthNeverGoesNegative() {
        assertEquals(500f, MusicGlassMergedDockGeometry.getCardRight(100f, 1080f, 48f, 500f), 0f);
    }

    @Test
    public void cardIsSymmetricForRightToLeftLayouts() {
        // Mirroring the capsule around the middle of the screen mirrors the card.
        final float width = 1080f;
        final float margin = 48f;
        final float left = MusicGlassMergedDockGeometry.getCardLeft(30f, margin);
        final float right = MusicGlassMergedDockGeometry.getCardRight(900f, width, margin, left);
        final float mirroredLeft = MusicGlassMergedDockGeometry.getCardLeft(width - 900f, margin);
        final float mirroredRight = MusicGlassMergedDockGeometry.getCardRight(width - 30f, width, margin, mirroredLeft);

        assertEquals(width - right, mirroredLeft, 0f);
        assertEquals(width - left, mirroredRight, 0f);
    }

    @Test
    public void cornerRadiusIsRaisedToTheLeastAndLimitedToHalfTheCard() {
        final float minRadius = 72f;

        // The radius of the style is raised for a tall card.
        assertEquals(72f, MusicGlassMergedDockGeometry.getCornerRadius(24f, minRadius, 336f), 0f);
        // A larger radius of the style is kept.
        assertEquals(96f, MusicGlassMergedDockGeometry.getCornerRadius(96f, minRadius, 336f), 0f);
        // It never exceeds half the height, so the ends stay round when the card is short.
        assertEquals(60f, MusicGlassMergedDockGeometry.getCornerRadius(96f, minRadius, 120f), 0f);
    }

    @Test
    public void progressBarKeepsToTheEdgesOfTheMergedCardAndOutOfTheCornersOtherwise() {
        assertEquals(24f, MusicGlassMergedDockGeometry.getProgressInset(0f, 72f, true, 24f), 0f);
        assertEquals(72f, MusicGlassMergedDockGeometry.getProgressInset(0f, 72f, false, 24f), 0f);
        // A miniplayer narrower than the screen without margins of its own adds its inset to both.
        assertEquals(72f, MusicGlassMergedDockGeometry.getProgressInset(48f, 72f, true, 24f), 0f);
        assertEquals(120f, MusicGlassMergedDockGeometry.getProgressInset(48f, 72f, false, 24f), 0f);
    }

    @Test
    public void playerIsCutBelowTheMiniplayerWithRoomOnlyWhenMerged() {
        assertEquals(868, MusicGlassMergedDockGeometry.getPlayerBottom(856, true, 12));
        assertEquals(856, MusicGlassMergedDockGeometry.getPlayerBottom(856, false, 12));
        // No collapsed miniplayer: the sentinel stays the largest value.
        assertEquals(Integer.MAX_VALUE, MusicGlassMergedDockGeometry.getPlayerBottom(Integer.MAX_VALUE, true, 12));
    }
}
