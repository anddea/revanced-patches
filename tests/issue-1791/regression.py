"""Run the production branches with a small host fixture. Requires JDK 21."""
import subprocess
import tempfile
from pathlib import Path

root = Path(__file__).resolve().parents[2]
patches = root / 'shared/common/src/main/java/app/morphe/extension/youtube/patches'
source = (patches / "video/VideoQualityPatch.java").read_text()


def method(signature):
    start = source.index(signature)
    return source[start:source.index("\n    }", start) + 6]


code = method("private static int getAvailableQualityResolution(")
fixture = """
import java.util.*;
class Regression {
    interface VideoQualityInterface { int patch_getResolution(); }
    static final int AUTOMATIC_VIDEO_QUALITY_VALUE = -2;
    static VideoQualityInterface[] currentQualities;
""" + code + """
    public static void main(String[] args) {
        assert getAvailableQualityResolution(1440) == 1440;
        currentQualities = new VideoQualityInterface[]{() -> -2, () -> 720, () -> 2160, () -> 1080};
        assert getAvailableQualityResolution(1440) == 1080 : "720p masked an available 1080p stream";
        assert getAvailableQualityResolution(720) == 720;
        assert getAvailableQualityResolution(480) == 480;
        currentQualities = new VideoQualityInterface[]{null, () -> -2, () -> 0, () -> 2160};
        assert getAvailableQualityResolution(1080) == 1080;
        assert getAvailableQualityResolution(-2) == -2;
    }
}
"""
with tempfile.TemporaryDirectory() as directory:
    java = Path(directory) / 'Regression.java'
    java.write_text(fixture)
    subprocess.run(['java', '-ea', java], check=True)
