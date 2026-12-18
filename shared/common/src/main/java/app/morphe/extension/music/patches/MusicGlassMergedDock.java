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

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.Nullable;

import java.lang.ref.WeakReference;

import app.morphe.extension.music.utils.ExtendedUtils;
import app.morphe.extension.shared.ui.Dim;
import app.morphe.extension.shared.ui.glass.GlassBackdrop;
import app.morphe.extension.shared.ui.glass.GlassCapsuleDrawable;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.ResourceType;
import app.morphe.extension.shared.utils.ResourceUtils;
import app.morphe.extension.shared.utils.Utils;

/**
 * Draws the glass miniplayer and the glass navigation bar of YouTube Music (9.39+) as one card while the collapsed
 * miniplayer rests on the bar.
 * <p>
 * The card is drawn by a view between the pages and the player, so the miniplayer and the bar keep their own views,
 * touches and animations, and only draw nothing of their own while the two are merged. The miniplayer is moved down
 * onto the capsule of the bar ({@link MusicGlassMiniplayer}), so its bottom meets the capsule.
 * <p>
 * The merge is decided from the views as they are in each frame, not from remembered state: the miniplayer is
 * collapsed at the bottom, a hair above the capsule, and the bar rests on the screen. Anywhere else, such as a
 * player pinned at the top by the queue or the lyrics, a hidden bar or a bar that slides away while the player
 * opens, the miniplayer and the bar are two separate glass surfaces, as without the merge.
 * <p>
 * The card has the style of the glass miniplayer, with the larger blur of the two styles and the tint of the album
 * art if either style has it.
 */
final class MusicGlassMergedDock {
    private static final boolean SUPPORTED = app.morphe.extension.shared.utils.PackageUtils.isVersionOrGreater("9.39.00");

    private static final int PLAYER_PAGE = ResourceUtils.getIdentifier(ResourceType.ID, "player_page");

    /**
     * The card of a miniplayer and a bar is tall, so it has at least the rounding of a large card.
     */
    static final int MIN_CORNER_RADIUS = Dim.dp(24);

    /**
     * Room between the ends of the progress bar and the ends of the merged card.
     */
    static final int PROGRESS_BAR_INSET = Dim.dp8;

    /**
     * Room below the merged miniplayer where the player is still drawn, for its progress bar.
     */
    static final int PLAYER_ROOM = Dim.dp4;

    /**
     * The miniplayer is only moved onto the capsule if the room the app leaves between them is in this range,
     * from a small overlap to a margin and a half. A player pinned at the top is a screen away.
     */
    private static final int MIN_GAP = -Dim.dp(2);
    private static final int MAX_GAP = Dim.dp(32);

    /**
     * Blurred page around the card the blur samples, in blur radii.
     */
    private static final float BLUR_REACH = 2f;

    /**
     * If the miniplayer and the bar are drawn as one card in the last frame.
     */
    private static boolean merged;

    /**
     * How far the miniplayer is moved down onto the capsule, in the last frame.
     */
    private static float offset;

    /**
     * The card in the window, from the top of the moved miniplayer to the bottom of the capsule of the bar,
     * and where the capsule of the bar starts in it.
     */
    private static final RectF card = new RectF();
    private static float cardNavigationTop;

    private static final RectF nextCard = new RectF();
    private static final RectF miniplayerArea = new RectF();
    private static final Rect capsuleInBar = new Rect();
    private static final int[] location = new int[2];

    private static WeakReference<DockView> currentDock = new WeakReference<>(null);
    private static WeakReference<GlassCapsuleDrawable> currentGlass = new WeakReference<>(null);

    /**
     * The color of the album art the dock glass was last tinted with.
     */
    private static int tintedWith;

    private MusicGlassMergedDock() {
    }

    /**
     * @return If the miniplayer and the bar are drawn as one card, so neither draws glass of its own.
     */
    static boolean isMerged() {
        return merged;
    }

    /**
     * @return How far the miniplayer is moved down onto the capsule of the bar, 0 if they are not merged.
     */
    static float getOffset() {
        return merged ? offset : 0;
    }

