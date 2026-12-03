/*
 * Copyright 2026 Morphe.
 * Copyright (C) 2026 lavinhoque33
 * https://github.com/MorpheApp/morphe-patches/pull/5107
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 * Licensed under the GNU General Public License v3.0.
 * Modified by lavinhoque33, 2026-11-29.
 * Modified by lavinhoque33, 2026-11-30.
 * Modified by lavinhoque33, 2026-12-01.
 */

package app.morphe.extension.shared.patches.glassmenus;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.PorterDuff;
import android.graphics.RecordingCanvas;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.Shader;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.PixelCopy;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;

import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import app.morphe.extension.shared.patches.AppCheckPatch;
import app.morphe.extension.shared.ui.glass.GlassBackdrop;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;

/**
 * Renders a bounded backdrop inside a panel that cannot use Android's whole-window blur. On Android
 * 14+ ordinary view hierarchies can be recorded on the menu's first traversal. Separate windows
 * can also sample the activity buffer with PixelCopy, which excludes pixels in a SurfaceView layer.
 * That copy takes the whole activity window, so a panel that grows or moves afterwards (a menu that gains rows
 * while it opens) still lies inside it, and the previous snapshot keeps drawing until a fresh one lands: the
 * panel is never left without its blur.
 * On YouTube the player's video is copied as well, so a menu over the video, a Short included, frosts the picture.
 * Over a playing video the snapshot is taken again at the interval of the video update rate setting, fading from
 * one to the next, and its colors are sampled so the glass can follow them.
 * A snapshot-only region serves a view that lives in the owner's own window, such as a snack bar. It takes one
 * copy of the window before that view shows, never replays the live view tree and never copies again: a later
 * copy would hold the view itself, and the glass would frost its own picture.
 */
@RequiresApi(Build.VERSION_CODES.S)
final class BlurRegion {
    private static final int MAX_COPY_EDGE = 768;
    private static final int MAX_LOCAL_EDGE = 4096;
    /** A copy that has not landed by then is treated as lost and the stock fill returns. */
    static final long MAX_SNAPSHOT_WAIT_MS = 1500;
    /** A menu over a video logs its first few snapshots, enough to show what the glass sampled. */
    private static final int VIDEO_TRACE_LIMIT = 8;

    private final View target;
    private final View foreground;
    private final Window source;
    private final View sourceDecor;
    private final boolean inWindow;
    private final boolean snapshotOnly;
    private final int backgroundColor;
    private final boolean samplePlayerVideo;
    private final int[] targetLocation = new int[2];
    private final int[] sourceLocation = new int[2];
    private final Rect requestedPanel = new Rect();
    private final Rect attemptedPanel = new Rect();
    private final Rect copiedArea = new Rect();
    private final Rect localPanel = new Rect();
    private final Rect testBounds = new Rect();
    private final RectF recordingArea = new RectF();
    private final List<View> siblings = new ArrayList<>();

    private boolean useWindowSnapshot;
    private int radius;
    private int generation;
    private boolean pending;
    private long requestedAt;
    private int renderVersion;
    private boolean refreshRequested;
    private GlassVideoRate rate = GlassVideoRate.SMOOTH;
    private final Handler handler = new Handler(Looper.getMainLooper());
    @Nullable private int[] playerViewIds;
    private int offsetX;
    private int offsetY;
    @Nullable private RenderNode recorded;
    @Nullable private GlassBackdrop localBackdrop;
    @Nullable private RenderNode fadingOut;
    private long fadeStartedAt;
    private long fadeDurationMs;
    /** Where the player's video shows in the window, when the snapshot includes its picture. */
    @Nullable private Rect playerArea;
    @Nullable private GlassVideoTone.VideoSample videoSample;
    /** True while the last snapshot of the video differed from the one before it. */
    private boolean videoMoving;
    private int videoTraceLines;

