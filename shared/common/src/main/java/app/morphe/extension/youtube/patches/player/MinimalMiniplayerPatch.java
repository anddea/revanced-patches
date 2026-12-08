/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2911
 * https://github.com/MorpheApp/morphe-patches/pull/2928
 * https://github.com/MorpheApp/morphe-patches/pull/3280
 * https://github.com/MorpheApp/morphe-patches/commit/b162b361af16002c46748e820972529e9af65a21 (0xrxL)
 * https://github.com/MorpheApp/morphe-patches/commit/bd962fb6868958ff833bc38497f5966bf7dbd750 (0xrxL)
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 *
 * Modified by lavinhoque33, 2026-12-04
 */

package app.morphe.extension.youtube.patches.player;

import app.morphe.extension.youtube.settings.PlayerMiniplayerSettings;
import app.reseam.runtime.Export;

import static app.morphe.extension.youtube.patches.player.MiniplayerPatch.MiniplayerType.MINIMAL_BAR;
import static app.morphe.extension.youtube.patches.player.MiniplayerPatch.MiniplayerType.MINIMAL_BAR_2;
import static app.morphe.extension.youtube.patches.player.MiniplayerPatch.getCurrentMiniplayerType;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Insets;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.AnimatedVectorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.shapes.OvalShape;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.DisplayCutout;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.ViewTreeObserver;
import android.view.WindowInsets;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.lang.ref.WeakReference;

import app.morphe.extension.shared.ui.Dim;
import app.morphe.extension.shared.ui.ViewAnimations;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.PackageUtils;
import app.morphe.extension.shared.utils.ResourceUtils;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.patches.general.GlassNavigationBar;
import app.morphe.extension.youtube.patches.general.NavigationButtonsPatch;
import app.morphe.extension.youtube.patches.originaltitles.RestoreOriginalTitlesPatch;
import app.morphe.extension.youtube.shared.LoadedVideoMetadata;
import app.morphe.extension.youtube.shared.PlayerType;
import app.morphe.extension.youtube.shared.ShortsPlayerState;
import app.morphe.extension.youtube.shared.VideoInformation;
import app.morphe.extension.youtube.utils.ThemeUtils;
import kotlin.Unit;

/**
 * Rebuilds the legacy 'Minimal' miniplayer, which YouTube dropped the code for in 21.29.
 * <p>
 * Its layout {@code floaty_bar_controls} is still inflated as the miniplayer container, so the
 * player is reshaped into a bar and those original views are unhidden and driven from here.
 */
@SuppressWarnings("unused")
public final class MinimalMiniplayerPatch {

    /**
     * Interface to use obfuscated methods.
     */
    @Export
    public interface MiniplayerBoundsController {
        // Method is added during patching.
        void patch_setBounds(Rect bounds);
    }

    private static final int MODERN_MINIPLAYER_OVERLAY_ACTION_BUTTON = ResourceUtils.getIdIdentifier(
            "modern_miniplayer_overlay_action_button");
    private static final int MODERN_MINIPLAYER_CLOSE = ResourceUtils.getIdIdentifier(
            "modern_miniplayer_close");
    private static final int MODERN_MINIPLAYER_EXPAND = ResourceUtils.getIdIdentifier(
            "modern_miniplayer_expand");
    private static final String ACCESSIBILITY_MINIPLAYER_VIEW_STRING = ResourceUtils.getString(
            "accessibility_miniplayer_view");

    // Not read from the settings a second time, or a type changed mid-session would leave
    // this and the type the rest of the class reads disagreeing.
    private static final boolean ENABLED = getCurrentMiniplayerType() == MINIMAL_BAR
            || getCurrentMiniplayerType() == MINIMAL_BAR_2;

    private static final boolean GLASS = ENABLED && MiniplayerPatch.isGlassMiniplayerEnabled();

    /**
     * Whether the contents of the bar are drawn on the player while it slides, fading in with how far it is
     * dragged. YouTube 21.39+ hides the bar container once it has faded it out, and nothing is drawn in a hidden
     * container, so there it takes the patch to keep it shown.
     */
    private static final boolean SLIDE_CONTENT = ENABLED && (!PackageUtils.isVersionOrGreater("21.39.00")
            || isBarContainerVisibilityHooked());

    /**
     * True only when the patcher hooked where YouTube hides the bar container.
     */
    @Export
    public static boolean isBarContainerVisibilityHooked() {
        return false;
    }

    // Before the rebuilt bar was added, the other types did not use these bounds hooks.
    private static final boolean ADJUST_OTHER_TYPES_FOR_KEYBOARD = PackageUtils.isVersionOrGreater("20.37.00");

    @Nullable
    private static GlassMinimalMiniplayer glass;

    private static final boolean HIDE_TITLE =
            getCurrentMiniplayerType() == MINIMAL_BAR_2
                    && PlayerMiniplayerSettings.miniplayerHideTitle.getValue();

    /**
     * YouTube's own {@code floaty_bar_height}.
     */
    private static final int BAR_HEIGHT = Dim.dp(56);

    /**
     * Detached from the edges, so the rounded corners the miniplayer already has are visible.
     */
    private static final int BAR_MARGIN = GLASS ? app.morphe.extension.youtube.patches.general.GlassNavigationBar.MARGIN_HORIZONTAL : Dim.dp8;
    private static final int BOTTOM_SPACING = GLASS
            ? Dim.dp(app.morphe.extension.shared.settings.SeekBarRanges.clampToRange(PlayerMiniplayerSettings.miniplayerGlassBottomSpacing)) : BAR_MARGIN;

    /**
     * Type 2 draws the bar on the video, which is dimmed but never light, so the app colors
     * cannot be used. These are what YouTube puts on its own player overlays.
     */
    private static final int OVERLAY_SCRIM_COLOR = Color.argb(80, 0, 0, 0);
    private static final int OVERLAY_BUTTON_COLOR = Color.argb(80, 255, 255, 255);
    private static final int OVERLAY_DARK_BUTTON_COLOR = Color.argb(120, 0, 0, 0);
    private static final int OVERLAY_TEXT_SHADOW_COLOR = Color.argb(180, 0, 0, 0);
    private static final int OVERLAY_PRIMARY_COLOR = Color.WHITE;
    private static final int OVERLAY_SECONDARY_COLOR = Color.argb(180, 255, 255, 255);

    /**
     * Derived from the height, so the thumbnail keeps 16:9 through every frame of the morph.
     */
    private static int videoWidthFor(int height) {
        return Math.round(height * 16f / 9f);
    }

    private static final long TICK_MILLIS = 500;

    /**
     * Content description YouTube puts on the action button while the video is playing.
     */
    private static final int PAUSE_DESCRIPTION = ResourceUtils.
            getStringIdentifier("accessibility_pause");

    private static final long MORPH_MILLIS = 220;

    /**
     * The close icon of the player icon style, which the bar uses when the style has one.
     */
    private static final String CLOSE_ICON = "revanced_player_close";

    /**
     * Reused, because the bounds hooks run for every frame of a drag.
     */
    private static final Rect originalBounds = new Rect();
    private static final Rect barBounds = new Rect();

    /**
     * The last bounds YouTube itself asked for, used to keep the bar at the resting position.
     */
    private static final Rect lastBounds = new Rect();

    /**
     * The bounds the player is actually using, ours or YouTube's.
     */
    private static final Rect currentBounds = new Rect();

    private static final Rect clipBounds = new Rect();
    private static final Rect dockedBounds = new Rect();
    private static final Rect horizontalSpan = new Rect();
    private static final int[] windowLocation = new int[2];

    private static final Rect morphFrom = new Rect();
    private static final Rect morphTo = new Rect();
    private static final Rect morphCurrent = new Rect();

    private static WeakReference<ViewGroup> controlsRef = new WeakReference<>(null);
    private static WeakReference<View> barContainerRef = new WeakReference<>(null);
    private static WeakReference<TextView> titleRef = new WeakReference<>(null);
    private static WeakReference<TextView> subtitleRef = new WeakReference<>(null);
    private static WeakReference<ImageView> playPauseRef = new WeakReference<>(null);
    private static WeakReference<View> modernActionButtonRef = new WeakReference<>(null);
    private static WeakReference<View> modernCloseButtonRef = new WeakReference<>(null);
    private static WeakReference<View> modernExpandButtonRef = new WeakReference<>(null);
    private static WeakReference<View> watchPlayerRef = new WeakReference<>(null);
    private static WeakReference<View> skipAdRef = new WeakReference<>(null);
    private static WeakReference<View> navigationBarRef = new WeakReference<>(null);
    private static WeakReference<MiniplayerBoundsController> boundsControllerRef = new WeakReference<>(null);

    /**
     * In the event that a short would be opened and overwrites the video and channel
     * names, these fields will save the name and id of the video that plays in the bar.
     */
    private static String previousVideoTitle = "";
    private static String previousChannelTitle = "";
    private static String previousVideoId = "";