    /**
     * @return The corner radius of the merged card.
     */
    static float getCornerRadius() {
        return MusicGlassMergedDockGeometry.getCornerRadius(
                MusicGlassMiniplayer.cornerRadius, MIN_CORNER_RADIUS, card.height());
    }

    /**
     * @return The color of the album art if either glass is tinted with it, or 0.
     */
    static int getTintColor() {
        return MusicGlassNavigationBar.albumTint || MusicGlassMiniplayer.albumTint
                ? MusicGlassNavigationBar.getAlbumColor() : 0;
    }

    /**
     * @return The color the merged glass has over the light theme, for the text and the icons on it.
     */
    static int getLightSurface() {
        return MusicChromeColors.glassSurface(
                getTintColor(), MusicGlassMiniplayer.opacityScale, MusicGlassMiniplayer.lightTint);
    }

    /**
     * Decides if the miniplayer and the bar are merged in this frame and shows or hides the card. Called before
     * each frame by the miniplayer and by the bar, so neither reads the decision of an earlier frame.
     */
    static void refresh() {
        try {
            setMerged(evaluate());
        } catch (Exception ex) {
            Logger.printException(() -> "Glass merged dock failure", ex);
            merged = false;
            offset = 0;
        }
    }

    private static boolean evaluate() {
        if (!MusicGlassMergedDockGeometry.isEligible(SUPPORTED, MusicGlassMiniplayer.ENABLED,
                MusicGlassNavigationBar.isGlassActive(),
                app.morphe.extension.music.settings.PlayerSettings.miniplayerGlassMergeNavigationBar.getValue())) {
            return false;
        }

        View pivotBar = MusicGlassNavigationBar.getPivotBar();
        View miniplayer = MusicGlassMiniplayer.getMiniplayer();
        if (pivotBar == null || miniplayer == null || !MusicGlassNavigationBar.getCapsuleInBar(capsuleInBar)) {
            return false;
        }

        pivotBar.getLocationInWindow(location);
        final float capsuleTop = location[1] + capsuleInBar.top;
        final float stockBottom = MusicGlassMiniplayer.getStockBottom(miniplayer);
        final float gap = capsuleTop - stockBottom;
        if (!MusicGlassMergedDockGeometry.isDocked(
                pivotBar.isShown() && pivotBar.getWidth() > 0, pivotBar.getTranslationY(),
                MusicGlassMiniplayer.isCollapsed(miniplayer), MusicGlassMiniplayer.isAtBottom(miniplayer),
                gap, MIN_GAP, MAX_GAP)) {
            return false;
        }

        DockView dock = getDock(pivotBar);
        if (dock == null) return false;

        final float margin = MusicGlassNavigationBar.MARGIN_HORIZONTAL;
        final float left = MusicGlassMergedDockGeometry.getCardLeft(location[0] + capsuleInBar.left, margin);
        final float right = MusicGlassMergedDockGeometry.getCardRight(
                location[0] + capsuleInBar.right, pivotBar.getRootView().getWidth(), margin, left);
        offset = MusicGlassMergedDockGeometry.getOffset(gap);
        nextCard.set(left, MusicGlassMergedDockGeometry.getCardTop(stockBottom, miniplayer.getHeight(), offset),
                right, location[1] + capsuleInBar.bottom);
        cardNavigationTop = capsuleTop;
        return true;
    }

    private static void setMerged(boolean next) {
        final boolean changed = merged != next;
        merged = next;

        DockView dock = currentDock.get();
        if (!next) {
            offset = 0;
            if (dock != null && dock.getVisibility() != View.GONE) dock.setVisibility(View.GONE);
        } else if (dock != null) {
            showDock(dock, changed);
        }

        if (changed) {
            Logger.printDebug(() -> "Glass merged dock: " + next);
            invalidateSurfaces();
        }
    }

