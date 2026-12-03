/*
 * Copyright (C) 2026 lavinhoque33
 * Licensed under the GNU General Public License v3.0.
 * Written by lavinhoque33, 2026-11-30.
 * Modified by lavinhoque33, 2026-12-01.
 */

package app.morphe.extension.shared.patches.glassmenus;

import android.graphics.Color;

import androidx.annotation.ColorInt;
import androidx.annotation.Nullable;

/**
 * Turns the colors of the video behind a menu into a glass tint that stays dark (or light, in the light theme) and
 * keeps the menu text readable. Pure color math; it never touches a view or a bitmap.
 */
final class GlassVideoTone {
    /**
     * What a menu needs to know about the video behind it: its vivid color, how bright it is overall, and how
     * bright its brightest and darkest parts are. Text over a small bright band is as unreadable as over a
     * bright frame, so the extremes matter as much as the average.
     */
    record VideoSample(@ColorInt int color, float luma, float brightLuma, float darkLuma) {
        /** The luma the menu text has to stand out against: the bright side for dark glass, the dark side for light. */
        float readabilityLuma(boolean dark) {
            return dark ? brightLuma : darkLuma;
        }
    }

    /** Every pixel counts a little, and a vivid pixel counts up to this much more than a gray one. */
    private static final float VIVID_WEIGHT = 10f;
    private static final float DARK_MAX_SATURATION = 0.7f;
    private static final float DARK_SATURATION_GAIN = 1.2f;
    private static final float DARK_BASE_VALUE = 0.14f;
    private static final float DARK_VALUE_RANGE = 0.16f;
    private static final float LIGHT_MAX_SATURATION = 0.22f;
    private static final float LIGHT_SATURATION_GAIN = 0.3f;
    private static final float LIGHT_BASE_VALUE = 0.97f;
    private static final float LIGHT_VALUE_RANGE = 0.07f;
    /** The brightest backdrop a dark glass menu may sit on before its tint is made stronger, as luma 0 to 1. */
    private static final float DARK_MAX_BACKDROP_LUMA = 0.32f;
    /** The darkest backdrop a light glass menu may sit on before its tint is made stronger. */
    private static final float LIGHT_MIN_BACKDROP_LUMA = 0.78f;
    private static final float MAX_READABLE_OPACITY = 0.75f;
    /** Below this luma gap between the backdrop and the tint, more tint cannot change the contrast. */
    private static final float MIN_LUMA_SPAN = 0.02f;
    /** The share of the panel whose brightest (or darkest) part decides how readable the menu text stays. */
    private static final float EDGE_SHARE = 0.15f;
    private static final int LUMA_BINS = 32;
    /** Below this luma the brightest part of a snapshot is black: the copy caught a window that had not drawn yet. */
    private static final float BLANK_MAX_LUMA = 0.03f;
    /**
     * The opacity, in percent, of a snack bar that has no backdrop to frost. It must carry its text alone, over
     * whatever lies live behind it.
     */
    private static final int UNBACKED_OPACITY_PERCENT = 85;

    /** Collects pixels and keeps the vivid colors in the lead: a mostly gray frame with one red object is red. */
    static final class Sampler {
        private float red;
        private float green;
        private float blue;
        private float weight;
        private float lumaSum;
        private final int[] lumaBins = new int[LUMA_BINS];
        private int count;

        void add(@ColorInt int color) {
            float r = Color.red(color) / 255f;
            float g = Color.green(color) / 255f;
            float b = Color.blue(color) / 255f;
            float chroma = Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b));
            float pixelWeight = 1f + VIVID_WEIGHT * chroma;

