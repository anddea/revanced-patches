/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 *
 * Modified by Morphe contributors.
 *
 * Licensed under the GNU General Public License v3.0.
 *
 * ------------------------------------------------------------------------
 * GPLv3 Section 7 – Additional Terms & Attribution Requirements
 * ------------------------------------------------------------------------
 *
 * This file contains substantial original work by the author(s) listed above.
 *
 * In accordance with Section 7 of the GNU General Public License v3.0,
 * the following additional terms apply to this file:
 *
 * 1. Source Credit Preservation (Section 7(b)): This specific copyright notice
 *    and the list of original authors above must be preserved in any copy
 *    or derivative work. You may add your own copyright notice below it,
 *    but you may not remove the original one.
 *
 * 2. Origin & Modification Marking (Section 7(c)): Modified versions must be
 *    clearly marked as such (e.g., by adding a "Modified by" line or a new
 *    copyright notice) and must not be misrepresented as the original work.
 *
 * 3. Version Control Attribution (Section 7(b)): Any ports or substantial
 *    modifications must retain historical authorship credit in version control
 *    systems (e.g., Git), listing original author(s) appropriately and
 *    modifiers as committers or co-authors.
 *
 * 4. User Interface Attribution (Section 7(b)): Any works containing or
 *    derived from this material must maintain a visible credit or
 *    acknowledgment to the original author(s) within the application's
 *    user interface (e.g., in an "About" or "Credits" section).
 */

package app.morphe.extension.youtube.settings.preference;


import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;
import app.morphe.extension.youtube.settings.SwipeControlsSettings;
import app.reseam.runtime.Export;
import app.morphe.extension.shared.settings.SettingValues;
import static app.morphe.extension.shared.utils.BaseThemeUtils.adjustColorBrightness;
import static app.morphe.extension.shared.utils.BaseThemeUtils.getAppBackgroundColor;
import static app.morphe.extension.shared.utils.BaseThemeUtils.getAppForegroundColor;
import static app.morphe.extension.shared.utils.BaseThemeUtils.isDarkModeEnabled;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;

import app.morphe.extension.shared.ui.Dim;
import app.morphe.extension.youtube.swipecontrols.SwipeControlsConfigurationProvider.SwipeZoneAction;

/**
 * Draws a live map of the vertical or horizontal swipe zones in the settings screen.
 *
 * <p>Vertical previews show the left and right actions;
 * horizontal previews show the top and bottom actions. The preview follows the corresponding area
 * slider, action assignments, and action colors.</p>
 */
public final class SwipeZonePreview {

    private SwipeZonePreview() {
    }

    /** The map of the vertical or the horizontal zones, as tall as RVX drew it. */
    @Export
    public static View create(Context context, boolean horizontal) {
        return new ZoneView(context, horizontal);
    }

    @SuppressLint("ViewConstructor")
    private static final class ZoneView extends View {

        private final boolean horizontal;
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint separatorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint namePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint percentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF screenRect = new RectF();
        private final RectF zoneRect = new RectF();
        private final Path clipPath = new Path();

        @ColorInt
        private final int screenBackgroundColor;
        @ColorInt
        private final int edgeBackgroundColor;
        @ColorInt
        private final int foregroundColor;
        @ColorInt
        private final int dimTextColor;

        private final String brightnessLabel = YouTubeSettingsStrings.INSTANCE.getRevancedSwipeZoneLabelBrightness();
        private final String volumeLabel = YouTubeSettingsStrings.INSTANCE.getRevancedSwipeZoneLabelVolume();
        private final String seekLabel = YouTubeSettingsStrings.INSTANCE.getRevancedSwipeZoneLabelSeek();
        private final String speedLabel = YouTubeSettingsStrings.INSTANCE.getRevancedSwipeZoneLabelSpeed();
        private final String offLabel = YouTubeSettingsStrings.INSTANCE.getRevancedPlaybackInFeedsEntryOff();
        private final String defaultLabel = YouTubeSettingsStrings.INSTANCE.getRevancedAppRefreshRateDefault();