    @Nullable
    static Window sourceWindow(View target, @Nullable Activity owner) {
        Activity activity = owner != null ? owner : contextActivity(target.getContext());
        if (activity == null) {
            activity = Utils.getActivity();
            View decor = activity == null ? null : activity.getWindow().peekDecorView();
            if (decor == null || !Objects.equals(decor.getApplicationWindowToken(),
                    target.getApplicationWindowToken())) return null;
        }

        return activity.getWindow();
    }

    static boolean canSample(Window window) {
        View decor = window.peekDecorView();
        return decor != null && isEligibleSource(window, decor)
                && decor.getWindowVisibility() == View.VISIBLE && decor.isShown();
    }

    private static boolean isEligibleSource(Window window, View decor) {
        return decor.isAttachedToWindow() && decor.isHardwareAccelerated()
                && (window.getAttributes().flags & WindowManager.LayoutParams.FLAG_SECURE) == 0;
    }

    @Nullable
    static BlurRegion create(View target, View foreground, @Nullable Activity owner, int color,
                             boolean snapshotOnly) {
        Window window = sourceWindow(target, owner);
        if (window == null) return null;

        View decor = window.peekDecorView();
        if (decor == null || !isEligibleSource(window, decor) || decor.getDisplay() == null
                || target.getDisplay() == null
                || decor.getDisplay().getDisplayId() != target.getDisplay().getDisplayId()) return null;

        // Do not rerender live view trees through RenderEffect on Android 12 or 13.
        boolean replaysLiveTree = !snapshotOnly && decor == target.getRootView();
        if (replaysLiveTree && Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return null;

        return new BlurRegion(target, foreground, window, decor, color, snapshotOnly);
    }

    private BlurRegion(View target, View foreground, Window source, View sourceDecor, int backgroundColor,
                       boolean snapshotOnly) {
        this.target = target;
        this.foreground = foreground;
        this.source = source;
        this.sourceDecor = sourceDecor;
        this.backgroundColor = backgroundColor;
        this.snapshotOnly = snapshotOnly;
        inWindow = sourceDecor == target.getRootView();
        useWindowSnapshot = snapshotOnly || Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE;
        // YouTube's video is a SurfaceView layer beneath the owner's buffer. A menu window over it would
        // otherwise sample the transparent hole as the app background color and look opaque. A live in-window
        // backdrop replays the video's own layer, but a copy of the window never has it.
        samplePlayerVideo = AppCheckPatch.IS_YOUTUBE && (!inWindow || snapshotOnly);
    }

    @Nullable
    static Activity contextActivity(Context context) {
        for (int depth = 0; depth < 8 && context instanceof ContextWrapper wrapper; depth++) {
            if (context instanceof Activity activity) return activity;
            context = wrapper.getBaseContext();
        }
        return null;
    }

    /** False means no real backdrop is ready yet, so the caller must keep every stock fill. */
    boolean prepare(Rect panel, int blurRadius, boolean layoutChanged, GlassVideoRate rate) {
        this.rate = rate;
        if (!canSample(source)) {
            // A snack bar keeps the copy it took, and never takes a second one that would hold its own glass.
            if (snapshotOnly) return hasBackdrop();

            if (recorded != null || pending) clear();
            return false;
        }

        if (radius != blurRadius) {
            clear();
            radius = blurRadius;
        }
        if (radius == 0) return true; // Deliberate zero, never used as an unavailable-blur fallback.

        if (inWindow && !snapshotOnly && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            target.getLocationOnScreen(targetLocation);
            if (layoutChanged || !localPanel.equals(panel)
                    || offsetX != targetLocation[0] || offsetY != targetLocation[1]
                    || !hasBackdrop()) recordLocal(panel);
            return hasBackdrop();
        }

        target.getLocationOnScreen(targetLocation);
        sourceDecor.getLocationOnScreen(sourceLocation);
        int relativeX = sourceLocation[0] - targetLocation[0];
        int relativeY = sourceLocation[1] - targetLocation[1];
        testBounds.set(panel);
        testBounds.offset(-relativeX, -relativeY);
        // A translating or over-tall sheet can extend past the activity surface. Its visible part
        // still has a real backdrop, even though the entire logical panel cannot be copied.
        if (!clipToSource(testBounds, sourceDecor.getWidth(), sourceDecor.getHeight())) {
            requestedPanel.setEmpty();
            attemptedPanel.setEmpty();
            return false;
        }
        boolean visiblePanelChanged = !requestedPanel.equals(testBounds);
        if (visiblePanelChanged) requestedPanel.set(testBounds);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && !useWindowSnapshot
                && (!hasBackdrop() || !copiedArea.contains(requestedPanel))) {
            useWindowSnapshot = requiresWindowSnapshot(sourceDecor, AppCheckPatch.IS_YOUTUBE);
            if (useWindowSnapshot) {
                recorded = null;
            } else {
                recordWindow();
            }
        }
        if (hasBackdrop()) {
            int left = relativeX + copiedArea.left;
            int top = relativeY + copiedArea.top;
            if (visiblePanelChanged || offsetX != left || offsetY != top) {
                offsetX = left;
                offsetY = top;
                renderVersion++;
            }
            if (copiedArea.contains(requestedPanel)) {
                // The old snapshot stays on screen until the fresh copy replaces it.
                if (refreshRequested && !pending) requestCopy();
                return true;
            }
        }

        if (useWindowSnapshot && !pending) {
            if (recorded != null && !hasBackdrop()) {
                recorded = null;
                attemptedPanel.setEmpty();
            }
            if (mayRequestCopy()) requestCopy();
        }
        return keepsPreviousSnapshot(useWindowSnapshot, pending, hasBackdrop());
    }

