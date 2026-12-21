"""Run the production branches with a small host fixture. Requires JDK 21."""
import subprocess
import tempfile
from pathlib import Path

root = Path(__file__).resolve().parents[2]
patches = root / 'shared/common/src/main/java/app/morphe/extension/youtube/patches'
source = (patches / "PostImageDownloadPatch.java").read_text()


def method(signature):
    start = source.index(signature)
    return source[start:source.index("\n    }", start) + 6]


code = method("private static void registerPost(") + method("public static void onRootLaidOut(")
if "waitingForPost" in source:
    start = source.index("private static final Map<ComponentHost, Boolean> waitingForPost")
    code += source[start:source.index(";", source.index("refreshPosted =", start)) + 1]
fixture = """
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
class Regression {
    static final boolean ENABLED = true;
    static final String NOT_IMAGE_POST = "other", AMBIGUOUS = "ambiguous";
    static Map<ComponentHost, PostCard> cards = new WeakHashMap<>();
    static Map<String, String> textPostKeys = new HashMap<>();
    static Map<String, List<PostImage>> postImages = new HashMap<>();
    static Queue<Runnable> ui = new ArrayDeque<>(), delayed = new ArrayDeque<>();
    static class Rect {}
    static class View {}
    static class PostImage {}
    static class ComponentHost extends View {
        String text = "caption";
        boolean attached = true;
        boolean isAttachedToWindow() { return attached; }
        void postOnAnimation(Runnable r) { ui.add(r); }
        void postDelayed(Runnable r, long ms) { delayed.add(r); }
    }
    static class FeedVideoCards {
        static boolean isInDialog(ComponentHost root) { return false; }
        static void scheduleRetry(ComponentHost root) { delayed.add(() -> onRootLaidOut(root)); }
    }
    static class PostCard {
        String key;
        void removeButton(ComponentHost root) {}
        boolean placeButton(ComponentHost root, View share, Rect bounds) { return true; }
    }
    static View findShareButton(ComponentHost root, View child, Rect bounds) { return root; }
    static String findPostKey(ComponentHost root) { return textPostKeys.get(root.text); }
    static String normalize(String text) { return text; }
    static boolean isPostText(String text) { return true; }
    static Map<String, PostImage> findImages(List<String> texts) { return Map.of("image", new PostImage()); }
    static class Logger {
        static void printDebug(java.util.function.Supplier<String> message) {}
        static void printException(java.util.function.Supplier<String> message, Exception e) { throw new AssertionError(e); }
    }
    static class Utils { static void runOnMainThread(Runnable r) { ui.add(r); } }
""" + code + """
    public static void main(String[] args) {
        ComponentHost root = new ComponentHost(), recycled = new ComponentHost(), detached = new ComponentHost();
        for (ComponentHost host : List.of(root, recycled, detached)) onRootLaidOut(host);
        while (!ui.isEmpty()) ui.remove().run();
        recycled.text = "different";
        detached.attached = false;
        registerPost(List.of("caption"), "post", true);
        while (!ui.isEmpty()) ui.remove().run();
        assert cards.containsKey(root) : "Image metadata arrived but the button still waits for a timer";
        assert cards.size() == 1;
        int count = delayed.size();
        for (int i = 0; i < count; i++) delayed.remove().run();
        assert delayed.isEmpty();
        root.text = "another";
        onRootLaidOut(root);
        assert cards.isEmpty();
    }
}
"""
with tempfile.TemporaryDirectory() as directory:
    java = Path(directory) / 'Regression.java'
    java.write_text(fixture)
    subprocess.run(['java', '-ea', java], check=True)