        ZoneView(Context context, boolean horizontal) {
            super(context);
            this.horizontal = horizontal;

            screenBackgroundColor = getAppBackgroundColor();
            edgeBackgroundColor = adjustColorBrightness(
                    screenBackgroundColor,
                    isDarkModeEnabled() ? 0.90f : 0.97f
            );
            foregroundColor = getAppForegroundColor();
            dimTextColor = withAlpha(foregroundColor, 0x66);

            fillPaint.setStyle(Paint.Style.FILL);

            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(Dim.dp(1));
            borderPaint.setColor(withAlpha(foregroundColor, 0x55));

            separatorPaint.setStyle(Paint.Style.STROKE);
            separatorPaint.setStrokeWidth(Dim.dp(1));
            separatorPaint.setColor(withAlpha(foregroundColor, 0x33));

            namePaint.setTextAlign(Paint.Align.CENTER);
            namePaint.setTextSize(Dim.dp(11));

            percentPaint.setTextAlign(Paint.Align.CENTER);
            percentPaint.setTextSize(Dim.dp(10));
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            setMeasuredDimension(getDefaultSize(getSuggestedMinimumWidth(), widthMeasureSpec), Dim.dp(132));
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            super.onDraw(canvas);

            final float padH = Dim.dp4;
            final float padV = Dim.dp6;
            final float right = getWidth() - padH;
            final float bottom = getHeight() - padV;
            if (right <= padH || bottom <= padV) return;

            screenRect.set(padH, padV, right, bottom);
            final float radius = Dim.dp(5);

            clipPath.reset();
            clipPath.addRoundRect(screenRect, radius, radius, Path.Direction.CW);

            canvas.save();
            canvas.clipPath(clipPath);
            fillPaint.setColor(screenBackgroundColor);
            canvas.drawRect(screenRect, fillPaint);

            if (horizontal) {
                drawHorizontalZones(canvas);
            } else {
                drawVerticalZones(canvas);
            }

            canvas.restore();
            canvas.drawRoundRect(screenRect, radius, radius, borderPaint);
        }

        private void drawVerticalZones(Canvas canvas) {
            final float left = screenRect.left;
            final float top = screenRect.top;
            final float right = screenRect.right;
            final float bottom = screenRect.bottom;
            final float width = right - left;
            final float edgeWidth = Math.min(Dim.dp(12), width * 0.08f);
            final float effectiveLeft = left + edgeWidth;
            final float effectiveRight = right - edgeWidth;
            final float effectiveWidth = Math.max(0, effectiveRight - effectiveLeft);
            final int zonePercent = clamp(SettingValues.intValue(SwipeControlsSettings.swipeVerticalZone));
            final float zoneWidth = effectiveWidth * zonePercent / 100f;
            final float defaultWidth = Math.max(0, effectiveWidth - 2f * zoneWidth);

            fillPaint.setColor(edgeBackgroundColor);
            canvas.drawRect(left, top, effectiveLeft, bottom, fillPaint);
            canvas.drawRect(effectiveRight, top, right, bottom, fillPaint);

            final SwipeZoneAction leftAction = SettingValues.enumValue(SwipeControlsSettings.swipeLeftZone, SwipeZoneAction.class);
            final SwipeZoneAction rightAction = SettingValues.enumValue(SwipeControlsSettings.swipeRightZone, SwipeZoneAction.class);

            zoneRect.set(effectiveLeft, top, effectiveLeft + zoneWidth, bottom);
            drawZone(canvas, zoneRect, leftAction);

            zoneRect.set(effectiveRight - zoneWidth, top, effectiveRight, bottom);
            drawZone(canvas, zoneRect, rightAction);

            canvas.drawLine(effectiveLeft, top, effectiveLeft, bottom, separatorPaint);
            canvas.drawLine(effectiveLeft + zoneWidth, top,
                    effectiveLeft + zoneWidth, bottom, separatorPaint);
            canvas.drawLine(effectiveRight - zoneWidth, top,
                    effectiveRight - zoneWidth, bottom, separatorPaint);
            canvas.drawLine(effectiveRight, top, effectiveRight, bottom, separatorPaint);

            if (zoneWidth >= Dim.dp(30)) {
                zoneRect.set(effectiveLeft, top, effectiveLeft + zoneWidth, bottom);
                drawZoneLabel(canvas, zoneRect, labelFor(leftAction), zonePercent,
                        leftAction != SwipeZoneAction.OFF);
                zoneRect.set(effectiveRight - zoneWidth, top, effectiveRight, bottom);
                drawZoneLabel(canvas, zoneRect, labelFor(rightAction), zonePercent,
                        rightAction != SwipeZoneAction.OFF);
            }

            if (defaultWidth >= Dim.dp(48)) {
                zoneRect.set(effectiveLeft + zoneWidth, top,
                        effectiveLeft + zoneWidth + defaultWidth, bottom);
                drawZoneLabel(canvas, zoneRect, defaultLabel, 100 - (2 * zonePercent), true);
            }
        }

