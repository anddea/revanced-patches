#!/usr/bin/env python3
"""Exercise the production thumb hooks with deterministic drawing boundaries."""
from pathlib import Path
import os
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[2]
SOURCE = ROOT / 'shared/common/src/main/java/app/morphe/extension/youtube/patches/CustomSeekbarThumbPatch.java'


def method(source, signature):
    start = source.index(signature)
    opening = source.index('{', start)
    depth = 1
    end = opening + 1
    while depth:
        depth += (source[end] == '{') - (source[end] == '}')
        end += 1
    return source[start:end]


source = SOURCE.read_text()
hooks = '\n'.join(method(source, signature) for signature in (
    'public static void setSeekbarView(', 'public static void drawCircle('))
java = '''
import java.lang.ref.WeakReference;
import java.util.function.Supplier;
public class ThumbTest {
    static final int MIN_RADIUS_DP = 2;
    static WeakReference<View> seekbarViewRef = new WeakReference<>(null);
    static class View { boolean hidden; View(boolean h) { hidden = h; } }
    static class Paint {}
    static class Drawable {}
    static class Canvas { int circles; void drawCircle(float x,float y,float r,Paint p) { circles++; } }
    static class Flag { boolean value; boolean getValue() { return value; } }
    static class PlayerSeekbarSettings {
        static Flag customSeekbarThumb = new Flag(), enableCustomSeekbarColor = new Flag();
    }
    static class Dim { static int dp(int value) { return value; } }
    static class BufferedSeekbarPatch {
        static boolean isHiddenPortraitWatch(View view) { return view.hidden; }
    }
    static class Logger {
        static void printException(Supplier<String> message, Exception ex) { throw new AssertionError(ex); }
    }
    static boolean hasDrawable;
    static int customDraws, checks;
    static Drawable getThumbDrawable() { return hasDrawable ? new Drawable() : null; }
    static void drawThumb(Canvas c,Drawable d,float x,float y,float r) { customDraws++; }
''' + hooks + '''
    static void check(boolean ok) { checks++; if (!ok) throw new AssertionError("check " + checks); }
    public static void main(String[] args) {
        for (boolean color : new boolean[]{false,true})
        for (boolean custom : new boolean[]{false,true})
        for (boolean hidden : new boolean[]{false,true})
        for (boolean drawable : new boolean[]{false,true})
        for (float radius : new float[]{1f,2f,4f}) {
            PlayerSeekbarSettings.enableCustomSeekbarColor.value = color;
            PlayerSeekbarSettings.customSeekbarThumb.value = custom;
            seekbarViewRef = new WeakReference<>(null);
            View view = new View(hidden);
            setSeekbarView(view);
            check((seekbarViewRef.get() == view) == (color || custom));
            hasDrawable = drawable;
            customDraws = 0;
            Canvas canvas = new Canvas();
            drawCircle(canvas,0,0,radius,new Paint());
            boolean suppress = radius < 2 && color && hidden;
            boolean customDraw = radius >= 2 && custom && drawable;
            check(canvas.circles == (suppress || customDraw ? 0 : 1));
            check(customDraws == (customDraw ? 1 : 0));
        }
        // Missing/collected view must preserve native drawing.
        PlayerSeekbarSettings.enableCustomSeekbarColor.value = true;
        seekbarViewRef.clear();
        Canvas canvas = new Canvas();
        drawCircle(canvas,0,0,1,new Paint());
        check(canvas.circles == 1);
        System.out.println("Seekbar thumb: " + checks + " checks passed");
    }
}
'''
with tempfile.TemporaryDirectory(prefix='rvx-thumb-tests-') as directory:
    output = Path(directory)
    (output / 'ThumbTest.java').write_text(java)
    java_home = os.environ.get('JAVA_HOME')
    def tool(name):
        return str(Path(java_home) / 'bin' / name) if java_home else name
    subprocess.run([tool('javac'), '-d', str(output), str(output / 'ThumbTest.java')], check=True)
    subprocess.run([tool('java'), '-cp', str(output), 'ThumbTest'], check=True)