    /** A snack bar takes one copy; a later one would hold the snack bar's own glass as its backdrop. */
    private boolean mayRequestCopy() {
        return snapshotOnly ? attemptedPanel.isEmpty() : !attemptedPanel.equals(requestedPanel);
    }

    /**
     * A snapshot that no longer covers the whole panel (the window changed size) keeps drawing, as far as it
     * reaches, while the copy that replaces it is in flight; dropping it would show the unblurred tint meanwhile.
     */
    static boolean keepsPreviousSnapshot(boolean windowSnapshot, boolean replacementInFlight, boolean hasSnapshot) {
        return windowSnapshot && replacementInFlight && hasSnapshot;
    }

    /**
     * Asks for a fresh PixelCopy snapshot while the current one keeps drawing, so a returning window shows
     * the previous frame instead of its stock opaque fill. False means no snapshot exists and the caller
     * must rebuild the region.
     */
    boolean refreshSnapshot() {
        if (!useWindowSnapshot || !hasBackdrop()) return false;

        refreshRequested = true;
        return true;
    }

    /**
     * Asks for the next snapshot as soon as the last one has landed on a video that changed, so exactly one copy is
     * in flight while the video moves. A video that stands still ends the chain, and the refresh timer resumes it.
     */
    void followVideo() {
        if (useWindowSnapshot && videoMoving && !pending && hasLiveVideo()) refreshRequested = true;
    }

    /**
     * True while the first PixelCopy snapshot is in flight. The caller may draw its unblurred glass tint
     * meanwhile instead of the stock opaque fill, which would otherwise show for the whole copy.
     */
    boolean awaitsSnapshot() {
        return isAwaitingSnapshot(pending, requestedAt, SystemClock.uptimeMillis());
    }

    static boolean isAwaitingSnapshot(boolean pending, long requestedAt, long now) {
        return pending && now - requestedAt <= MAX_SNAPSHOT_WAIT_MS;
    }

    boolean hasFailedCopy() {
        return useWindowSnapshot && !pending
                && !requestedPanel.isEmpty() && attemptedPanel.equals(requestedPanel)
                && (!hasBackdrop() || !copiedArea.contains(requestedPanel));
    }

