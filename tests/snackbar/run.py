#!/usr/bin/env python3
"""Exercise the production layout hook with deterministic view geometry (JDK 21+)."""
from pathlib import Path
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[2]
source = (ROOT / 'shared/common/src/main/java/app/morphe/extension/youtube/patches/general/SnackBarPatch.java').read_text()
start = source.index('    public static void removeExtraBottomRoom(')
end = source.index('\n    private static final boolean HIDE_SNACK_BAR', start)
hook = source[start:end]
fixture = '''
public class SnackbarLayoutTest {
    static final int[] containerLocation = new int[2];
    static class Gravity { static final int VERTICAL_GRAVITY_MASK = 112, BOTTOM = 80; }
    static class GlassNavigationBar {
        static int added;
        static int getAddedRoomOnScreen() { return added; }
    }
    static class Logger {
        static void printException(java.util.function.Supplier<String> message, Exception ex) {
            throw new AssertionError(message.get(), ex);
        }
    }
    static class View {
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams();
        int top;
        Object getLayoutParams() { return params; }
        void offsetTopAndBottom(int offset) { top += offset; }
        int getHeight() { return 1000; }
    }
    static class FrameLayout extends View {
        static class LayoutParams { int gravity = Gravity.BOTTOM; }
        int padding, y, height;
        boolean clip = true;
        View bottom = new View(), upper = new View();
        FrameLayout(int padding, int roomBelow) {
            this.padding = padding; y = 100; height = 900 - roomBelow;
            upper.params.gravity = 48;
        }
        int getPaddingBottom() { return padding; }
        void getLocationInWindow(int[] location) { location[1] = y; }
        View getRootView() { return new View(); }
        int getHeight() { return height; }
        void setClipToPadding(boolean value) { clip = value; }
        int getChildCount() { return 2; }
        View getChildAt(int index) { return index == 0 ? bottom : upper; }
    }
    static void check(int padding, int roomBelow, int glassExtra, int expected) {
        GlassNavigationBar.added = glassExtra;
        FrameLayout container = new FrameLayout(padding, roomBelow);
        removeExtraBottomRoom(container);
        if (container.bottom.top != expected || container.upper.top != 0
                || container.padding != padding || container.clip != (expected <= 0)) {
            throw new AssertionError("Unexpected positioning: " + padding + ", " + roomBelow + ", " + glassExtra);
        }
        // FrameLayout lays children out again before the next hook: no accumulating drift.
        container.bottom.top = 0;
        removeExtraBottomRoom(container);
        if (container.bottom.top != expected) throw new AssertionError("Layout drift");
    }
    public static void main(String[] args) {
        check(24, 80, 0, 24); // Regular navbar or miniplayer: redundant system inset.
        check(24, 12, 0, 12); // Keep the part of the inset the container overlaps.
        check(24, 0, 0, 0); // Container reaches the window bottom.
        check(24, -10, 0, 0); // Never move down when extending below the window.
        check(0, 80, 0, 0);
        check(24, 80, 10, 14); // Glass navbar with extra height.
        check(24, 80, 40, -16);
        check(0, 80, 10, -10);
        check(24, 80, -8, 32); // Glass capsule shorter than the app's bar.
        System.out.println("PASS: 9 layout cases, including regular/glass navigation and repeated layouts");
    }
}
'''
fixture = fixture.replace('    static void check(', hook + '\n    static void check(', 1)
with tempfile.TemporaryDirectory(prefix='snackbar-test-') as work:
    path = Path(work) / 'SnackbarLayoutTest.java'
    path.write_text(fixture)
    subprocess.run(['javac', str(path)], check=True)
    subprocess.run(['java', '-cp', work, 'SnackbarLayoutTest'], check=True)