    private static boolean listenersInstalled;
    private static boolean playing;
    private static boolean morphing;
    private static float contentAlpha = 1f;
    private static boolean slideStartedExpanded;

    /**
     * Whether the bar container is currently moved in front of the player, and what it has to
     * go back to. Putting it back matters more than moving it: left in front it also takes the
     * taps meant for the expanded player.
     */
    private static boolean barDrawsOverPlayer;
    @Nullable
    private static Drawable originalBarBackground;
    private static int barIndexInParent;

    /**
     * A copy of the bar background, drawn beside the video while the player slides.
     */
    @Nullable
    private static Drawable barFill;

    /**
     * The contents of the bar, shown on the player while it slides. They fade in with how far the player is dragged
     * towards the bar, and out again as it is dragged back, whichever way the slide goes.
     */
    private static final MinimalSlideContent slideContent = new MinimalSlideContent();

    /**
     * Whether type 1 clips the player to its video while it slides. The glass or the fill of the bar is drawn
     * beside it, where the contents of the bar are.
     */
    private static boolean slideClipped;
    private static final Rect slideClipBounds = new Rect();

    /**
     * What the bar container had as its background before the fill of the bar was drawn in it for a slide.
     */
    @Nullable
    private static Drawable slideOriginalBackground;

    /**
     * The height of the expanded player, where type 2 begins to fade in its contents.
     */
    private static int expandedPlayerHeight;

    /**
     * The alpha a drag left the contents at, which the morph that settles the bar goes on from.
     */
    private static float morphFadeFrom;

    /**
     * Set while pushing bounds of our own, which come back through the hook that reads them.
     */
    private static boolean applyingBounds;
    private static ValueAnimator morphAnimator;

    /**
     * Whether the player currently holds the bar shape. The player type cannot answer this,
     * it already reports the new state by the time the change is delivered.
     */
    private static boolean barShapeApplied;

    // Leave room for the controls fade at the end, as in Morphe's minimize transition.
    private static final float MAX_SLIDE_PROGRESS = 0.95f;

    /**
     * The title last written to the title view. The view can show another text, as its title is
     * replaced by {@link RestoreOriginalTitlesPatch} if enabled (original or DeArrow title), and
     * writing the title again would be replaced again, so it is written when it changes, and again
     * only if the view was emptied since.
     */
    @Nullable
    private static String shownTitle;

    /**
     * The video {@link #shownTitle} was written for.
     */
    @Nullable
    private static String shownVideoId;

    /**
     * Injection point.
     * <p>
     * The legacy bar layout, looked up by YouTube itself and then left unused.
     */
    @Export
    public static void setLegacyControls(ViewGroup controlsLayout) {
        if (!ENABLED) return;

        try {
            if (glass != null) {
                glass.release();
                setBarDrawsOverPlayer(false);
                glass = null;
            }

            controlsRef = new WeakReference<>(controlsLayout);
            barContainerRef = new WeakReference<>(
                    controlsLayout.getParent() instanceof View barContainer
                            ? barContainer
                            : null
            );
            View barContainer = barContainerRef.get();
            if (GLASS && barContainer != null) {
                glass = new GlassMinimalMiniplayer(barContainer, getCurrentMiniplayerType() == MINIMAL_BAR_2);
            }

            watchPlayerRef = new WeakReference<>(null);
            skipAdRef = new WeakReference<>(null);
            navigationBarRef = new WeakReference<>(null);

            // A new watch page brings its own views, so what the last ones were left in
            // does not carry over.
            barDrawsOverPlayer = false;
            originalBarBackground = null;
            slideContent.forget();
            slideClipped = false;
            slideOriginalBackground = null;
            expandedPlayerHeight = 0;

            bindTitleView(Utils.getChildViewByResourceName(controlsLayout, "floaty_title"));
            TextView title = titleRef.get();

            TextView subtitle = Utils.getChildViewByResourceName(controlsLayout, "floaty_subtitle_text");
            subtitleRef = new WeakReference<>(subtitle);

            ImageView playPause = Utils.getChildViewByResourceName(controlsLayout, "floaty_play_pause_button");
            playPauseRef = new WeakReference<>(playPause);
            if (playPause != null) {
                playPause.setOnClickListener(v ->
                        clickModernButton(modernActionButtonRef, "play/pause"));
                holdTouch(playPause);
                styleButton(playPause);
                // The morph YouTube animates its own play button with is a 48dp drawable and
                // the plain icons are 24dp, so both are scaled into the same box.
                playPause.setScaleType(ImageView.ScaleType.FIT_CENTER);
                playPause.setPadding(Dim.dp12, Dim.dp12, Dim.dp12, Dim.dp12);
            }

            ImageView close = Utils.getChildViewByResourceName(controlsLayout, "floaty_close_button");
            if (close != null) {
                close.setOnClickListener(v -> closeBar());
                holdTouch(close);
                setStyledIcon(
                        close,
                        CLOSE_ICON,
                        "yt_outline_experimental_x_vd_theme_24",
                        "yt_outline_x_black_24"
                );
                styleButton(close);
            }

            View subtitleBar = Utils.getChildViewByResourceName(controlsLayout, "floaty_subtitle_bar");
            if (subtitleBar != null) {
                subtitleBar.setVisibility(HIDE_TITLE ? View.GONE : View.VISIBLE);
            }

            if (getCurrentMiniplayerType() == MINIMAL_BAR) {
                startAfterVideo(title);
                startAfterVideo(subtitleBar);

                // Taken again for each new layout, as the theme may have changed.
                if (barFill != null) {
                    barFill.setBounds(0, 0, 0, 0);
                    barFill = null;
                }
                Drawable barBackground = barContainer != null ? barContainer.getBackground() : null;
                if (barBackground != null && barBackground.getConstantState() != null) {
                    barFill = barBackground.getConstantState().newDrawable();
                }
            } else {
                // The contents sit on the video rather than beside it, so it is dimmed, and
                // they take the overlay colors. The buttons alone have a backdrop of their own.
                controlsLayout.setBackgroundColor(HIDE_TITLE || GLASS ? Color.TRANSPARENT : OVERLAY_SCRIM_COLOR);
                setOverlayTextColor(title, OVERLAY_PRIMARY_COLOR);
                setOverlayTextColor(subtitle, OVERLAY_SECONDARY_COLOR);
                setIconColor(playPause);
                setIconColor(close);
            }

            // Nothing drives this anymore and it would only draw an empty track.
            View progressBar = Utils.getChildViewByResourceName(controlsLayout, "progress_bar");
            if (progressBar != null) {
                progressBar.setVisibility(View.GONE);
            }

            setBarGestures(controlsLayout);

            listenToWindowLayout(controlsLayout);

            installListeners();
            updateBar();

            Logger.printDebug(() -> "Legacy miniplayer controls attached");
        } catch (Exception ex) {
            Logger.printException(() -> "setLegacyControls failure", ex);
        }
    }

    /**
     * Injection point.
     * <p>
     * YouTube hides the bar container once it has faded it out, while the player slides with the contents of the
     * bar and with the glass or the fill of the bar drawn as its background.
     */
    @Export
    public static boolean showBarContainer(View view, boolean show) {
        return show || (SLIDE_CONTENT && (slideClipped || slideContent.isShown()) && view == barContainerRef.get());
    }

    /**
     * Injection point.
     * <p>
     * YouTube unconditionally hides the legacy bar contents.
     */
    @Export
    public static int getLegacyControlsVisibility(int original) {
        if (!ENABLED) return original;

        // YouTube has just set its own alpha on the bar container, which is what a slide gives back.
        if (SLIDE_CONTENT) slideContent.rememberNativeAlpha(barContainerRef.get());

        // Any other shape and these would sit across the whole screen.
        if (inBarMode()) {
            // YouTube sets its own alpha on these right before, which the morph owns while it
            // runs. Left alone, the contents are drawn fully opaque for a frame.
            setContentAlpha(morphing ? contentAlpha : 1f);

            return View.VISIBLE;
        }

        // Moved to the player, see updateSlideContent().
        if (SLIDE_CONTENT && slideContent.isShown()) {
            applyContentAlpha(slideContent.getAlpha());

            return View.VISIBLE;
        }

        return original;
    }

    /**
     * Injection point.
     * <p>
     * Called for every miniplayer bounds change, including each frame of a drag.
     */
    @Export
    public static Rect getMiniplayerBounds(int left, int top, int right, int bottom) {
        originalBounds.set(left, top, right, bottom);

        // The Rect setter already shaped this frame before forwarding its edges to this setter.
        if (!ENABLED || (isSlide(PlayerType.getCurrent()) && originalBounds.equals(currentBounds))) {
            return originalBounds;
        }

        return getMinimalBarBounds(originalBounds);
    }