    static boolean requiresWindowSnapshot(View decor, boolean youtube) {
        // A hardware replay can reposition the live SurfaceView through its RenderNode position
        // listener. Clipping the backdrop doesn't prevent HWUI from visiting that node.
        return youtube && containsSurfaceView(decor);
    }

    private static boolean containsSurfaceView(View view) {
        if (view instanceof SurfaceView) return true;
        if (!(view instanceof ViewGroup group)) return false;

        for (int index = 0, count = group.getChildCount(); index < count; index++) {
            if (containsSurfaceView(group.getChildAt(index))) return true;
        }
        return false;
    }

    private boolean hasBackdrop() {
        return recorded != null && recorded.hasDisplayList();
    }

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    private void recordWindow() {
        if (!copyArea(requestedPanel, sourceDecor.getWidth(), sourceDecor.getHeight(), radius * 2, copiedArea)) {
            return;
        }

        float scale = copyScale(copiedArea, MAX_COPY_EDGE);
        int width = Math.max(1, Math.round(copiedArea.width() * scale));
        int height = Math.max(1, Math.round(copiedArea.height() * scale));
        RenderNode node = newSampleNode("Glass menu window backdrop", copiedArea, width, height);
        RecordingCanvas canvas = node.beginRecording();
        try {
            canvas.scale((float) width / copiedArea.width(), (float) height / copiedArea.height());
            canvas.translate(-copiedArea.left, -copiedArea.top);
            sourceDecor.draw(canvas);
            // A SurfaceView can punch a transparent hole in the owner. Do not pass through a sharp
            // external video layer in that hole; composite only the owner's UI over its base color.
            canvas.drawColor(backgroundColor, PorterDuff.Mode.DST_OVER);
        } finally {
            node.endRecording();
        }
        recorded = node;
        renderVersion++;
    }

    private static float copyScale(Rect sample, int maxEdge) {
        return Math.min(0.5f, (float) maxEdge / Math.max(sample.width(), sample.height()));
    }

    private void requestCopy() {
        attemptedPanel.set(requestedPanel);
        refreshRequested = false;
        Rect sample = new Rect();
        if (!windowArea(sourceDecor.getWidth(), sourceDecor.getHeight(), sample)) return;

        float scale = copyScale(sample, rate.copyEdge);
        int width = Math.max(1, Math.round(sample.width() * scale));
        int height = Math.max(1, Math.round(sample.height() * scale));
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Snapshot snapshot = new Snapshot(bitmap, sample, generation);
        pending = true;
        requestedAt = SystemClock.uptimeMillis();
        try {
            // The Window overload offsets its Rect by the window's surface insets in place.
            PixelCopy.request(source, new Rect(sample), bitmap, snapshot::onWindowCopied, handler);
        } catch (IllegalArgumentException ex) {
            pending = false;
            bitmap.recycle();
            Logger.printDebug(() -> "Glass menu source window is not ready for PixelCopy", ex);
            return;
        }

        // Both copies are in flight together. Callbacks only run after this message, so the join is safe.
        if (samplePlayerVideo) requestPlayerVideo(snapshot);
    }

    private boolean copyIsCurrent(Rect sample, int requestGeneration) {
        return generation == requestGeneration && canSample(source)
                && !requestedPanel.isEmpty() && sample.contains(requestedPanel);
    }

