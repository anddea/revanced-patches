/*
 * Copyright 2026 Morphe.
 * Copyright (C) 2026 lavinhoque33
 * https://github.com/MorpheApp/morphe-patches/pull/5107
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 * Licensed under the GNU General Public License v3.0.
 * Modified by lavinhoque33, 2026-11-24.
 * Modified by lavinhoque33, 2026-11-30.
 * Modified by lavinhoque33, 2026-12-01.
 * Modified by lavinhoque33, 2026-12-05.
 */

package app.morphe.extension.shared.patches.glassmenus;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.SystemClock;

import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;

import app.morphe.extension.shared.ui.Dim;

@RequiresApi(Build.VERSION_CODES.S)
final class GlassPanelDrawable extends Drawable implements Drawable.Callback {
    @Nullable private final Drawable stock;
    @Nullable private BlurRegion backdrop;
    /** The compositor's live blur within the panel; when set, it is drawn instead of the snapshot. */
    @Nullable private Drawable liveBlur;
    private int liveBlurRadius;
    private boolean liveShapeStale;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path shape = new Path();
    private final Path border = new Path();
    private final Rect panel = new Rect();
    private final RectF pathBounds = new RectF();
    private final float[] corners = new float[8];
    private final int baseColor;
    private final boolean dark;
    private final int rimAlpha;
    private float radius;
    private GlassVideoRate rate = GlassVideoRate.SMOOTH;
    private boolean roundBottom;
    private int renderVersion;
    private int opacity;
    private int alpha = 255;
    @Nullable private GlassVideoTone.VideoSample tintedBy;
    private boolean tintStarted;
    private int shownColor;
    private float shownOpacity;
    private int fromColor;
    private float fromOpacity;
    private int targetColor;
    private float targetOpacity;
    private long transitionStartedAt;

    GlassPanelDrawable(@Nullable Drawable stock, int background, boolean dark) {
        this.stock = stock;
        this.dark = dark;

        float white = dark ? 0.08f : 0.6f;
        baseColor = Color.rgb(raised(Color.red(background), white), raised(Color.green(background), white),
                raised(Color.blue(background), white));
        shownColor = fromColor = targetColor = baseColor;
        rim.setColor(dark ? Color.WHITE : Color.BLACK);
        rimAlpha = dark ? 0x30 : 0x18;
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeWidth(Dim.dp1);
    }

    private static int raised(int channel, float white) {
        return Math.round(channel + (255 - channel) * white);
    }

    /** What colors the glass fill. */
    enum Tint {
        /** The plain glass color. */
        PLAIN,
        /** The colors of the video behind the panel, raised only as far as the text needs to stay readable. */
        VIDEO,
        /** The plain glass color, raised only as far as the text needs over whatever lies behind the panel. */
        READABLE
    }

    /**
     * Hands over the compositor's blur drawable, or takes it away with null. While it is set, it blurs behind the
     * panel in real time, and the tint no longer glides, since nothing in the backdrop changes in steps.
     *
     * @param blurRadius the blur radius in pixels
     */
    void setLiveBlur(@Nullable Drawable blur, int blurRadius) {
        if (liveBlur == blur && liveBlurRadius == blurRadius) return;

        liveBlur = blur;
        liveBlurRadius = blurRadius;
        liveShapeStale = true;
        invalidateSelf();
    }

    /**
     * @param tint when the backdrop was sampled, what the fill takes from it: the plain glass color or the video's
     *             colors, either raised only as far as the text needs to stay readable.
     * @param rate how long the fill takes to glide to a new tint of the backdrop.
     * @return true when the panel's outline changed
     */
    boolean configure(Rect bounds, float radius, boolean roundBottom, int opacity, @Nullable BlurRegion backdrop,
                      Tint tint, GlassVideoRate rate) {
        this.rate = rate;
        boolean geometryChanged = !panel.equals(bounds) || this.radius != radius || this.roundBottom != roundBottom;
        if (geometryChanged) {
            panel.set(bounds);
            this.radius = radius;
            this.roundBottom = roundBottom;
            updatePaths();
        }
        if (liveBlur != null && (geometryChanged || liveShapeStale)) updateLiveShape();

        GlassVideoTone.VideoSample sample = tint != Tint.PLAIN && backdrop != null ? backdrop.videoSample() : null;
        boolean tintChanged = retint(opacity, sample, tint);
        int nextVersion = backdrop == null ? 0 : backdrop.renderVersion();
        boolean outlineChanged = geometryChanged || this.opacity != opacity;
        if (outlineChanged || tintChanged || this.backdrop != backdrop || renderVersion != nextVersion) {
            this.opacity = opacity;
            this.backdrop = backdrop;
            renderVersion = nextVersion;
            updateAlpha();
        }
        return outlineChanged;
    }

    private void updateLiveShape() {
        liveShapeStale = false;
        LiveBlur.setBlurRadius(liveBlur, liveBlurRadius);
        LiveBlur.setCornerRadii(liveBlur, radius, roundBottom ? radius : 0);
    }

    /** Aims the fill at the backdrop's tint, or back at the plain glass tint. True when the aim changed. */
    private boolean retint(int opacity, @Nullable GlassVideoTone.VideoSample sample, Tint tint) {
        if (tintStarted && this.opacity == opacity && tintedBy == sample) return false;

        int color = baseColor;
        float aimedOpacity = opacity / 100f;
        if (sample != null) {
            if (tint == Tint.VIDEO) color = GlassVideoTone.tintColor(sample, dark);
            aimedOpacity = GlassVideoTone.readableOpacity(aimedOpacity, sample.readabilityLuma(dark), color, dark);
        }

        // The very first fill is the plain glass; only a change that involves a video glides.
        if (!tintStarted) shownOpacity = opacity / 100f;
        boolean glide = glidesToTint(tintStarted, sample != null, tintedBy != null, liveBlur != null);
        tintStarted = true;
        tintedBy = sample;
        if (color == targetColor && aimedOpacity == targetOpacity) return false;

        fromColor = shownColor;
        fromOpacity = shownOpacity;
        targetColor = color;
        targetOpacity = aimedOpacity;
        transitionStartedAt = SystemClock.uptimeMillis();
        if (!glide) {
            shownColor = color;
            shownOpacity = aimedOpacity;
        }
        return true;
    }

