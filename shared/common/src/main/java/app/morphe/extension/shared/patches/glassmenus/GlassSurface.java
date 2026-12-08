/*
 * Copyright 2026 Morphe.
 * Copyright (C) 2026 lavinhoque33
 * https://github.com/MorpheApp/morphe-patches/pull/5107
 * https://github.com/MorpheApp/morphe-patches/pull/5128
 * https://github.com/MorpheApp/morphe-patches/pull/5130
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 * Licensed under the GNU General Public License v3.0.
 * Modified by lavinhoque33, 2026-11-25.
 * Modified by lavinhoque33, 2026-11-29.
 * Modified by lavinhoque33, 2026-11-30.
 * Modified by lavinhoque33, 2026-12-01.
 */

package app.morphe.extension.shared.patches.glassmenus;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Resources;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Outline;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Looper;
import android.os.PowerManager;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;

import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Consumer;

import app.morphe.extension.shared.settings.GlassMenusSettings;
import app.morphe.extension.shared.settings.SettingValues;
import app.morphe.extension.shared.settings.SeekBarRanges;
import app.morphe.extension.shared.ui.Dim;
import app.morphe.extension.shared.utils.BaseThemeUtils;
import app.morphe.extension.shared.utils.Logger;

@RequiresApi(Build.VERSION_CODES.S)
final class GlassSurface implements View.OnAttachStateChangeListener, ViewTreeObserver.OnPreDrawListener {
    enum Shape { BOTTOM_SHEET, WINDOW_PANEL, PROGRESS_WINDOW, ROUNDED, LANDSCAPE_PLAYER, POPUP, PLAYLIST_LIST, FLAT, SNACKBAR }

    private record Fill(View host, Drawable drawable, boolean litho) { }

    private static final String[] MENU_ATTRIBUTES = {
            "ytRaisedBackground", "ytBaseBackground", "ytMenuBackground", "ytAdditiveBackground",
            "colorBackgroundFloating"
    };
    /** Debug lines per surface about its first frames: scan outcomes and fills reported while it first draws. */
    private static final int TRACE_LIMIT = 24;
    private static final ColorFilter CLEAR = new PorterDuffColorFilter(Color.TRANSPARENT, PorterDuff.Mode.SRC);
    private static final Map<View, WeakReference<GlassSurface>> tracked = new WeakHashMap<>();
    private static volatile int visibleSurfaces;
    private static volatile int unhostedTraceLines;

