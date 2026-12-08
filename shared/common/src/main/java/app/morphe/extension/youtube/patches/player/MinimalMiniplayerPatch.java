/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2911
 * https://github.com/MorpheApp/morphe-patches/pull/2928
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.youtube.patches.player;

import app.morphe.extension.youtube.settings.GeneralNavigationBarSettings;
import app.morphe.extension.youtube.settings.PlayerMiniplayerSettings;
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
import android.graphics.Insets;
import android.graphics.Outline;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.AnimatedVectorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.shapes.OvalShape;
import android.os.Build;
import android.view.DisplayCutout;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.ViewOutlineProvider;
import android.view.ViewTreeObserver;
import android.view.WindowInsets;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.Nullable;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

import app.morphe.extension.shared.settings.SeekBarRanges;
import app.morphe.extension.shared.ui.glass.GlassBackdrop;
import app.morphe.extension.shared.ui.glass.GlassCapsuleDrawable;
import app.morphe.extension.youtube.patches.general.GlassNavigationBar;
import app.morphe.extension.shared.ui.Dim;
import app.morphe.extension.shared.ui.ViewAnimations;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.ResourceUtils;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.patches.general.NavigationButtonsPatch;
import app.morphe.extension.youtube.patches.originaltitles.RestoreOriginalTitlesPatch;
import app.morphe.extension.youtube.shared.PlayerType;
import app.morphe.extension.youtube.shared.ShortsPlayerState;
import app.morphe.extension.youtube.shared.VideoInformation;
import app.morphe.extension.youtube.utils.ThemeUtils;
import kotlin.Unit;
import app.reseam.runtime.Export;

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

    private static final boolean HIDE_TITLE =
            getCurrentMiniplayerType() == MINIMAL_BAR_2
                    && PlayerMiniplayerSettings.miniplayerHideTitle.getValue();

    /**
     * YouTube's own {@code floaty_bar_height}.
     */
    private static final int BAR_HEIGHT = Dim.dp(56);

    /**
     * Drawn as translucent glass with rounded corners, like the glass navigation bar.
     */
    private static final boolean GLASS = ENABLED && PlayerMiniplayerSettings.miniplayerGlass.getValue()
            && GlassNavigationBar.isEnabled();

    /**
     * Independent of the horizontal margin, so both glass bar styles use the configured gap.
     */
    private static final int GLASS_BOTTOM_SPACING =
            Dim.dp(SeekBarRanges.clampToRange(PlayerMiniplayerSettings.miniplayerGlassBottomSpacing));

    /**
     * Both glass bar styles float with rounded corners, as upstream does with docking disabled.
     */
    private static final int GLASS_CORNER_RADIUS = Dim.dp16;

    /**
     * Room around the video of type 1, so it sits inside the rounded glass with corners that follow it.
     * Type 2 has the video as the background of the glass.
     */
    private static final int GLASS_VIDEO_PADDING = GLASS
            && getCurrentMiniplayerType() == MINIMAL_BAR ? Dim.dp6 : 0;

    /**
     * The opacity of the glass navigation bar, so the bar and the navigation bar look the same.
     */
    private static final float GLASS_OPACITY_SCALE =
            SeekBarRanges.clampToRange(GeneralNavigationBarSettings.navigationBarGlassOpacity) / 50f;

    private static final float GLASS_BLUR_RADIUS = Dim.dp20;

    /**
     * In landscape the glass bar is as wide as the capsule of the glass navigation bar, at least this wide,
     * or this wide at most without the capsule, instead of spanning the whole screen.
     */
    private static final int GLASS_LANDSCAPE_MIN_WIDTH = Dim.dp(360);
    private static final int GLASS_LANDSCAPE_MAX_WIDTH = Dim.dp(480);

    /**
     * Detached from the edges, so the rounded corners the miniplayer already has are visible.
     */
    private static final int BAR_MARGIN = GLASS ? GlassNavigationBar.MARGIN_HORIZONTAL : Dim.dp8;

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

    /**
     * Do not set it to 1.00f, otherwise it will cause artifacts (e.g: with the controls fading).
     */
    private static final float maxDragProgress = 0.95f;

    private static final long TICK_MILLIS = 500;

    /**
     * Content description YouTube puts on the action button while the video is playing.
     */
    private static final int PAUSE_DESCRIPTION = ResourceUtils.
            getStringIdentifier("accessibility_pause");

    private static final long MORPH_MILLIS = 220;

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
     * names, these fields will save the name of the currently open video.
     */
    private static String previousVideoTitle = "";
    private static String previousChannelTitle = "";

    private static boolean listenersInstalled;
    private static boolean ticking;
    private static boolean playing;
    private static boolean morphing;
    private static float contentAlpha = 1f;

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

    // During a drag, clip the black area beside the video so the feed shows through the glass.
    private static final Rect slideClipBounds = new Rect();
    private static boolean slideClipped;

    /**
     * The glass the bar container is drawn with, and the background the container had before it.
     */
    private static WeakReference<GlassCapsuleDrawable> glassRef = new WeakReference<>(null);
    private static WeakReference<View> glassContainerRef = new WeakReference<>(null);
    @Nullable
    private static Drawable glassOriginalBackground;

    /**
     * The page behind the bar is blurred, so the glass is drawn again when the page scrolls.
     * A single listener serves the current container, and it's added once to the window of the container.
     */
    private static final ViewTreeObserver.OnScrollChangedListener glassScrollListener = () -> {
        View container = glassContainerRef.get();
        if (container != null && inBarMode() && container.getBackground() instanceof GlassCapsuleDrawable) {
            container.invalidate();
        }
    };
    private static WeakReference<ViewTreeObserver> glassScrollObserverRef = new WeakReference<>(null);

    @Nullable
    private static GlassBackdrop glassBackdrop;
    private static final RectF glassBackdropArea = new RectF();
    private static final Rect glassBackdropBounds = new Rect();
    private static boolean recordingBackdrop;
    private static boolean backdropFailed;
    private static final List<View> viewsBehind = new ArrayList<>();
    private static final int[] glassPlayerLocation = new int[2];
    private static final int[] glassContainerLocation = new int[2];
    private static final int[] navigationCapsuleSpan = new int[2];
    private static final int[] seekbarLocation = new int[2];

    /**
     * The player the video was rounded on, and the outline it had before.
     */
    private static WeakReference<View> roundedPlayerRef = new WeakReference<>(null);
    @Nullable
    private static ViewOutlineProvider playerOutline;
    private static boolean playerClipToOutline;
    private static final Rect videoOutlineBounds = new Rect();
    private static float videoOutlineRadius;

    /**
     * YouTube 21.13 reapplies its native outline after player bounds changes, including when
     * native rounded corners are disabled. Restore the glass outline after that layout pass.
     * Only change the view when needed, so this listener does not keep scheduling frames.
     */
    private static final ViewTreeObserver.OnPreDrawListener videoOutlineListener = () -> {
        View player = roundedPlayerRef.get();
        if (player != null && inBarMode()) {
            applyVideoOutline(player);
        }
        return true;
    };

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

    /**
     * The title last set to the title view. The view can show another text, as its title is
     * replaced by {@link RestoreOriginalTitlesPatch} if enabled (original or DeArrow title),
     * so it is set only when it changes.
     */
    @Nullable
    private static String shownTitle;

    /**
     * Injection point.
     * <p>
     * The legacy bar layout, looked up by YouTube itself and then left unused.
     */
    @Export
    public static void setLegacyControls(ViewGroup controlsLayout) {
        if (!ENABLED) return;

        try {
            controlsRef = new WeakReference<>(controlsLayout);
            barContainerRef = new WeakReference<>(
                    controlsLayout.getParent() instanceof View barContainer
                            ? barContainer
                            : null
            );

            watchPlayerRef = new WeakReference<>(null);
            skipAdRef = new WeakReference<>(null);
            navigationBarRef = new WeakReference<>(null);

            // A new watch page brings its own views, so what the last ones were left in
            // does not carry over.
            barDrawsOverPlayer = false;
            originalBarBackground = null;

            TextView title = Utils.getChildViewByResourceName(controlsLayout, "floaty_title");
            titleRef = new WeakReference<>(title);
            shownTitle = null;
            if (title != null && HIDE_TITLE) {
                title.setVisibility(View.GONE);
            }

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
                setIcon(close, "yt_outline_experimental_x_vd_theme_24", "yt_outline_x_black_24");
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
                View barContainer = barContainerRef.get();
                Drawable barBackground = barContainer != null ? barContainer.getBackground() : null;
                if (!GLASS && barBackground != null && barBackground.getConstantState() != null) {
                    barFill = barBackground.getConstantState().newDrawable();
                }
            } else {
                // The contents sit on the video rather than beside it, so it is dimmed, and
                // they take the overlay colors. The buttons alone have a backdrop of their own.
                // The glass dims the video itself, with the rounded corners the scrim does not have.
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
     * YouTube unconditionally hides the legacy bar contents.
     */
    @Export
    public static int getLegacyControlsVisibility(int original) {
        // Any other shape and these would sit across the whole screen.
        if (ENABLED && inBarMode()) {
            // YouTube sets its own alpha on these right before, which the morph owns while it
            // runs. Left alone, the contents are drawn fully opaque for a frame.
            setContentAlpha(morphing ? contentAlpha : 1f);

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

        if (!ENABLED) {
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
            PlayerType getCurrent = PlayerType.getCurrent();
            if (getCurrent == PlayerType.WATCH_WHILE_SLIDING_MINIMIZED_MAXIMIZED) {
                barBoundsFor(dockedBounds);

                final int maxDragTop = barBounds.top > 0 ? barBounds.top : dockedBounds.top;
                final float progress = maxDragTop > 0
                        ? Math.min(maxDragProgress, Math.max(0.0f, (float) original.top / maxDragTop))
                        : maxDragProgress;

                final int currentLeft = interpolate(dockedBounds.left, barBounds.left, progress);
                final int currentTop = interpolate(dockedBounds.top, barBounds.top, progress);
                final int currentRight = interpolate(dockedBounds.right, barBounds.right, progress);
                final int currentBottom = interpolate(dockedBounds.bottom, barBounds.bottom, progress);

                currentBounds.set(new Rect(currentLeft, currentTop, currentRight, currentBottom));

                return currentBounds;
            }

            // While the player is up, this is only asked when the window changes, such as the
            // keyboard closing or a rotation. What YouTube gets back is where the next collapse
            // ends, so it is the bar for the new window, as it would be had nothing changed.
            final boolean minimized = getCurrent == PlayerType.WATCH_WHILE_MINIMIZED;
            if (minimized || getCurrent.isMaximizedOrFullscreen()) {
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

        final int bottom = Math.min(dockedBottom, windowBottomFor(playerLayout))
                - (GLASS ? GLASS_BOTTOM_SPACING : BAR_MARGIN);

        updateHorizontalSpan();
        barBounds.set(horizontalSpan.left + BAR_MARGIN, bottom - BAR_HEIGHT,
                horizontalSpan.right - BAR_MARGIN, bottom);

        if (GLASS) {
            fitLandscapeWidth(playerLayout);
        }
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

            if (right - left > 2 * BAR_MARGIN) {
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

            if (getCurrentMiniplayerType() == MINIMAL_BAR) {
                // Always at the left edge. In a right-to-left layout YouTube mirrors the rect
                // itself, which already puts the video at the end of the bar.
                videoRect.set(currentBounds);
                final int padding = videoPadding(currentBounds.height());
                videoRect.inset(padding, padding);
                videoRect.right = videoRect.left + videoWidthFor(videoRect.height());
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

    /**
     * Injection point.
     */
    @Export
    public static void setBoundsController(MiniplayerBoundsController controller) {
        // Also kept for the other miniplayer types, to move them above the keyboard.
        boundsControllerRef = new WeakReference<>(controller);
    }

    /**
     * Animates whatever shape the player was left in into the bar. A slow collapse settles the
     * bounds while the player still reports itself as sliding, so nothing else sets them again.
     */
    private static void applyBarShape() {
        try {
            cancelMorph();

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
                return;
            }

            setContentAlpha(0f);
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
            setContentAlpha(Math.max(0f, (fraction - 0.4f) / 0.6f));
        }
    }

    private static void cancelMorph() {
        ValueAnimator animator = morphAnimator;
        morphAnimator = null;
        morphing = false;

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

        ViewGroup controls = controlsRef.get();
        if (controls != null) {
            controls.setAlpha(alpha);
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

        PlayerType.getOnChange().addObserver((PlayerType type) -> {
            final boolean minimized = type == PlayerType.WATCH_WHILE_MINIMIZED;

            Utils.runOnMainThreadNowOrLater(() -> {
                startTicking(minimized);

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

                    if (!morphing) {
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

    private static void updateBar() {
        final boolean minimized = PlayerType.getCurrent() == PlayerType.WATCH_WHILE_MINIMIZED;

        updateVideoClip();
        startTicking(minimized);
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
            (view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) ->
                    updateBarFill(view);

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
        if (windowBottom == lastWindowBottom) return;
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
        final int lowestBottom = windowBottomFor(playerLayout) - BAR_MARGIN;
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

    private static void startTicking(boolean start) {
        if (ticking == start) return;
        ticking = start;

        if (start) {
            tick();
        }
    }

    /**
     * Nothing announces a new video to the bar, so its contents are kept in step by polling.
     */
    private static void tick() {
        if (!ticking) return;

        updateText();
        updateVideoClip();

        Utils.runOnMainThreadDelayed(MinimalMiniplayerPatch::tick, TICK_MILLIS);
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
            marginParams.setMarginStart(GLASS_VIDEO_PADDING
                    + videoWidthFor(BAR_HEIGHT - 2 * GLASS_VIDEO_PADDING));
            view.setLayoutParams(marginParams);
        }
    }

    /**
     * The player draws outside the bar, so it is clipped down to the box the video belongs in.
     * The box is taken from the shape the player currently has.
     */
    private static void updateVideoClip() {
        View watchPlayer = watchPlayer();
        if (watchPlayer == null) return;

        // Not from showControls(), which YouTube bypasses when it puts the bar up itself.
        // Called for every bounds change and tick, and does nothing once the order is set.
        if (getCurrentMiniplayerType() == MINIMAL_BAR_2) {
            setBarDrawsOverPlayer(inBarMode());
        }

        updateGlass();

        final int height = currentBounds.height();
        final int width = currentBounds.width();
        final float cornerRadius = glassCornerRadius(height);

        if (getCurrentMiniplayerType() == MINIMAL_BAR) {
            final int padding = videoPadding(height);
            final int videoWidth = videoWidthFor(height - 2 * padding);

            updateBarFill(watchPlayer);

            // Only a bar is far wider than the video it holds. Going by the state instead would
            // uncover the video for as long as the player still holds the bar shape. Ads are
            // uncovered as well, their skip button is part of the overlay this hides.
            if (!inBarMode() || height <= 0 || width <= videoWidth + 2 * padding || isSkipAdShown()) {
                watchPlayer.setClipBounds(slideClipped && !isSkipAdShown() ? slideClipBounds : null);
                roundVideo(watchPlayer, null, 0);
                return;
            }

            clipBounds.set(padding, padding, padding + videoWidth, height - padding);
            if (Utils.isRightToLeftLocale()) {
                clipBounds.offset(width - videoWidth - 2 * padding, 0);
            }

            // The corners of the video follow the corners of the glass.
            watchPlayer.setClipBounds(clipBounds);
            roundVideo(watchPlayer, clipBounds, cornerRadius - padding);
            return;
        } else {
            // Type 2 keeps the video as the background of the bar, and YouTube lays it out at
            // the full bar width in 16:9, far taller than the bar. Uncut it hangs over the
            // feed and the navigation bar.
            if (!inBarMode() || height <= 0) {
                watchPlayer.setClipBounds(null);
                roundVideo(watchPlayer, null, 0);
                return;
            }

            clipBounds.set(0, 0, width, height);
        }

        watchPlayer.setClipBounds(clipBounds);
        roundVideo(watchPlayer, clipBounds, cornerRadius);
    }

    /**
     * Called from {@link MiniplayerPatch}.
     */
    static boolean isGlass() {
        return GLASS;
    }

    /**
     * The room around the video of type 1, only while the player holds the bar shape.
     */
    private static int videoPadding(int height) {
        return GLASS_VIDEO_PADDING > 0 && inBarMode() && height > 4 * GLASS_VIDEO_PADDING
                ? GLASS_VIDEO_PADDING
                : 0;
    }

    private static float glassCornerRadius(float height) {
        return GLASS ? Math.min(GLASS_CORNER_RADIUS, height / 2) : 0;
    }

    private static final ViewOutlineProvider VIDEO_OUTLINE = new ViewOutlineProvider() {
        @Override
        public void getOutline(View view, Outline outline) {
            outline.setRoundRect(videoOutlineBounds, videoOutlineRadius);
        }
    };

    /**
     * Rounds the corners of the video to the corners of the glass, or puts back the outline the player had.
     *
     * @param clip The part of the player the video is drawn in, or null to put back the outline.
     */
    private static void roundVideo(View watchPlayer, @Nullable Rect clip, float radius) {
        if (!GLASS) return;

        View rounded = roundedPlayerRef.get();
        if (clip == null || clip.isEmpty() || radius <= 0) {
            if (rounded != null) {
                if (rounded.getViewTreeObserver().isAlive()) {
                    rounded.getViewTreeObserver().removeOnPreDrawListener(videoOutlineListener);
                }
                rounded.setOutlineProvider(playerOutline);
                rounded.setClipToOutline(playerClipToOutline);
                roundedPlayerRef = new WeakReference<>(null);
                playerOutline = null;
            }
            return;
        }

        if (rounded != watchPlayer) {
            if (rounded != null) {
                // A new watch page brings its own player.
                roundVideo(rounded, null, 0);
            }

            playerOutline = watchPlayer.getOutlineProvider();
            playerClipToOutline = watchPlayer.getClipToOutline();
            roundedPlayerRef = new WeakReference<>(watchPlayer);
            videoOutlineBounds.set(clip);
            videoOutlineRadius = radius;
            watchPlayer.getViewTreeObserver().addOnPreDrawListener(videoOutlineListener);
            applyVideoOutline(watchPlayer);
            return;
        }

        applyVideoOutline(watchPlayer);
        if (!videoOutlineBounds.equals(clip) || videoOutlineRadius != radius) {
            videoOutlineBounds.set(clip);
            videoOutlineRadius = radius;
            watchPlayer.invalidateOutline();
        }
    }

    /**
     * Keeps the video clipped to the glass even if a native player update replaced its outline.
     */
    private static void applyVideoOutline(View player) {
        if (player.getOutlineProvider() != VIDEO_OUTLINE) {
            player.setOutlineProvider(VIDEO_OUTLINE);
        }
        if (!player.getClipToOutline()) {
            player.setClipToOutline(true);
        }
    }

    /**
     * A bar across a landscape screen is too wide, so the glass bar is as wide as the capsule of the
     * glass navigation bar and above it, at least {@link #GLASS_LANDSCAPE_MIN_WIDTH} wide.
     * Without the capsule, such as with a navigation rail, it is at most {@link #GLASS_LANDSCAPE_MAX_WIDTH} wide.
     */
    private static void fitLandscapeWidth(@Nullable View playerLayout) {
        View root = playerLayout != null ? playerLayout.getRootView() : null;
        final int screenWidth = root != null ? root.getWidth() : Dim.getMetrics().widthPixels;
        final int screenHeight = root != null ? root.getHeight() : Dim.getMetrics().heightPixels;
        if (screenWidth <= screenHeight) return;

        int width = GLASS_LANDSCAPE_MAX_WIDTH;
        int center = barBounds.centerX();
        if (GlassNavigationBar.getCapsuleSpanInWindow(navigationCapsuleSpan)) {
            // The bounds are relative to the layout that holds the player, not to the window.
            int origin = 0;
            if (playerLayout != null) {
                playerLayout.getLocationInWindow(windowLocation);
                origin = windowLocation[0];
            }
            width = Math.max(GLASS_LANDSCAPE_MIN_WIDTH, navigationCapsuleSpan[1] - navigationCapsuleSpan[0]);
            center = (navigationCapsuleSpan[0] + navigationCapsuleSpan[1]) / 2 - origin;
        }

        if (width >= barBounds.width()) return;

        final int left = Math.max(barBounds.left, Math.min(barBounds.right - width, center - width / 2));
        barBounds.left = left;
        barBounds.right = left + width;
    }

    /**
     * Injection point.
     * <p>
     * Called at the start of each frame the progress bar draws. Under the glass bar, the progress bar runs
     * along its bottom edge, and is cut where the rounded corners of the glass begin, so it only covers
     * the straight part of the edge. The clip is only for this draw of the progress bar.
     */
    @Export
    public static void clipSeekbar(View seekbar, Canvas canvas) {
        if (!GLASS || !inBarMode()) return;

        try {
            View player = watchPlayerRef.get();
            if (player == null || player.getWidth() <= 0 || !player.isAttachedToWindow()) return;

            final float radius = glassCornerRadius(player.getHeight());
            if (radius <= 0) return;

            player.getLocationInWindow(glassPlayerLocation);
            seekbar.getLocationInWindow(seekbarLocation);
            // The straight bottom edge of the glass, in the progress bar.
            final float left = glassPlayerLocation[0] + radius - seekbarLocation[0];
            final float right = glassPlayerLocation[0] + player.getWidth() - radius - seekbarLocation[0];
            canvas.clipRect(left, -seekbar.getHeight(), Math.max(left, right), 2f * seekbar.getHeight());
        } catch (Exception ex) {
            Logger.printException(() -> "clipSeekbar failure", ex);
        }
    }

    private static GlassCapsuleDrawable glassFor(View container) {
        GlassCapsuleDrawable glass = glassRef.get();
        if (glass != null && glassContainerRef.get() == container) return glass;

        glass = new GlassCapsuleDrawable(container, GLASS_HOST, GLASS_OPACITY_SCALE);
        glassRef = new WeakReference<>(glass);
        glassContainerRef = new WeakReference<>(container);
        glassOriginalBackground = null;

        // A new glass is made for every new container, and again for the same container once the old
        // glass is garbage collected, so the listener is moved instead of added again. A view that is not
        // attached has a temporary observer, whose listeners are merged into the observer of the window
        // when it's attached, so the listener is also removed from the new observer before it's added.
        ViewTreeObserver observer = container.getViewTreeObserver();
        ViewTreeObserver previousObserver = glassScrollObserverRef.get();
        if (observer != previousObserver) {
            if (previousObserver != null && previousObserver.isAlive()) {
                previousObserver.removeOnScrollChangedListener(glassScrollListener);
            }
            observer.removeOnScrollChangedListener(glassScrollListener);
            observer.addOnScrollChangedListener(glassScrollListener);
            glassScrollObserverRef = new WeakReference<>(observer);
        }

        Logger.printDebug(() -> "Glass miniplayer applied");
        return glass;
    }

    /**
     * Type 1 is drawn as glass while the player holds the bar shape, and has the background of the app
     * otherwise. Type 2 gets the glass when its container is moved in front of the player.
     */
    private static void updateGlass() {
        if (!GLASS) return;

        View container = barContainerRef.get();
        if (container == null) return;

        GlassCapsuleDrawable glass = glassFor(container);
        Drawable background = container.getBackground();
        if (getCurrentMiniplayerType() == MINIMAL_BAR) {
            if (inBarMode()) {
                if (background != glass) {
                    glassOriginalBackground = background;
                    container.setBackground(glass);
                }
            } else if (background == glass) {
                container.setBackground(glassOriginalBackground);
                glassOriginalBackground = null;
            }
        }

        if (container.getBackground() == glass) {
            // The theme may have changed, and the glass follows the player while it moves.
            glass.updateStyle();
            container.invalidate();
        }
    }

    /**
     * The views drawn before the bar container, which are behind it, in the order they are drawn.
     * The player is left out, its video is drawn over the glass.
     */
    private static void collectViewsBehind(View target, List<View> out) {
        View player = watchPlayer();
        View child = target;
        for (ViewParent parent = target.getParent(); parent instanceof ViewGroup group; parent = group.getParent()) {
            final int index = group.indexOfChild(child);
            for (int i = index - 1; i >= 0; i--) {
                View view = group.getChildAt(i);
                if (view.getVisibility() == View.VISIBLE && view.getWidth() > 0 && view.getHeight() > 0
                        && view.getAlpha() > 0 && !holds(view, player)) {
                    out.add(0, view);
                }
            }
            child = group;
        }
    }

    private static boolean holds(View view, @Nullable View descendant) {
        for (View current = descendant; current != null;
             current = current.getParent() instanceof View parent ? parent : null) {
            if (current == view) return true;
        }
        return false;
    }

    /**
     * The glass is the bar, which is where the player is in the bar container.
     */
    private static final GlassCapsuleDrawable.Host GLASS_HOST = new GlassCapsuleDrawable.Host() {
        @Override
        public void getCapsule(Rect bounds, RectF capsule) {
            View container = glassContainerRef.get();
            View player = watchPlayer();
            if (container == null || player == null || player.getWidth() <= 0 || player.getHeight() <= 0) {
                capsule.set(bounds);
                return;
            }

            player.getLocationInWindow(glassPlayerLocation);
            container.getLocationInWindow(glassContainerLocation);
            final float left = bounds.left + glassPlayerLocation[0] - glassContainerLocation[0];
            final float top = bounds.top + glassPlayerLocation[1] - glassContainerLocation[1];
            capsule.set(left, top, left + player.getWidth(), top + player.getHeight());
            if (!capsule.intersect(bounds.left, bounds.top, bounds.right, bounds.bottom)) {
                capsule.setEmpty();
            }
        }

        @Nullable
        @Override
        public View getSelectedTabView() {
            return null;
        }

        @Override
        public boolean isOverVideo() {
            return getCurrentMiniplayerType() == MINIMAL_BAR_2;
        }

        @Override
        public float getCornerRadius(RectF capsule) {
            return glassCornerRadius(capsule.height());
        }

        /**
         * The page behind type 1 is blurred, on Android 14 and later like the glass navigation bar.
         * Otherwise the page is covered by the background of the app, or the sharp page would show through.
         */
        @Override
        public void drawBackdrop(Canvas canvas) {
            View container = glassContainerRef.get();
            if (container == null || getCurrentMiniplayerType() != MINIMAL_BAR) return;

            final int background = ThemeUtils.getAppBackgroundColor();
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE || backdropFailed
                    || recordingBackdrop || !canvas.isHardwareAccelerated()) {
                canvas.drawColor(background);
                return;
            }

            recordingBackdrop = true;
            try {
                collectViewsBehind(container, viewsBehind);
                if (glassBackdrop == null) {
                    glassBackdrop = new GlassBackdrop("GlassMinimalMiniplayer", GLASS_BLUR_RADIUS);
                }
                glassBackdropBounds.set(0, 0, container.getWidth(), container.getHeight());
                getCapsule(glassBackdropBounds, glassBackdropArea);
                glassBackdropArea.inset(-GLASS_BLUR_RADIUS, -GLASS_BLUR_RADIUS);
                glassBackdrop.draw(canvas, container, viewsBehind, glassBackdropArea, background);
            } catch (Exception ex) {
                backdropFailed = true;
                Logger.printException(() -> "Glass miniplayer backdrop failure", ex);
                canvas.drawColor(background);
            } finally {
                viewsBehind.clear();
                recordingBackdrop = false;
            }
        }
    };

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
                // The glass is drawn over the video instead, and dims it itself.
                barContainer.setBackground(GLASS ? glassFor(barContainer) : null);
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
     * While sliding the player is not clipped yet, and YouTube paints it black beside the video
     * whatever the theme is. The bar background goes over that, so the bar has the same color
     * from the start of the slide to the end of the morph.
     * <p>
     * Taken from the view and not the bounds, which only say where the slide ends. YouTube
     * moves the player and the video towards there together, so the video stays 16:9.
     */
    private static void updateBarFill(View watchPlayer) {
        final boolean glassBar = GLASS && getCurrentMiniplayerType() == MINIMAL_BAR;
        if (barFill == null && !glassBar) return;

        final int width = watchPlayer.getWidth();
        final int height = watchPlayer.getHeight();
        final int videoWidth = videoWidthFor(height);

        final boolean besideVideo = PlayerType.getCurrent() == PlayerType.WATCH_WHILE_SLIDING_MINIMIZED_MAXIMIZED
                && height > 0 && width > videoWidth;

        if (glassBar) {
            slideClipped = besideVideo && !isSkipAdShown();
            if (slideClipped) {
                final int left = Utils.isRightToLeftLocale() ? width - videoWidth : 0;
                slideClipBounds.set(left, 0, left + videoWidth, height);
                watchPlayer.setClipBounds(slideClipBounds);
            }
            return;
        }

        if (!besideVideo) {
            barFill.setBounds(0, 0, 0, 0);
        } else if (Utils.isRightToLeftLocale()) {
            barFill.setBounds(0, 0, width - videoWidth, height);
        } else {
            barFill.setBounds(videoWidth, 0, width, height);
        }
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

        if (barFill != null) {
            watchPlayer.getOverlay().add(barFill);
        }
        if (barFill != null || (GLASS && getCurrentMiniplayerType() == MINIMAL_BAR)) {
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
        if (!ShortsPlayerState.getCurrent().isOpen()) {
            previousVideoTitle = VideoInformation.getVideoTitle();
            previousChannelTitle = VideoInformation.getChannelName();
        }

        TextView titleView = titleRef.get();
        if (titleView != null && !previousVideoTitle.equals(shownTitle)) {
            shownTitle = previousVideoTitle;
            setText(titleView, previousVideoTitle);
        }

        TextView subtitle = subtitleRef.get();
        if (setText(subtitle, previousChannelTitle)) {
            subtitle.setVisibility(View.VISIBLE);
        }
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
        // Beside the video this follows the theme, so a custom app color carries into the bar.
        // On the video it is a translucent scrim instead, which the video shows through.
        // Without text the video is not dimmed, and a light circle is lost on a light video.
        // On the glass it is a translucent shade of the text color, which the glass shows through.
        final int appForeground = ThemeUtils.getAppForegroundColor();
        circle.setColor(overVideo
                ? (HIDE_TITLE ? OVERLAY_DARK_BUTTON_COLOR : OVERLAY_BUTTON_COLOR)
                : GLASS
                ? Color.argb(28, Color.red(appForeground), Color.green(appForeground), Color.blue(appForeground))
                : ThemeUtils.adjustColorBrightness(ThemeUtils.getAppBackgroundColor(), 0.9f, 1.25f));

        // 48dp is the touch target, 40dp the button, which also keeps the circles apart.
        Drawable inset = new InsetDrawable(circle, Dim.dp4);
        Drawable ripple = new InsetDrawable(new ShapeDrawable(new OvalShape()), Dim.dp4);

        final int foreground = overVideo
                ? OVERLAY_PRIMARY_COLOR
                : ThemeUtils.getAppForegroundColor();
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