    /**
     * Injection point.
     * <p>
     * The argument belongs to YouTube and is never modified in place.
     */
    @Export
    public static Rect getMinimalBarBounds(Rect original) {
        try {
            if (!ENABLED) {
                if (!ADJUST_OTHER_TYPES_FOR_KEYBOARD) return original;

                // Keeps a miniplayer other than the bar above the keyboard and the system
                // navigation buttons, which YouTube rests it behind when the layout that holds it
                // is not shrunk to leave them out.
                if (applyingBounds) {
                    // Ours, already moved.
                    return original;
                }

                if (PlayerType.getCurrent() != PlayerType.WATCH_WHILE_MINIMIZED) {
                    // Growing into the full player, which is laid out behind them on purpose.
                    restingBounds.setEmpty();
                    return original;
                }

                View playerLayout = otherPlayerLayout();
                if (playerLayout != null) {
                    listenToWindowLayout(playerLayout);
                }

                restingBounds.set(original);
                return aboveWindowBottom(original, playerLayout);
            }

            if (applyingBounds) {
                // Ours, YouTube is only being told where the player is. Recording it as the
                // resting bounds would leave the next collapse with nothing to animate.
                currentBounds.set(original);
                return original;
            }

            if (morphing) {
                // YouTube settles its own corner miniplayer after reporting minimized, which is
                // after the morph began. Let through, that shape is drawn for a frame.
                return currentBounds;
            }

            // Prevents the video from anchoring into one of the display corners by spanning the
            // bounds to full display width, making the transition to miniplayer smoother.
            updateHorizontalSpan();
            dockedBounds.set(horizontalSpan.left, original.top, horizontalSpan.right, original.bottom);
            lastBounds.set(dockedBounds);
            final PlayerType playerType = PlayerType.getCurrent();
            if (isSlide(playerType)) {
                barBoundsFor(dockedBounds);
                interpolateSlideBounds(dockedBounds, barBounds, currentBounds);
                return currentBounds;
            }

            // While the player is up, this is only asked when the window changes, such as the
            // keyboard closing or a rotation. What YouTube gets back is where the next collapse
            // ends, so it is the bar for the new window, as it would be had nothing changed.
            final boolean minimized = playerType == PlayerType.WATCH_WHILE_MINIMIZED;
            if (minimized || playerType.isMaximizedOrFullscreen()) {
                barBoundsFor(dockedBounds);
                currentBounds.set(barBounds);
                if (minimized) {
                    barShapeApplied = true;
                }
                return barBounds;
            }

            currentBounds.set(dockedBounds);
            return dockedBounds;
        } catch (Exception ex) {
            Logger.printException(() -> "getMinimalBarBounds failure", ex);
        }

        return original;
    }

    /**
     * The drag, and the animation that settles it, supply the frames of a slide in both directions, and a drag
     * that is reversed retraces them.
     */
    private static boolean isSlide(PlayerType playerType) {
        return playerType == PlayerType.WATCH_WHILE_SLIDING_MINIMIZED_MAXIMIZED
                && (SLIDE_CONTENT || slideStartedExpanded);
    }

    static void interpolateSlideBounds(Rect docked, Rect bar, Rect result) {
        // The native slide supplies the frame position for both the swipe and its settle animation.
        final int targetTop = bar.top > 0 ? bar.top : docked.top;
        final float progress = targetTop > 0
                ? Math.min(MAX_SLIDE_PROGRESS, Math.max(0f, (float) docked.top / targetTop))
                : MAX_SLIDE_PROGRESS;

        result.set(
                interpolate(docked.left, bar.left, progress),
                interpolate(docked.top, bar.top, progress),
                interpolate(docked.right, bar.right, progress),
                interpolate(docked.bottom, bar.bottom, progress)
        );
    }

    private static void barBoundsFor(Rect resting) {
        View playerLayout = barPlayerLayout();

        // A floating miniplayer keeps a margin to the navigation bar, a docked bar sits against it.
        // While the navigation bar is away, YouTube's own resting edge is already the right one.
        int dockedBottom = resting.bottom;

        View navigationBar = navigationBar();

        // A rail beside the content says nothing about where the bar ends.
        if (navigationBar != null && navigationBar.isShown()
                && navigationBar.getWidth() >= navigationBar.getHeight()) {
            navigationBar.getLocationInWindow(windowLocation);

            // Where it rests, not where it is. YouTube slides it away while the feed scrolls, and
            // a position taken mid-slide leaves the bar underneath it once it comes back.
            final int top = windowLocation[1] - Math.round(navigationBar.getTranslationY());

            // The bounds are relative to the layout that holds the player, not to the window. That
            // layout can start below the status bar, which would otherwise move the bar down by its
            // height and put it under the navigation bar.
            int origin = 0;
            if (playerLayout != null) {
                playerLayout.getLocationInWindow(windowLocation);
                origin = windowLocation[1];
            }

            // Docked against it even when YouTube rests lower. After a recreated activity its
            // resting bounds are still the ones from before the system insets moved everything up.
            dockedBottom = top - origin;
        }

        final int bottom = Math.min(dockedBottom, windowBottomFor(playerLayout)) - BOTTOM_SPACING;

        updateHorizontalSpan();
        final int margin = glass == null ? BAR_MARGIN
                : Math.min(GlassNavigationBar.MARGIN_HORIZONTAL, Math.max(0, (horizontalSpan.width() - 1) / 2));
        barBounds.set(horizontalSpan.left + margin, bottom - BAR_HEIGHT, horizontalSpan.right - margin, bottom);
        if (glass != null) glass.fitLandscapeWidth(barBounds, playerLayout);
    }

    /**
     * Where a bar can span, relative to the layout that holds the player. Not the display metrics,
     * which measure the whole display. In landscape the window leaves out the display cutout,
     * such as a front camera hole, and the system navigation buttons can sit beside the content,
     * so a bar as wide as the display is cut off there. The window also differs from the display
     * in split screen and on foldables.
     */
    @SuppressWarnings("deprecation")
    private static void updateHorizontalSpan() {
        horizontalSpan.set(0, 0, Dim.getMetrics().widthPixels, 0);

        try {
            View watchPlayer = watchPlayer();
            if (watchPlayer == null || !(watchPlayer.getParent() instanceof View parent)) return;

            final int parentWidth = parent.getWidth();
            View root = parent.getRootView();
            if (glass != null && parentWidth > 0) {
                horizontalSpan.right = parentWidth;
            }

            WindowInsets insets = parent.getRootWindowInsets();
            if (parentWidth <= 0 || root == null || insets == null) return;

            int insetLeft;
            int insetRight;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Insets sideInsets = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                insetLeft = sideInsets.left;
                insetRight = sideInsets.right;
            } else {
                insetLeft = insets.getSystemWindowInsetLeft();
                insetRight = insets.getSystemWindowInsetRight();
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    DisplayCutout cutout = insets.getDisplayCutout();
                    if (cutout != null) {
                        insetLeft = Math.max(insetLeft, cutout.getSafeInsetLeft());
                        insetRight = Math.max(insetRight, cutout.getSafeInsetRight());
                    }
                }
            }

            // The insets are relative to the window, the bounds to the layout that holds the player.
            parent.getLocationInWindow(windowLocation);
            final int left = Math.max(0, insetLeft - windowLocation[0]);
            final int right = Math.min(parentWidth, root.getWidth() - insetRight - windowLocation[0]);