        private void drawHorizontalZones(Canvas canvas) {
            final float left = screenRect.left;
            final float top = screenRect.top;
            final float right = screenRect.right;
            final float bottom = screenRect.bottom;
            final float height = bottom - top;
            final float sideWidth = Math.min(Dim.dp(18), (right - left) * 0.10f);
            final float effectiveLeft = left + sideWidth;
            final float effectiveRight = right - sideWidth;
            final int zonePercent = clamp(SettingValues.intValue(SwipeControlsSettings.swipeHorizontalZone));
            final float zoneHeight = height * zonePercent / 100f;
            final float defaultHeight = Math.max(0, height - 2f * zoneHeight);

            fillPaint.setColor(edgeBackgroundColor);
            canvas.drawRect(left, top, effectiveLeft, bottom, fillPaint);
            canvas.drawRect(effectiveRight, top, right, bottom, fillPaint);

            final SwipeZoneAction topAction = SettingValues.enumValue(SwipeControlsSettings.swipeTopZone, SwipeZoneAction.class);
            final SwipeZoneAction bottomAction = SettingValues.enumValue(SwipeControlsSettings.swipeBottomZone, SwipeZoneAction.class);

            zoneRect.set(effectiveLeft, top, effectiveRight, top + zoneHeight);
            drawZone(canvas, zoneRect, topAction);

            zoneRect.set(effectiveLeft, bottom - zoneHeight, effectiveRight, bottom);
            drawZone(canvas, zoneRect, bottomAction);

            canvas.drawLine(effectiveLeft, top, effectiveLeft, bottom, separatorPaint);
            canvas.drawLine(effectiveRight, top, effectiveRight, bottom, separatorPaint);
            canvas.drawLine(effectiveLeft, top + zoneHeight,
                    effectiveRight, top + zoneHeight, separatorPaint);
            canvas.drawLine(effectiveLeft, bottom - zoneHeight,
                    effectiveRight, bottom - zoneHeight, separatorPaint);

            if (zoneHeight >= Dim.dp(20) && effectiveRight - effectiveLeft >= Dim.dp(50)) {
                zoneRect.set(effectiveLeft, top, effectiveRight, top + zoneHeight);
                drawZoneLabel(canvas, zoneRect, labelFor(topAction), zonePercent,
                        topAction != SwipeZoneAction.OFF);
                zoneRect.set(effectiveLeft, bottom - zoneHeight, effectiveRight, bottom);
                drawZoneLabel(canvas, zoneRect, labelFor(bottomAction), zonePercent,
                        bottomAction != SwipeZoneAction.OFF);
            }

            if (defaultHeight >= Dim.dp(28) && effectiveRight - effectiveLeft >= Dim.dp(50)) {
                zoneRect.set(effectiveLeft, top + zoneHeight, effectiveRight, bottom - zoneHeight);
                drawZoneLabel(canvas, zoneRect, defaultLabel, 100 - (2 * zonePercent), true);
            }
        }

        private void drawZone(Canvas canvas, RectF rect, SwipeZoneAction action) {
            final boolean enabled = action != SwipeZoneAction.OFF;
            fillPaint.setColor(enabled
                    ? withAlpha(colorFor(action), 0x72)
                    : withAlpha(foregroundColor, 0x18));
            canvas.drawRect(rect, fillPaint);
        }

        private String labelFor(SwipeZoneAction action) {
            return switch (action) {
                case BRIGHTNESS -> brightnessLabel;
                case VOLUME -> volumeLabel;
                case SPEED -> speedLabel;
                case SEEK -> seekLabel;
                default -> offLabel;
            };
        }

        @ColorInt
        private int colorFor(SwipeZoneAction action) {
            return switch (action) {
                case BRIGHTNESS -> previewColor(
                        SwipeControlsSettings.swipeOverlayBrightnessColor.getValue(),
                        SwipeControlsSettings.swipeOverlayBrightnessColor.getDefault());
                case VOLUME -> previewColor(
                        SwipeControlsSettings.swipeOverlayVolumeColor.getValue(),
                        SwipeControlsSettings.swipeOverlayVolumeColor.getDefault());
                case SPEED -> previewColor(
                        SwipeControlsSettings.swipeOverlaySpeedColor.getValue(),
                        SwipeControlsSettings.swipeOverlaySpeedColor.getDefault());
                case SEEK -> previewColor(
                        SwipeControlsSettings.swipeOverlaySeekColor.getValue(),
                        SwipeControlsSettings.swipeOverlaySeekColor.getDefault());
                default -> foregroundColor;
            };
        }

        private void drawZoneLabel(Canvas canvas, RectF rect, String label,
                                   int percent, boolean enabled) {
            final int textColor = enabled ? foregroundColor : dimTextColor;
            namePaint.setColor(textColor);
            percentPaint.setColor(textColor);
            final float centerX = rect.centerX();

            if (rect.height() >= Dim.dp(38)) {
                final float centerY = rect.centerY();
                canvas.drawText(label, centerX,
                        centerY - Dim.dp(3), namePaint);
                canvas.drawText(percent + "%", centerX,
                        centerY + Dim.dp(11), percentPaint);
            } else {
                final Paint.FontMetrics metrics = namePaint.getFontMetrics();
                final float baseline = rect.centerY() - (metrics.ascent + metrics.descent) / 2f;
                canvas.drawText(label, centerX, baseline, namePaint);
            }
        }

        @ColorInt
        private int previewColor(int value, int defaultValue) {
            final int opaque = value | 0xFF000000;
            return opaque == (defaultValue | 0xFF000000) ? foregroundColor : opaque;
        }

        private static int clamp(int value) {
            return Math.max(0, Math.min(50, value));
        }

        private static int withAlpha(@ColorInt int color, int alpha) {
            return (color & 0x00FFFFFF) | (alpha << 24);
        }
    }
}