    private final View view;
    private final View foreground;
    @Nullable private final Window window;
    @Nullable private final Activity owner;
    private final Shape shape;
    private final boolean windowBackground;
    private final int[] menuColors;
    private final int[] viewLocation = new int[2];
    private final int[] hostLocation = new int[2];
    private final boolean translucentWindow;
    private final Rect panel = new Rect();
    private final Rect previousPanel = new Rect();
    private final Rect fillBounds = new Rect();
    private final Outline fillOutline = new Outline();
    private final List<Fill> viewFills = new ArrayList<>();
    private final List<Fill> lithoFills = new ArrayList<>();
    private final Map<Drawable, View> wanted = new IdentityHashMap<>();
    private final Map<Drawable, ColorFilter> hidden = new IdentityHashMap<>();
    private final Consumer<Boolean> blurListener = this::onSystemBlur;
    private final ViewTreeObserver.OnGlobalLayoutListener layoutListener = () -> layoutChanged = true;
    /** A scroll moves mounted fills in and out of the panel without a layout, so they are collected again. */
    private final ViewTreeObserver.OnScrollChangedListener scrollListener = () -> lithoChanged = true;
    private final ViewTreeObserver.OnWindowFocusChangeListener focusListener = this::onWindowFocusChanged;
    private final Runnable liveVideoRefresh = this::refreshLiveVideo;
    private final SnapshotHold snapshotHold;
    private final BroadcastReceiver powerReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            onPowerChanged();
        }
    };

    @Nullable private WindowManager windowManager;
    @Nullable private PowerManager powerManager;
    @Nullable private ViewTreeObserver observer;
    @Nullable private Runnable removeVisibilityListener;
    @Nullable private Runnable removeSourceVisibilityListener;
    @Nullable private Drawable stock;
    @Nullable private GlassPanelDrawable tint;
    @Nullable private BlurRegion region;
    private boolean systemBlur;
    private boolean powerSaver;
    private boolean registeredPower;
    private boolean registeredBlur;
    private boolean layoutChanged = true;
    private boolean lithoChanged = true;
    private boolean installed;
    private boolean nativeBlur;
    private boolean regionChecked;
    private boolean failed;
    private boolean focusLost;
    /** True once a snack bar has been on screen. The container keeps a hidden one attached until the next. */
    private boolean snackbarShown;
    private boolean backdropDirty;
    private boolean liveVideoRefreshQueued;
    private GlassVideoRate videoRate = GlassVideoRate.SMOOTH;
    private boolean firstFillGuessed;
    private boolean guessedPanel;
    private int traceLines;
    private String lastOutcome = "";
    private boolean inactiveTraced;
    @Nullable private WindowDim windowDim;
    private int appliedRadius;
    private int windowBottom;
    private int lithoChanges = -1;
    private int stockColor;
    private int panelColor;
    private float cornerRadius;

    static void apply(View view, View foreground, @Nullable Window window, @Nullable Activity owner,
                      Shape shape, boolean beforeShow) {
        WeakReference<GlassSurface> reference = tracked.get(view);
        GlassSurface surface = reference == null ? null : reference.get();
        if (surface != null) {
            if (beforeShow) surface.prepareDimBeforeShow();
            return;
        }

        surface = new GlassSurface(view, foreground, window, owner, shape);
        tracked.put(view, new WeakReference<>(surface));
        unhostedTraceLines = 0;
        if (beforeShow) surface.prepareDimBeforeShow();
        view.addOnAttachStateChangeListener(surface);
        if (view.isAttachedToWindow()) surface.onViewAttachedToWindow(view);
    }

    @Nullable
    static View findPopupPanel(View content) {
        int[] colors = themeColors(content.getContext());
        if (content.getParent() instanceof View wrapper && isPopupFill(wrapper, colors)) return wrapper;

        if (isPopupFill(content, colors)) return content;

        // Some contextual sheets set their panel inside a shadow or touch-dismiss wrapper.
        // Select one recognized panel; never replace the wrapper's shadow or full-window scrim.
        if (content instanceof ViewGroup group) {
            View panel = null;
            for (int index = 0; index < group.getChildCount(); index++) {
                View child = group.getChildAt(index);
                if (child.getVisibility() != View.VISIBLE || !isPopupFill(child, colors)) continue;

                if (panel != null) return null;
                panel = child;
            }
            if (panel != null) return panel;
        }
        return SolidColors.isTransparent(content.getBackground()) ? content : null;
    }

    private static boolean isPopupFill(View candidate, int[] colors) {
        return matchesThemeColor(colors, SolidColors.colorOf(candidate.getBackground()));
    }

    static boolean hasOpenMenus() {
        return visibleSurfaces != 0;
    }

    /**
     * A fill can report its color while it is first drawn, after this surface's pre-draw has run. Hide it before
     * that very draw paints it, and ask for a rescan so the panel follows it from the next frame.
     */
    static void onLithoFillChanged(Drawable drawable, int color, View host) {
        if (visibleSurfaces == 0 || Looper.myLooper() != Looper.getMainLooper()) return;

        for (Object current = host; current instanceof View child; current = child.getParent()) {
            WeakReference<GlassSurface> reference = tracked.get(child);
            GlassSurface surface = reference == null ? null : reference.get();
            if (surface == null || surface.powerSaver) continue;

            surface.hideReportedFill(drawable, color, host);
            if (!surface.lithoChanged) {
                surface.lithoChanged = true;
                child.postInvalidateOnAnimation();
            }
        }
    }

    /** Debug aid: a fill reported its color before it had a view, so no surface could hide it in that draw. */
    static void traceUnhostedFill(int color) {
        if (unhostedTraceLines >= TRACE_LIMIT) return;

        unhostedTraceLines++;
        boolean mainThread = Looper.myLooper() == Looper.getMainLooper();
        Logger.printDebug(() -> "Glass first-open: fill " + String.format("#%08x", color)
                + " reported without a view, main thread=" + mainThread);
    }

    private GlassSurface(View view, View foreground, @Nullable Window window, @Nullable Activity owner, Shape shape) {
        this.view = view;
        this.foreground = foreground;
        this.window = window;
        this.owner = owner;
        this.shape = shape;
        windowBackground = shape == Shape.WINDOW_PANEL || shape == Shape.PROGRESS_WINDOW;
        TypedValue value = new TypedValue();
        translucentWindow = windowBackground && window != null
                && window.getContext().getTheme().resolveAttribute(android.R.attr.windowIsTranslucent, value, true)
                && value.data != 0;
        menuColors = themeColors(view.getContext());
        snapshotHold = new SnapshotHold(view);
    }

    private void prepareDimBeforeShow() {
        if (window == null || view.isAttachedToWindow()
                || (window.getAttributes().flags & WindowManager.LayoutParams.FLAG_DIM_BEHIND) == 0) return;

        Drawable background = view.getBackground();
        if (!isKnownSolidPanel(SolidColors.colorOf(background))) return;

        Window source = BlurRegion.sourceWindow(view, owner);
        Context context = view.getContext();
        WindowManager manager = context.getSystemService(WindowManager.class);
        PowerManager power = context.getSystemService(PowerManager.class);
        if (source == null || !BlurRegion.canSample(source) || manager == null || power == null
                || power.isPowerSaveMode()) return;

        // This policy is decided before WindowManager sees the window. If the stock panel cannot be
        // verified yet (e.g. the Quality fragment sets its background after show), keep its own dim.
        if (windowDim == null) windowDim = new WindowDim(window);
        applyDim();
    }

    @Override
    public void onViewAttachedToWindow(View view) {
        if (observer != null || failed) return;
        if (!isShapeEnabled() || !view.isHardwareAccelerated()) {
            deactivate();
            return;
        }

        try {
            Context context = view.getContext();
            windowManager = context.getSystemService(WindowManager.class);
            powerManager = context.getSystemService(PowerManager.class);
            if (windowManager == null || powerManager == null) {
                deactivate();
                return;
            }

            powerSaver = powerManager.isPowerSaveMode();
            systemBlur = windowManager.isCrossWindowBlurEnabled();
            if (powerSaver) deactivate();
            windowManager.addCrossWindowBlurEnabledListener(context.getMainExecutor(), blurListener);
            registeredBlur = true;

            IntentFilter filter = new IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(powerReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
            } else {
                context.registerReceiver(powerReceiver, filter);
            }
            registeredPower = true;

            observer = view.getViewTreeObserver();
            visibleSurfaces++;
            observer.addOnPreDrawListener(this);
            observer.addOnGlobalLayoutListener(layoutListener);
            observer.addOnScrollChangedListener(scrollListener);
            observer.addOnWindowFocusChangeListener(focusListener);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                Window source = BlurRegion.sourceWindow(view, owner);
                View sourceDecor = source == null ? null : source.peekDecorView();
                if (sourceDecor != null && sourceDecor != view.getRootView() && sourceDecor.isAttachedToWindow()) {
                    removeSourceVisibilityListener = new WindowVisibilityListener(this, sourceDecor.getViewTreeObserver());
                }
                removeVisibilityListener = new WindowVisibilityListener(this, observer);
            }
        } catch (RuntimeException ex) {
            fail(ex);
        }
    }

    @Override
    public void onViewDetachedFromWindow(View view) {
        if (shape == Shape.LANDSCAPE_PLAYER) handOffToReplacement(view);

        snapshotHold.reset();
        stopObserving();
        deactivate();
        failed = false;
        focusLost = false;
        backdropDirty = false;
        snackbarShown = false;
        windowDim = null;
        stock = null;
        stockColor = Color.TRANSPARENT;
        viewFills.clear();
        lithoFills.clear();
        firstFillGuessed = false;
        guessedPanel = false;
        traceLines = 0;
        lastOutcome = "";
        inactiveTraced = false;
    }

    /**
     * An Elements sheet first shows a loading column, then removes the whole column and adds a new one when its
     * content arrives. The glass belongs to the column, so it moves to the new one before the next frame draws.
     */
    private void handOffToReplacement(View column) {
        if (!(column.getParent() instanceof ViewGroup root) || !root.isAttachedToWindow()) return;

        WindowDim dim = windowDim;
        ViewTreeObserver.OnPreDrawListener adopt = new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                ViewTreeObserver current = root.getViewTreeObserver();
                if (current.isAlive()) current.removeOnPreDrawListener(this);

                try {
                    adoptReplacement(root, column, dim);
                } catch (RuntimeException ex) {
                    Logger.printException(() -> "Could not move glass to the replaced sheet column", ex);
                }
                return true;
            }
        };
        root.getViewTreeObserver().addOnPreDrawListener(adopt);
        Logger.printDebug(() -> "Glass handoff: " + describeSheetView(column) + " left " + describeSheetView(root));
    }

    private void adoptReplacement(ViewGroup root, View removed, @Nullable WindowDim dim) {
        if (!root.isAttachedToWindow() || !GlassMenusPatch.isEnabled()) return;

        View column = root.getChildCount() == 1 ? root.getChildAt(0) : null;
        boolean adoptable = column != null && column != removed
                && GlassMenusPatch.isLandscapePlayerSheetColumn(column);
        Logger.printDebug(() -> "Glass handoff: " + (adoptable ? "adopting " : "not adopting ")
                + (column == null ? root.getChildCount() + " children" : describeSheetView(column)));
        if (!adoptable) return;

        apply(column, column, window, owner, Shape.LANDSCAPE_PLAYER, false);
        WeakReference<GlassSurface> reference = tracked.get(column);
        GlassSurface surface = reference == null ? null : reference.get();
        if (surface == null) return;

        // The old surface restored the window dim as it detached; the new one takes it over again.
        if (surface.windowDim == null) surface.windowDim = dim;
        surface.onPreDraw();
    }

    private static String describeSheetView(View node) {
        Class<?> type = node.getClass();
        return type.getSimpleName() + ">" + type.getSuperclass().getSimpleName() + " "
                + node.getWidth() + "x" + node.getHeight();
    }

    private void stopObserving() {
        view.removeCallbacks(liveVideoRefresh);
        liveVideoRefreshQueued = false;
        if (observer != null && observer.isAlive()) {
            observer.removeOnPreDrawListener(this);
            observer.removeOnGlobalLayoutListener(layoutListener);
            observer.removeOnScrollChangedListener(scrollListener);
            observer.removeOnWindowFocusChangeListener(focusListener);
            if (removeVisibilityListener != null) removeVisibilityListener.run();
        }
        if (observer != null) visibleSurfaces--;
        if (removeSourceVisibilityListener != null) removeSourceVisibilityListener.run();

        if (registeredBlur && windowManager != null) windowManager.removeCrossWindowBlurEnabledListener(blurListener);
        if (registeredPower) view.getContext().unregisterReceiver(powerReceiver);

        removeVisibilityListener = null;
        removeSourceVisibilityListener = null;
        observer = null;
        windowManager = null;
        powerManager = null;
        registeredBlur = false;
        registeredPower = false;
    }

    private void onPowerChanged() {
        if (powerManager == null) return;

        boolean enabled = powerManager.isPowerSaveMode();
        if (powerSaver != enabled) {
            powerSaver = enabled;
            view.invalidate();
        }
    }

    private void onSystemBlur(boolean ignored) {
        if (observer == null || windowManager == null) return;

        // The executor can deliver an older notification after a detach/re-attach.
        boolean enabled = windowManager.isCrossWindowBlurEnabled();
        if (systemBlur != enabled) {
            systemBlur = enabled;
            view.invalidate();
        }
    }

    private void onWindowFocusChanged(boolean focused) {
        if (focused && focusLost) refreshBackdrop();
        focusLost = !focused && view.getWindowVisibility() == View.VISIBLE;
    }

    private void onWindowVisibilityChanged(int visibility) {
        focusLost = false;
        // The snack bar keeps the copy it took before it showed; a new one would hold the snack bar's own glass.
        if (shape == Shape.SNACKBAR) return;

        if (visibility != View.VISIBLE) {
            dropBackdrop();
        } else {
            refreshBackdrop();
        }
    }

    private void refreshBackdrop() {
        if (shape == Shape.SNACKBAR) return;

        backdropDirty = true;
        view.invalidate();
    }

    /**
     * Over a playing video, takes a fresh snapshot of it on the update rate's timer so the frosted picture and its
     * tint follow it. The real time rate also chains its copies, and the timer then only restarts a chain that
     * ended on a video that stood still.
     */
    private void scheduleLiveVideoRefresh() {
        if (liveVideoRefreshQueued || region == null || videoRate.refreshMs <= 0 || !region.hasLiveVideo()) return;

        liveVideoRefreshQueued = true;
        view.postDelayed(liveVideoRefresh, videoRate.refreshMs);
    }

    private void refreshLiveVideo() {
        liveVideoRefreshQueued = false;
        if (observer == null || region == null || !region.hasLiveVideo()) return;

        if (view.getWindowVisibility() == View.VISIBLE && !focusLost && region.refreshSnapshot()) view.invalidate();
        scheduleLiveVideoRefresh();
    }

    @Override
    public boolean onPreDraw() {
        if (failed || observer == null || view.getWindowVisibility() != View.VISIBLE) return true;

        try {
            if (hasBeenHidden()) {
                // The container keeps a hidden snack bar attached. It stops costing frames until the next show.
                stopObserving();
                deactivate();
                return true;
            }

            if (backdropDirty) {
                backdropDirty = false;
                // A PixelCopy snapshot keeps drawing until its replacement lands; dropping it would flash the
                // stock opaque fill. Any other backdrop is cheap to rebuild within the same traversal.
                if (region == null || !region.refreshSnapshot()) dropBackdrop();
                if (windowManager != null) systemBlur = windowManager.isCrossWindowBlurEnabled();
                if (powerManager != null) powerSaver = powerManager.isPowerSaveMode();
            }

            // Cross-window blur describes the compositor, not RenderEffect. The regional
            // renderer blurs our own backdrop and also works when the compositor cannot.
            if (!powerSaver && isShapeEnabled()) {
                update();
            } else {
                traceInactive();
                deactivate();
            }
        } catch (RuntimeException ex) {
            fail(ex);
        }
        return true;
    }

    private boolean isShapeEnabled() {
        return shape == Shape.SNACKBAR ? false : GlassMenusPatch.isEnabled();
    }

    /** True for a snack bar that was on screen and has been hidden since. */
    private boolean hasBeenHidden() {
        if (shape != Shape.SNACKBAR) return false;

        if (view.isShown()) {
            snackbarShown = true;
            return false;
        }
        return snackbarShown;
    }

    private void update() {
        Drawable background = view.getBackground();
        if (background != (installed ? tint : stock)) {
            restore();
            stock = background;
            stockColor = SolidColors.colorOf(stock);
            tint = null;
            layoutChanged = true;
        }

        if (windowBackground && (window == null
                || window.getAttributes().height != WindowManager.LayoutParams.WRAP_CONTENT
                || !isKnownSolidPanel(stockColor))) {
            // The subclass has completed its synchronous show setup and this is not a known panel.
            deactivate();
            stopObserving();
            return;
        }

        if (!isKnownSolidPanel(stockColor) && !SolidColors.isTransparent(stock)) {
            traceOutcome("keeps a stock background that is not a menu panel");
            if (windowDim != null) {
                windowDim.restore();
                windowDim = null;
            }
            return;
        }

        boolean layout = layoutChanged;
        if (layout) {
            layoutChanged = false;
            if (windowManager != null) windowBottom = windowManager.getCurrentWindowMetrics().getBounds().bottom;
            viewFills.clear();
            collectViewFills(view);
        }
        int version = LithoFills.changes();
        boolean newLitho = layout || lithoChanged || lithoChanges != version;
        if (newLitho) {
            lithoChanged = false;
            // A new mounted fill is reconciled before draw, even if the host did not request layout.
            lithoChanges = version;
            lithoFills.clear();
            LithoFills.visitInside(view, this::collectLithoFill);
        }

        previousPanel.set(panel);
        if (!findPanel()) {
            traceOutcome("found no panel");
            restore();
            return;
        }

        int opacity = SeekBarRanges.clampToRange(GlassMenusSettings.glassMenusOpacity);
        int blurRadius = Dim.dp(SeekBarRanges.clampToRange(GlassMenusSettings.glassMenusBlur));
        // A snack bar takes one copy of the window and keeps it; a later copy would hold the snack bar itself.
        videoRate = shape == Shape.SNACKBAR
                ? GlassVideoRate.STATIC : SettingValues.enumValue(GlassMenusSettings.glassMenusVideoRate, GlassVideoRate.class);
        boolean roundBottom = hasRoundBottom();
        boolean platform = canUseWindowBlur(roundBottom);
        boolean boundsChanged = !previousPanel.equals(panel);
        boolean backdropReady = platform || prepareRegion(blurRadius, layout || boundsChanged);
        // While the first snapshot is in flight, the unblurred glass tint stands in for the stock opaque fill.
        // A snack bar never falls back to its stock fill for want of a backdrop: it keeps a tint that carries its
        // text on its own.
        if (shape != Shape.SNACKBAR && !backdropReady && !(region != null && region.awaitsSnapshot())) {
            traceOutcome("has no backdrop yet");
            snapshotHold.giveUp();
            restore();
            if (windowDim != null && (region == null || region.hasFailedCopy())) windowDim.restore();
            return;
        }

        applyDim();
        // The whole-host panel is a one-frame stand-in; it only counts once it is really on screen.
        if (guessedPanel) firstFillGuessed = true;

        boolean changeRenderer = !installed || nativeBlur != platform;
        if (changeRenderer) {
            restore();
            if (tint == null) {
                tint = new GlassPanelDrawable(stock, BaseThemeUtils.getAppBackgroundColor(),
                        BaseThemeUtils.isDarkModeEnabled());
            }
        }

        BlurRegion backdrop = backdropReady && !platform ? region : null;
        if (shape == Shape.SNACKBAR) {
            if (backdrop != null && backdrop.isBlankSnapshot()) backdrop = null;
            if (backdrop == null) opacity = GlassVideoTone.unbackedOpacity(opacity);
        }
        boolean outlineChanged = tint.configure(panel, cornerRadius, roundBottom, opacity, backdrop, tintMode(),
                videoRate);
        if (changeRenderer) {
            install(platform);
            updateHiddenFills();
        } else if (newLitho || boundsChanged) {
            updateHiddenFills();
        } else {
            hideMovedInFills(viewFills);
            hideMovedInFills(lithoFills);
        }
        boolean held = updateSnapshotHold(backdropReady);
        traceOutcome((guessedPanel ? "installed on a provisional whole-sheet panel" : "installed")
                + (held ? ", held for the first snapshot" : "")
                + (shape == Shape.SNACKBAR && backdrop == null ? ", without a backdrop" : ""));
        scheduleLiveVideoRefresh();
        if (outlineChanged) {
            view.invalidateOutline();
        }
        if (platform && window != null && appliedRadius != blurRadius) {
            window.setBackgroundBlurRadius(blurRadius);
            appliedRadius = blurRadius;
        }
    }

    /** A snack bar's fill only ever makes its text readable; a menu's may also take the color of a video. */
    private GlassPanelDrawable.Tint tintMode() {
        if (shape == Shape.SNACKBAR) return GlassPanelDrawable.Tint.READABLE;

        return GlassMenusSettings.glassMenusVideoTint.getValue()
                ? GlassPanelDrawable.Tint.VIDEO : GlassPanelDrawable.Tint.PLAIN;
    }

    /**
     * A floating menu appears together with its blur: it stays hidden for as long as the first copy of the window
     * behind it is in flight, however long that takes, instead of showing its unblurred tint with the feed sharp
     * behind it. A copy that never lands is given up after its wait limit, and the stock fill returns. Sheets and
     * dialogs slide in over the dim and keep showing the tint.
     */
    private boolean updateSnapshotHold(boolean backdropReady) {
        if (shape != Shape.POPUP) return false;

        boolean copyInFlight = region != null && region.awaitsSnapshot();
        return snapshotHold.update(copyInFlight, backdropReady);
    }

    private boolean prepareRegion(int blurRadius, boolean layout) {
        if (!regionChecked) {
            regionChecked = true;
            region = BlurRegion.create(view, foreground, owner, BaseThemeUtils.getAppBackgroundColor(),
                    shape == Shape.SNACKBAR);
        }
        if (region == null) return false;

        // A copy that has landed on a changing video is followed by the next one, unless the window lost focus.
        if (videoRate.followsEveryFrame() && !focusLost) region.followVideo();
        return region.prepare(panel, blurRadius, layout, videoRate);
    }

    private boolean canUseWindowBlur(boolean roundBottom) {
        // DecorView only enables its public background blur for a translucent window. Its API applies
        // to the whole window and uniform corners, so all other panel geometries use a regional source.
        return systemBlur && translucentWindow && roundBottom && panel.left == 0 && panel.top == 0
                && panel.right == view.getWidth() && panel.bottom == view.getHeight();
    }

    private boolean hasRoundBottom() {
        if (shape == Shape.ROUNDED || shape == Shape.PROGRESS_WINDOW || shape == Shape.LANDSCAPE_PLAYER || shape == Shape.POPUP
                || shape == Shape.SNACKBAR) return true;
        if (shape == Shape.FLAT || shape == Shape.PLAYLIST_LIST || windowManager == null) return false;

        return viewLocation[1] + panel.bottom < windowBottom - Dim.dp(2);
    }

    private boolean findPanel() {
        panel.setEmpty();
        guessedPanel = false;
        if (view.getWidth() <= 0 || view.getHeight() <= 0) return false;

        view.getLocationOnScreen(viewLocation);
        Drawable basis = null;
        boolean knownStock = isKnownSolidPanel(stockColor);
        panelColor = stockColor;

        if (shape == Shape.BOTTOM_SHEET || ((shape == Shape.POPUP || shape == Shape.SNACKBAR) && !knownStock)) {
            // Use the mounted panel, not its host's transparent margins or disjoint decorations.
            basis = largestFill(viewFills, null);
            basis = largestFill(lithoFills, basis);
            if (basis != null) {
                extendPanel(viewFills);
                extendPanel(lithoFills);
                panelColor = SolidColors.leafColor(basis);
            } else if (knownStock) {
                basis = SolidColors.leafOf(stock);
                setStockPanel(basis);
            } else if (isAwaitingFirstFill()) {
                // The mounted fills of an Elements sheet report their color only once they are first drawn, so
                // the first scan of a new sheet cannot see them. Frost the whole host for that frame; each fill
                // is hidden as it reports, and the next scan fits the panel to the real fill.
                guessedPanel = true;
                setStockPanel(null);
            }
        } else if (knownStock) {
            basis = SolidColors.leafOf(stock);
            setStockPanel(basis);
        }
        if (panel.isEmpty()) return false;

        fillOutline.setEmpty();
        boolean ownOutline = shape == Shape.LANDSCAPE_PLAYER || shape == Shape.SNACKBAR;
        if (ownOutline && view.getClipToOutline() && view.getOutlineProvider() != null) {
            view.getOutlineProvider().getOutline(view, fillOutline);
        } else if (basis != null) {
            basis.getOutline(fillOutline);
        }
        float radius = fillOutline.getRadius();
        // The compact corner of YouTube's own snack bar, for an Elements fill that gives no outline.
        float undefinedRadius = shape == Shape.SNACKBAR ? Dim.dp8 : Dim.dp12;
        cornerRadius = shape == Shape.FLAT ? 0 : radius > 0 ? radius : undefinedRadius;
        cornerRadius = Math.min(cornerRadius, Math.min(panel.width(), panel.height()) / 2f);
        return true;
    }

    private void setStockPanel(@Nullable Drawable basis) {
        sizeBackground(stock, view);
        panel.set(0, 0, view.getWidth(), view.getHeight());
        if (basis != null && !basis.getBounds().isEmpty() && !panel.intersect(basis.getBounds())) panel.setEmpty();
    }

    @Nullable
    private Drawable largestFill(List<Fill> fills, @Nullable Drawable largest) {
        long area = (long) panel.width() * panel.height();
        for (Fill fill : fills) {
            if (!boundsOf(fill) || !isPanelWide() || fillBounds.height() < Dim.dp8) continue;

            long candidate = (long) fillBounds.width() * fillBounds.height();
            if (candidate > area) {
                area = candidate;
                panel.set(fillBounds);
                largest = fill.drawable;
            }
        }
        return largest;
    }

    private void extendPanel(List<Fill> fills) {
        for (Fill fill : fills) {
            if (boundsOf(fill) && isPanelWide()) extendJoinedPanel(panel, fillBounds);
        }
    }

    /** Only extend across a complete shared edge; do not paint the gap between separate fills. */
    static void extendJoinedPanel(Rect panel, Rect fill) {
        boolean vertical = panel.left == fill.left && panel.right == fill.right
                && panel.top <= fill.bottom && fill.top <= panel.bottom;
        boolean horizontal = panel.top == fill.top && panel.bottom == fill.bottom
                && panel.left <= fill.right && fill.left <= panel.right;
        if (vertical || horizontal) panel.union(fill);
    }

    private boolean boundsOf(Fill fill) {
        View host = fill.host;
        Drawable drawable = fill.drawable;
        if (!host.isShown() || !LithoFills.isInside(host, view)
                || (fill.litho ? LithoFills.hostOf(drawable) != host
                        : SolidColors.leafOf(host.getBackground()) != drawable)) return false;

        if (!fill.litho) sizeBackground(host);

        fillBounds.set(drawable.getBounds());
        if (fillBounds.isEmpty()) return false;

        host.getLocationOnScreen(hostLocation);
        fillBounds.offset(hostLocation[0] - viewLocation[0], hostLocation[1] - viewLocation[1]);
        return fillBounds.intersect(0, 0, view.getWidth(), view.getHeight());
    }

    /** True when the fill that boundsOf just measured is wide enough to be the panel's own mounted background. */
    private boolean isPanelWide() {
        return fillBounds.width() >= (view.getWidth() + 1) / 2;
    }

    /**
     * True when the glass paints over this fill: it lies inside the panel and is the panel's own background, or a
     * row or pill that has the panel's color. The stock panel never showed such a narrow fill apart from the
     * panel, so it must not show as an opaque shape on the glass. A narrow fill of any other color is a chip and
     * keeps its fill.
     */
    private boolean isHiddenBehindGlass(Fill fill) {
        return boundsOf(fill) && panel.contains(fillBounds)
                && hidesFill(fillBounds.width(), view.getWidth(), colorOf(fill), panelColor);
    }

    static boolean hidesFill(int fillWidth, int viewWidth, int fillColor, int panelColor) {
        return fillWidth >= (viewWidth + 1) / 2 || similarOpaque(fillColor, panelColor);
    }

    private static int colorOf(Fill fill) {
        return fill.litho ? LithoFills.colorOf(fill.drawable) : SolidColors.leafColor(fill.drawable);
    }

    /**
     * A view gives its background its new size in the draw that follows its layout, so until then the background
     * has the size of the previous frame, and one that was never drawn has no bounds or, as a wrapper such as an
     * InsetDrawable, has not placed its inner fill. A panel measured from that would be too small for a sheet
     * that has just grown, and the stock fill would paint the new strip below it for a frame. Size it now,
     * exactly as that draw will, so the glass fits the real fill from the first frame.
     */
    static void sizeBackground(View host) {
        sizeBackground(host.getBackground(), host);
    }

    static void sizeBackground(@Nullable Drawable background, View host) {
        if (background != null && host.getWidth() > 0 && host.getHeight() > 0) {
            background.setBounds(0, 0, host.getWidth(), host.getHeight());
        }
    }

    private void collectViewFills(View parent) {
        if (!(parent instanceof ViewGroup group)) return;

        for (int index = 0, count = group.getChildCount(); index < count; index++) {
            View child = group.getChildAt(index);
            // Buttons own their contrasting fill and foreground as a pair. Removing a wide
            // button's fill can leave a dark label unreadable against the glass.
            if (child.getVisibility() != View.VISIBLE || child instanceof Button) continue;

            Drawable leaf = SolidColors.leafOf(child.getBackground());
            if (leaf != null && isMenuColor(SolidColors.leafColor(leaf))) {
                viewFills.add(new Fill(child, leaf, false));
            }
            collectViewFills(child);
        }
    }

    private void collectLithoFill(Drawable drawable, int color, View host) {
        if (drawable != stock && !drawable.isStateful() && isMenuColor(color)) {
            lithoFills.add(new Fill(host, drawable, true));
        }
    }

    private boolean isAwaitingFirstFill() {
        return shape == Shape.BOTTOM_SHEET && !firstFillGuessed && SolidColors.isTransparent(stock)
                && hasLaidOutContent(view);
    }

    /** True once a visible child of the host has been measured, so the sheet is about to draw content. */
    static boolean hasLaidOutContent(View host) {
        if (!(host instanceof ViewGroup group)) return false;

        for (int index = 0, count = group.getChildCount(); index < count; index++) {
            View child = group.getChildAt(index);
            if (child.getVisibility() == View.VISIBLE && child.getWidth() > 0 && child.getHeight() > 0) return true;
        }
        return false;
    }

    private void hideReportedFill(Drawable drawable, int color, View host) {
        String result = tryHideReportedFill(drawable, color, host);
        if (traceLines >= TRACE_LIMIT) return;

        traceLines++;
        Logger.printDebug(() -> "Glass first-open: " + shape + " fill " + String.format("#%08x", color)
                + " reported: " + result + ", installed=" + installed + ", panel=" + panel.toShortString());
    }

    /** Hides a fill while it is first drawn. Returns "hidden", or the reason the stock fill stays visible. */
    private String tryHideReportedFill(Drawable drawable, int color, View host) {
        if (!installed) return "no glass installed yet";
        if (drawable == stock || drawable.isStateful() || hidden.containsKey(drawable)) return "not hideable";
        if (!isMenuColor(color)) return "not a menu color";

        Fill fill = new Fill(host, drawable, true);
        if (!isHiddenBehindGlass(fill)) return "outside the glass panel, or narrower and not its color";

        lithoFills.add(fill);
        hidden.put(drawable, drawable.getColorFilter());
        wanted.put(drawable, host);
        drawable.setColorFilter(CLEAR);
        return "hidden";
    }

    /** Debug aid: logs when the outcome of the pre-draw scan changes, which shows what the first frames did. */
    private void traceOutcome(String outcome) {
        String key = outcome + hidden.size();
        if (key.equals(lastOutcome) || traceLines >= TRACE_LIMIT) return;

        lastOutcome = key;
        traceLines++;
        Logger.printDebug(() -> "Glass first-open: " + shape + " " + outcome + ", stock="
                + (stock == null ? "none" : stock.getClass().getSimpleName() + String.format("#%08x", stockColor))
                + ", viewFills=" + describeFills(viewFills) + ", lithoFills=" + lithoFills.size()
                + ", hidden=" + hidden.size() + ", panel=" + panel.toShortString()
                + ", view=" + view.getWidth() + "x" + view.getHeight()
                + ", content=" + hasLaidOutContent(view) + ", guessed=" + firstFillGuessed
                + ", nativeBlur=" + nativeBlur
                + ", region=" + (region == null ? "none" : "v" + region.renderVersion()));
    }

    private static String describeFills(List<Fill> fills) {
        StringBuilder text = new StringBuilder().append(fills.size());
        for (int index = 0; index < Math.min(3, fills.size()); index++) {
            Fill fill = fills.get(index);
            Drawable background = fill.host.getBackground();
            text.append(" [").append(fill.host.getClass().getSimpleName()).append(' ')
                    .append(fill.host.getWidth()).append('x').append(fill.host.getHeight())
                    .append(" shown=").append(fill.host.isShown())
                    .append(" background=").append(background == null ? "none" : background.getClass().getSimpleName())
                    .append(" leaf=").append(fill.drawable.getClass().getSimpleName())
                    .append(fill.drawable.getBounds().toShortString()).append(']');
        }
        return text.toString();
    }

    /** Debug aid: logs when the glass is off because of the system state, not because of a scan outcome. */
    private void traceInactive() {
        if (inactiveTraced || traceLines >= TRACE_LIMIT) return;

        inactiveTraced = true;
        traceLines++;
        Logger.printDebug(() -> "Glass first-open: " + shape + " inactive, systemBlur=" + systemBlur
                + ", powerSaver=" + powerSaver + ", enabled=" + isShapeEnabled()
                + ", installed=" + installed);
    }

    private void updateHiddenFills() {
        wanted.clear();
        addWanted(viewFills);
        addWanted(lithoFills);

        Iterator<Map.Entry<Drawable, ColorFilter>> iterator = hidden.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Drawable, ColorFilter> entry = iterator.next();
            if (!wanted.containsKey(entry.getKey())) {
                entry.getKey().setColorFilter(entry.getValue());
                iterator.remove();
            }
        }
        for (Map.Entry<Drawable, View> entry : wanted.entrySet()) {
            Drawable drawable = entry.getKey();
            if (!hidden.containsKey(drawable)) {
                hidden.put(drawable, drawable.getColorFilter());
                drawable.setColorFilter(CLEAR);
                entry.getValue().invalidate();
            }
        }
    }

    private void addWanted(List<Fill> fills) {
        for (Fill fill : fills) {
            if (isWanted(fill)) wanted.put(fill.drawable, fill.host);
        }
    }

    private boolean isWanted(Fill fill) {
        return guessedPanel || isHiddenBehindGlass(fill);
    }

    /**
     * Hides a fill that a scroll or fling has moved into the panel since the last frame, before that frame paints
     * it. The scroll listener is only dispatched in the draw that follows this pre-draw, so on its own the fill
     * would be painted once in its own color before the next rescan hid it.
     */
    private void hideMovedInFills(List<Fill> fills) {
        for (int index = 0, count = fills.size(); index < count; index++) {
            Fill fill = fills.get(index);
            Drawable drawable = fill.drawable;
            if (hidden.containsKey(drawable) || !isWanted(fill)) continue;

            hidden.put(drawable, drawable.getColorFilter());
            wanted.put(drawable, fill.host);
            drawable.setColorFilter(CLEAR);
            fill.host.invalidate();
        }
    }

    private void install(boolean platform) {
        installed = true;
        nativeBlur = platform;
        setBackground(tint);
        if (stock != null) stock.setCallback(tint);
    }

    private void applyDim() {
        if (windowDim != null && !windowDim.ownsDim) {
            windowDim.apply(SeekBarRanges.clampToRange(GlassMenusSettings.glassMenusDim) / 100f);
        }
    }

    private void deactivate() {
        restore();
        if (windowDim != null) windowDim.restore();
        tint = null;
        dropBackdrop();
    }

    private void dropBackdrop() {
        if (region != null) region.clear();
        region = null;
        regionChecked = false;
        layoutChanged = true;
        appliedRadius = -1;
    }

    private void restore() {
        snapshotHold.release();

        if (!installed) return;

        installed = false;
        for (Map.Entry<Drawable, ColorFilter> entry : hidden.entrySet()) {
            entry.getKey().setColorFilter(entry.getValue());
            View host = wanted.get(entry.getKey());
            if (host != null) host.invalidate();
        }
        hidden.clear();
        wanted.clear();

        if (stock != null && stock.getCallback() == tint) stock.setCallback(null);
        if (view.getBackground() == tint) setBackground(stock);
        if (window != null) {
            if (nativeBlur) window.setBackgroundBlurRadius(0);
        }
        nativeBlur = false;
        appliedRadius = 0;
    }

    private void setBackground(@Nullable Drawable drawable) {
        if (windowBackground && window != null) {
            window.setBackgroundDrawable(drawable);
            return;
        }

        // Keep the app's explicit padding; replacing a drawable can otherwise reset it.
        boolean relative = view.isPaddingRelative();
        int start = relative ? view.getPaddingStart() : view.getPaddingLeft();
        int top = view.getPaddingTop();
        int end = relative ? view.getPaddingEnd() : view.getPaddingRight();
        int bottom = view.getPaddingBottom();
        view.setBackground(drawable);
        if (relative) view.setPaddingRelative(start, top, end, bottom);
        else view.setPadding(start, top, end, bottom);
    }

    private void fail(RuntimeException ex) {
        failed = true;
        stopObserving();
        deactivate();
        Logger.printException(() -> "Could not render glass menu; keeping the stock panel", ex);
    }

    private boolean isMenuColor(int color) {
        if (shape == Shape.SNACKBAR || shape == Shape.PROGRESS_WINDOW) return Color.alpha(color) >= 0xF0;

        return similarOpaque(color, stockColor) || matchesThemeColor(menuColors, color);
    }

    private boolean isKnownSolidPanel(int color) {
        return Color.alpha(color) >= 0xF0 && (shape == Shape.ROUNDED || shape == Shape.LANDSCAPE_PLAYER
                || shape == Shape.SNACKBAR || shape == Shape.PROGRESS_WINDOW || matchesThemeColor(menuColors, color));
    }

    static boolean isThemeMenuColor(Context context, int color) {
        return matchesThemeColor(themeColors(context), color);
    }

    private static boolean matchesThemeColor(int[] candidates, int color) {
        for (int candidate : candidates) {
            if (similarOpaque(color, candidate)) return true;
        }
        return false;
    }

    private static boolean similarOpaque(int color, int other) {
        return Color.alpha(color) >= 0xF0 && Color.alpha(other) >= 0xF0
                && Math.abs(Color.red(color) - Color.red(other)) <= 8
                && Math.abs(Color.green(color) - Color.green(other)) <= 8
                && Math.abs(Color.blue(color) - Color.blue(other)) <= 8;
    }

    private static int[] themeColors(Context context) {
        int[] colors = new int[MENU_ATTRIBUTES.length + 2];
        colors[0] = BaseThemeUtils.getAppBackgroundColor();
        colors[1] = BaseThemeUtils.getDialogBackgroundColor();
        TypedValue value = new TypedValue();
        Resources resources = context.getResources();
        for (int index = 0; index < MENU_ATTRIBUTES.length; index++) {
            int id = resources.getIdentifier(MENU_ATTRIBUTES[index], "attr", context.getPackageName());
            if (id == 0 || !context.getTheme().resolveAttribute(id, value, true)) continue;

            if (value.type >= TypedValue.TYPE_FIRST_COLOR_INT && value.type <= TypedValue.TYPE_LAST_COLOR_INT) {
                colors[index + 2] = value.data;
            } else if (value.resourceId != 0) {
                try {
                    colors[index + 2] = context.getColor(value.resourceId);
                } catch (Resources.NotFoundException ignored) {
                    // Non-color theme entries cannot describe a solid menu fill.
                }
            }
        }
        return colors;
    }

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    private static final class WindowVisibilityListener implements
            ViewTreeObserver.OnWindowVisibilityChangeListener, Runnable {
        private final GlassSurface surface;
        private final ViewTreeObserver observer;

        WindowVisibilityListener(GlassSurface surface, ViewTreeObserver observer) {
            this.surface = surface;
            this.observer = observer;
            observer.addOnWindowVisibilityChangeListener(this);
        }

        @Override
        public void onWindowVisibilityChanged(int visibility) {
            surface.onWindowVisibilityChanged(visibility);
        }

        @Override
        public void run() {
            if (!observer.isAlive()) return;
            observer.removeOnWindowVisibilityChangeListener(this);
        }
    }

    /** Own only the dim value we set, not the stock flag or a later value set by the app. */
    static final class WindowDim {
        private final Window window;
        private boolean ownsDim;
        private float stockDim;
        private float appliedDim;

        WindowDim(Window window) {
            this.window = window;
        }

        void apply(float amount) {
            WindowManager.LayoutParams attributes = window.getAttributes();
            if (ownsDim || (attributes.flags & WindowManager.LayoutParams.FLAG_DIM_BEHIND) == 0) return;

            stockDim = attributes.dimAmount;
            appliedDim = amount;
            ownsDim = true;
            if (stockDim != amount) window.setDimAmount(amount);
        }

        void restore() {
            if (!ownsDim) return;

            ownsDim = false;
            if (stockDim != appliedDim && window.getAttributes().dimAmount == appliedDim) {
                window.setDimAmount(stockDim);
            }
        }
    }
}
