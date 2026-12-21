"""Run the real SponsorBlock preview and vote builders without sending a vote."""
import os
import subprocess
from pathlib import Path

root = Path(__file__).resolve().parents[2]
out = root / "build/issue-1499"
out.mkdir(parents=True, exist_ok=True)
jdk = Path(os.environ["JAVA_HOME"]) / "bin"
src = next((root / "shared/common/src/main/java").rglob("sponsorblock/SponsorBlockUtils.java"))
ui = src.read_text()
controller = src.with_name("SegmentPlaybackController.java").read_text()


def method(body, name):
    start = body.index(name)
    return body[start:body.index("\n    }", start) + 6]


java = out / 'PreviewTest.java'
java.write_text('''
import java.util.*;
import java.util.function.Supplier;
class SegmentPlaybackController {
    static SponsorSegment[] segments;
    static SponsorSegment previewSegment;
    static SponsorSegment scheduledUpcomingSegment;
    static Object scheduledHideSegment;
    static class Range { boolean contains(long time) { return false; } }
    static Range undoAutoSkipRange;
    static SponsorSegment[] getSegments() { return segments; }
    static long getVideoLength() { return 50000; }
    static void setSegments(SponsorSegment[] s) { segments = s; }
''' + method(controller, "static void addUnsubmittedSegment(")
    + method(controller, "static void removeUnsubmittedSegments(")
    + method(controller, "private static boolean shouldAutoSkipAndUndoSkipNotActive(").replace("private static", "static")
    + '''
}
enum CategoryBehaviour { SKIP_AUTOMATICALLY }
enum SegmentCategory {
    UNSUBMITTED, SPONSOR, HIGHLIGHT;
    final CategoryBehaviour behaviour = CategoryBehaviour.SKIP_AUTOMATICALLY;
    String getTitleWithColorDot() { return name(); }
}
class SponsorSegment {
    final SegmentCategory category;
    final long start, end;
    SponsorSegment(SegmentCategory c, String id, long a, long b, boolean locked) {
        category=c; start=a; end=b;
    }
    boolean shouldAutoSkip() { return true; }
}
class Context {}
interface Click { void onClick(Object dialog, int index); }
class AlertDialog {
    static CharSequence[] labels;
    static Click click;
    static class Builder {
        Builder(Context c) {}
        Builder setItems(CharSequence[] items, Click listener) { labels=items; click=listener; return this; }
    }
}
class VideoInformation {
    static long position;
    static boolean accepted = true;
    static boolean seekTo(long time, long length) { position = time; return accepted; }
}
class Utils {
    static void verifyOnMainThread() {}
    static void showToastShort(String s) {}
}
class Logger { static void printException(Supplier<String> s,Exception e) { throw new AssertionError(e); } }
class YouTubeSettingsStrings {
    static final YouTubeSettingsStrings INSTANCE = new YouTubeSettingsStrings();
    String getRevancedSbVoteNoSegments(){return "";}
    String getRevancedSbNewSegmentMarkLocationsFirst(){return "";}
    String getRevancedSbNewSegmentStartIsBeforeEnd(){return "";}
    String revancedSbVoteSegmentTimeToFrom(String a, String b){return a + b;}
}
class StyleSpan { StyleSpan(int a){} }
class android { static class graphics { static class Typeface { static int BOLD; } } }
class Spannable { static int SPAN_EXCLUSIVE_EXCLUSIVE; }
class SpannableStringBuilder implements CharSequence {
    final StringBuilder b=new StringBuilder();
    void append(Object item){b.append(item);}
    public int length(){return b.length();}
    public char charAt(int i){return b.charAt(i);}
    public CharSequence subSequence(int a,int z){return b.subSequence(a,z);}
    void setSpan(StyleSpan style,int a,int z,int flags){}
}
class PreviewTest extends SegmentPlaybackController {
    static long newSponsorSegmentStartMillis=500, newSponsorSegmentEndMillis=1200;
    static void setAlertDialogThemeAndShow(AlertDialog.Builder b){}
    static String formatSegmentTime(long ms){return Long.toString(ms);}
    static SponsorSegment selected;
    static Click segmentVoteClickListener = (d,i) -> selected=segments[i];
    static void showVoteOptions(Object d,SponsorSegment s) { selected=s; }
''' + method(ui,"public static void onVotingClicked(") + method(ui,"public static void onPreviewClicked(") + '''
    public static void main(String[] args) {
        SponsorSegment other=new SponsorSegment(SegmentCategory.SPONSOR,"a",0,4000,false);
        segments=new SponsorSegment[]{other};
        onPreviewClicked();
        SponsorSegment draft=segments[1];
        onVotingClicked(new Context());
        System.out.printf("lead-in=%d overlap-skips=%s empty-label=%s%n", VideoInformation.position,
            shouldAutoSkipAndUndoSkipNotActive(other,400), Arrays.asList(AlertDialog.labels).contains(null));
        if(VideoInformation.position!=0 || shouldAutoSkipAndUndoSkipNotActive(other,400)
                || !shouldAutoSkipAndUndoSkipNotActive(draft,500)
                || AlertDialog.labels.length!=1 || AlertDialog.labels[0]==null) throw new AssertionError();
        segments=new SponsorSegment[]{draft,other};
        AlertDialog.click.onClick(null,0);
        if(selected!=other)throw new AssertionError();
        removeUnsubmittedSegments();
        if(!shouldAutoSkipAndUndoSkipNotActive(other,400))throw new AssertionError();
        VideoInformation.accepted=false;
        onPreviewClicked();
        if(segments.length!=1)throw new AssertionError();
        segments=new SponsorSegment[]{draft};
        AlertDialog.labels=null;
        onVotingClicked(new Context());
        if(AlertDialog.labels!=null)throw new AssertionError();
        System.out.println("OK preview, overlap, vote mapping, rejected seek and draft-only list");
    }
}
''')
subprocess.run([jdk / "javac", "--release", "17", "-d", out, java], check=True)
subprocess.run([jdk / "java", "-cp", out, "PreviewTest"], check=True)
