/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/commit/b162b361af16002c46748e820972529e9af65a21 (0xrxL)
 * https://github.com/MorpheApp/morphe-patches/commit/bd962fb6868958ff833bc38497f5966bf7dbd750 (0xrxL)
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 * Copyright (C) 2026 lavinhoque33
 * Licensed under the GNU General Public License v3.0.
 * Written by lavinhoque33, 2026-12-04.
 */

package app.morphe.extension.youtube.patches.player;

import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.Nullable;

/**
 * The contents of the minimal bar shown on the player while it slides between the expanded player and the bar.
 * They fade with how far the player is dragged, in both directions, so they are already there when the player
 * becomes the bar and gone when it grows into the full player.
 * <p>
 * The bar container is laid out by YouTube for the bar, and is as big as the page for most of a slide, so the
 * controls are given the size of the bar, or of the player, and moved to where the player is.
 * <p>
 * Only views and numbers, so what it does is the same whatever the player is doing.
 */
final class MinimalSlideContent {
    /**
     * The settle morph keeps the contents at the alpha the drag left them with for this part of it,
     * which is the part where the video is still far wider than the bar.
     */
    private static final float SETTLE_FADE_START = 0.4f;

    private boolean shown;
    private float alpha;

    private boolean controlsResized;
    private int originalWidth;
    private int originalHeight;
    private int originalPaddingTop;
    private int originalPaddingBottom;

    private float nativeContainerAlpha = Float.NaN;

    private final int[] containerLocation = new int[2];
    private final int[] playerLocation = new int[2];

    boolean isShown() {
        return shown;
    }

    float getAlpha() {
        return alpha;
    }

    /**
     * How far the contents have faded in. The same for a given height whichever way the player moves,
     * so a drag that is reversed fades them back out along the way they came.
     *
     * @param startHeight The player height where the contents are not there yet.
     * @param height The player height now.
     * @param barHeight The player height where the contents are fully there.
     */
    static float fadeFor(float startHeight, float height, float barHeight) {
        if (startHeight <= barHeight) return 1f;

        return Math.min(1f, Math.max(0f, (startHeight - height) / (startHeight - barHeight)));
    }

    /**
     * Type 2 shows the contents on the whole video from the start of the drag. Type 1 shows them beside the
     * video, from when the video gets narrower than the player, which is when the player is no taller than 16:9.
     */
    static float fadeStartHeight(boolean overVideo, int expandedHeight, int playerWidth) {
        return overVideo && expandedHeight > 0 ? expandedHeight : playerWidth * 9 / 16f;
    }

    /**
     * Type 1 begins the text where the video ends, as the bar does, and the video is wider than the one of
     * the bar until the player is. Type 2 lays the contents over the whole video.
     */
    static int controlsWidth(boolean overVideo, int playerWidth, int videoWidth, int textStart) {
        return overVideo ? playerWidth : playerWidth - Math.max(0, videoWidth - textStart);
    }

    static int controlsHeight(boolean overVideo, int playerHeight, int barHeight) {
        return overVideo ? Math.max(barHeight, playerHeight) : barHeight;
    }

    /**
     * The alpha of the settle morph. It goes on from the alpha the drag left the contents with,
     * and is the plain fade of the morph when the drag showed none.
     *
     * @param from The alpha the contents are at when the morph begins.
     * @param fraction How far the morph is, from 0 to 1.
     */
    static float settleAlpha(float from, float fraction) {
        final float fade = Math.max(0f, (fraction - SETTLE_FADE_START) / (1f - SETTLE_FADE_START));

        return from + (1f - from) * Math.min(1f, fade);
    }

    /**
     * Where the controls are moved to, from where the container laid them out. They end where the player does,
     * or at its start in a right-to-left layout.
     */
    static float translationX(boolean rightToLeft, float playerLeft, int playerWidth, int controlsLeft,
                              int controlsRight) {
        return rightToLeft ? playerLeft - controlsLeft : playerLeft + playerWidth - controlsRight;
    }

    /**
     * The controls sit in the middle of the player.
     */
    static float translationY(float playerTop, int playerHeight, int controlsHeight, int controlsTop) {
        return playerTop + (playerHeight - controlsHeight) / 2f - controlsTop;
    }

    /**
     * For a slide that begins before YouTube set an alpha it can be given back, which is the alpha the container has
     * until something of ours changes it.
     */
    void rememberNativeAlphaIfUnknown(@Nullable View container) {
        if (container != null && Float.isNaN(nativeContainerAlpha)) {
            nativeContainerAlpha = container.getAlpha();
        }
    }