    private void finishCopy(int result, Snapshot copy) {
        Bitmap bitmap = copy.bitmap;
        Bitmap video = copy.video;
        if (generation != copy.requestGeneration) {
            bitmap.recycle();
            if (video != null) video.recycle();
            return;
        }

        pending = false;
        videoMoving = false;
        if (result == PixelCopy.SUCCESS && copyIsCurrent(copy.sample, copy.requestGeneration)
                && !dropsPicturelessSnapshot(rate, copy.videoFailed, playerArea != null)) {
            try {
                recordCopy(copy);
            } catch (RuntimeException ex) {
                bitmap.recycle();
                if (video != null) video.recycle();
                Logger.printException(() -> "Could not render the glass menu snapshot", ex);
            }
        } else {
            bitmap.recycle();
            if (video != null) video.recycle();
            if (result != PixelCopy.SUCCESS) {
                Logger.printDebug(() -> "Glass menu backdrop unavailable: PixelCopy result " + result);
            } else if (dropsPicturelessSnapshot(rate, copy.videoFailed, playerArea != null)) {
                Logger.printDebug(() -> "Glass menu snapshot dropped: the video picture did not copy");
            }
        }
        target.postInvalidateOnAnimation();
    }

    /**
     * A snapshot whose video picture failed to copy shows the window over the plain backdrop, which flashes between
     * two snapshots of a video. In real time the snapshot that already draws stays instead.
     */
    static boolean dropsPicturelessSnapshot(GlassVideoRate rate, boolean pictureFailed, boolean hadPicture) {
        return rate.followsEveryFrame() && pictureFailed && hadPicture;
    }

    private void requestPlayerVideo(Snapshot snapshot) {
        if (playerViewIds == null) playerViewIds = PlayerVideo.playerViewIds(sourceDecor.getContext());
        PlayerVideo playing = PlayerVideo.find(sourceDecor, playerViewIds, snapshot.sample);
        if (playing == null) {
            traceVideo(() -> "no shown player video in " + snapshot.sample.toShortString());
            return;
        }

        snapshot.videoArea = new Rect(playing.visible);

        // A TextureView is part of the window, so the window copy already has its pixels.
        if (playing.surface == null) {
            snapshot.videoInWindow = true;
            return;
        }
        requestSurfaceCopy(snapshot, playing);
    }

    private void requestSurfaceCopy(Snapshot snapshot, PlayerVideo playing) {
        Rect frame = playing.surface.getHolder().getSurfaceFrame();
        Rect visible = playing.visible;
        if (!visible.intersect(snapshot.sample) || !visible.intersect(playing.bounds)) return;

        Rect crop = new Rect();
        mapVideoCrop(visible, playing.bounds, frame.width(), frame.height(), crop);
        Rect destination = new Rect();
        mapVideoCrop(visible, snapshot.sample, snapshot.bitmap.getWidth(), snapshot.bitmap.getHeight(), destination);
        if (crop.isEmpty() || destination.isEmpty()) return;

        Bitmap video = Bitmap.createBitmap(destination.width(), destination.height(), Bitmap.Config.ARGB_8888);
        try {
            PixelCopy.request(playing.surface, crop, video, snapshot::onVideoCopied, handler);
            snapshot.expectVideo(video, destination);
        } catch (IllegalArgumentException ex) {
            video.recycle();
        }
    }

    private void traceVideo(Supplier<String> message) {
        if (videoTraceLines >= VIDEO_TRACE_LIMIT) return;

        videoTraceLines++;
        Logger.printDebug(() -> "Glass video: " + message.get());
    }

    /** Remaps an in-bounds crop without dropping the outermost fractional pixel. */
    static void mapVideoCrop(Rect visible, Rect bounds, int width, int height, Rect crop) {
        crop.set((int) ((long) (visible.left - bounds.left) * width / bounds.width()),
                (int) ((long) (visible.top - bounds.top) * height / bounds.height()),
                ceilScale(visible.right - bounds.left, width, bounds.width()),
                ceilScale(visible.bottom - bounds.top, height, bounds.height()));
    }

    private static int ceilScale(int offset, int destination, int source) {
        return (int) (((long) offset * destination + source - 1) / source);
    }

    /** Clips the panel in the owning activity's coordinate space; an empty intersection stays stock. */
    static boolean clipToSource(Rect panel, int sourceWidth, int sourceHeight) {
        return !panel.isEmpty() && panel.intersect(0, 0, sourceWidth, sourceHeight);
    }

