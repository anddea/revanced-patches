/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 §7(b) and §7(c) terms that apply to this code.
 */
package app.morphe.extension.music.settings.preference;

import app.morphe.extension.music.settings.MusicSettingsStrings;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.TypedValue;
import android.view.View;

import androidx.annotation.NonNull;

import java.util.Locale;

import app.morphe.extension.music.patches.CrossfadeManager;
import app.morphe.extension.music.patches.CrossfadeManager.FadeCurve;
import app.morphe.extension.music.settings.PlayerSettings;
import app.morphe.extension.shared.settings.SettingValues;
import app.reseam.runtime.Export;

/**
 * A preview of the selected crossfade curve and duration.
 */
public final class CrossfadeCurvePreview {

    private CrossfadeCurvePreview() {
    }

    /** The fade curves of the current crossfade settings, drawn in the row as RVX did. */
    @Export
    public static View create(Context context) {
        return new CurveView(context);
    }

    @SuppressLint("ViewConstructor")
    private static final class CurveView extends View {

        private static final float HEIGHT = 160f;

        private final Paint outPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint inPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path outPath = new Path();
        private final Path inPath = new Path();

        CurveView(Context context) {
            super(context);
            outPaint.setStyle(Paint.Style.STROKE);
            outPaint.setStrokeWidth(dp(2.5f));
            outPaint.setColor(0xFFFF6B6B);
            outPaint.setStrokeCap(Paint.Cap.ROUND);

            inPaint.setStyle(Paint.Style.STROKE);
            inPaint.setStrokeWidth(dp(2.5f));
            inPaint.setColor(0xFF4ECDC4);
            inPaint.setStrokeCap(Paint.Cap.ROUND);

            gridPaint.setStyle(Paint.Style.STROKE);
            gridPaint.setStrokeWidth(dp(0.5f));
            gridPaint.setColor(0x33FFFFFF);

            textPaint.setTextSize(dp(10f));
            textPaint.setColor(0x88FFFFFF);

            setBackgroundColor(0xFF14141E);
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            setMeasuredDimension(getDefaultSize(getSuggestedMinimumWidth(), widthMeasureSpec), Math.round(dp(HEIGHT)));
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            super.onDraw(canvas);

            float w = getWidth();
            float h = getHeight();
            float padL = dp(36);
            float padR = dp(12);
            float padT = dp(24);
            float padB = dp(24);
            float gW = w - padL - padR;
            float gH = h - padT - padB;

            for (int i = 0; i <= 4; i++) {
                float y = padT + (gH * i / 4f);
                canvas.drawLine(padL, y, w - padR, y, gridPaint);
            }

            textPaint.setTextAlign(Paint.Align.RIGHT);
            for (int i = 0; i <= 4; i++) {
                float val = 1.0f - i / 4f;
                float y = padT + (gH * i / 4f) + dp(3f);
                canvas.drawText(String.format(Locale.US, "%.0f%%", val * 100), padL - dp(4), y, textPaint);
            }

            FadeCurve curve = SettingValues.enumValue(PlayerSettings.crossfadeCurve, FadeCurve.class);
            final int durationMs = SettingValues.enumValue(PlayerSettings.crossfadeDuration, app.morphe.extension.music.patches.CrossfadeManager.CrossFadeDuration.class).milliseconds;

            textPaint.setTextAlign(Paint.Align.CENTER);
            int xSteps = 4;
            for (int i = 0; i <= xSteps; i++) {
                float x = padL + (gW * i / (float) xSteps);
                int ms = Math.round(durationMs * i / (float) xSteps);
                String label;
                if (ms >= 1000 && ms % 1000 == 0) {
                    label = (ms / 1000) + "s";
                } else {
                    label = ms + "ms";
                }
                canvas.drawText(label, x, h - dp(4), textPaint);
            }

            int steps = 100;
            outPath.reset();
            inPath.reset();

            for (int i = 0; i <= steps; i++) {
                float t = i / (float) steps;
                float x = padL + t * gW;
                float outVol = curve.out(t);
                float inVol = curve.in(t);
                float outY = padT + (1.0f - outVol) * gH;
                float inY = padT + (1.0f - inVol) * gH;

                if (i == 0) {
                    outPath.moveTo(x, outY);
                    inPath.moveTo(x, inY);
                } else {
                    outPath.lineTo(x, outY);
                    inPath.lineTo(x, inY);
                }
            }

            canvas.drawPath(outPath, outPaint);
            canvas.drawPath(inPath, inPaint);

            float legendY = dp(12);
            float legendX = padL + dp(4);

            outPaint.setStyle(Paint.Style.FILL);
            canvas.drawCircle(legendX, legendY, dp(4), outPaint);
            outPaint.setStyle(Paint.Style.STROKE);
            textPaint.setTextAlign(Paint.Align.LEFT);
            canvas.drawText(MusicSettingsStrings.INSTANCE.getRevancedMusicCrossfadeCurvePreviewOutgoing(), legendX + dp(8), legendY + dp(3.5f), textPaint);

            float inLegendX = legendX + dp(80);
            inPaint.setStyle(Paint.Style.FILL);
            canvas.drawCircle(inLegendX, legendY, dp(4), inPaint);
            inPaint.setStyle(Paint.Style.STROKE);
            canvas.drawText(MusicSettingsStrings.INSTANCE.getRevancedMusicCrossfadeCurvePreviewIncoming(), inLegendX + dp(8), legendY + dp(3.5f), textPaint);

            String curveName = switch (curve) {
                case EASE_OUT_CUBIC -> MusicSettingsStrings.INSTANCE.getRevancedMusicCrossfadeCurveEntryEaseOutCubic();
                case EASE_OUT_QUAD -> MusicSettingsStrings.INSTANCE.getRevancedMusicCrossfadeCurveEntryEaseOutQuad();
                case SMOOTHSTEP -> MusicSettingsStrings.INSTANCE.getRevancedMusicCrossfadeCurveEntrySmoothstep();
                default -> MusicSettingsStrings.INSTANCE.getRevancedMusicCrossfadeCurveEntryEqualPower();
            };
            textPaint.setTextAlign(Paint.Align.RIGHT);
            canvas.drawText(curveName, w - padR, legendY + dp(3.5f), textPaint);
        }

        private float dp(float dp) {
            return TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP, dp,
                    getContext().getResources().getDisplayMetrics());
        }
    }
}