    /**
     * @return Whether the contents were not shown until now, and have to be set up.
     */
    boolean show() {
        final boolean wasShown = shown;
        shown = true;

        return !wasShown;
    }

    void setAlpha(float alpha) {
        this.alpha = Math.min(1f, Math.max(0f, alpha));
    }

    /**
     * Called with the alpha YouTube has just set on the container, before anything of ours changes it.
     */
    void rememberNativeAlpha(@Nullable View container) {
        if (container != null) {
            nativeContainerAlpha = container.getAlpha();
        }
    }

    /**
     * Gives the container back what YouTube last set on it. Ours is only there while the contents are shown.
     */
    void restoreNativeAlpha(@Nullable View container) {
        if (container != null && !Float.isNaN(nativeContainerAlpha)) {
            container.setAlpha(nativeContainerAlpha);
        }
    }

    /**
     * Gives the controls a size to be laid out with, and moves them to where the player is.
     *
     * @param controlsWidth The width of the controls.
     * @param controlsHeight The height of the controls, in which the contents of the bar stay in the middle.
     * @param barHeight The height the controls are laid out with in the bar.
     */
    void place(ViewGroup controls, View container, View player, int controlsWidth, int controlsHeight,
               int barHeight, boolean rightToLeft) {
        ViewGroup.LayoutParams params = controls.getLayoutParams();
        if (params == null) return;

        if (!controlsResized) {
            controlsResized = true;
            originalWidth = params.width;
            originalHeight = params.height;
            originalPaddingTop = controls.getPaddingTop();
            originalPaddingBottom = controls.getPaddingBottom();
        }

        // Kept for when the container is measured, without asking for a layout on every frame.
        params.width = controlsWidth;
        params.height = controlsHeight;

        final int extraHeight = controlsHeight - barHeight;
        final int paddingTop = originalPaddingTop + extraHeight / 2;
        final int paddingBottom = originalPaddingBottom + extraHeight - extraHeight / 2;
        if (controls.getPaddingTop() != paddingTop || controls.getPaddingBottom() != paddingBottom) {
            controls.setPadding(controls.getPaddingLeft(), paddingTop, controls.getPaddingRight(), paddingBottom);
        }

        if (controls.getWidth() != controlsWidth || controls.getHeight() != controlsHeight
                || controls.isLayoutRequested()) {
            controls.measure(View.MeasureSpec.makeMeasureSpec(controlsWidth, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(controlsHeight, View.MeasureSpec.EXACTLY));
            controls.layout(controls.getLeft(), controls.getTop(),
                    controls.getLeft() + controlsWidth, controls.getTop() + controlsHeight);
        }

        container.getLocationInWindow(containerLocation);
        player.getLocationInWindow(playerLocation);

        controls.setTranslationX(translationX(rightToLeft, playerLocation[0] - containerLocation[0],
                player.getWidth(), controls.getLeft(), controls.getRight()));
        controls.setTranslationY(translationY(playerLocation[1] - containerLocation[1],
                player.getHeight(), controlsHeight, controls.getTop()));
    }

    /**
     * Gives the controls back the size, the padding and the place the bar lays them out with.
     */
    void resetPlacement(@Nullable ViewGroup controls) {
        if (controls == null) return;

        controls.setTranslationX(0f);
        controls.setTranslationY(0f);

        ViewGroup.LayoutParams params = controls.getLayoutParams();
        if (controlsResized && params != null) {
            controlsResized = false;
            params.width = originalWidth;
            params.height = originalHeight;
            controls.setPadding(controls.getPaddingLeft(), originalPaddingTop,
                    controls.getPaddingRight(), originalPaddingBottom);
            controls.setLayoutParams(params);
        }
    }

    /**
     * The player has settled as the bar, which takes the contents over.
     *
     * @return The alpha the drag left the contents with, for the bar to go on from.
     */
    float handOff(@Nullable ViewGroup controls) {
        final float handedOver = shown ? alpha : 0f;

        resetPlacement(controls);
        shown = false;

        return handedOver;
    }

    /**
     * The drag ended anywhere but in the bar, so nothing of it stays: not the place of the controls,
     * not the alpha of the controls, and not the alpha of the container, which is YouTube's again.
     */
    void cancel(@Nullable ViewGroup controls, @Nullable View container) {
        resetPlacement(controls);
        shown = false;
        alpha = 0f;

        if (controls != null) {
            controls.setAlpha(1f);
        }
        restoreNativeAlpha(container);
    }

    /**
     * The views are new, so nothing of what the last ones were left in carries over, and they are
     * not touched.
     */
    void forget() {
        shown = false;
        alpha = 0f;
        controlsResized = false;
        nativeContainerAlpha = Float.NaN;
    }
}