    /** The blur may sample beyond the visible panel, but never outside the activity surface. */
    static boolean copyArea(Rect panel, int sourceWidth, int sourceHeight, int padding, Rect result) {
        result.set(panel);
        if (!clipToSource(result, sourceWidth, sourceHeight)) {
            result.setEmpty();
            return false;
        }

        result.set(Math.max(0, result.left - padding), Math.max(0, result.top - padding),
                Math.min(sourceWidth, result.right + padding), Math.min(sourceHeight, result.bottom + padding));
        return true;
    }

    /** The snapshot covers the whole activity window, so the panel can grow or move inside it without a new copy. */
    static boolean windowArea(int sourceWidth, int sourceHeight, Rect result) {
        result.set(0, 0, sourceWidth, sourceHeight);
        return !result.isEmpty();
    }

    private RenderNode newSampleNode(String name, Rect sample, int width, int height) {
        // Downsample the RenderEffect and its working surface as well as the source.
        RenderNode node = new RenderNode(name);
        node.setPosition(0, 0, width, height);
        node.setRenderEffect(RenderEffect.createBlurEffect(
                (float) radius * width / sample.width(), (float) radius * height / sample.height(),
                Shader.TileMode.CLAMP));
        return node;
    }

    private void recordCopy(Snapshot copy) {
        Bitmap bitmap = copy.bitmap;
        Rect sample = copy.sample;
        Bitmap video = copy.video;
        Rect videoDestination = copy.videoDestination;
        RenderNode node = newSampleNode("Glass menu snapshot", sample, bitmap.getWidth(), bitmap.getHeight());
        RecordingCanvas canvas = node.beginRecording();
        try {
            canvas.drawColor(backgroundColor);
            // The player Surface is behind transparent holes in the Activity's own buffer.
            if (video != null) canvas.drawBitmap(video, null, videoDestination, null);
            canvas.drawBitmap(bitmap, 0, 0, null);
        } finally {
            node.endRecording();
        }

        boolean hasVideo = video != null || copy.videoInWindow;
        playerArea = samplePlayerVideo && hasVideo ? copy.videoArea : null;
        boolean live = hasLiveVideo();
        startCrossfade(node, sample, live);
        recorded = node;
        copiedArea.set(sample);
        // A snack bar needs the brightness behind it whether or not a video plays there.
        GlassVideoTone.VideoSample sampled = live || snapshotOnly
                ? sampleVideo(bitmap, sample, video, videoDestination) : null;
        videoMoving = live && sampled != null && !sampled.equals(videoSample);
        videoSample = sampled;
        renderVersion++;
    }

    /** The snapshot that a fresh one replaces fades out under it, if both cover the same area of a live video. */
    private void startCrossfade(RenderNode next, Rect sample, boolean live) {
        RenderNode previous = recorded;
        boolean sameArea = previous != null && previous.hasDisplayList() && copiedArea.equals(sample)
                && previous.getWidth() == next.getWidth() && previous.getHeight() == next.getHeight();
        fadingOut = live && sameArea && rate.crossfadeMs > 0 ? previous : null;
        fadeStartedAt = SystemClock.uptimeMillis();
        fadeDurationMs = rate.crossfadeMs;
    }

