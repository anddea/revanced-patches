#!/usr/bin/env python3
"""Exercise the production codec hooks against deterministic settings boundaries."""
from pathlib import Path
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[2]
SOURCE = ROOT / 'shared/common/src/main/java/app/morphe/extension/youtube/patches/video/VP9CodecPatch.java'
FILES = {
    'app/reseam/runtime/Export.java': 'package app.reseam.runtime; public @interface Export {}',
    'app/morphe/extension/youtube/settings/VideoCodecSettings.java': '''
package app.morphe.extension.youtube.settings;
public class VideoCodecSettings {
    public static final Value<String> videoCodec = new Value<>("AUTO");
    public static final Value<Boolean> disableVp9Codec = new Value<>(false);
    public static class Value<T> {
        public T value;
        Value(T value) { this.value = value; }
        public T getValue() { return value; }
    }
}
''',
    'android/os/Build.java': 'package android.os; public class Build { public static class VERSION { public static int SDK_INT = 29; } public static class VERSION_CODES { public static final int Q = 29; } }',
    'android/media/MediaCodecInfo.java': """
package android.media;
public class MediaCodecInfo {
    public boolean isEncoder() { return Boolean.getBoolean("encoder"); }
    public boolean isHardwareAccelerated() { return Boolean.getBoolean("hardware"); }
    public String[] getSupportedTypes() { return new String[]{System.getProperty("mime", "video/av01")}; }
}
""",
    'android/media/MediaCodecList.java': """
package android.media;
public class MediaCodecList {
    public static final int REGULAR_CODECS = 0;
    public static int calls;
    public MediaCodecList(int kind) { calls++; if (Boolean.getBoolean("failure")) throw new IllegalStateException(); }
    public MediaCodecInfo[] getCodecInfos() { return Boolean.getBoolean("empty") ? new MediaCodecInfo[0] : new MediaCodecInfo[]{new MediaCodecInfo()}; }
}
""",
    'CodecTest.java': '''
import app.morphe.extension.youtube.patches.video.VP9CodecPatch;
import app.morphe.extension.youtube.settings.VideoCodecSettings;
public class CodecTest {
    static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        android.os.Build.VERSION.SDK_INT = Integer.getInteger("sdk", 29);
        boolean hardware = Boolean.getBoolean("expectedHardware");
        for (String selection : new String[]{"DEFAULT", "VP9", "AUTO"}) {
            if (!selection.equals("AUTO")) check(android.media.MediaCodecList.calls == 0, "Manual choices must not enumerate codecs");
            for (boolean disableVp9 : new boolean[]{false, true}) {
                VideoCodecSettings.videoCodec.value = selection;
                VideoCodecSettings.disableVp9Codec.value = disableVp9;
                boolean vp9 = selection.equals("VP9") || (selection.equals("AUTO") && !hardware);
                check(VP9CodecPatch.allowCodec("video/av01") == !vp9, "AV1 blocking");
                check(VP9CodecPatch.disableVP9Codec() == (vp9 || !disableVp9), "VP9 precedence");
                for (String mime : new String[]{"video/x-vnd.on2.vp9", "video/avc", "audio/mp4a-latm", "", null}) {
                    check(VP9CodecPatch.allowCodec(mime), "Preserve other codecs and AVC fallback");
                }
            }
        }
        check(android.media.MediaCodecList.calls == (android.os.Build.VERSION.SDK_INT < 29 ? 0 : 1), "Detection cached per process");
        VideoCodecSettings.videoCodec.value = "DEFAULT";
        check(VP9CodecPatch.allowCodec("video/av01"), "Saved Default bypasses automatic detection");
        System.out.println("PASS: " + System.getProperties().getProperty("scenario"));
    }
}
''',
}
with tempfile.TemporaryDirectory() as temp:
    work = Path(temp)
    sources = [str(SOURCE)]
    for name, text in FILES.items():
        target = work / name
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(text)
        sources.append(str(target))
    subprocess.run(['javac', '-d', str(work), *sources], check=True)
    scenarios = {
        'hardware AV1': ['hardware=true', 'expectedHardware=true'],
        'case insensitive AV1': ['hardware=true', 'mime=VIDEO/AV01', 'expectedHardware=true'],
        'software AV1': [],
        'no codecs': ['empty=true'],
        'encoder only': ['hardware=true', 'encoder=true'],
        'other hardware codec': ['hardware=true', 'mime=video/avc'],
        'Android 9': ['hardware=true', 'sdk=28'],
        'enumeration failure': ['failure=true'],
    }
    for name, properties in scenarios.items():
        subprocess.run(['java', '-Dscenario=' + name, *['-D' + p for p in properties], '-cp', str(work), 'CodecTest'], check=True)