            if (glass != null) {
                final int safeLeft = Math.min(left, parentWidth);
                horizontalSpan.set(safeLeft, 0, Math.max(safeLeft, right), 0);
            } else if (right - left > 2 * BAR_MARGIN) {
                horizontalSpan.set(left, 0, right, 0);
            }
        } catch (Exception ex) {
            Logger.printException(() -> "updateHorizontalSpan failure", ex);
        }
    }

    /**
     * The lowest a miniplayer can rest in the layout that holds it, above the keyboard and the
     * system navigation buttons. That layout is no longer shrunk to leave them out when the
     * Navigation bar patch removes the keyboard margin of the page, or draws the window behind
     * the system navigation buttons for the translucent navigation bar, and YouTube then rests
     * the player behind them. Measured against them directly, so nothing changes when the layout
     * already ends above them.
     * <p>
     * The keyboard is always measured where the window insets have it. With the feature flags of
     * the translucent navigation bar left to the account, YouTube shrinks that layout by the
     * keyboard height less the system navigation buttons, so it still ends behind the keyboard.
     *
     * @param playerLayout The layout that holds the player, which the bounds are relative to.
     */
    @SuppressWarnings("deprecation")
    private static int windowBottomFor(@Nullable View playerLayout) {
        if (playerLayout == null) return Integer.MAX_VALUE;

        // This fork leaves the navigation bar layout flag to the account, so only the keyboard
        // is measured here. On Android 11+ it must also be measured before the margin hook runs.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R
                && !NavigationButtonsPatch.isKeyboardMarginRemoved()) {
            return Integer.MAX_VALUE;
        }

        WindowInsets insets = playerLayout.getRootWindowInsets();
        if (insets == null) return Integer.MAX_VALUE;

        final int insetBottom;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            insetBottom = insets.getInsets(WindowInsets.Type.ime()).bottom;
        } else {
            // The translucent navigation bar is only used from Android 12, so this is the keyboard.
            insetBottom = insets.getSystemWindowInsetBottom();
        }
        if (insetBottom <= 0) return Integer.MAX_VALUE;

        // The insets are relative to the window, the bounds to the layout that holds the player.
        playerLayout.getLocationInWindow(windowLocation);

        return playerLayout.getRootView().getHeight() - insetBottom - windowLocation[1];
    }

    private static int getWidthPixels() {
        return Dim.getMetrics().widthPixels;
    }

    /**
     * Injection point.
     * <p>
     * The rect the video is scaled into, which for a bar is a cropped slice.
     */
    @Export
    public static void applyVideoRect(Rect videoRect) {
        try {
            if (!ENABLED) {
                return;
            }

            final boolean barMode = inBarMode();
            if (!barMode && !isSlide(PlayerType.getCurrent())) {
                videoRect.left = 0;
                videoRect.right = getWidthPixels();

                return;
            }

            if (getCurrentMiniplayerType() == MINIMAL_BAR) {
                // Always at the left edge. In a right-to-left layout YouTube mirrors the rect
                // itself, which already puts the video at the end of the bar.
                videoRect.set(currentBounds);
                // The slide uses interpolated geometry, but only the bar owns the glass inset.
                if (!barMode || glass == null) {
                    videoRect.right = videoRect.left + videoWidthFor(currentBounds.height());
                } else {
                    final int padding = glass.videoPadding(currentBounds.height());
                    videoRect.inset(Math.min(padding, currentBounds.width() / 2), padding);
                    videoRect.right = Math.min(videoRect.right, videoRect.left + videoWidthFor(videoRect.height()));
                }
            } else {
                // Type 2 spans the bar with the video. YouTube fits anything that is not 16:9
                // inside the bar instead, and the miniplayer has no background of its own, so
                // the feed shows through beside it. The overflow is clipped away again.
                final float videoWidth = videoRect.width();
                final float videoHeight = videoRect.height();
                final float videoAspectRatio =
                        (videoWidth > 0 && videoHeight > 0)
                                ? videoWidth / videoHeight
                                : 16f / 9f;

                final float barWidth = currentBounds.width();
                final float barHeight = currentBounds.height();
                final float barAspectRatio = barWidth / barHeight;

                videoRect.set(currentBounds);

                if (videoAspectRatio < barAspectRatio) {
                    // Video is narrower than the bar
                    final int targetHeight = Math.round(barWidth / videoAspectRatio);
                    final int overflowY = Math.max(0, (int) (targetHeight - barHeight)) / 2;

                    videoRect.top -= overflowY;
                    videoRect.bottom += overflowY;
                } else {
                    // Video is wider than the bar
                    final int targetWidth = Math.round(barHeight * videoAspectRatio);
                    final int overflowX = Math.max(0, (int) (targetWidth - barWidth)) / 2;

                    videoRect.left -= overflowX;
                    videoRect.right += overflowX;
                }
            }
        } catch (Exception ex) {
            Logger.printException(() -> "applyVideoRect failure", ex);
        }
    }

    private static boolean inBarMode() {
        return morphing || barShapeApplied;
    }

    /** Injection point, only on the native player progress view's draw pass. */
    @Export
    public static void clipSeekbar(View seekbar, Canvas canvas) {
        if (glass != null && inBarMode()) glass.clipSeekbar(seekbar, canvas);
    }

    /**
     * Injection point.
     */
    @Export
    public static void setBoundsController(MiniplayerBoundsController controller) {
        if ((ENABLED || ADJUST_OTHER_TYPES_FOR_KEYBOARD) && boundsControllerRef.get() != controller) {
            boundsControllerRef = new WeakReference<>(controller);
        }
    }

    /**
     * Animates whatever shape the player was left in into the bar. A slow collapse settles the
     * bounds while the player still reports itself as sliding, so nothing else sets them again.
     */
    private static void applyBarShape() {
        try {
            cancelMorph();

            // The drag faded the contents in, and the morph goes on from there.
            final float fadeFrom = slideContent.handOff(controlsRef.get());
            slideClipped = false;

            if (lastBounds.isEmpty()) return;

            MiniplayerBoundsController controller = boundsControllerRef.get();
            if (controller == null) {
                Logger.printDebug(() -> "No miniplayer bounds controller");
                return;
            }

            morphFrom.set(currentBounds.isEmpty() ? lastBounds : currentBounds);
            barBoundsFor(lastBounds);
            morphTo.set(barBounds);
            barShapeApplied = true;
            showControls(true);

            if (morphFrom.equals(morphTo)) {
                setBounds(controller, morphTo);
                updateVideoClip();
                setContentAlpha(1f);
                return;
            }

            morphFadeFrom = fadeFrom;
            setContentAlpha(fadeFrom);
            runMorph(true, () -> setContentAlpha(1f));
        } catch (Exception ex) {
            morphing = false;
            Logger.printException(() -> "applyBarShape failure", ex);
        }
    }

    @SuppressWarnings("SameParameterValue")
    private static void setBounds(MiniplayerBoundsController controller, Rect bounds) {
        applyingBounds = true;
        try {
            controller.patch_setBounds(bounds);
        } finally {
            applyingBounds = false;
        }

        currentBounds.set(bounds);
    }

    private static void runMorph(boolean fadeInContent, Runnable onEnd) {
        morphing = true;

        ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(MORPH_MILLIS);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(value ->
                onMorphFrame((float) value.getAnimatedValue(), fadeInContent));
        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                morphing = false;
                morphAnimator = null;
                currentBounds.set(morphTo);
                updateVideoClip();
                onEnd.run();
                morphFadeFrom = 0f;
            }
        });

        morphAnimator = animator;
        animator.start();
    }

    private static void onMorphFrame(float fraction, boolean fadeInContent) {
        MiniplayerBoundsController controller = boundsControllerRef.get();
        if (controller == null) {
            cancelMorph();
            return;
        }

        morphCurrent.set(
                interpolate(morphFrom.left, morphTo.left, fraction),
                interpolate(morphFrom.top, morphTo.top, fraction),
                interpolate(morphFrom.right, morphTo.right, fraction),
                interpolate(morphFrom.bottom, morphTo.bottom, fraction)
        );

        setBounds(controller, morphCurrent);
        updateVideoClip();

        if (fadeInContent) {
            // The text would otherwise sit on top of the video, still wide at this point.
            setContentAlpha(MinimalSlideContent.settleAlpha(morphFadeFrom, fraction));
        }
    }

    private static void cancelMorph() {
        ValueAnimator animator = morphAnimator;
        morphAnimator = null;
        morphing = false;
        morphFadeFrom = 0f;

        if (animator != null) {
            // Cancelling would otherwise report the morph as finished.
            animator.removeAllListeners();
            animator.cancel();
        }
    }

    private static int interpolate(int from, int to, float fraction) {
        return Math.round(from + (to - from) * fraction);
    }

    private static void setContentAlpha(float alpha) {
        contentAlpha = alpha;

        applyContentAlpha(alpha);
    }

    /**
     * The contents fade through one view, or what both of them hold would fade twice. Type 1 fades the controls
     * alone, the glass or the fill beside its video is there from the start. Type 2 fades the whole bar on the
     * video, the glass or the scrim that dims it with the contents.
     */
    private static void applyContentAlpha(float alpha) {
        final boolean fadeContainer = SLIDE_CONTENT && getCurrentMiniplayerType() == MINIMAL_BAR_2;

        ViewGroup controls = controlsRef.get();
        if (controls != null) {
            controls.setAlpha(fadeContainer ? 1f : alpha);
        }

        View container = barContainerRef.get();
        if (SLIDE_CONTENT && container != null) {
            container.setAlpha(fadeContainer ? alpha : 1f);
        }
    }

    /**
     * Called from {@link MiniplayerPatch} for each modern overlay button that is created.
     */
    static void setModernOverlayButton(View button) {
        if (!ENABLED) return;

        try {
            final int id = button.getId();
            if (id == MODERN_MINIPLAYER_OVERLAY_ACTION_BUTTON) {
                modernActionButtonRef = new WeakReference<>(button);
            } else if (id == MODERN_MINIPLAYER_CLOSE) {
                modernCloseButtonRef = new WeakReference<>(button);
            } else if (id == MODERN_MINIPLAYER_EXPAND) {
                // Kept in place, it is the only handle on expanding the player.
                modernExpandButtonRef = new WeakReference<>(button);
                return;
            } else {
                return;
            }

            // The bar has its own buttons, and these would otherwise draw over the video box.
            // Clicks are still forwarded to them after they leave the hierarchy.
            Utils.hideViewByRemovingFromParentUnderCondition(true, button);
        } catch (Exception ex) {
            Logger.printException(() -> "setModernOverlayButton failure", ex);
        }
    }

    /**
     * YouTube reads a gesture against the shape of its own miniplayer, which the bar is not, so
     * the bar answers for itself: a tap or a drag up expands, a drag down closes.
     */
    @SuppressLint("ClickableViewAccessibility")
    private static void setBarGestures(ViewGroup controlsLayout) {
        final int slop = Dim.dp20;

        controlsLayout.setClickable(true);
        controlsLayout.setContentDescription(ACCESSIBILITY_MINIPLAYER_VIEW_STRING);
        controlsLayout.setOnClickListener(v -> expandPlayer());

        controlsLayout.setOnTouchListener(new View.OnTouchListener() {
            float downX;
            float downY;

            @Override
            public boolean onTouch(View view, MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = event.getRawX();
                        downY = event.getRawY();
                        keepTouchFromParent(view);
                        return true;

                    case MotionEvent.ACTION_UP:
                        final float draggedUp = downY - event.getRawY();

                        if (draggedUp > slop) {
                            expandPlayer();
                        } else if (-draggedUp > slop) {
                            closeBar();
                        } else if (Math.abs(event.getRawX() - downX) < slop) {
                            // Goes through the click, so accessibility services see it.
                            view.performClick();
                        }
                        return true;

                    default:
                        // Held for the whole gesture, the watch layout reads the moves as a pan.
                        return true;
                }
            }
        });
    }

    /**
     * The close button hides the miniplayer outright, so the bar sees itself out first.
     */
    private static void closeBar() {
        if (!barShapeApplied || boundsControllerRef.get() == null) {
            clickModernButton(modernCloseButtonRef, "close");
            return;
        }

        cancelMorph();

        morphFrom.set(currentBounds);
        morphTo.set(currentBounds);
        // Clear of the screen, not one bar height down. That only reaches the navigation bar,
        // which the bar then sits behind until YouTube is done closing after the click below.
        morphTo.offset(0, Dim.getScreenHeight() - currentBounds.top);

        runMorph(false, () -> clickModernButton(modernCloseButtonRef, "close"));
    }

    private static void expandPlayer() {
        if (clickModernButton(modernExpandButtonRef, "expand")) return;

        ViewGroup controls = controlsRef.get();
        if (controls != null && controls.getParent() instanceof View floatyBar) {
            floatyBar.performClick();
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private static void holdTouch(View button) {
        button.setOnTouchListener((view, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                keepTouchFromParent(view);
            }

            return false;
        });
    }

    /**
     * Otherwise the watch layout intercepts the gesture and acts on it as well.
     */
    private static void keepTouchFromParent(View view) {
        ViewParent parent = view.getParent();
        if (parent != null) {
            parent.requestDisallowInterceptTouchEvent(true);
        }
    }

    private static boolean clickModernButton(WeakReference<View> buttonRef, String description) {
        View button = buttonRef.get();
        if (button == null) {
            Logger.printDebug(() -> "No modern miniplayer button for: " + description);
            return false;
        }

        return button.performClick();
    }

    private static void installListeners() {
        if (listenersInstalled) return;
        listenersInstalled = true;
        if (!SLIDE_CONTENT) slideStartedExpanded = PlayerType.getCurrent().isMaximizedOrFullscreen();

        ShortsPlayerState.getOnChange().addObserver(state -> {
            if (state.isClosed()) Utils.runOnMainThreadNowOrLater(MinimalMiniplayerPatch::refreshVisibleText);
            return Unit.INSTANCE;
        });

        PlayerType.getOnChange().addObserver((PlayerType type) -> {
            final boolean minimized = type == PlayerType.WATCH_WHILE_MINIMIZED;

            Utils.runOnMainThreadNowOrLater(() -> {
                final boolean sliding = type == PlayerType.WATCH_WHILE_SLIDING_MINIMIZED_MAXIMIZED;
                if (!SLIDE_CONTENT && !sliding) {
                    slideStartedExpanded = type.isMaximizedOrFullscreen();
                }

                setBarActive(minimized);

                if (minimized) {
                    refreshContents();
                    applyBarShape();
                } else {
                    barShapeApplied = false;

                    // A dismissal is the bar sliding itself away, anything else grows the
                    // player back and has to be uncovered, or it stays clipped.
                    if (type != PlayerType.WATCH_WHILE_SLIDING_MINIMIZED_DISMISSED) {
                        cancelMorph();
                    }

                    // A slide shows and hides the contents itself, which are not hidden while it goes on.
                    if (!morphing && !(SLIDE_CONTENT && sliding)) {
                        // Done here as well, YouTube does not always run its own pass in time.
                        showControls(false);
                    }
                }

                updateVideoClip();
            });
            return Unit.INSTANCE;
        });

        if (PlayerType.getCurrent() == PlayerType.WATCH_WHILE_MINIMIZED && !barShapeApplied) {
            Utils.runOnMainThreadNowOrLater(MinimalMiniplayerPatch::applyBarShape);
        }
    }

    private static void setBarActive(boolean active) {
        VideoInformation.setDisplayMetadataListener(active ? MinimalMiniplayerPatch::refreshVisibleText : null);
        BarRefresh.TICKER.setRunning(active);
    }

    private static void refreshVisibleText() {
        if (PlayerType.getCurrent() == PlayerType.WATCH_WHILE_MINIMIZED && ShortsPlayerState.getCurrent().isClosed()) {
            updateText();
        }
    }

    private static void updateBar() {
        final boolean minimized = PlayerType.getCurrent() == PlayerType.WATCH_WHILE_MINIMIZED;

        updateVideoClip();
        setBarActive(minimized);
        refreshContents();
        showControls(minimized);
        if (minimized && !morphing) {
            setContentAlpha(1f);
        }
        if (minimized && !barShapeApplied) {
            applyBarShape();
        }
    }

    /**
     * The skip button is in the player overlay, so an ad cannot be skipped while it is clipped.
     */
    private static boolean isSkipAdShown() {
        View skipAd = skipAdRef.get();
        if (skipAd == null) {
            skipAd = findInWindow("modern_miniplayer_skip_ad_button");
            if (skipAd == null) return false;

            skipAdRef = new WeakReference<>(skipAd);
        }

        return skipAd.isShown();
    }

    /**
     * For the views outside the bar layout, which the bar only reaches through the window.
     */
    @Nullable
    private static View findInWindow(String name) {
        ViewGroup controls = controlsRef.get();
        if (controls == null) return null;

        return Utils.getChildViewByResourceName(controls.getRootView(), name);
    }

    @Nullable
    private static View navigationBar() {
        View navigationBar = navigationBarRef.get();
        if (navigationBar != null) return navigationBar;

        navigationBar = findInWindow("bottom_bar_container");
        if (navigationBar != null) {
            navigationBarRef = new WeakReference<>(navigationBar);
            navigationBar.removeOnLayoutChangeListener(navigationBarLayoutListener);
            navigationBar.addOnLayoutChangeListener(navigationBarLayoutListener);
        }

        return navigationBar;
    }

    /**
     * Without the translucent navigation bar, a recreated activity lays the navigation bar out
     * before the system insets move it up, and a bar placed against that stays underneath it.
     */
    private static final View.OnLayoutChangeListener navigationBarLayoutListener =
            (view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
                if (top != oldTop || bottom != oldBottom) {
                    // Not from inside the layout pass the change is reported from.
                    Utils.runOnMainThread(MinimalMiniplayerPatch::reapplyBarBounds);
                }
            };

    /**
     * The player changes size for every frame of a slide without asking for its bounds.
     */
    private static final View.OnLayoutChangeListener watchPlayerLayoutListener =
            (view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
                if (SLIDE_CONTENT) {
                    updateVideoClip();
                } else {
                    updateBarFill(view);
                }
                if (glass != null) glass.invalidate();
            };

    /**
     * The window bottom the miniplayer was last placed against.
     */
    private static int lastWindowBottom = Integer.MAX_VALUE;

    private static WeakReference<ViewTreeObserver> windowObserverRef = new WeakReference<>(null);

    /**
     * The bounds YouTube last gave a miniplayer other than the bar, while minimized.
     */
    private static final Rect restingBounds = new Rect();

    private static WeakReference<View> otherWatchPlayerRef = new WeakReference<>(null);

    /**
     * YouTube asks for the bounds when the navigation bar goes away for the keyboard, which is
     * before the keyboard is reported as shown, and does not ask again once it is.
     */
    private static final ViewTreeObserver.OnGlobalLayoutListener windowLayoutListener = () -> {
        final int windowBottom = windowBottomFor(ENABLED ? barPlayerLayout() : otherPlayerLayout());
        if (windowBottom == lastWindowBottom) {
            // A capsule width or a horizontal inset can change without moving the window bottom.
            if (glass != null && !morphing && !lastBounds.isEmpty() && inBarMode()) {
                barBoundsFor(lastBounds);
                if (!barBounds.equals(currentBounds)) {
                    Utils.runOnMainThread(MinimalMiniplayerPatch::reapplyBarBounds);
                }
            }
            return;
        }
        lastWindowBottom = windowBottom;

        // Not from inside the layout pass the change is reported from.
        if (ENABLED) {
            Utils.runOnMainThread(MinimalMiniplayerPatch::reapplyBarBounds);
            return;
        }

        Utils.runOnMainThread(() -> {
            if (restingBounds.isEmpty() || PlayerType.getCurrent() != PlayerType.WATCH_WHILE_MINIMIZED) {
                return;
            }

            MiniplayerBoundsController controller = boundsControllerRef.get();
            if (controller == null) return;

            applyingBounds = true;
            try {
                controller.patch_setBounds(aboveWindowBottom(new Rect(restingBounds), otherPlayerLayout()));
            } finally {
                applyingBounds = false;
            }
        });
    };

    private static void listenToWindowLayout(View view) {
        ViewTreeObserver observer = view.getViewTreeObserver();
        if (observer == windowObserverRef.get()) return;
        windowObserverRef = new WeakReference<>(observer);

        observer.removeOnGlobalLayoutListener(windowLayoutListener);
        observer.addOnGlobalLayoutListener(windowLayoutListener);
    }

    /**
     * A new rect when moved, as YouTube can keep the one it gets back.
     */
    private static Rect aboveWindowBottom(Rect bounds, @Nullable View playerLayout) {
        // The margin YouTube itself keeps around its floating miniplayer.
        final int lowestBottom = windowBottomFor(playerLayout) - BOTTOM_SPACING;
        if (bounds.bottom <= lowestBottom) return bounds;

        Rect moved = new Rect(bounds);
        moved.offset(0, lowestBottom - bounds.bottom);
        return moved;
    }

    @Nullable
    private static View barPlayerLayout() {
        View watchPlayer = watchPlayer();
        return watchPlayer != null && watchPlayer.getParent() instanceof View parent ? parent : null;
    }

    /**
     * The other miniplayer types have no bar layout to reach the window through.
     */
    @Nullable
    private static View otherPlayerLayout() {
        View watchPlayer = otherWatchPlayerRef.get();
        // A recreated activity brings its own.
        if (watchPlayer == null || !watchPlayer.isAttachedToWindow()) {
            Activity activity = Utils.getActivity();
            if (activity == null) return null;

            watchPlayer = Utils.getChildViewByResourceName(activity.getWindow().getDecorView(), "watch_player");
            if (watchPlayer == null) return null;

            otherWatchPlayerRef = new WeakReference<>(watchPlayer);
        }

        return watchPlayer.getParent() instanceof View parent ? parent : null;
    }

    private static void reapplyBarBounds() {
        if (morphing || lastBounds.isEmpty()) return;

        // While the player is up the bar is where the next collapse ends. The keyboard closing
        // under it moves the navigation bar only after YouTube asked where that is.
        if (!barShapeApplied && !PlayerType.getCurrent().isMaximizedOrFullscreen()) return;

        MiniplayerBoundsController controller = boundsControllerRef.get();
        if (controller == null) return;

        barBoundsFor(lastBounds);
        if (barBounds.equals(currentBounds)) return;

        setBounds(controller, barBounds);
        updateVideoClip();
    }

    private static final class BarRefresh {
        static final BarTicker TICKER = new BarTicker(MinimalMiniplayerPatch::updateVideoClip);
    }

    /** Owned by the main thread. Starting the next session must not resume the previous timer. */
    static final class BarTicker implements Runnable {
        private final Handler handler = new Handler(Looper.getMainLooper());
        private final Runnable refresh;
        private boolean running;

        BarTicker(Runnable refresh) {
            this.refresh = refresh;
        }

        void setRunning(boolean start) {
            if (running == start) return;
            running = start;
            if (start) {
                // Both entry paths refresh the bar immediately.
                handler.postDelayed(this, TICK_MILLIS);
            } else {
                handler.removeCallbacks(this);
            }
        }

        @Override
        public void run() {
            if (!running) return;
            handler.postDelayed(this, TICK_MILLIS);
            try {
                refresh.run();
            } catch (Exception ex) {
                setRunning(false);
                Logger.printException(() -> "Miniplayer refresh failed", ex);
            }
        }
    }

    /**
     * Injection point.
     * <p>
     * Called by YouTube whenever it changes the miniplayer action button icon.
     */
    @Export
    public static void setPlaybackIcon(int contentDescriptionId) {
        if (ENABLED) {
            setPlaying(contentDescriptionId == PAUSE_DESCRIPTION);
        }
    }

    private static void setPlaying(boolean isPlaying) {
        if (playing == isPlaying) return;

        playing = isPlaying;
        updatePlayPauseIcon(true);
    }

    /**
     * The video is drawn over the start of the bar, so the text begins after it.
     */
    private static void startAfterVideo(View view) {
        if (view == null) return;

        ViewGroup.LayoutParams params = view.getLayoutParams();
        if (params instanceof ViewGroup.MarginLayoutParams marginParams) {
            final int padding = glass == null ? 0 : glass.videoPadding(BAR_HEIGHT);
            marginParams.setMarginStart(2 * padding + videoWidthFor(BAR_HEIGHT - 2 * padding));
            view.setLayoutParams(marginParams);
        }
    }

    /**
     * The player draws outside the bar, so it is clipped down to the box the video belongs in.
     * The box is taken from the shape the player currently has.
     */
    private static void updateVideoClip() {
        keepTitleShown();
        View watchPlayer = watchPlayer();
        if (watchPlayer == null) return;

        // Also updates what follows whether the player slides: the contents, the clip and the fill of
        // type 1, and the contents of type 2, which the glass and the order of type 2 follow below.
        updateSlide(watchPlayer);

        final boolean overVideo = getCurrentMiniplayerType() == MINIMAL_BAR_2;
        final boolean barMode = inBarMode();
        final boolean sliding = overVideo ? slideContent.isShown() : slideClipped;
        final int height = currentBounds.height();
        final int width = currentBounds.width();

        final boolean drawGlass = glass != null && (sliding || (barMode && width > 0 && height > 0));
        if (glass != null && !drawGlass) glass.update(watchPlayer, false);

        // Not from showControls(), which YouTube bypasses when it puts the bar up itself.
        // Called for every bounds change and tick, and does nothing once the order is set.
        if (overVideo) {
            setBarDrawsOverPlayer(barMode || sliding);
        }

        if (drawGlass) glass.update(watchPlayer, true);

        if (!overVideo) {
            if (!SLIDE_CONTENT) updateBarFill(watchPlayer);

            final int padding = drawGlass && barMode ? glass.videoPadding(height) : 0;
            final int videoWidth = videoWidthFor(height - 2 * padding);

            // Only a bar is far wider than the video it holds. Going by the state instead would
            // uncover the video for as long as the player still holds the bar shape. Ads are
            // uncovered as well, their skip button is part of the overlay this hides.
            if (!barMode || height <= 0 || width <= videoWidth + 2 * padding || isSkipAdShown()) {
                // A slide keeps the player clipped to its video, with the glass or the fill beside it.
                watchPlayer.setClipBounds(slideClipped ? slideClipBounds : null);
                if (drawGlass) {
                    glass.roundVideo(watchPlayer, slideClipped ? slideClipBounds : null,
                            watchPlayer.getWidth(), watchPlayer.getHeight(), 0);
                }
                return;
            }

            clipBounds.set(padding, padding, padding + videoWidth, height - padding);
            if (Utils.isRightToLeftLocale()) {
                clipBounds.offset(width - videoWidth - 2 * padding, 0);
            }
            if (drawGlass) glass.roundVideo(watchPlayer, clipBounds, width, height, padding);
        } else {
            // Type 2 keeps the video as the background of the bar, and YouTube lays it out at
            // the full bar width in 16:9, far taller than the bar. Uncut it hangs over the
            // feed and the navigation bar.
            if (!barMode || height <= 0) {
                watchPlayer.setClipBounds(null);
                if (drawGlass) {
                    // The corners of the video follow the corners of the glass, which round as it fades in.
                    clipBounds.set(0, 0, watchPlayer.getWidth(), watchPlayer.getHeight());
                    glass.roundVideo(watchPlayer, clipBounds, clipBounds.width(), clipBounds.height(), 0,
                            slideContent.getAlpha());
                }
                return;
            }

            clipBounds.set(0, 0, width, height);
            if (drawGlass) glass.roundVideo(watchPlayer, clipBounds, width, height, 0);
        }

        watchPlayer.setClipBounds(clipBounds);
    }

    /**
     * Type 2 draws the bar on the video, and the player holds a {@code SurfaceView} that punches
     * a hole through whatever was drawn before it, so the bar has to come after the player in the
     * watch layout. Elevation is no use, this layout draws its children through its own
     * {@code drawChild} and does not order them by it.
     * <p>
     * The order is put back when the bar goes away. It also decides who gets a touch first, and
     * a bar left in front swallows the taps that should reach the expanded player.
     */
    private static void setBarDrawsOverPlayer(boolean over) {
        if (barDrawsOverPlayer == over) return;

        View barContainer = barContainerRef.get();
        if (barContainer != null && barContainer.getParent() instanceof ViewGroup parent) {
            if (over) {
                barIndexInParent = parent.indexOfChild(barContainer);

                originalBarBackground = barContainer.getBackground();
                // The video is the background, the controls on top of it already dim it.
                barContainer.setBackground(null);
                parent.bringChildToFront(barContainer);
            } else {
                barContainer.setBackground(originalBarBackground);
                originalBarBackground = null;

                final int childCount = parent.getChildCount();
                if (parent.indexOfChild(barContainer) == childCount - 1) {
                    // Moving everything the bar jumped over back to the front, in order, leaves
                    // the bar itself at the index it started from.
                    for (int i = barIndexInParent; i < childCount - 1; i++) {
                        parent.bringChildToFront(parent.getChildAt(barIndexInParent));
                    }
                }
            }
        }

        barDrawsOverPlayer = over;
    }

    /**
     * Without the contents of a slide, see {@link #SLIDE_CONTENT}: while sliding the player is not clipped yet,
     * and YouTube paints it black beside the video whatever the theme is. The bar background goes over that, so
     * the bar has the same color from the start of the slide to the end of the morph.
     * <p>
     * Taken from the view and not the bounds, which only say where the slide ends. YouTube
     * moves the player and the video towards there together, so the video stays 16:9.
     */
    private static void updateBarFill(View watchPlayer) {
        if (barFill == null) return;

        final int width = watchPlayer.getWidth();
        final int height = watchPlayer.getHeight();
        final int videoWidth = videoWidthFor(height);

        if (PlayerType.getCurrent() != PlayerType.WATCH_WHILE_SLIDING_MINIMIZED_MAXIMIZED
                || height <= 0 || width <= videoWidth) {
            barFill.setBounds(0, 0, 0, 0);
        } else if (Utils.isRightToLeftLocale()) {
            barFill.setBounds(0, 0, width - videoWidth, height);
        } else {
            barFill.setBounds(videoWidth, 0, width, height);
        }
    }

    /**
     * The fill of type 1 without the glass, drawn as the background of the bar container where the player is while
     * it slides. The player is clipped to its video meanwhile, so the fill shows beside the video, under the
     * contents of the bar, as in the bar.
     */
    private static final Drawable SLIDE_FILL = new Drawable() {
        private final int[] playerLocation = new int[2];
        private final int[] containerLocation = new int[2];

        @Override
        public void draw(@NonNull Canvas canvas) {
            Drawable fill = barFill;
            View container = barContainerRef.get();
            View player = watchPlayerRef.get();
            if (fill == null || container == null || player == null) return;

            player.getLocationInWindow(playerLocation);
            container.getLocationInWindow(containerLocation);
            final int left = playerLocation[0] - containerLocation[0];
            final int top = playerLocation[1] - containerLocation[1];
            fill.setBounds(left, top, left + player.getWidth(), top + player.getHeight());
            fill.draw(canvas);
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(@Nullable ColorFilter colorFilter) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    };

    /**
     * Called for every frame of a slide, and whenever the clip of the video is updated.
     * <p>
     * Type 1 holds the video at the start of the bar. While sliding, YouTube paints the player black beside the
     * video whatever the theme is, so the player is clipped to the video, and the glass or the fill of the bar is
     * drawn beside it, where the player is, with the contents of the bar. Once the player stops sliding,
     * {@link #updateVideoClip()} sets the clip of the bar, or removes the clip.
     * <p>
     * Type 2 holds the whole video and draws the bar on it, so the bar is moved in front of the player.
     * <p>
     * Taken from the view and not the bounds, which only say where the slide ends. YouTube moves the player and
     * the video towards there together, so the video stays 16:9.
     */
    private static void updateSlide(View watchPlayer) {
        if (!SLIDE_CONTENT) return;

        final int width = watchPlayer.getWidth();
        final int height = watchPlayer.getHeight();
        final boolean sliding = isSlide(PlayerType.getCurrent()) && width > 0 && height > 0 && !inBarMode();

        if (getCurrentMiniplayerType() == MINIMAL_BAR_2) {
            if (PlayerType.getCurrent() == PlayerType.WATCH_WHILE_MAXIMIZED && height > 0) {
                expandedPlayerHeight = height;
            }

            updateSlideContent(watchPlayer, sliding);
            return;
        }

        final int videoWidth = videoWidthFor(height);
        final boolean besideVideo = sliding && width > videoWidth && (glass != null || barFill != null);

        slideClipped = besideVideo;
        if (besideVideo) {
            if (Utils.isRightToLeftLocale()) {
                slideClipBounds.set(width - videoWidth, 0, width, height);
            } else {
                slideClipBounds.set(0, 0, videoWidth, height);
            }
        }

        updateSlideFill(besideVideo);
        updateSlideContent(watchPlayer, besideVideo);
    }

    /**
     * The glass is the background of the bar container through {@link GlassMinimalMiniplayer}, and without it the
     * fill of the bar is, while the player slides.
     */
    private static void updateSlideFill(boolean besideVideo) {
        View container = barContainerRef.get();
        if (glass != null || container == null) return;

        Drawable background = container.getBackground();
        if (besideVideo) {
            if (background != SLIDE_FILL) {
                slideOriginalBackground = background;
                container.setBackground(SLIDE_FILL);
            }
            // The fill follows the player while it moves.
            container.invalidate();
        } else if (background == SLIDE_FILL) {
            container.setBackground(slideOriginalBackground);
            slideOriginalBackground = null;
        }
    }

    /**
     * While the player slides, the contents of the bar are shown on the player, and fade in as far as the player
     * is dragged towards the bar, so they are already there when the player becomes the bar. The bar container
     * is as big as the page for most of a slide, so the controls are given the size of the bar and moved to where
     * the player is. YouTube no longer lays out the container once it has faded it out, so the controls are
     * laid out here.
     * <p>
     * Type 1 shows them beside the video, from when the video starts to get narrower than the player.
     * Type 2 shows them on the whole video, from the start of the drag.
     *
     * @param sliding Whether the player slides, with the video beside the bar for type 1.
     */
    private static void updateSlideContent(View watchPlayer, boolean sliding) {
        ViewGroup controls = controlsRef.get();
        View container = barContainerRef.get();
        if (controls == null || container == null) return;

        if (!sliding) {
            if (!slideContent.isShown()) return;

            slideContent.resetPlacement(controls);

            // Kept for the bar, which fades the contents in the rest of the way once the player is minimized.
            if (PlayerType.getCurrent() == PlayerType.WATCH_WHILE_MINIMIZED) return;

            // Dragged back, or the drag ended anywhere but in the bar: nothing of the slide stays.
            slideContent.cancel(controls, container);
            if (!inBarMode()) {
                showControls(false);
            }
            return;
        }

        if (slideContent.show()) {
            slideContent.rememberNativeAlphaIfUnknown(container);
            refreshContents();
            showControls(true);
        }

        final boolean overVideo = getCurrentMiniplayerType() == MINIMAL_BAR_2;
        final int width = watchPlayer.getWidth();
        final int height = watchPlayer.getHeight();

        // The text begins where the video ends, as in the bar.
        final int padding = glass == null ? 0 : glass.videoPadding(BAR_HEIGHT);
        final int textStart = 2 * padding + videoWidthFor(BAR_HEIGHT - 2 * padding);

        slideContent.place(controls, container, watchPlayer,
                MinimalSlideContent.controlsWidth(overVideo, width, videoWidthFor(height), textStart),
                MinimalSlideContent.controlsHeight(overVideo, height, BAR_HEIGHT),
                BAR_HEIGHT, Utils.isRightToLeftLocale());

        slideContent.setAlpha(MinimalSlideContent.fadeFor(
                MinimalSlideContent.fadeStartHeight(overVideo, expandedPlayerHeight, width), height, BAR_HEIGHT));
        applyContentAlpha(slideContent.getAlpha());
    }

    @Nullable
    private static View watchPlayer() {
        View watchPlayer = watchPlayerRef.get();
        if (watchPlayer != null) return watchPlayer;

        if (controlsRef.get() == null) return null;

        watchPlayer = findInWindow("watch_player");
        if (watchPlayer == null) {
            Logger.printDebug(() -> "Could not find the player view");
            return null;
        }

        watchPlayerRef = new WeakReference<>(watchPlayer);

        if (barFill != null && !SLIDE_CONTENT) {
            watchPlayer.getOverlay().add(barFill);
        }
        if (SLIDE_CONTENT || barFill != null || glass != null) {
            watchPlayer.removeOnLayoutChangeListener(watchPlayerLayoutListener);
            watchPlayer.addOnLayoutChangeListener(watchPlayerLayoutListener);
        }

        return watchPlayer;
    }

    private static void showControls(boolean show) {
        ViewGroup controls = controlsRef.get();
        if (controls == null) return;

        controls.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private static void refreshContents() {
        updateText();
        updatePlayPauseIcon(false);
    }

    private static void updateText() {
        // The id of the video that is loaded is known before the title, unlike the id of the opened video.
        final String playingVideoId = VideoInformation.getStartingOrPlayingVideoId();
        LoadedVideoMetadata.Entry playing = MinimalTitleText.metadataOfBarVideo(
                ShortsPlayerState.getCurrent().isOpen(), playingVideoId, VideoInformation.getLoadedMetadata());
        if (playing != null) {
            previousVideoTitle = RestoreOriginalTitlesPatch.getTitle(playingVideoId, playing.title);
            previousChannelTitle = playing.channelName;
            previousVideoId = playingVideoId;
        }

        TextView titleView = titleView();
        if (titleView != null) {
            showTitle(titleView);
        }

        TextView subtitle = subtitleRef.get();
        if (!previousChannelTitle.isEmpty() && setText(subtitle, previousChannelTitle)) {
            subtitle.setVisibility(View.VISIBLE);
        }
    }

    /**
     * YouTube empties the title view while it switches to the next video, and a video that ends while the bar
     * rests is followed by the next one without the bar being opened, so nothing else writes the title again.
     * Checked with every refresh of the bar, it takes no allocation unless the title has to be written.
     */
    private static void keepTitleShown() {
        if (PlayerType.getCurrent() != PlayerType.WATCH_WHILE_MINIMIZED || !ShortsPlayerState.getCurrent().isClosed()) {
            return;
        }

        TextView titleView = titleView();
        if (titleView != null) {
            showTitle(titleView);
        }
    }

    private static void showTitle(TextView titleView) {
        if (MinimalTitleText.needsWrite(
                previousVideoTitle, previousVideoId, shownTitle, shownVideoId, titleView.getText())) {
            shownTitle = previousVideoTitle;
            shownVideoId = previousVideoId;
            RestoreOriginalTitlesPatch.setTitleOfVideo(titleView, previousVideoId, previousVideoTitle);
        }

        final int visibility = titleView.getVisibility();
        final int wantedVisibility = MinimalTitleText.visibilityFor(HIDE_TITLE, previousVideoTitle, visibility);
        if (wantedVisibility != visibility) {
            titleView.setVisibility(wantedVisibility);
        }
    }

    private static void bindTitleView(@Nullable TextView titleView) {
        titleRef = new WeakReference<>(titleView);
        shownTitle = null;
        shownVideoId = null;
        if (titleView != null && HIDE_TITLE) {
            titleView.setVisibility(View.GONE);
        }
    }

    /**
     * The title view of the bar. If YouTube inflated the controls again without telling, the view that was
     * bound is not on screen any more, and the one that is takes its place.
     */
    @Nullable
    private static TextView titleView() {
        TextView titleView = titleRef.get();
        if (titleView == null || titleView.isAttachedToWindow()) return titleView;

        ViewGroup controls = controlsRef.get();
        if (controls == null || !controls.isAttachedToWindow()) return titleView;

        TextView current = Utils.getChildViewByResourceName(controls, "floaty_title");
        if (current == null || current == titleView) return titleView;

        bindTitleView(current);

        return current;
    }

    private static boolean setText(TextView view, String text) {
        if (view == null) return false;

        if (!text.contentEquals(view.getText())) {
            view.setText(text);
        }

        return true;
    }

    /**
     * @param morph Whether the state changed while the bar was up, which is the only time
     *              animating the icon makes sense.
     */
    private static void updatePlayPauseIcon(boolean morph) {
        ImageView playPause = playPauseRef.get();
        if (playPause == null) return;

        if (morph && startIconMorph(playPause)) return;

        if (playing) {
            setIcon(playPause, "yt_fill_experimental_pause_vd_theme_24",
                    "yt_fill_pause_vd_theme_24");
        } else {
            setIcon(playPause, "yt_fill_experimental_play_vd_theme_24",
                    "yt_fill_play_arrow_vd_theme_24");
        }
    }

    /**
     * The touch feedback YouTube puts on these buttons is rectangular, which a round button
     * cannot use, so the background is replaced rather than kept.
     */
    private static void styleButton(View button) {
        final boolean overVideo = getCurrentMiniplayerType() == MINIMAL_BAR_2;

        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        final int foreground = overVideo ? OVERLAY_PRIMARY_COLOR : ThemeUtils.getAppForegroundColor();
        // Beside the video this follows the theme, so a custom app color carries into the bar.
        // On the video it is a translucent scrim instead, which the video shows through.
        // Without text the video is not dimmed, and a light circle is lost on a light video.
        final int color;
        if (overVideo) {
            color = HIDE_TITLE ? OVERLAY_DARK_BUTTON_COLOR : OVERLAY_BUTTON_COLOR;
        } else if (GLASS) {
            color = Color.argb(28, Color.red(foreground), Color.green(foreground), Color.blue(foreground));
        } else {
            color = ThemeUtils.adjustColorBrightness(ThemeUtils.getAppBackgroundColor(), 0.9f, 1.25f);
        }
        circle.setColor(color);

        // 48dp is the touch target, 40dp the button, which also keeps the circles apart.
        Drawable inset = new InsetDrawable(circle, Dim.dp4);
        Drawable ripple = new InsetDrawable(new ShapeDrawable(new OvalShape()), Dim.dp4);

        RippleDrawable background = new RippleDrawable(
                ColorStateList.valueOf(Color.argb(60, Color.red(foreground),
                        Color.green(foreground), Color.blue(foreground))),
                inset,
                ripple);
        // Layers nest their padding, which would inset the mask a second time and draw the
        // ripple smaller than the circle it belongs to.
        background.setPaddingMode(LayerDrawable.PADDING_MODE_STACK);

        button.setBackground(background);

        ViewAnimations.applyPressEffect(button);
    }

    /**
     * The app ships the drawable its own player uses to morph between the two icons.
     */
    private static boolean startIconMorph(ImageView view) {
        final String name = playing
                ? "player_play_pause_vector_transition"
                : "player_pause_play_vector_transition";

        Drawable drawable = getDrawable(view, name + "_delhi", name);

        if (!(drawable instanceof AnimatedVectorDrawable morph)) return false;

        view.setImageDrawable(morph);
        morph.start();

        return true;
    }

    private static void setOverlayTextColor(@Nullable TextView view, int color) {
        if (view != null) {
            view.setTextColor(color);
            // The dimming alone is too light for white text on a light video.
            view.setShadowLayer(Dim.dp4, 0, 0, OVERLAY_TEXT_SHADOW_COLOR);
        }
    }

    /**
     * The bar layout tints its icons with the app text color, which is dark in a light theme.
     */
    private static void setIconColor(@Nullable ImageView view) {
        if (view != null) {
            view.setImageTintList(ColorStateList.valueOf(OVERLAY_PRIMARY_COLOR));
        }
    }

    /**
     * The bar layout still points at the thin icon set, so the bold one is used when the app has it.
     */
    private static void setIcon(ImageView view, String boldName, String legacyName) {
        Drawable drawable = getDrawable(view, boldName, legacyName);
        if (drawable != null) {
            view.setImageDrawable(drawable);
        }
    }

    /**
     * Uses the icon of the selected player icon style when it has one for the button,
     * and the stock icon that matches the bar otherwise.
     */
    private static void setStyledIcon(ImageView view, String styleName, String boldName, String legacyName) {
        setIcon(view, boldName, legacyName);
    }

    /**
     * From the context of the view it goes on. Some are filled with a YouTube theme attribute,
     * and the extension context has no theme once an app language is set.
     */
    @Nullable
    private static Drawable getDrawable(View view, String name, String fallbackName) {
        int identifier = ResourceUtils.getDrawableIdentifier(name);
        if (identifier == 0) {
            identifier = ResourceUtils.getDrawableIdentifier(fallbackName);
        }

        if (identifier == 0) {
            Logger.printException(() -> "Could not find drawable: " + fallbackName);
            return null;
        }

        return view.getContext().getDrawable(identifier);
    }
}