    /** The color and brightness of what lies behind the panel, from a grid of points over the snapshot. */
    @Nullable
    private GlassVideoTone.VideoSample sampleVideo(Bitmap window, Rect sample, @Nullable Bitmap video,
                                                   @Nullable Rect videoDestination) {
        float scaleX = (float) window.getWidth() / sample.width();
        float scaleY = (float) window.getHeight() / sample.height();
        float left = (requestedPanel.left - sample.left) * scaleX;
        float top = (requestedPanel.top - sample.top) * scaleY;
        int grid = rate.sampleGrid;
        float stepX = requestedPanel.width() * scaleX / grid;
        float stepY = requestedPanel.height() * scaleY / grid;

        GlassVideoTone.Sampler sampler = new GlassVideoTone.Sampler();
        for (int row = 0; row < grid; row++) {
            int y = Math.min(window.getHeight() - 1, Math.max(0, Math.round(top + (row + 0.5f) * stepY)));
            for (int column = 0; column < grid; column++) {
                int x = Math.min(window.getWidth() - 1, Math.max(0, Math.round(left + (column + 0.5f) * stepX)));
                sampler.add(compositePixel(window, video, videoDestination, x, y));
            }
        }

        GlassVideoTone.VideoSample result = sampler.result();
        if (result != null) {
            traceVideo(() -> (video != null ? "surface copy" : "window copy") + " at " + rate + ", color "
                    + String.format("#%06x", result.color() & 0xFFFFFF) + ", luma " + result.luma()
                    + ", bright " + result.brightLuma() + ", dark " + result.darkLuma());
        }
        return result;
    }

    private int compositePixel(Bitmap window, @Nullable Bitmap video, @Nullable Rect videoDestination, int x, int y) {
        int under = backgroundColor;
        if (video != null && videoDestination != null && videoDestination.contains(x, y)) {
            under = GlassVideoTone.over(video.getPixel(x - videoDestination.left, y - videoDestination.top), under);
        }
        return GlassVideoTone.over(window.getPixel(x, y), under);
    }

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    private void recordLocal(Rect panel) {
        localPanel.set(panel);
        offsetX = targetLocation[0];
        offsetY = targetLocation[1];
        if (panel.width() > MAX_LOCAL_EDGE || panel.height() > MAX_LOCAL_EDGE) {
            recorded = null;
            return;
        }

        // The playlist overlay's own list and close bar are both in foreground; never record either one.
        siblings.clear();
        testBounds.set(panel);
        testBounds.offset(targetLocation[0], targetLocation[1]);
        collectBehind(foreground, testBounds, 0);
        if (siblings.isEmpty()) {
            recorded = null;
            return;
        }

        RenderNode node = recorded != null ? recorded : new RenderNode("Glass menu in-window backdrop");
        if (localBackdrop == null) localBackdrop = new GlassBackdrop("Glass menu panel", radius);
        node.setPosition(panel.left, panel.top, panel.right, panel.bottom);
        RecordingCanvas canvas = node.beginRecording();
        try {
            canvas.translate(-panel.left, -panel.top);
            recordingArea.set(panel);
            recordingArea.inset(-radius, -radius);
            localBackdrop.draw(canvas, target, siblings, recordingArea, backgroundColor);
        } finally {
            node.endRecording();
            siblings.clear();
        }
        recorded = node;
        renderVersion++;
    }

    private void collectBehind(View branch, Rect panelOnScreen, int depth) {
        if (depth >= 24 || !(branch.getParent() instanceof ViewGroup parent)) return;

        collectBehind(parent, panelOnScreen, depth + 1);
        for (int index = 0, count = parent.getChildCount(); index < count; index++) {
            View sibling = parent.getChildAt(index);
            if (sibling == branch) break;
            if (!sibling.isShown() || sibling.getAlpha() != 1f || sibling.getZ() > branch.getZ()) continue;

            sibling.getLocationOnScreen(sourceLocation);
            int left = sourceLocation[0];
            int top = sourceLocation[1];
            if (panelOnScreen.intersects(left, top, left + sibling.getWidth(), top + sibling.getHeight())) {
                siblings.add(sibling);
            }
        }
    }

