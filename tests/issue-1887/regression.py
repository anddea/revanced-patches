"""Run the production branches with a small host fixture. Requires JDK 21."""
import subprocess
import tempfile
from pathlib import Path

root = Path(__file__).resolve().parents[2]
patches = root / 'shared/common/src/main/java/app/morphe/extension/youtube/patches'
source = (patches / "misc/BackgroundPlaybackPatch.java").read_text()


def method(signature):
    start = source.index(signature)
    return source[start:source.index("\n    }", start) + 6]


code = method("public static boolean isBackgroundPlaybackAllowed(")
code += method("public static boolean isBackgroundShortsPlaybackAllowed(")
fixture = """
import java.util.*;
class Regression {
    static boolean disabled, open;
    static final class Toggle { boolean getValue() { return disabled; } }
    static final Toggle DISABLE_SHORTS_BACKGROUND_PLAYBACK = new Toggle();
    enum PlayerType {
        INLINE_MINIMAL, MAXIMIZED, NONE;
        static PlayerType current = NONE;
        static PlayerType getCurrent() { return current; }
    }
    static class ShortsPlayerState {
        static ShortsPlayerState getCurrent() { return new ShortsPlayerState(); }
        boolean isClosed() { return !open; }
    }
    static class RootView {
        static boolean isShortsActive() { return open && PlayerType.current != PlayerType.MAXIMIZED; }
    }
""" + code + """
    public static void main(String[] args) {
        assert isBackgroundPlaybackAllowed(false);
        open = true;
        assert isBackgroundShortsPlaybackAllowed(false);
        assert isBackgroundPlaybackAllowed(false) : "General hook vetoed enabled Shorts playback";
        PlayerType.current = PlayerType.INLINE_MINIMAL;
        assert !isBackgroundPlaybackAllowed(false);
        disabled = true;
        PlayerType.current = PlayerType.NONE;
        assert !isBackgroundShortsPlaybackAllowed(false) && !isBackgroundPlaybackAllowed(false);
        assert isBackgroundPlaybackAllowed(true);
        PlayerType.current = PlayerType.MAXIMIZED;
        assert isBackgroundPlaybackAllowed(false);
    }
}
"""
with tempfile.TemporaryDirectory() as directory:
    java = Path(directory) / 'Regression.java'
    java.write_text(fixture)
    subprocess.run(['java', '-ea', java], check=True)
