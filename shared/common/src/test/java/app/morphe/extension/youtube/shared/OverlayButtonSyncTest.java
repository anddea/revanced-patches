package app.morphe.extension.youtube.shared;

import static org.junit.Assert.*;

import android.content.res.Resources;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.DrawableWrapper;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.View;
import android.widget.ImageView;

import org.junit.Test;

public class OverlayButtonSyncTest {
    private static class Circle extends GradientDrawable {
        ColorStateList fill;
        int colorChanges;
        Circle(ColorStateList fill) { this.fill = fill; }
        @Override public ColorStateList getColor() { return fill; }
        @Override public void setColor(ColorStateList color) { fill = color; colorChanges++; }
        @Override public void setShape(int shape) { throw new AssertionError("Must retain circle geometry"); }
        @Override public Drawable mutate() { return this; }
    }

    private static class CircleLayer extends LayerDrawable {
        final Circle circle;
        CircleLayer(Circle circle) { super(new Drawable[]{circle}); this.circle = circle; }
        @Override public int getNumberOfLayers() { return 1; }
        @Override public int getId(int index) { return 0; }
        @Override public Drawable getDrawable(int index) { return circle; }
        @Override public Drawable mutate() { return this; }
    }

    private static class NativeInset extends DrawableWrapper {
        final Circle circle;
        NativeInset(Circle circle) { super(circle); this.circle = circle; }
        @Override public Drawable getDrawable() { return circle; }
    }

    private static class Button extends ImageView {
        int visibility = View.GONE;
        float alpha = 1f;
        Drawable background;
        int backgroundChanges;
        int left = 12, top = 12, right = 12, bottom = 12;

        Button() { super(null); }
        @Override public int getVisibility() { return visibility; }
        @Override public void setVisibility(int value) { visibility = value; }
        @Override public float getAlpha() { return alpha; }
        @Override public void setAlpha(float value) { alpha = value; }
        @Override public Drawable getBackground() { return background; }
        @Override public void setBackground(Drawable value) {
            background = value;
            backgroundChanges++;
            setPadding(0, 0, 0, 0); // Android may take padding from the replacement drawable.
        }
        @Override public int getPaddingLeft() { return left; }
        @Override public int getPaddingTop() { return top; }
        @Override public int getPaddingRight() { return right; }
        @Override public int getPaddingBottom() { return bottom; }
        @Override public void setPadding(int l, int t, int r, int b) {
            left = l; top = t; right = r; bottom = b;
        }
    }

    private static class Background extends Drawable {
        final int color;
        final ConstantState state = new ConstantState() {
            @Override public Drawable newDrawable() { return new Background(color); }
            @Override public Drawable newDrawable(Resources resources) { return newDrawable(); }
            @Override public int getChangingConfigurations() { return 0; }
        };
        Background(int color) { this.color = color; }
        @Override public ConstantState getConstantState() { return state; }
        @Override public Drawable mutate() { return this; }
        @Override public void draw(Canvas canvas) {}
        @Override public void setAlpha(int alpha) {}
        @Override public void setColorFilter(ColorFilter filter) {}
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    @Test
    public void followsEveryNativeFadeFrameIncludingRapidReversal() {
        OverlayButtonSync sync = new OverlayButtonSync();
        Button source = new Button(), button = new Button(), placeholder = new Button();
        source.visibility = View.VISIBLE;
        // Fade in, reverse before completion, then immediately show again.
        for (float alpha : new float[]{0f, .2f, .7f, .4f, .1f, .6f, 1f}) {
            source.alpha = alpha;
            sync.updateVisibility(button, placeholder, source, true);
            assertEquals(View.VISIBLE, button.visibility);
            assertEquals(alpha, button.alpha, 0f);
            assertEquals(View.GONE, placeholder.visibility);
        }
        source.visibility = View.INVISIBLE;
        sync.updateVisibility(button, placeholder, source, true);
        assertEquals(View.GONE, button.visibility);
        assertEquals(View.VISIBLE, placeholder.visibility);
        source.visibility = View.GONE;
        sync.updateVisibility(button, placeholder, source, true);
        assertEquals(View.GONE, button.visibility);
    }

    @Test
    public void disabledButtonReservesNoSpaceAndCanEnableWithoutAnotherVisibilityCallback() {
        OverlayButtonSync sync = new OverlayButtonSync();
        Button source = new Button(), button = new Button(), placeholder = new Button();
        source.visibility = View.VISIBLE;
        sync.updateVisibility(button, placeholder, source, false);
        assertEquals(View.GONE, button.visibility);
        assertEquals(View.GONE, placeholder.visibility);
        sync.updateVisibility(button, placeholder, source, true);
        assertEquals(View.VISIBLE, button.visibility);
        assertEquals(View.GONE, placeholder.visibility);
    }

    @Test
    public void visibilityUpdatesLeaveExistingBackgroundAndPaddingUntouched() {
        OverlayButtonSync sync = new OverlayButtonSync();
        Button source = new Button(), button = new Button();
        Drawable circle = new Background(0x66000000);
        button.background = circle;
        source.background = new Background(0x55000000);
        source.visibility = View.VISIBLE;
        sync.updateVisibility(button, null, source, true);
        source.alpha = .3f;
        sync.updateVisibility(button, null, source, true);
        source.visibility = View.GONE;
        sync.updateVisibility(button, null, source, true);
        assertSame(circle, button.background);
        assertEquals(0, button.backgroundChanges);
        assertEquals(12, button.left);
        assertEquals(12, button.top);
        assertEquals(12, button.right);
        assertEquals(12, button.bottom);
    }

    @Test
    public void matchesNativeFillAndOpacityWithoutCopyingItsWrapperOrReplacingOurCircle() {
        ColorStateList nativeColor = new ColorStateList(new int[][]{new int[0]}, new int[]{0x55000000});
        Circle nativeCircle = new Circle(nativeColor);
        Button source = new Button(), button = new Button();
        source.background = new NativeInset(nativeCircle);
        Circle ourCircle = new Circle(null);
        Drawable original = new CircleLayer(ourCircle);
        button.background = original;
        OverlayButtonSync sync = new OverlayButtonSync();
        sync.updateBackground(button, source);
        assertSame(nativeColor, ourCircle.fill);
        assertSame(original, button.background);
        assertEquals(0, button.backgroundChanges);
        assertEquals(12, button.top);
        assertEquals(12, button.bottom);
        sync.updateBackground(button, source);
        assertEquals(1, ourCircle.colorChanges);

        ColorStateList changed = new ColorStateList(new int[][]{new int[0]}, new int[]{0xcc000000});
        nativeCircle.fill = changed;
        sync.updateBackground(button, source);
        assertSame(changed, ourCircle.fill);
        assertEquals(2, ourCircle.colorChanges);
        assertEquals(0, nativeCircle.colorChanges);
    }

    @Test
    public void waitsForNativeFillAndPreservesHiddenBackgroundSetting() {
        OverlayButtonSync sync = new OverlayButtonSync();
        Button source = new Button(), button = new Button();
        Circle circle = new Circle(null);
        button.background = new CircleLayer(circle);
        sync.updateBackground(button, source);
        assertEquals(0, circle.colorChanges);
        source.background = new NativeInset(new Circle(
                new ColorStateList(new int[][]{new int[0]}, new int[]{0x55000000})));
        sync.updateBackground(button, source);
        assertEquals(1, circle.colorChanges);
        button.background = null;
        sync.updateBackground(button, source);
        assertNull(button.background);
    }
}
