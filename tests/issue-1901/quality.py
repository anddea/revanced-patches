"""Run the active quality selector across an intent before newVideoStarted."""
import os
import subprocess
import tempfile
from pathlib import Path

root = Path(__file__).resolve().parents[2]
source = (root / 'shared/common/src/main/java/app/morphe/extension/youtube/patches/video/VideoQualityPatch.java').read_text()

def declaration(name):
    for line in source.splitlines():
        if ' static ' in line and ' ' + name + '(' in line:
            return source[source.index(line):source.index('\n    }', source.index(line))+6]
    raise ValueError(name)

methods = ['onVideoIntentLoaded', 'isQualitySelectedByUser', 'getAvailableQualityResolution',
           'getLastSelectedVideoQuality', 'setUserSelectedQuality']
body = """
import java.util.Map;
class Quality {
    static final int AUTOMATIC_VIDEO_QUALITY_VALUE = -2;
    static class VideoInformation {
        static String id="one";
        static String getVideoId(){return id;}
    }
    static class Logger {
        static void printException(java.util.function.Supplier<String> x, Exception e){throw new AssertionError(e);}
    }
    static String userSelectedQualityVideoId="", clearVideoBufferVideoId="";
    static int userSelectedQualityResolution;
    static VideoQualityInterface[] currentQualities;
    static int preferred=1080;
    static int getDefaultQualityResolution(){return preferred;}
    interface VideoQualityInterface {int patch_getResolution();}
""" + '\n'.join(declaration(name) for name in methods) + """
    static void expect(int want) {
        int actual=getLastSelectedVideoQuality();
        if(actual!=want)throw new AssertionError("expected "+want+" got "+actual);
    }
    public static void main(String[] args) {
        currentQualities=new VideoQualityInterface[]{()->-2,()->480,()->360};
        expect(480);
        onVideoIntentLoaded(Map.of(),"one");
        expect(480);
        onVideoIntentLoaded(Map.of(),"two");
        expect(1080);
        VideoInformation.id="two";
        currentQualities=new VideoQualityInterface[]{()->-2,()->2160,()->1080,()->720};
        expect(1080);
        setUserSelectedQuality(720);
        onVideoIntentLoaded(Map.of(),"two");
        expect(-1);
        onVideoIntentLoaded(Map.of(),"three");
        expect(1080);
        preferred=-2; expect(-1);
        System.out.println("OK same-video reload, feed transition, resolution cap, manual quality and Auto");
    }
}
"""
with tempfile.TemporaryDirectory() as tmp:
    java = Path(tmp) / 'Quality.java'
    java.write_text(body)
    subprocess.run([Path(os.environ['JAVA_HOME'])/'bin/java', java], check=True)
