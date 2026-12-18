package app.morphe.extension.youtube.patches.voiceovertranslation;

import java.util.*;
import java.util.concurrent.CountDownLatch;

class TranscriptSegment {
    long durationMs = -1;
    long startMs, endMs = 10000;
    String lang = "ru", text = "hello";
}

class TtsPrefetcher {
    static EdgeFetchQueue.Job active;
    static String activeText;
    static boolean rejected;
    static boolean unavailable(String id, String voice, String lang) {
        return rejected && id.equals("a") && voice.equals("edge") && lang.equals("ru");
    }

    static boolean fetching(String id, int index, long start, String voice, String lang, String text) {
        return new EdgeFetchQueue.Job(1,id,index,start,voice,lang, text).equals(active) && text.equals(activeText);
    }

    static long time;
    static int updates, clears, rescans;
    static String video;

    static void triggerRescan() {
        CountDownLatch entered = waiting;
        if (entered != null) entered.countDown();
        rescans++;
    }

    static volatile CountDownLatch waiting;
    static void updateTime(long t) {
        time = t;
    }

    static void updateVideo(String id, List<TranscriptSegment> s) {
        updates++;
        video = id;
    }

    static void clear() {
        rejected = false;
        clears++;
    }
}

class TranscriptFetcher {
    static boolean isSpokenLanguageDifferent(String a, String b) {
        return !a.equals(b);
    }
}

class TranscriptTranslator {
    static volatile CountDownLatch waiting;
    static void onSeek(long time) {
        CountDownLatch entered = waiting;
        if (entered != null) entered.countDown();
    }
    static boolean awaiting;
    static Runnable onCheck;
    static int aborted;

    static void requestAbort() {
        aborted++;
    }

    static boolean isAwaitingTranslationAt(int i, long time, String text) {
        if (onCheck != null) onCheck.run();
        return awaiting;
    }
}

class TtsCache {
    static boolean notCached(String v, int i, String vc, String l, String t) {
        return get(v, i, vc, l, t) == null;
    }

    static byte[] audio;
    static Runnable onRead;
    static String id = "a", voice = "edge", lang = "ru", text = "hello";
    static int index;

    static byte[] get(String v, int i, String vc, String l, String t) {
        if (onRead != null) onRead.run();
        if ("system".equals(vc)) throw new AssertionError("System speech requested Edge audio");
        return id.equals(v) && index == i && voice.equals(vc) && lang.equals(l) && text.equals(t)
                ? audio
                : null;
    }
}

/** Deterministic voice-discovery boundaries; these fixtures never contact Microsoft. */
class VoiceCatalog {
    static boolean available = true;

    static String resolve(String lang, String preferred) {
        if (lang == null) throw new AssertionError("Missing target language");
        return available ? "edge" : null;
    }
}

class EdgeTtsVoiceRepository {
    static Runnable callback;

    static void load(Object context, Runnable onUpdate) {
        if (context == null) throw new AssertionError("Missing catalog context");
        callback = onUpdate;
    }
}
