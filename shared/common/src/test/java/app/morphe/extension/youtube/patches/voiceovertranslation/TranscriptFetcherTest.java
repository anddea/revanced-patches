package app.morphe.extension.youtube.patches.voiceovertranslation;

import static org.junit.Assert.assertEquals;

import java.lang.reflect.Method;
import java.util.List;

import org.junit.Test;

public class TranscriptFetcherTest {
    @SuppressWarnings("unchecked")
    private static List<TranscriptSegment> parse(long gap, String first, String second) throws Exception {
        String json = """
                {"events":[
                  {"tStartMs":0,"dDurationMs":3000,"segs":[{"utf8":"%s"}]},
                  {"tStartMs":%d,"dDurationMs":2000,"segs":[{"utf8":"%s"}]}
                ]}
                """.formatted(first, 3000 + gap, second);
        Method parser = TranscriptFetcher.class.getDeclaredMethod("parseJson3", String.class, String.class);
        parser.setAccessible(true);
        return (List<TranscriptSegment>) parser.invoke(null, json, "en");
    }

    @Test public void shortAndLongBreaksLeaveBothCaptionBoundariesIntact() throws Exception {
        for (long gap : new long[] {1, 2, 750, 2500, 2501}) {
            List<TranscriptSegment> lines = parse(gap, "First.", "Next.");
            assertEquals(2, lines.size());
            assertEquals(3000, lines.get(0).endMs);
            assertEquals(3000 + gap, lines.get(1).startMs);
            assertEquals(5000 + gap, lines.get(1).endMs);
        }
    }

    @Test public void overlappingDisplayTimeNeverMovesTheNextStart() throws Exception {
        List<TranscriptSegment> lines = parse(-600, "First.", "Next.");
        assertEquals(2400, lines.get(0).endMs);
        assertEquals(2400, lines.get(1).startMs);
    }

    @Test public void aLongBreakSeparatesShortFragmentsToo() throws Exception {
        List<TranscriptSegment> lines = parse(2000, "First part", "second part.");
        assertEquals(2, lines.size());
        assertEquals(5000, lines.get(1).startMs);
    }

    @Test public void unpunctuatedSpeechKeepsItsPause() throws Exception {
        List<TranscriptSegment> lines = parse(850, "one", "two");
        assertEquals(2, lines.size());
        assertEquals(3850, lines.get(1).startMs);
    }
}