    /**
     * Shows the dock over the whole layout it is in, with the style of the glass miniplayer.
     */
    private static void showDock(DockView dock, boolean changed) {
        boolean redraw = changed;
        if (dock.getParent() instanceof View container
                && (dock.getLeft() != 0 || dock.getTop() != 0
                || dock.getRight() != container.getWidth() || dock.getBottom() != container.getHeight())) {
            // The layout of the app does not know the view, so it is given its bounds here.
            dock.measure(View.MeasureSpec.makeMeasureSpec(container.getWidth(), View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(container.getHeight(), View.MeasureSpec.EXACTLY));
            dock.layout(0, 0, container.getWidth(), container.getHeight());
            redraw = true;
        }

        GlassCapsuleDrawable glass = currentGlass.get();
        if (glass != null) {
            glass.setStyle(MusicGlassMiniplayer.opacityScale, MusicGlassMiniplayer.lightTint,
                    MusicGlassMiniplayer.rimScale);
            updateTint(glass);
            glass.updateStyle();
        }

        if (dock.getVisibility() != View.VISIBLE) {
            dock.setVisibility(View.VISIBLE);
            redraw = true;
        }
        if (!card.equals(nextCard)) {
            card.set(nextCard);
            redraw = true;
        }
        if (redraw) dock.invalidate();
    }

    private static void updateTint(GlassCapsuleDrawable glass) {
        final int tint = getTintColor();
        if (tint == tintedWith) return;

        tintedWith = tint;
        glass.setTintColor(tint);
    }

    /**
     * @return The view that draws the card, in the layout the pages are in, or null if it cannot be shown.
     */
    @Nullable
    private static DockView getDock(View pivotBar) {
        View content = MusicGlassNavigationBar.getContent();
        if (content == null || !(content.getParent() instanceof ViewGroup container) || container.getWidth() <= 0) {
            return null;
        }

        DockView dock = currentDock.get();
        if (dock != null && dock.getParent() == container) return dock;
        if (dock != null && dock.getParent() instanceof ViewGroup oldContainer) oldContainer.removeView(dock);

        dock = new DockView(container.getContext());
        DockHost host = new DockHost(dock);
        GlassCapsuleDrawable glass = new GlassCapsuleDrawable(dock, host, MusicGlassMiniplayer.opacityScale,
                MusicGlassMiniplayer.lightTint, MusicGlassMiniplayer.rimScale);
        dock.setBackground(glass);
        dock.setVisibility(View.GONE);
        tintedWith = 0;

        // Above the pages and below the player and the navigation bar.
        int index = container.getChildCount();
        for (int i = 0, count = container.getChildCount(); i < count; i++) {
            View child = container.getChildAt(i);
            if (child != content && (child.getId() == PLAYER_PAGE || isAncestorOf(child, pivotBar))) {
                index = i;
                break;
            }
        }
        container.addView(dock, index,
                new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        currentDock = new WeakReference<>(dock);
        currentGlass = new WeakReference<>(glass);
        final int addedAt = index;
        Logger.printDebug(() -> "Glass merged dock view added at " + addedAt);
        return dock;
    }

    private static boolean isAncestorOf(View ancestor, View view) {
        View current = view;
        while (current != null && current != ancestor) {
            current = current.getParent() instanceof View parent ? parent : null;
        }
        return current != null;
    }

    /**
     * Draws the surfaces again, the card that appears or goes away and what it replaces.
     */
    private static void invalidateSurfaces() {
        View pivotBar = MusicGlassNavigationBar.getPivotBar();
        if (pivotBar != null) pivotBar.invalidate();
        View miniplayer = MusicGlassMiniplayer.getMiniplayer();
        if (miniplayer != null) miniplayer.invalidate();
        invalidateDock();
    }

    /**
     * Draws the card again while it is shown, such as when the page behind it scrolls.
     */
    static void invalidateDock() {
        if (!merged) return;

        DockView dock = currentDock.get();
        if (dock != null) dock.invalidate();
    }

    /**
     * Moves the indicator of the selected button on the card.
     */
    static void onSelectedTabChanged() {
        GlassCapsuleDrawable glass = currentGlass.get();
        if (glass != null) glass.onSelectedTabChanged();
    }

    /**
     * Called when the color of the album art changes, or the player is closed.
     */
    static void onAlbumColorChanged() {
        Utils.runOnMainThread(() -> {
            GlassCapsuleDrawable glass = currentGlass.get();
            if (glass == null) return;

            updateTint(glass);
            invalidateDock();
        });
    }

    /**
     * Gives a touch on the miniplayer half of the card, which no view of the app took, to the views of the
     * miniplayer as they are drawn. The miniplayer is drawn lower than the app laid it out, so the layout of the
     * app can miss it, and the touch would reach the page behind the card.
     */
    private static boolean onDockTouch(DockView dock, MotionEvent event) {
        if (!merged) {
            dock.router.cancel();
            return false;
        }

        miniplayerArea.set(card.left, card.top, card.right, cardNavigationTop);
        final boolean routed = dock.router.route(dock, event, miniplayerArea, getMiniplayerParent());
        if (routed && event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            final ViewGroup target = dock.router.getTarget();
            Logger.printDebug(() -> "Glass merged dock took a touch the app missed: "
                    + (target == null ? "no view took it" : target.getClass().getSimpleName() + " took it"));
        }
        return routed;
    }

    /**
     * @return The group of views the miniplayer is in, which also has the views drawn along with it.
     */
    @Nullable
    private static ViewGroup getMiniplayerParent() {
        View miniplayer = MusicGlassMiniplayer.getMiniplayer();
        return miniplayer != null && miniplayer.getParent() instanceof ViewGroup parent ? parent : null;
    }

    /**
     * The view that draws the card. It has no accessibility or focus of its own, and the touches it takes are
     * given to the miniplayer.
     */
    private static final class DockView extends View {
        private final MusicGlassDockTouchRouter router = new MusicGlassDockTouchRouter();

        DockView(Context context) {
            super(context);
            setClickable(false);
            setFocusable(false);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            return onDockTouch(this, event);
        }

        @Override
        protected void onVisibilityChanged(View changedView, int visibility) {
            super.onVisibilityChanged(changedView, visibility);
            if (visibility != VISIBLE) router.cancel();
        }

        @Override
        protected void onDetachedFromWindow() {
            router.cancel();
            super.onDetachedFromWindow();
        }
    }

    /**
     * The card from the top of the moved miniplayer down to the bottom of the capsule of the bar, with the
     * indicator of the selected button only in the part of the bar.
     */
    private static final class DockHost implements GlassCapsuleDrawable.Host {
        private final View dock;
        private final int[] dockLocation = new int[2];
        private final int[] tabLocation = new int[2];
        private final RectF area = new RectF();
        @Nullable
        private GlassBackdrop backdrop;

        DockHost(View dock) {
            this.dock = dock;
        }

        @Override
        public void getCapsule(Rect bounds, RectF capsule) {
            if (!merged) {
                capsule.setEmpty();
                return;
            }

            dock.getLocationInWindow(dockLocation);
            capsule.set(bounds.left + card.left - dockLocation[0], bounds.top + card.top - dockLocation[1],
                    bounds.left + card.right - dockLocation[0], bounds.top + card.bottom - dockLocation[1]);
        }

        @Nullable
        @Override
        public View getSelectedTabView() {
            return MusicGlassNavigationBar.getSelectedTabForIndicator();
        }

        @Override
        public float getIndicatorTop(RectF capsule) {
            dock.getLocationInWindow(dockLocation);
            return cardNavigationTop - dockLocation[1];
        }

        @Override
        public float getSelectedTabLeft(View tab, View hostView) {
            // The tab is in the bar, which is not in the layout of the card.
            tab.getLocationInWindow(tabLocation);
            hostView.getLocationInWindow(dockLocation);
            return tabLocation[0] - dockLocation[0];
        }

        @Override
        public float getCornerRadius(RectF capsule) {
            return MusicGlassMergedDockGeometry.getCornerRadius(
                    MusicGlassMiniplayer.cornerRadius, MIN_CORNER_RADIUS, capsule.height());
        }

        @Override
        public void drawBackdrop(Canvas canvas) {
            if (!MusicGlassNavigationBar.isGlassActive()) return;

            final float blur = Math.max(MusicGlassNavigationBar.blurRadius, MusicGlassMiniplayer.blurRadius);
            getCapsule(dock.getBackground().getBounds(), area);
            area.inset(-BLUR_REACH * blur, -BLUR_REACH * blur);
            backdrop = MusicGlassNavigationBar.drawPageRegionBehind(canvas, dock, blur, area, backdrop,
                    "GlassMergedDock");
        }
    }
}