    /**
     * True when the fill glides from one tint to the next. The first fill is the plain glass; only a change that
     * involves a video glides, and never over the compositor's live blur: that blur follows the video frame by
     * frame, so a fill that drifts toward a snapshot a moment later would read as a flicker.
     */
    static boolean glidesToTint(boolean tintStarted, boolean hasSample, boolean hadSample, boolean liveBlur) {
        return tintStarted && (hasSample || hadSample) && !liveBlur;
    }

    /** Moves the fill along its glide to the aimed tint. True while it has not arrived. */
    private boolean advanceTint() {
        if (shownColor == targetColor && shownOpacity == targetOpacity) return false;

        float progress = (SystemClock.uptimeMillis() - transitionStartedAt) / (float) rate.tintGlideMs;
        if (progress >= 1f) {
            shownColor = targetColor;
            shownOpacity = targetOpacity;
        } else {
            float eased = rate.easeTint(progress);
            shownColor = GlassVideoTone.blend(fromColor, targetColor, eased);
            shownOpacity = fromOpacity + (targetOpacity - fromOpacity) * eased;
        }
        applyFill();
        return shownColor != targetColor || shownOpacity != targetOpacity;
    }

    private void updatePaths() {
        pathBounds.set(panel);
        shape.reset();
        setCorners(radius);
        shape.addRoundRect(pathBounds, corners, Path.Direction.CW);

        float halfStroke = rim.getStrokeWidth() / 2f;
        pathBounds.inset(halfStroke, halfStroke);
        border.reset();
        if (!pathBounds.isEmpty()) {
            setCorners(Math.max(0, radius - halfStroke));
            border.addRoundRect(pathBounds, corners, Path.Direction.CW);
        }
    }

    private void setCorners(float radius) {
        corners[0] = corners[1] = corners[2] = corners[3] = radius;
        corners[4] = corners[5] = corners[6] = corners[7] = roundBottom ? radius : 0;
    }

    @Override
    public void draw(Canvas canvas) {
        if (panel.isEmpty() || !canvas.isHardwareAccelerated()) {
            if (stock != null) stock.draw(canvas);
            return;
        }
        boolean animating = advanceTint();
        if (stock != null && !getBounds().equals(panel)) {
            // The stock panel only shows around the glass: none of it may show in the corners of the panel.
            int save = canvas.save();
            canvas.clipOutRect(panel);
            stock.draw(canvas);
            canvas.restoreToCount(save);
        }
        if (liveBlur != null) {
            drawLiveBlur(canvas);
        } else if (backdrop != null) {
            int save = canvas.save();
            canvas.clipPath(shape);
            animating |= backdrop.draw(canvas);
            canvas.restoreToCount(save);
        }
        canvas.drawPath(shape, fill);
        canvas.drawPath(border, rim);
        if (animating) invalidateSelf();
    }

    private void drawLiveBlur(Canvas canvas) {
        Drawable blur = liveBlur;
        if (blur == null) return;

        // The blur belongs to the panel and not to the view around it, which can be as large as the window.
        if (!blur.getBounds().equals(panel)) blur.setBounds(panel);
        blur.draw(canvas);
    }

    @Override
    public void getOutline(Outline outline) {
        if (panel.isEmpty()) {
            if (stock != null) stock.getOutline(outline);
            return;
        }
        if (radius == 0 || roundBottom) {
            outline.setRoundRect(panel, radius);
        } else {
            outline.setPath(shape);
        }
        outline.setAlpha(fill.getAlpha() / 255f);
    }

    @Override
    protected void onBoundsChange(Rect bounds) {
        if (stock != null) stock.setBounds(bounds);
    }

    @Override
    public boolean getPadding(Rect padding) {
        return stock != null && stock.getPadding(padding);
    }

    @Override
    public int getMinimumWidth() {
        return stock == null ? 0 : stock.getMinimumWidth();
    }

    @Override
    public int getMinimumHeight() {
        return stock == null ? 0 : stock.getMinimumHeight();
    }

    @Override
    public boolean isStateful() {
        return stock != null && stock.isStateful();
    }

    @Override
    protected boolean onStateChange(int[] state) {
        return stock != null && stock.setState(state);
    }

    @Override
    public void setAlpha(int alpha) {
        if (this.alpha == alpha) return;

        this.alpha = alpha;
        updateAlpha();
    }

    @Override
    public int getAlpha() {
        return alpha;
    }

    private void updateAlpha() {
        applyFill();
        rim.setAlpha(alpha * rimAlpha / 255);
        invalidateSelf();
    }

    private void applyFill() {
        fill.setColor(shownColor);
        fill.setAlpha(Math.round(alpha * shownOpacity));
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter filter) {
        fill.setColorFilter(filter);
        rim.setColorFilter(filter);
        invalidateSelf();
    }

    @Override
    @Deprecated
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }

    @Override
    public void invalidateDrawable(Drawable who) {
        invalidateSelf();
    }

    @Override
    public void scheduleDrawable(Drawable who, Runnable what, long when) {
        scheduleSelf(what, when);
    }

    @Override
    public void unscheduleDrawable(Drawable who, Runnable what) {
        unscheduleSelf(what);
    }
}