    /** Draws the backdrop. True while a snapshot is still fading in, so the caller must draw another frame. */
    boolean draw(Canvas canvas) {
        RenderNode node = recorded;
        if (node == null || !node.hasDisplayList()) return false;

        if (inWindow && !snapshotOnly) {
            canvas.drawRenderNode(node);
            return false;
        }

        int save = canvas.save();
        int relativeX = offsetX - copiedArea.left;
        int relativeY = offsetY - copiedArea.top;
        canvas.clipRect(requestedPanel.left + relativeX, requestedPanel.top + relativeY,
                requestedPanel.right + relativeX, requestedPanel.bottom + relativeY);
        canvas.translate(offsetX, offsetY);
        canvas.scale((float) copiedArea.width() / node.getWidth(), (float) copiedArea.height() / node.getHeight());
        boolean fading = drawCrossfade(canvas, node);
        canvas.restoreToCount(save);
        return fading;
    }

    private boolean drawCrossfade(Canvas canvas, RenderNode node) {
        RenderNode previous = fadingOut;
        float progress = previous == null ? 1f : (SystemClock.uptimeMillis() - fadeStartedAt) / (float) fadeDurationMs;
        if (previous == null || progress >= 1f) {
            fadingOut = null;
            canvas.drawRenderNode(node);
            return false;
        }

        canvas.drawRenderNode(previous);
        int layer = canvas.saveLayerAlpha(0, 0, node.getWidth(), node.getHeight(), Math.round(progress * 255f));
        canvas.drawRenderNode(node);
        canvas.restoreToCount(layer);
        return true;
    }

    /** True while the snapshot includes the video that plays behind the panel, or within the blur's reach of it. */
    boolean hasLiveVideo() {
        return playerArea != null && isVideoNearPanel(playerArea, requestedPanel, radius * 2);
    }

    static boolean isVideoNearPanel(Rect video, Rect panel, int reach) {
        return !panel.isEmpty()
                && video.left < panel.right + reach && panel.left - reach < video.right
                && video.top < panel.bottom + reach && panel.top - reach < video.bottom;
    }

    /** The colors of that video, or null while there is none. */
    @Nullable
    GlassVideoTone.VideoSample videoSample() {
        return videoSample;
    }

    /**
     * True when the window copy behind a snack bar is black all over: the copy caught a window that had not drawn
     * yet, as one that is leaving fullscreen. A second copy would hold the snack bar's own glass.
     */
    boolean isBlankSnapshot() {
        return snapshotOnly && videoSample != null && GlassVideoTone.isBlank(videoSample);
    }

    int renderVersion() {
        return renderVersion;
    }

    void clear() {
        generation++;
        renderVersion++;
        pending = false;
        refreshRequested = false;
        videoMoving = false;
        requestedPanel.setEmpty();
        attemptedPanel.setEmpty();
        copiedArea.setEmpty();
        localPanel.setEmpty();
        localBackdrop = null;
        recorded = null;
        fadingOut = null;
        playerArea = null;
        videoSample = null;
    }

    /** The window's PixelCopy data and the player's SurfaceView data land together, in one frame. */
    private final class Snapshot {
        private final Bitmap bitmap;
        private final Rect sample;
        private final int requestGeneration;
        @Nullable private Bitmap video;
        @Nullable private Rect videoDestination;
        private boolean videoInWindow;
        private boolean videoFailed;
        @Nullable private Rect videoArea;
        private int windowResult = PixelCopy.ERROR_UNKNOWN;
        private int outstanding = 1;

        Snapshot(Bitmap bitmap, Rect sample, int requestGeneration) {
            this.bitmap = bitmap;
            this.sample = sample;
            this.requestGeneration = requestGeneration;
        }

        void expectVideo(Bitmap video, Rect destination) {
            this.video = video;
            videoDestination = destination;
            outstanding++;
        }

        void onWindowCopied(int result) {
            windowResult = result;
            complete();
        }

        void onVideoCopied(int result) {
            // The picture is optional: without it the window pixels alone are the backdrop.
            if (result != PixelCopy.SUCCESS && video != null) {
                video.recycle();
                video = null;
                videoDestination = null;
                videoFailed = true;
            }
            complete();
        }

        private void complete() {
            if (--outstanding > 0) return;

            finishCopy(windowResult, this);
        }
    }
}
