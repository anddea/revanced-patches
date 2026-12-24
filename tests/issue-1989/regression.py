"""Run the production branches with a small host fixture. Requires JDK 21."""
import subprocess
import tempfile
from pathlib import Path

root = Path(__file__).resolve().parents[2]
patches = root / 'shared/common/src/main/java/app/morphe/extension/youtube/patches'
source = (patches / "player/MiniplayerPatch.java").read_text()


def method(signature):
    start = source.index(signature)
    return source[start:source.index("\n    }", start) + 6]


code = method("public static Rect blockOffscreenMiniplayerHorizontalReposition(")
fixture = """
import java.util.*;
class Regression {
    static boolean MINIMAL_BAR_SELECTED, offScreenMiniplayerButtonPressed;
    static int miniplayerOffscreenState, horizontalPositionJump = 5;
    static class PlayerMiniplayerSettings {
        static BooleanSetting miniplayerDisableHorizontalReposition = new BooleanSetting();
        static class BooleanSetting { boolean getValue() { return true; } }
    }
    static class DisplayMetrics { int widthPixels = 1080, heightPixels = 2400; }
    static class Utils {
        static Utils getContext() { return new Utils(); }
        Utils getResources() { return this; }
        DisplayMetrics getDisplayMetrics() { return new DisplayMetrics(); }
    }
    static class Rect {
        int left, top, right, bottom;
        Rect(int x, int width) { left = x; right = x + width; }
        int width() { return right - left; }
    }
""" + code + """
    public static void main(String[] args) {
        for (int width : new int[]{320, 1079, 1080}) {
            for (int edge : new int[]{1080, -width}) {
                offScreenMiniplayerButtonPressed = false;
                Rect hidden = blockOffscreenMiniplayerHorizontalReposition(new Rect(0, width), new Rect(edge, width));
                assert hidden.left == edge;
                offScreenMiniplayerButtonPressed = true;
                Rect shown = blockOffscreenMiniplayerHorizontalReposition(new Rect(edge, width), hidden);
                assert shown.left >= 0 && shown.right <= 1080 : "Restored bounds " + shown.left + ".." + shown.right;
                assert shown.width() == width && miniplayerOffscreenState == 0;
            }
        }
        offScreenMiniplayerButtonPressed = false;
        miniplayerOffscreenState = 2;
        Rect moved = new Rect(100, 320);
        moved.top = 250;
        assert blockOffscreenMiniplayerHorizontalReposition(moved, new Rect(100, 320)).top == 250;
    }
}
"""
with tempfile.TemporaryDirectory() as directory:
    java = Path(directory) / 'Regression.java'
    java.write_text(fixture)
    subprocess.run(['java', '-ea', java], check=True)