            red += r * pixelWeight;
            green += g * pixelWeight;
            blue += b * pixelWeight;
            weight += pixelWeight;
            float luma = lumaOf(r, g, b);
            lumaSum += luma;
            lumaBins[Math.min(LUMA_BINS - 1, (int) (luma * LUMA_BINS))]++;
            count++;
        }

        @Nullable
        VideoSample result() {
            if (count == 0) return null;

            int color = Color.rgb(Math.round(red / weight * 255f), Math.round(green / weight * 255f),
                    Math.round(blue / weight * 255f));
            return new VideoSample(color, lumaSum / count, edgeLuma(lumaBins, count, EDGE_SHARE, true),
                    edgeLuma(lumaBins, count, EDGE_SHARE, false));
        }
    }

    /**
     * The luma that the brightest (or darkest) {@code share} of the counted pixels reaches, read from a histogram
     * of equal bins: the center of the bin where that share is used up.
     */
    static float edgeLuma(int[] bins, int count, float share, boolean brightest) {
        int wanted = Math.max(1, Math.round(count * share));
        int seen = 0;
        for (int step = 0; step < bins.length; step++) {
            int bin = brightest ? bins.length - 1 - step : step;
            seen += bins[bin];
            if (seen >= wanted) return (bin + 0.5f) / bins.length;
        }
        return 0.5f;
    }

    /** A dark, slightly saturated version of the video's color; in the light theme, a pale one. */
    @ColorInt
    static int tintColor(VideoSample sample, boolean dark) {
        float[] hsv = new float[3];
        Color.colorToHSV(sample.color(), hsv);

        if (dark) {
            hsv[1] = Math.min(DARK_MAX_SATURATION, hsv[1] * DARK_SATURATION_GAIN);
            hsv[2] = DARK_BASE_VALUE + DARK_VALUE_RANGE * sample.luma();
        } else {
            hsv[1] = Math.min(LIGHT_MAX_SATURATION, hsv[1] * LIGHT_SATURATION_GAIN);
            hsv[2] = LIGHT_BASE_VALUE - LIGHT_VALUE_RANGE * sample.luma();
        }
        return Color.HSVToColor(hsv);
    }

    /**
     * The tint opacity as a fraction of 1: the user's choice, raised only as far as a bright (or, in the light
     * theme, dark) video needs for the menu text to stay readable, and never above a translucent maximum.
     * {@code backdropLuma} is the luma the text must stand out against, see {@link VideoSample#readabilityLuma}.
     */
    static float readableOpacity(float opacity, float backdropLuma, @ColorInt int tint, boolean dark) {
        float tintLuma = lumaOf(Color.red(tint) / 255f, Color.green(tint) / 255f, Color.blue(tint) / 255f);
        float needed;
        if (dark) {
            float span = backdropLuma - tintLuma;
            needed = backdropLuma <= DARK_MAX_BACKDROP_LUMA || span < MIN_LUMA_SPAN
                    ? 0 : (backdropLuma - DARK_MAX_BACKDROP_LUMA) / span;
        } else {
            float span = tintLuma - backdropLuma;
            needed = backdropLuma >= LIGHT_MIN_BACKDROP_LUMA || span < MIN_LUMA_SPAN
                    ? 0 : (LIGHT_MIN_BACKDROP_LUMA - backdropLuma) / span;
        }
        return Math.max(opacity, Math.min(needed, MAX_READABLE_OPACITY));
    }

    /** True when the snapshot behind a panel is black all over: its copy caught a window that had not drawn yet. */
    static boolean isBlank(VideoSample sample) {
        return sample.brightLuma() < BLANK_MAX_LUMA;
    }

    /** The opacity of a snack bar with no snapshot to frost: its tint alone must carry the text over live content. */
    static int unbackedOpacity(int opacityPercent) {
        return Math.max(opacityPercent, UNBACKED_OPACITY_PERCENT);
    }

    /** One color composited over another, as an opaque color. */
    @ColorInt
    static int over(@ColorInt int top, @ColorInt int bottom) {
        int alpha = Color.alpha(top);
        if (alpha == 255) return top;
        if (alpha == 0) return bottom;

        return Color.rgb(mix(Color.red(top), Color.red(bottom), alpha),
                mix(Color.green(top), Color.green(bottom), alpha), mix(Color.blue(top), Color.blue(bottom), alpha));
    }

    /** A color part way between two opaque colors, {@code progress} 0 to 1. */
    @ColorInt
    static int blend(@ColorInt int from, @ColorInt int to, float progress) {
        int weight = Math.round(progress * 255f);
        return Color.rgb(mix(Color.red(to), Color.red(from), weight), mix(Color.green(to), Color.green(from), weight),
                mix(Color.blue(to), Color.blue(from), weight));
    }

    private static int mix(int top, int bottom, int topWeight) {
        return Math.round((top * topWeight + bottom * (255 - topWeight)) / 255f);
    }

    private static float lumaOf(float red, float green, float blue) {
        return 0.2126f * red + 0.7152f * green + 0.0722f * blue;
    }

    private GlassVideoTone() {
    }
}
