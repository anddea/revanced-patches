"""Run the production branches with a small host fixture. Requires JDK 21."""
import subprocess
import tempfile
from pathlib import Path

root = Path(__file__).resolve().parents[2]
patches = root / 'shared/common/src/main/java/app/morphe/extension/youtube/patches'
source = (patches / "utils/FeedVideoCards.java").read_text()


def method(signature):
    start = source.index(signature)
    return source[start:source.index("\n    }", start) + 6]


start = source.index("private static final Runnable updateRootsRunnable")
end = source.index("/**", start)
code = source[start:end]
fixture = """
import java.util.*;
class FeedVideoCards {
    static boolean rootsUpdateScheduled = true;
    static long finishedAnalyses, addedAnalyses = 1;
    static final String NOT_READY = "wait";
    static class ComponentHost {
        boolean isAttachedToWindow() { return true; }
        Object getParent() { return null; }
    }
    static Map<ComponentHost, Boolean> rootsToUpdate = new HashMap<>();
    static Map<ComponentHost, Integer> retries = new HashMap<>();
    static Map<ComponentHost, String> cardVideoIds = new HashMap<>();
    static Queue<Runnable> worker = new ArrayDeque<>(), ui = new ArrayDeque<>();
    static java.util.concurrent.Executor analysisExecutor = worker::add;
    static void runNextAnalysis() { finishedAnalyses++; }
    static String findVideoId(ComponentHost root) { return findVideoId(root, true); }
    static String findVideoId(ComponentHost root, boolean wait) {
        if (wait && finishedAnalyses < addedAnalyses) throw new AssertionError("Layout drained analysis queue");
        return "video";
    }
    static void scheduleRetry(ComponentHost root) { throw new AssertionError(); }
    static boolean isVideoShaped(ComponentHost root) { return true; }
    static boolean hasHorizontalList(ComponentHost root) { return false; }
    static class Utils { static void runOnMainThread(Runnable r) { ui.add(r); } }
    static class PostImageDownloadPatch { static void onRootLaidOut(ComponentHost root) {} }
    static class Logger {
        static void printException(java.util.function.Supplier<String> message, Exception e) { throw new AssertionError(e); }
    }

""" + code + """
    public static void main(String[] args) {
        rootsToUpdate.put(new ComponentHost(), true);
        updateRootsRunnable.run();
        assert rootsUpdateScheduled && cardVideoIds.isEmpty() && worker.size() == 1;
        rootsToUpdate.put(new ComponentHost(), true);
        worker.remove().run();
        addedAnalyses++;
        ui.remove().run();
        assert cardVideoIds.size() == 2 && !rootsUpdateScheduled;
        assert finishedAnalyses == 1 && ui.isEmpty() && worker.isEmpty();
    }
}
"""
with tempfile.TemporaryDirectory() as directory:
    java = Path(directory) / 'FeedVideoCards.java'
    java.write_text(fixture)
    subprocess.run(['java', '-ea', java], check=True)
