package app.morphe.extension.youtube.patches.voiceovertranslation;

import app.morphe.extension.youtube.shared.VideoInformation;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

public class GoogleWindowTest {
    // Bound transcript access as well as wall time. A stalled lookup
    // must fail the test even when its worker ignores interruption.
    private static List<TranscriptSegment> transcript(TranscriptSegment... lines) {
        return new java.util.AbstractList<>() {
            private int reads;

            @Override public int size() { return lines.length; }

            @Override public TranscriptSegment get(int index) {
                // A bounded Edge wait can reread the active cue every 20 ms.
                if (++reads > 4096) throw new AssertionError("Stalled transcript lookup");
                return lines[index];
            }
        };
    }

    private static TranscriptSegment line(long start, long end) {
        TranscriptSegment s = new TranscriptSegment();
        s.startMs = start;
        s.endMs = end;
        return s;
    }

    private static byte[] audio(int count) {
        ByteBuffer b = ByteBuffer.allocate(44 + count * 2).order(ByteOrder.LITTLE_ENDIAN);
        b.putInt(0x46464952).putInt(b.capacity() - 8).putInt(0x45564157);
        b.putInt(0x20746d66).putInt(16).putShort((short) 1).putShort((short) 1);
        b.putInt(24000).putInt(48000).putShort((short) 2).putShort((short) 16);
        b.putInt(0x61746164).putInt(count * 2);
        for (int i = 0; i < count; i++) b.putShort((short) 23);
        b.putShort(44, (short) 111);
        b.putShort(b.capacity() - 2, (short) -77);
        return b.array();
    }

    private static void confirmDuration(OriginalAudio audio, int end, boolean match) {
        Object decoder = new Object();
        ByteBuffer first = null;
        for (int ms = 0; ms < end; ms += 20) {
            ByteBuffer packet = ByteBuffer.allocate(Math.min(20, end - ms) * 192).order(ByteOrder.LITTLE_ENDIAN);
            if (first == null) first = packet;
            audio.decoded(decoder, packet, ms * 1000L, ms == 0);
        }
        audio.finished(decoder);
        audio.observe(match ? first : first.duplicate().order(ByteOrder.LITTLE_ENDIAN), 0, 48000, 2);
    }

    @Test public void reserveThroughTheLastConfirmedPacket() throws Exception {
        for (int stop : new int[]{1870, 1975, 2000}) {
            for (boolean edge : new boolean[]{false, true}) {
                VideoInformation.length = 2000;
                int[] calls = new int[1];
                if (edge) TtsCache.onRead = () -> {
                    TtsCache.index = calls[0]++ % 2;
                    TtsCache.audio = new byte[(TtsCache.index == 0 ? 40 : 75) * 144];
                    Arrays.fill(TtsCache.audio, (byte) (TtsCache.index == 0 ? 111 : 117));
                };
                GoogleSpeech voice = new GoogleSpeech("a", "ru", edge ? "edge" : "system",
                        edge ? null : (i, line) -> audio(i == 0 ? 24000 : 43200),
                        transcript(line(0, 1000), line(1000, 2000)), () -> 1.5);
                try {
                    confirmDuration(voice.originalAudio(), stop, true);
                    assertEquals(stop, voice.originalAudio().confirmedEnd());
                    SpeechPcm a = voice.load(0), b = voice.load(1);
                    int first = edge ? 23040 : 24000;
                    int total = stop * 24;
                    int boundary = (int) ((long) first * total / (first + 43200));
                    // Independently compare the two possible integral splits.
                    if (Math.max(first / (double) (boundary + 1), 43200.0 / (total - boundary - 1))
                            < Math.max(first / (double) boundary, 43200.0 / (total - boundary))) boundary++;
                    assertTrue(2 * first < 3 * boundary);
                    assertTrue(2 * 43200 < 3 * (total - boundary));
                    var reserve = PreparedSpeech.plan(List.of(
                            new PreparedSpeech.Cue(0, 24000, new short[first]),
                            new PreparedSpeech.Cue(24000, total, new short[43200])), 0, total);
                    assertEquals(boundary, reserve.slots()[1].start());
                    // Keep the right half of each voice. The second left
                    // half must retain at least half its balanced share.
                    int middleLimit = first / 3 + Math.min(12000, first / 2);
                    int nextLimit = total - 14400 - (total - boundary + 1) / 2;
                    boundary = Math.min(middleLimit, nextLimit);
                    assertTrue(2 * 43200 < 3 * (total - boundary));
                    assertEquals(edge ? 111 : -77, a.samples[boundary - 1]);
                    assertEquals(edge ? 117 : 111, a.samples[boundary]);
                    assertEquals(edge ? 117 : -77, b.samples[(stop - 1000) * 24 - 1]);
                    for (int i = (stop - 1000) * 24; i < 24000; i++) {
                        assertFalse(b.spoken[i]);
                        assertEquals(0, b.samples[i]);
                    }
                    assertTrue(3 * boundary >= 2 * (edge ? 23040 : 24000));
                    assertFalse(a.ending.missedLead(boundary));
                    assertTrue(a.ending.missedLead(boundary + 1));
                } finally {
                    voice.close();
                    TtsCache.onRead = null;
                    TtsCache.audio = null;
                    TtsCache.index = 0;
                }
            }
        }
    }

    @Test public void terminalDurationNeedsAnIdenticalPacketAndPlausibleCutoff() {
        for (boolean match : new boolean[] {false, true}) {
            OriginalAudio audio = new OriginalAudio();
            confirmDuration(audio, 1750, match);
            assertEquals(match ? 1750 : 2000, audio.speechDeadline(2000));
            assertEquals(2001, audio.speechDeadline(2001));
            assertEquals(1700, audio.speechDeadline(1700));
            assertEquals(0, audio.speechDeadline(0));
            audio.decoded(new Object(), ByteBuffer.allocate(3840).order(ByteOrder.LITTLE_ENDIAN), 0, true);
            assertEquals(2000, audio.speechDeadline(2000));
        }
    }

    @Test public void anEarlierDecoderEndDoesNotMoveFittingSpeech() throws Exception {
        VideoInformation.length = 2000;
        GoogleSpeech voice = new GoogleSpeech("a", "ru", "system", (i, line) -> audio(18000),
                transcript(line(0, 1000), line(1000, 2000)), () -> 1.5);
        try {
            confirmDuration(voice.originalAudio(), 1870, true);
            for (int i = 0; i < 2; i++) {
                SpeechPcm block = voice.load(i);
                assertNull(block.ending);
                assertEquals(111, block.samples[0]);
                assertEquals(-77, block.samples[17999]);
                assertFalse(block.compressed(0, 18000));
            }
        } finally {
            voice.close();
        }
    }

    @Test public void reserveTheFinalCueBeforeEmittingItsPredecessor() throws Exception {
        VideoInformation.length = 3000;
        int[] counts = new int[2];
        GoogleSpeech voice = new GoogleSpeech("a", "ru", "system", (i, line) -> {
            counts[i]++;
            return audio(i == 0 ? 46500 : 43200);
        }, transcript(line(0, 2000), line(2000, 3000)), () -> 1.5);
        try {
            voice.originalAudio().observe(ByteBuffer.allocate(400 * 48), 1600000, 24000, 1);
            SpeechPcm a = voice.load(0), b = voice.load(1), c = voice.load(2);
            assertArrayEquals(new int[] {1, 1}, counts);
            assertEquals(111, a.samples[0]);
            var reserve = PreparedSpeech.plan(List.of(
                    new PreparedSpeech.Cue(0, 48000, new short[46500]),
                    new PreparedSpeech.Cue(48000, 72000, new short[43200])), 0, 72000);
            assertEquals(37324, reserve.slots()[1].start());
            // The first left half can grow from 21824 to 23250 samples.
            // Its right half still needs 15500. The second ends at 72000.
            assertEquals(-77, b.samples[14749]);
            assertEquals(111, b.samples[14750]);
            assertEquals(-77, c.samples[23999]);
            assertFalse(b.ending.missedLead(38750));
            assertTrue(b.ending.missedLead(38751));
            assertTrue(c.ending.missedLead(48000));
            for (SpeechPcm block : List.of(a, b, c)) {
                for (boolean occupied : block.spoken) assertTrue(occupied);
                assertTrue(block.compressed(0, 24000));
            }
        } finally {
            voice.close();
        }
    }

    @Test public void reserveOnlyTheMissingTimeAcrossSubtitleGaps() throws Exception {
        VideoInformation.length = 2000;
        for (int gap : new int[] {50, 200}) {
            var lines = transcript(line(0, 1000 - gap), line(1000, 2000));
            var voice = new GoogleSpeech("a", "ru", "system",
                    (i, line) -> audio(i == 0 ? 18000 : 39600), lines, () -> 1.5);
            try {
                voice.originalAudio().observe(ByteBuffer.allocate(250 * 48), 750000, 24000, 1);
                SpeechPcm a = voice.load(0), b = voice.load(1);
                assertEquals(-77, a.samples[17999]);
                // The first voice stops at 750 ms. Use its remaining
                // tail and the subtitle gap, fitting 39600 into 30000.
                assertEquals(111, a.samples[18000]);
                for (int j = 18000; j < 24000; j++) assertTrue(a.spoken[j]);
                assertEquals(-77, b.samples[23999]);
                assertFalse(a.ending.missedLead(18000));
                assertTrue(a.ending.missedLead(18001));
                assertTrue(b.ending.missedLead(24000));
                PreparedSpeech plan = a.ending;
                for (int cut : new int[] {18001, 19200, 21600}) {
                    SpeechPcm[] replay = plan.atEntry(cut, () -> false);
                    assertEquals(2, replay.length);
                    assertFalse(replay[0].spoken[cut - 1]);
                    assertEquals(111, replay[0].samples[cut]);
                    assertEquals(-77, replay[1].samples[23999]);
                }
                assertEquals(2, plan.atEntry(21601, () -> false).length);
                assertEquals(0, plan.atEntry(21600, () -> true).length);
                assertEquals(111, a.samples[18000]);
            } finally {
                voice.close();
            }
        }
    }

    @Test public void noAdvanceAcrossAGapWhenTheLineFits() throws Exception {
        VideoInformation.length = 2000;
        var voice = new GoogleSpeech("a", "ru", "system", (i, line) -> audio(18000),
                transcript(line(0, 900), line(1000, 2000)), () -> 1.5);
        try {
            SpeechPcm a = voice.load(0), b = voice.load(1);
            assertNull(a.ending);
            assertFalse(a.spoken[23999]);
            assertEquals(111, b.samples[0]);
            assertEquals(-77, b.samples[17999]);
        } finally {
            voice.close();
        }
    }

    @Test public void leaveAFittingPairAtItsAuthoredTimes() throws Exception {
        VideoInformation.length = 3000;
        GoogleSpeech voice = new GoogleSpeech("a", "ru", "system", (i, line) -> audio(18000),
                transcript(line(0, 2000), line(2000, 3000)), () -> 1.5);
        try {
            SpeechPcm a = voice.load(0), b = voice.load(1), c = voice.load(2);
            assertNull(a.ending);
            assertFalse(a.compressed(0, 24000));
            assertEquals(-77, a.samples[17999]);
            assertFalse(a.spoken[18000]);
            for (boolean occupied : b.spoken) assertFalse(occupied);
            assertEquals(111, c.samples[0]);
            assertEquals(-77, c.samples[17999]);
            assertFalse(c.compressed(0, 24000));
        } finally {
            voice.close();
        }
    }

    @Before @After public void reset() {
        VideoInformation.length = 0;
        TranscriptTranslator.awaiting = false;
        TtsCache.audio = null;
        TtsPrefetcher.active = null;
        TtsPrefetcher.rejected = false;
        TtsPrefetcher.activeText = null;
        YandexSpeech.open = 0;
        TtsCache.onRead = null;
        TranscriptTranslator.onCheck = null;
    }

    private GoogleSpeech speech(int count, TranscriptSegment... lines) {
        return new GoogleSpeech("a", "ru", "system", (i, s) -> audio(count), transcript(lines), () -> 1.3f);
    }

    private static void original(GoogleSpeech speech, int level) {
        ByteBuffer b = ByteBuffer.allocate(24000).order(ByteOrder.LITTLE_ENDIAN);
        for (int i = 0; i < 12000; i++) b.putShort(2 * i, (short) level);
        speech.originalAudio().observe(b, 250000, 24000, 1);
    }

    @Test public void theFirstLineCanSpendOnlyVerifiedOpeningSilence() throws Exception {
        var voice = speech(12000, line(750, 1000));
        original(voice, 0);
        SpeechPcm opening = voice.load(0);
        assertFalse(opening.spoken[14999]);
        assertEquals(111, opening.samples[15000]);
        assertEquals(-77, opening.samples[23999]);
    }

    @Test public void firstLineCannotBorrowMusicOrUnseenAudio() throws Exception {
        for (int level : new int[]{-1, 1200}) {
            var voice = speech(9000, line(750, 1000));
            if (level > 0) original(voice, level);
            SpeechPcm opening = voice.load(0);
            assertFalse(opening.spoken[17999]);
            assertEquals(111, opening.samples[18000]);
        }
    }

    @Test public void revisitingALineUsesTheNewRateSetting() throws Exception {
        var lines = transcript(line(0, 250), line(750, 1000));
        float[] rate = {1.5f};
        var voice = new GoogleSpeech("a", "ru", "system", (i, s) -> audio(i == 0 ? 18000 : 6000),
                lines, () -> rate[0]);
        original(voice, 0);
        assertEquals(-77, voice.load(0).samples[11999]);
        voice.load(5);
        rate[0] = 1.0f;
        assertEquals(-77, voice.load(0).samples[17999]);
        voice.load(5);
        rate[0] = 2.0f;
        assertEquals(-77, voice.load(0).samples[11999]);
    }

    @Test public void changingRateDoesNotRestartAnUtterance() throws Exception {
        var lines = transcript(line(750, 950), line(1450, 1700));
        float[] rate = {1.5f};
        var voice = new GoogleSpeech("a", "ru", "system", (i, s) -> audio(i == 0 ? 18000 : 1200),
                lines, () -> rate[0]);
        voice.originalAudio().observe(ByteBuffer.allocate(24000).order(ByteOrder.LITTLE_ENDIAN), 950000, 24000, 1);
        assertTrue(voice.load(0).spoken[23999]);
        rate[0] = 1.0f;
        assertEquals(-77, voice.load(1).samples[5999]);
    }

    @Test public void replayCanUseSilenceThatWasUnknownOnTheFirstPass() throws Exception {
        var voice = speech(9000, line(750, 1000));
        assertEquals(111, voice.load(0).samples[18000]);
        original(voice, 0);
        voice.load(9);
        assertEquals(111, voice.load(0).samples[16512]);
    }

    @Test public void observingMoreOriginalAudioMustNotRepeatTheStartOfARunningLine() throws Exception {
        var voice = speech(18000, line(750, 1250));
        SpeechPcm first = voice.load(0);
        original(voice, 0);
        SpeechPcm next = voice.load(1);
        assertEquals(111, first.samples[18000]);
        assertTrue(next.spoken[0]);
        assertEquals(-77, next.samples[5999]);
    }

    @Test public void noSynthesisForADistantFirstCueAcrossUnobservedAudio() throws Exception {
        var voice = new GoogleSpeech("a", "ru", "system", (i, s) -> {
            throw new AssertionError("Future line requested");
        }, transcript(line(60000, 61000)), () -> 1.3f);
        assertFalse(voice.load(0).spoken[0]);
    }


    @Test public void coldSeekAndMusicCannotUseAnApparentGap() throws Exception {
        for (int level : new int[]{-1, 5000}) {
            GoogleSpeech speech = new GoogleSpeech("a", "ru", "system", (i, s) -> audio(i == 0 ? 6000 : 9000),
                    transcript(line(0, 250), line(750, 1000)), () -> 1.3f);
            if (level > 0) original(speech, level);
            SpeechPcm block = speech.load(0);
            assertFalse(block.spoken[12000]);
            assertEquals(111, block.samples[18000]);
            assertEquals(-77, block.samples[23999]);
        }
    }

    @Test public void verifiedGapUsesOnlyWhatIsNeededAndIsRecheckedAfterSeek() throws Exception {
        GoogleSpeech speech = new GoogleSpeech("a", "ru", "system", (i, s) -> audio(i == 0 ? 6000 : 9000),
                transcript(line(0, 250), line(750, 1000)), () -> 1.3f);
        original(speech, 0);
        SpeechPcm quiet = speech.load(0);
        assertFalse(quiet.spoken[16511]);
        assertEquals(111, quiet.samples[16512]);
        assertEquals(-77, quiet.samples[23999]);
        speech.load(3);
        original(speech, 10000);
        SpeechPcm loud = speech.load(0);
        assertFalse(loud.spoken[12000]);
        assertEquals(111, loud.samples[18000]);
        assertEquals(-77, loud.samples[23999]);
    }

    @Test public void preserveEverySampleBeforeTheFirstStrongConsonant() throws Exception {
        byte[] wav = audio(18000);
        ByteBuffer samples = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN);
        for (int i = 0; i < 124; i++) samples.putShort(44 + i * 2, (short) ((i & 1) == 0 ? 1 : -1));
        samples.putShort(44 + 124 * 2, (short) -9);
        samples.putShort(44 + 1800 * 2, (short) 17802);
        GoogleSpeech source = new GoogleSpeech("a", "ru", "system", (i, s) -> wav,
                transcript(line(400, 1200)), () -> 1.3f);
        SpeechPcm data = source.load(0);
        assertFalse(data.spoken[9599]);
        for (int i = 0; i < 124; i++) assertEquals((i & 1) == 0 ? 1 : -1, data.samples[9600 + i]);
        assertEquals(-9, data.samples[9600 + 124]);
        assertEquals(17802, data.samples[9600 + 1800]);
        assertEquals(-77, source.load(1).samples[3599]);
    }

    @Test public void doNotTrimTheStartOfALowLevelRecording() throws Exception {
        byte[] wav = audio(18000);
        ByteBuffer samples = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN);
        for (int i = 0; i < 125; i++) samples.putShort(44 + i * 2, (short) -1);
        GoogleSpeech source = new GoogleSpeech("a", "ru", "system", (i, s) -> wav,
                transcript(line(100, 1000)), () -> 1.3f);
        SpeechPcm data = source.load(0);
        assertEquals(-1, data.samples[2400]);
        assertEquals(-1, data.samples[2524]);
        assertEquals(23, data.samples[2525]);
        assertEquals(-77, data.samples[20399]);
    }

    @Test public void finishInVerifiedQuietOnlyWhenTheConfiguredRateWouldBeExceeded() throws Exception {
        for (int level : new int[]{0, 7000, -1}) {
            var voice = new GoogleSpeech("a", "ru", "system", (i, s) -> audio(18000),
                    transcript(line(0, 250), line(750, 1000)), () -> 1.5f);
            if (level >= 0) original(voice, level);
            SpeechPcm first = voice.load(0);
            int end = level == 0 ? 12000 : 6000;
            assertEquals(-77, first.samples[end - 1]);
            assertEquals(111, first.samples[end == 12000 ? end : 18000]);
            assertEquals(-77, first.samples[23999]);
        }
    }

    @Test public void acousticCorrectionMustRespectTimeAlreadyReservedForNaturalSpeech() throws Exception {
        byte[] wav = audio(16200);
        ByteBuffer pcm = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN);
        for (int i = 0; i < 16200; i++) pcm.putShort(44 + i * 2, (short) 900);
        pcm.putShort(wav.length - 2, (short) -7000);
        var voice = new GoogleSpeech("a", "ru", "system", (i, s) -> wav,
                transcript(line(500, 800), line(1500, 2200)), () -> 1.5f);
        ByteBuffer input = ByteBuffer.allocate(24000 * 4).order(ByteOrder.LITTLE_ENDIAN);
        for (int i = 455 * 24; i < 800 * 24; i++)
            input.putShort(i * 2, (short) (i < 500 * 24 ? 56 : 1000));
        OriginalAudio map = voice.originalAudio();
        map.observe(input, 0, 24000, 1);
        SpeechPcm a = voice.load(0), b = voice.load(1);
        assertEquals(-7000, a.samples[950 * 24 - 1]);
        SpeechAlignment editor = new SpeechAlignment();
        editor.prefetch(map, a, b);
        editor.prepare(map, a, b, 490000L, 480, 24000);
        assertEquals(-7000, editor.first().samples[950 * 24 - 1]);
        assertArrayEquals(b.samples, editor.second().samples);
    }

    @Test public void aGapCannotBeSpentAgainByTheNextEarlyStart() throws Exception {
        var voice = new GoogleSpeech("a", "ru", "system", (i, s) -> audio(i == 0 ? 21600 : 14400),
                transcript(line(0, 250), line(750, 1000)), () -> 1.5f);
        original(voice, 0);
        SpeechPcm first = voice.load(0);
        assertEquals(-77, first.samples[14399]);
        assertEquals(111, first.samples[14400]);
        assertEquals(-77, first.samples[23999]);
        voice.load(8);
        original(voice, 5000);
        SpeechPcm busy = voice.load(0);
        assertEquals(-77, busy.samples[5999]);
        assertFalse(busy.spoken[14400]);
        assertEquals(111, busy.samples[18000]);
    }

    @Test public void pauseAcrossSecondsKeepsTheLastSampleOnResumeAndRewind() throws Exception {
        var voice = new GoogleSpeech("a", "ru", "system", (i, s) -> audio(i == 0 ? 18000 : 1200),
                transcript(line(750, 950), line(1450, 1700)), () -> 1.5f);
        voice.originalAudio().observe(ByteBuffer.allocate(24000).order(ByteOrder.LITTLE_ENDIAN), 950000, 24000, 1);
        SpeechPcm before = voice.load(0);
        assertEquals(111, before.samples[18000]);
        assertTrue(before.spoken[23999]);
        SpeechPcm after = voice.load(1);
        assertEquals(23, after.samples[0]);
        assertEquals(-77, after.samples[5999]);
        assertFalse(after.spoken[6000]);
        voice.load(3);
        assertArrayEquals(after.samples, voice.load(1).samples);
    }

    @Test public void stopAtNoiseAndNeverExtendTheFinalLine() throws Exception {
        var voice = new GoogleSpeech("a", "ru", "system", (i, s) -> audio(11772),
                transcript(line(0, 250), line(750, 1000)), () -> 1.5f);
        original(voice, 0);
        ByteBuffer hit = ByteBuffer.allocate(96).order(ByteOrder.LITTLE_ENDIAN);
        hit.putShort(2, (short) 30000);
        voice.originalAudio().observe(hit, 327000, 24000, 2);
        voice.originalAudio().observe(ByteBuffer.allocate(24000).order(ByteOrder.LITTLE_ENDIAN), 1000000, 24000, 1);
        SpeechPcm first = voice.load(0);
        assertEquals(-77, first.samples[327 * 24 - 1]);
        assertFalse(first.spoken[327 * 24]);
        assertEquals(-77, first.samples[23999]);
        assertFalse(voice.load(1).spoken[0]);
    }

    @Test public void noExtraTimeForALineThatAlreadyFitsAtThePreferredRate() throws Exception {
        var voice = new GoogleSpeech("a", "ru", "system", (i, s) -> audio(i == 0 ? 9000 : 1200),
                transcript(line(0, 250), line(750, 1000)), () -> 1.5f);
        original(voice, 0);
        SpeechPcm first = voice.load(0);
        assertEquals(-77, first.samples[5999]);
        assertFalse(first.spoken[6000]);
    }

    @Test public void noPauseAfterTheLastPlayableLineEvenIfTheTranscriptContinues() throws Exception {
        var voice = new GoogleSpeech("a", "ru", "system", (i, s) -> audio(9000),
                transcript(line(0, 250), line(750, 1000)), () -> 1.5f);
        original(voice, 0);
        VideoInformation.length = 700;
        SpeechPcm last = voice.load(0);
        assertEquals(-77, last.samples[5999]);
        assertFalse(last.spoken[6000]);
        assertFalse(last.spoken[18000]);
    }

    @Test public void repeatedTextWithNewBoundsUsesNewPosition() throws Exception {
        GoogleSpeech source = speech(12000, line(200, 700));
        assertEquals(111, source.load(0).samples[4800]);
        source.update(transcript(line(500, 1000)));
        short[] second = source.load(0).samples;
        assertEquals(0, second[4800]);
        assertEquals(111, second[12000]);
        assertEquals(-77, second[23999]);
    }

    @Test public void durationDiscoveredAfterColdSeekKeepsLastConsonant() throws Exception {
        GoogleSpeech source = speech(24000, line(12100, 13100));
        assertEquals(111, source.load(12).samples[2400]);
        VideoInformation.length = 12900;
        short[] last = source.load(12).samples;
        assertEquals(-77, last[21599]);
        assertEquals(0, last[21600]);
    }

    @Test public void overlappingCaptionsDoNotOverwriteThePreviousLine() throws Exception {
        GoogleSpeech source = speech(12000, line(0, 500), line(450, 950));
        short[] samples = source.load(0).samples;
        assertEquals(-77, samples[10799]);
        assertEquals(111, samples[10800]);
        assertEquals(-77, samples[22799]);
    }

    @Test public void onlyThePendingTailChangesWhenVideoDurationArrives() throws Exception {
        GoogleSpeech source = speech(24000, line(750, 1750));
        SpeechPcm first = source.load(0);
        VideoInformation.length = 1500;
        short[] end = source.load(1).samples;
        assertEquals(23, end[0]);
        assertEquals(-77, end[11999]);
        assertEquals(0, end[12000]);
        assertArrayEquals(first.samples, source.load(0).samples);
    }

    @Test public void samePhraseIsContinuousThroughASecondBoundary() throws Exception {
        GoogleSpeech source = speech(24000, line(750, 1750));
        assertEquals(111, source.load(0).samples[18000]);
        SpeechPcm next = source.load(1);
        assertEquals(23, next.samples[0]);
        assertEquals(-77, next.samples[17999]);
        assertFalse(next.spoken[18000]);
        assertArrayEquals(next.samples, speech(24000, line(750, 1750)).load(1).samples);
    }
    @Test public void edgeDemandBeatsAStalePlayerTickAndYieldsToTheNextSeek() throws Exception {
        var first = line(0, 3500);
        var requested = line(3520500, 3523000);
        var lines = transcript(first, requested);
        var voice = new GoogleSpeech("a", "ru", "edge", null, lines, () -> 1.5f);
        CountDownLatch entered = new CountDownLatch(1);
        TtsPrefetcher.waiting = entered;
        TtsCache.audio = null;
        FutureTask<SpeechPcm> task = new FutureTask<>(() -> voice.load(3521));
        Thread worker = new Thread(task);
        worker.start();
        try {
            assertTrue(entered.await(1, TimeUnit.SECONDS));
            TtsPrefetcher.updateTime(0);
            assertSame(requested, GooglePauseMethods.findNextToFetch("a", lines, 0, "edge", "ru").seg());
            assertSame(first, GooglePauseMethods.findNextToFetch("b", lines, 0, "edge", "ru").seg());
            assertSame(first, GooglePauseMethods.findNextToFetch("a", lines, 0, "other", "ru").seg());
            assertNull(GooglePauseMethods.findNextToFetch("a", lines, 0, "edge", "de"));
            var changed = line(3520500, 3523000);
            changed.text = "replaced";
            assertSame(first, GooglePauseMethods.findNextToFetch("a", transcript(first, changed), 0, "edge", "ru").seg());
        } finally {
            task.cancel(true);
            worker.join(1000);
            TtsPrefetcher.waiting = null;
        }
        assertSame(first, GooglePauseMethods.findNextToFetch("a", lines, 0, "edge", "ru").seg());
    }

    @Test public void anEdgeCacheMissSurvivesTheInitialServerBackoff() throws Exception {
        var voice = new GoogleSpeech("a", "ru", "edge", null, transcript(line(0, 3500)), () -> 1.5f);
        TtsCache.audio = null;
        FutureTask<SpeechPcm> task = new FutureTask<>(() -> voice.load(0));
        Thread worker = new Thread(task);
        worker.start();
        try {
            task.get(5100, TimeUnit.MILLISECONDS);
            fail("Missing audio must not be played");
        } catch (TimeoutException expected) {
            assertFalse(task.isDone());
        } finally {
            task.cancel(true);
            worker.join(1000);
        }
    }
    private static SpeechPcm[] withQuietInterval(int start, int end) throws Exception {
        byte[] data = audio(48000);
        ByteBuffer bytes = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        for (int i = 0; i < 48000; i++) {
            short value = (short) (i >= start * 24 && i < end * 24 ? (i % 10 == 0 ? 25 : 3) : 16000);
            bytes.putShort(44 + 2 * i, value);
        }
        var voice = new GoogleSpeech("a", "ru", "system", (i, s) -> data, transcript(line(0, 2000)), () -> 1.5f);
        return new SpeechPcm[] {voice.load(0), voice.load(1)};
    }

    private static int originalAt(SpeechPcm[] blocks, int ms, float gain) {
        ByteBuffer sample = ByteBuffer.allocate(2).order(ByteOrder.LITTLE_ENDIAN);
        sample.putShort(0, (short) 10000);
        SpeechPcm block = blocks[ms / 1000];
        block.mix(sample, ms * 1000L, 24000, 1, null, gain, 1);
        return sample.getShort(0) - block.samples[ms % 1000 * 24];
    }

    @Test public void aLongPauseInsideOneSynthesizedLineDoesNotDuckTheOriginal() throws Exception {
        SpeechPcm[] blocks = withQuietInterval(794, 1282);
        assertEquals(5000, originalAt(blocks, 790, .5f));
        assertEquals(10000, originalAt(blocks, 999, .5f));
        assertEquals(10000, originalAt(blocks, 1000, .5f));
        assertEquals(5000, originalAt(blocks, 1290, .5f));
        assertEquals(0, originalAt(blocks, 1000, 0));
        assertEquals(10000, originalAt(blocks, 1000, 1));
        assertTrue(blocks[1].spoken[0]);
        assertEquals(25, blocks[1].samples[0]);
    }

    @Test public void breathsDoNotMakeTheOriginalPumpBetweenWords() throws Exception {
        SpeechPcm[] blocks = withQuietInterval(950, 1050);
        assertEquals(5000, originalAt(blocks, 999, .5f));
        assertEquals(5000, originalAt(blocks, 1000, .5f));
    }

    @Test public void replaceStaleSpeechEvenIfTheTranslationArrivesDuringSynthesis() throws Exception {
        TranscriptSegment replacement = line(0, 500);
        replacement.text = "new";
        GoogleSpeech[] box = new GoogleSpeech[1];
        box[0] = new GoogleSpeech("a", "ru", "system", (i, s) -> {
            box[0].update(transcript(replacement));
            return audio(s.text.equals("new") ? 1200 : 2400);
        }, transcript(line(0, 500)), () -> 1);
        assertNull(box[0].load(0));
        SpeechPcm current = box[0].load(0);
        assertEquals(-77, current.samples[1199]);
        assertFalse(current.spoken[1200]);
    }

    @Test public void anUpdateOutsideTheCurrentWindowDoesNotStarvePlayback() throws Exception {
        TranscriptSegment later = line(1400, 1600);
        later.text = "new";
        GoogleSpeech[] box = new GoogleSpeech[1];
        box[0] = new GoogleSpeech("a", "ru", "system", (i, s) -> {
            box[0].update(transcript(line(0, 500), later));
            return audio(1200);
        }, transcript(line(0, 500), line(1400, 1600)), () -> 1);
        assertEquals(-77, box[0].load(0).samples[1199]);
    }

    @Test public void droppingAWindowAlsoDropsAnEarlierLineChangedDuringTheNextRequest() throws Exception {
        for (int change = 0; change < 5; change++) {
            TranscriptSegment other = line(change == 1 ? 10 : 0, change == 2 ? 240 : 250);
            if (change == 0) other.text = "new";
            if (change == 3) other.lang = "de";
            var replacement = change == 4 ? transcript() : transcript(other, line(500, 700));
            GoogleSpeech[] box = new GoogleSpeech[1];
            box[0] = new GoogleSpeech("a", "ru", "system", (i, s) -> {
                if (i == 1) box[0].update(replacement);
                return audio(1200);
            }, transcript(line(0, 250), line(500, 700)), () -> 1);
            assertNull(box[0].load(0));
        }
    }

    @Test public void staleLanguageCannotReuseCachedAudio() throws Exception {
        var voice = speech(1000, line(0, 300));
        assertTrue(voice.load(0).spoken[0]);
        TranscriptSegment different = line(0, 300);
        different.lang = "de";
        voice.update(transcript(different));
        assertFalse(voice.load(0).spoken[0]);
    }

    @Test public void aSeekWhileSystemSpeechIsBlockingDiscardsTheOldWindow() throws Exception {
        boolean[] obsolete = {false};
        var voice = new GoogleSpeech("a", "ru", "system", (i, s) -> {
            obsolete[0] = true;
            return audio(600);
        }, transcript(line(0, 500)), () -> 1);
        assertNull(voice.load(0, () -> obsolete[0]));
        assertNull(voice.load(0, () -> true));
    }

    // A missing cancellation check must fail immediately, even if
    // the backend remains unavailable for the entire retry interval.
    private static int[] trackTranslationPolls() {
        int[] polls = {0}, checks = {0};
        TranscriptTranslator.onCheck = () -> assertTrue("Retried a superseded translation",
                ++checks[0] <= polls[0] + 1);
        return polls;
    }

    @Test public void aNewTranslationDuringTheWaitRestartsWithTheCurrentText() throws Exception {
        var voice = speech(240, line(0, 500));
        TranscriptTranslator.awaiting = true;
        int[] polls = trackTranslationPolls();
        assertNull(voice.load(0, () -> {
            if (++polls[0] == 2) {
                TranscriptTranslator.awaiting = false;
                var replacement = line(0, 500);
                replacement.text = "new";
                voice.update(transcript(replacement));
            }
            return false;
        }));
        assertEquals(-77, voice.load(0).samples[239]);
    }

    @Test public void aPendingTranslationCanCompleteOrBeCancelledWithoutAnUpdate() throws Exception {
        var voice = speech(1200, line(0, 500));
        TranscriptTranslator.awaiting = true;
        int[] polls = trackTranslationPolls();
        assertNull(voice.load(0, () -> ++polls[0] >= 2));
        int[] resumed = trackTranslationPolls();
        assertEquals(-77, voice.load(0, () -> {
            if (++resumed[0] == 2) TranscriptTranslator.awaiting = false;
            // One final cancellation check before publishing the clip.
            // A fourth poll means a completed translation was retried.
            assertTrue("Retried a completed translation", resumed[0] <= 3);
            return false;
        }).samples[1199]);
    }

    @Test public void neverPublishAnAbsentSystemClip() {
        for (byte[] missing : new byte[][]{null, new byte[0]}) {
            var voice = new GoogleSpeech("a", "ru", "system", (i, s) -> missing,
                    transcript(line(0, 500)), () -> 1);
            assertEquals("Missing voice data", assertThrows(IOException.class, () -> voice.load(0)).getMessage());
        }
    }

    private static byte[] frames(int n) {
        byte[] mp3 = new byte[n * 144];
        for (int i = 0; i < n; i++) mp3[i * 144] = (byte) (1 + i % 110);
        return mp3;
    }

    @Test public void anEdgeFrameCrossingTheSecondBoundaryPlaysOnce() throws Exception {
        for (int n : new int[]{0, 1, 41, 42, 84, 125, 5000}) {
            short[] pcm = GoogleSpeech.edge(frames(n));
            assertEquals(n * 576, pcm.length);
            for (int i = 0; i < n; i++) {
                assertEquals(1 + i % 110, pcm[i * 576]);
                assertEquals(1 + i % 110, pcm[i * 576 + 575]);
            }
            assertEquals(0, YandexSpeech.open);
        }
        assertEquals(576, GoogleSpeech.edge(Arrays.copyOf(frames(1), 287)).length);
        assertThrows(IOException.class, () -> GoogleSpeech.edge(new byte[720001]));
        byte[] bad = frames(43);
        bad[42 * 144] = -1;
        assertThrows(IOException.class, () -> GoogleSpeech.edge(bad));
        assertEquals(0, YandexSpeech.open);
    }

    @Test public void aCacheFillAfterTheFirstEdgePollResumesTheRightFrame() throws Exception {
        var voice = new GoogleSpeech("a", "ru", "edge", null, transcript(line(0, 1500)), () -> 1);
        int[] polls = {0};
        int[] reads = {0};
        TtsCache.onRead = () -> assertEquals(++reads[0], polls[0]);
        SpeechPcm first = voice.load(0, () -> {
            assertTrue("Edge cache was not consumed", ++polls[0] <= 4);
            if (polls[0] == 3) TtsCache.audio = frames(42);
            return false;
        });
        TtsCache.onRead = null;
        assertEquals(1, first.samples[0]);
        assertEquals(42, first.samples[23999]);
        SpeechPcm next = voice.load(1);
        assertEquals(42, next.samples[191]);
        assertFalse(next.spoken[192]);
        voice.close();
        TtsCache.audio = frames(1);
        assertFalse(voice.load(0).spoken[576]);
    }

    @Test public void edgeRequestRetiresOnRemovalReplacementOrSeek() throws Exception {
        for (int k = 0; k < 4; k++) {
            var lines = transcript(line(0, 1500));
            var voice = new GoogleSpeech("a", "ru", "edge", null, lines, () -> 1);
            var changed = line(k == 1 ? 1 : 0, 1500);
            if (k == 2) changed.text = "new";
            int mode = k;
            int[] polls = {0}, reads = {0};
            TtsCache.onRead = () -> assertTrue("Did not check cancellation before retrying",
                    ++reads[0] == 1 || polls[0] > 1);
            TtsCache.audio = null;
            assertNull(voice.load(0, () -> {
                if (++polls[0] == 2) {
                    assertEquals(0, GoogleSpeech.requestedIndex("a", lines, "edge", "ru"));
                    assertEquals(-1, GoogleSpeech.requestedIndex("a", transcript(), "edge", "ru"));
                    assertEquals(-1, GoogleSpeech.requestedIndex("a", transcript(line(1, 1500)), "edge", "ru"));
                    var other = line(0, 1500);
                    other.lang = "es";
                    assertEquals(-1, GoogleSpeech.requestedIndex("a", transcript(other), "edge", "ru"));
                    TtsCache.audio = frames(1);
                    assertEquals(-1, GoogleSpeech.requestedIndex("a", lines, "edge", "ru"));
                    if (mode == 3) return true;
                    voice.update(mode == 0 ? transcript() : transcript(changed));
                }
                return false;
            }));
            TtsCache.onRead = null;
            TtsCache.audio = null;
            assertEquals(-1, GoogleSpeech.requestedIndex("a", lines, "edge", "ru"));
        }
    }

    @Test public void aRequestForTheFirstLineOutranksAPrefetchAtTheEnd() throws Exception {
        var first = line(0, 500);
        var lines = transcript(first, line(8000, 9000));
        var voice = new GoogleSpeech("a", "ru", "edge", null, lines, () -> 1);
        int[] polls = {0}, reads = {0};
        TtsCache.onRead = () -> assertTrue("Did not check cancellation before retrying",
                ++reads[0] == 1 || polls[0] > 1);
        assertNull(voice.load(0, () -> {
            if (++polls[0] == 1) return false;
            var next = GooglePauseMethods.findNextToFetch("a", lines, 8100, "edge", "ru");
            assertSame(first, next.seg());
            assertEquals(0, next.distance());
            return true;
        }));
        assertEquals(2, polls[0]);
    }

    @Test public void aRevisitUsesTheLastEightClipsAndRetiresTheOldest() throws Exception {
        TranscriptSegment[] segments = new TranscriptSegment[9];
        for (int i = 0; i < segments.length; i++) segments[i] = line(i * 1000, i * 1000 + 500);
        int[] requests = new int[9];
        var voice = new GoogleSpeech("a", "ru", "system", (i, s) -> {
            requests[i]++;
            return audio(240);
        }, transcript(segments), () -> 1);
        for (int i = 0; i < 8; i++) assertEquals(-77, voice.load(i).samples[239]);
        assertEquals(-77, voice.load(0).samples[239]);
        assertEquals(1, requests[0]);
        voice.load(8);
        voice.load(1);
        voice.load(0);
        assertArrayEquals(new int[]{2, 1, 1, 1, 1, 1, 1, 1, 1}, requests);
    }

    @Test public void invalidSpeedAndTrailingZeroesCannotConsumeTheFollowingCue() throws Exception {
        byte[] padded = audio(18000);
        ByteBuffer.wrap(padded).order(ByteOrder.LITTLE_ENDIAN).putShort(44 + 11999 * 2, (short) -77);
        Arrays.fill(padded, 44 + 12000 * 2, padded.length, (byte) 0);
        for (double rate : new double[]{Double.NaN, Double.POSITIVE_INFINITY, -1, 0.5}) {
            GoogleSpeech voice = new GoogleSpeech("a", "ru", "system", (i, s) -> i == 0 ? padded : audio(6000),
                    transcript(line(0, 250), line(750, 1000)), () -> rate);
            original(voice, 0);
            SpeechPcm first = voice.load(0);
            assertEquals(-77, first.samples[11999]);
            assertFalse(first.spoken[12000]);
        }
    }

    @Test public void noSynthesisWhileWaitingForTheTranslationToArrive() {
        var voice = new GoogleSpeech("a", "ru", "system", (i, s) -> {
            throw new AssertionError("Untranslated speech");
        }, transcript(line(0, 500)), () -> 1);
        TranscriptTranslator.awaiting = true;
        CountDownLatch seek = new CountDownLatch(1);
        TranscriptTranslator.waiting = seek;
        try {
            int[] polls = trackTranslationPolls();
            IOException failure = assertThrows(IOException.class, () -> voice.load(0, () -> {
                if (++polls[0] > 151) throw new AssertionError("Unbounded translation retry");
                return false;
            }));
            assertEquals(0, seek.getCount());
            assertEquals(151, polls[0]);
            assertEquals("Translation not available", failure.getMessage());
        } finally {
            TranscriptTranslator.waiting = null;
        }
    }

    @Test public void pureDigitalSilenceDoesNotDuckTheOriginalOrDelayTheNextWord() throws Exception {
        byte[] blank = audio(4800);
        Arrays.fill(blank, 44, blank.length, (byte) 0);
        var voice = new GoogleSpeech("a", "ru", "system", (i, s) -> i == 0 ? blank : audio(240),
                transcript(line(0, 100), line(100, 200)), () -> 1);
        SpeechPcm result = voice.load(0);
        assertFalse(result.spoken[0]);
        assertFalse(result.spoken[2399]);
        assertEquals(111, result.samples[2400]);
        assertEquals(-77, result.samples[2639]);
    }


    @Test public void borrowedTimeIncludesTheLastFractionalMillisecondOnly() throws Exception {
        for (int extra : new int[]{1, 23, 24, 25, 48, 49, 71, 72, 73, 2399}) {
            var voice = new GoogleSpeech("a", "ru", "system", (i, s) -> audio(i == 0 ? 6000 + extra : 240),
                    transcript(line(750, 1000), line(1500, 1750)), () -> 1);
            voice.originalAudio().observe(ByteBuffer.allocate(24000), 1000000, 24000, 1);
            SpeechPcm first = voice.load(0);
            assertTrue(first.synthesized);
            assertFalse(first.reserved(999));
            assertEquals(111, first.samples[18000]);
            SpeechPcm second = voice.load(1);
            assertEquals(-77, second.samples[extra - 1]);
            assertFalse(second.spoken[extra]);
            for (int ms = 0; ms < 110; ms++) assertEquals(ms * 24 < extra, second.reserved(ms));
        }
    }

    @Test public void aReservedGapStartsAtCueEndEvenAcrossASecond() throws Exception {
        int[] requests = {0};
        var source = new GoogleSpeech("a", "ru", "system", (i, s) -> {
            requests[0]++;
            return audio(i == 0 ? 15997 : 240);
        }, transcript(line(750, 895), line(1750, 1800)), () -> 1);
        source.originalAudio().observe(ByteBuffer.allocate(48000), 895000, 24000, 1);
        SpeechPcm p = source.load(0);
        assertFalse(p.reserved(894));
        assertTrue(p.reserved(895));
        assertTrue(p.reserved(999));
        p = source.load(1);
        assertTrue(p.reserved(0));
        assertTrue(p.reserved(416));
        assertFalse(p.reserved(417));
        assertEquals(-77, p.samples[9996]);
        assertEquals(111, p.samples[18000]);
        source.load(3);
        p = source.load(1);
        assertTrue(p.reserved(0));
        assertEquals(-77, p.samples[9996]);
    }

    @Test public void recuttingAnActiveClipCannotRepeatItsBeginningOrSynthesizeItAgain() throws Exception {
        int[] requests = {0};
        var source = new GoogleSpeech("a", "ru", "system", (i, s) -> {
            requests[0]++;
            return audio(66000);
        }, transcript(line(750, 3500)), () -> 1);
        SpeechPcm before = source.load(0);
        assertEquals(111, before.samples[18000]);
        VideoInformation.length = 2667;
        assertEquals(23, source.load(1).samples[0]);
        SpeechPcm tail = source.load(2);
        assertEquals(-77, tail.samples[667 * 24 - 1]);
        assertFalse(tail.spoken[667 * 24]);
        assertEquals(1, requests[0]);
        source.load(7);
        assertEquals(-77, source.load(2).samples[667 * 24 - 1]);
        assertEquals(1, requests[0]);
    }

    @Test public void aClipStartingAtTheNextBoundaryCanBeReplacedWithoutReslicing() throws Exception {
        int[] requests = {0};
        var source = new GoogleSpeech("a", "ru", "system", (i, s) -> {
            requests[0]++;
            return audio(24000);
        }, transcript(line(1000, 2000)), () -> 1);
        source.originalAudio().observe(ByteBuffer.allocate(48000), 0, 24000, 1);
        assertFalse(source.load(0).spoken[23999]);
        assertEquals(1, requests[0]);
        VideoInformation.length = 1667;
        SpeechPcm tail = source.load(1);
        assertEquals(111, tail.samples[0]);
        assertEquals(-77, tail.samples[16007]);
        assertEquals(2, requests[0]);
    }

    @Test public void aChangedTranscriptAfterSeekNeedsANewVoiceClip() throws Exception {
        int[] requests = {0};
        var source = new GoogleSpeech("a", "ru", "system", (i, s) -> {
            requests[0]++;
            return audio(24000);
        }, transcript(line(750, 1750)), () -> 1);
        source.load(0);
        source.load(4);
        source.update(transcript(line(750, 1475)));
        assertEquals(-77, source.load(1).samples[475 * 24 - 1]);
        assertEquals(2, requests[0]);
        TranscriptSegment changed = line(750, 1475);
        changed.text = "updated";
        source.update(transcript(changed));
        source.load(1);
        assertEquals(3, requests[0]);
    }

    @Test public void lookaheadShouldNotWaitForTranslationOrAnEdgeFetchAtTheExactBoundary() throws Exception {
        for (boolean translating : new boolean[]{false, true}) {
            var source = new GoogleSpeech("a", "ru", "edge", null, transcript(line(1000, 2000)), () -> 1);
            source.originalAudio().observe(ByteBuffer.allocate(48000), 0, 24000, 1);
            TranscriptTranslator.awaiting = translating;
            int[] polls = {0};
            assertNotNull(source.load(0, () -> ++polls[0] > 2));
            assertEquals(2, polls[0]);
        }
    }

    @Test public void aCancelledRequestCannotUseAnEarlierTranscriptOrAnExpiredCue() throws Exception {
        var source = speech(960, line(0, 250), line(250, 500), line(500, 1000), line(1000, 1800));
        int[] polls = {0};
        assertNull(source.load(1, () -> ++polls[0] == 1));
        assertEquals(1, polls[0]);
        VideoInformation.length = 1;
        source.update(transcript(line(1, 1000)));
        assertFalse(source.load(0).spoken[24]);
        source.update(transcript(line(0, 0)));
        assertFalse(source.load(0).spoken[0]);
    }

    @Test public void entireWeakTailCountsTowardsTheBudget() throws Exception {
        for (int budget : new int[]{300, 330, 390, 510, 574, 599, 600}) {
            int n = 14400;
            byte[] wav = audio(n);
            ByteBuffer buf = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN);
            buf.putShort(44 + 6000 * 2, (short) 20000);
            for (int i = 8400; i < n; i++) buf.putShort(44 + i * 2, (short) 4);
            var source = new GoogleSpeech("a", "ru", "system", (i, s) -> wav,
                    transcript(line(700, 700 + budget)), () -> 1);
            source.originalAudio().observe(ByteBuffer.allocate(33600), 0, 24000, 1);
            int start = 700 - Math.max(0, 600 - budget) / 2;
            SpeechPcm a = source.load(0);
            assertFalse(a.spoken[24 * start - 1]);
            assertEquals(111, a.samples[24 * start]);
        }
    }

    @Test public void roundPreferredDurationUpToTheNextSample() throws Exception {
        var source = new GoogleSpeech("a", "ru", "system", (i, s) -> audio(12001),
                transcript(line(0, 250), line(700, 950)), () -> 1.5);
        original(source, 0);
        SpeechPcm p = source.load(0);
        assertEquals(-77, p.samples[8000]);
        assertFalse(p.spoken[8001]);
    }

    @Test public void systemWaveRejectsMissingHeadersAndExtraUnpaddedBytes() throws Exception {
        assertEquals(120 * 24000, GoogleSpeech.wave(audio(120 * 24000)).length);
        byte[] blank = audio(6);
        ByteBuffer.wrap(blank).order(ByteOrder.LITTLE_ENDIAN).putInt(12, 123);
        assertThrows(IOException.class, () -> GoogleSpeech.wave(blank));
        byte[] odd = Arrays.copyOf(audio(1), 45);
        ByteBuffer.wrap(odd).order(ByteOrder.LITTLE_ENDIAN).putInt(36, 123).putInt(40, 1);
        assertThrows(IOException.class, () -> GoogleSpeech.wave(odd));
    }

    @Test public void anEdgeDemandIsBoundToTheOriginalLanguageEvenWhenTheCueMatches() throws Exception {
        var lines = transcript(line(0, 1500));
        var voice = new GoogleSpeech("a", "ru", "edge", null, lines, () -> 1);
        int[] polls = {0};
        assertNull(voice.load(0, () -> {
            if (++polls[0] == 1) return false;
            TranscriptSegment de = line(0, 1500);
            de.lang = "de";
            assertEquals(-1, GoogleSpeech.requestedIndex("a", transcript(de), "edge", "de"));
            assertEquals(-1, GoogleSpeech.requestedIndex("a", lines, "other", "ru"));
            assertEquals(0, GoogleSpeech.requestedIndex("a", lines, "edge", "ru"));
            return true;
        }));
    }

    @Test public void coldSeekSkipsExpiredCuesInLogarithmicTime() throws Exception {
        for (int count : new int[]{33, 1024, 65536}) {
            int[] reads = {0};
            var lines = new java.util.AbstractList<TranscriptSegment>() {
                public int size() { return count; }
                public TranscriptSegment get(int i) {
                    if (i < 0 || i >= count || ++reads[0] > 32)
                        throw new AssertionError("Seek read outside its bounded search");
                    return line(1000L * i, 1000L * (i + 1));
                }
            };
            int[] polls = {0};
            var voice = new GoogleSpeech("a", "ru", "system", (i,s) -> audio(50), lines, () -> 1);
            assertEquals(111, voice.load(count - 1, () -> {
                if (++polls[0] > 2) throw new AssertionError("Expired cue reached synthesis loop");
                return false;
            }).samples[0]);
            reads[0] = polls[0] = 0;
            assertFalse(voice.load(count, () -> {
                if (++polls[0] > 1) throw new AssertionError("Seek past final cue");
                return false;
            }).spoken[0]);
        }
    }

    @Test public void aPastCueWithNoReachableTailCannotBlockSynthesisOnSeek() throws Exception {
        var source = speech(2400, line(0, 800), line(1100, 1300));
        int[] checks = {0};
        TranscriptTranslator.onCheck = () -> checks[0]++;
        assertEquals(111, source.load(1).samples[2400]);
        assertEquals(1, checks[0]);
        source = speech(2400, line(0, 1000), line(1100, 1300));
        checks[0] = 0;
        assertEquals(111, source.load(1).samples[2400]);
        assertEquals(1, checks[0]);
    }

    @Test public void identicalCaptionStartsCannotCancelAnOtherwiseValidCue() throws Exception {
        int[] requests = {0};
        var lines = transcript(line(0, 500), line(0, 500));
        var source = new GoogleSpeech("a", "ru", "system", (i,s) -> {
            requests[0]++;
            return audio(200);
        }, lines, () -> 1);
        source.load(0);
        assertEquals(2, requests[0]);
        requests[0] = 0;
        source.update(transcript(line(2300, 2150), line(2700, 2700)));
        source.load(2);
        assertEquals(0, requests[0]);
    }

    @Test public void aFutureCueAtTheKnownVideoEndCannotBorrowTheEnding() throws Exception {
        for (long end : new long[]{1000, 1100}) {
            VideoInformation.length = 1000;
            var source = speech(9000, line(0, 250), line(end, end + 200));
            source.originalAudio().observe(ByteBuffer.allocate(48000), 250000, 24000, 1);
            SpeechPcm block = source.load(0);
            assertEquals(-77, block.samples[5999]);
            assertFalse(block.spoken[6000]);
        }
    }

    @Test public void aCachedClipShouldNotPollTheTranslatorOrAnotherVoice() throws Exception {
        var source = speech(2400, line(0, 2000));
        source.load(0);
        TranscriptTranslator.onCheck = () -> fail("Cached utterance was requested again");
        assertFalse(source.load(1).spoken[0]);
    }

    @Test public void aNewLanguageInThePendingCueCannotPublishAnOldFrame() throws Exception {
        var source = new GoogleSpeech("a", "ru", "edge", null, transcript(line(0,1000)), () -> 1);
        int[] reads = {0}, polls = {0};
        TtsCache.onRead = () -> assertEquals("stale cache read", 1, ++reads[0]);
        assertNull(source.load(0, () -> {
            if (++polls[0] == 2) {
                TranscriptSegment changed = line(0,1000);
                changed.text = "changed";
                source.update(transcript(changed));
            }
            return polls[0] > 2;
        }));
    }

    @Test public void theFirstCueCannotSpendSilencePastItsMidpoint() throws Exception {
        var source = speech(15600, line(400, 500));
        source.originalAudio().observe(ByteBuffer.allocate(24000), 0, 24000, 1);
        assertEquals(111, source.load(0).samples[3000]);
    }

    @Test public void changingThePreviousCueInvalidatesItsBorrowedGap() throws Exception {
        int[] n = {0};
        var lines = transcript(line(100, 200), line(600, 850));
        GoogleSpeech source = new GoogleSpeech("a", "ru", "system", (i,s) -> {
            if (i == 0) n[0]++;
            return audio(i == 0 ? 9600 : 12600);
        }, lines, () -> 1);
        source.originalAudio().observe(ByteBuffer.allocate(19200), 200000, 24000, 1);
        SpeechPcm block = source.load(0);
        assertEquals(111, block.samples[2400]);
        assertEquals(-77, block.samples[11999]);
        assertEquals(111, block.samples[12000]);
        source.load(4);
        TranscriptSegment changed = line(100,200);
        changed.text = "different";
        changed.lang = "de";
        source.update(transcript(changed, line(600,850)));
        block = source.load(0);
        assertEquals(111, block.samples[11112]);
        assertEquals(1, n[0]);
    }

    @Test public void changingThePreferredRateRecomputesOnlyAnUnstartedLine() throws Exception {
        double[] rate = {1};
        var source = new GoogleSpeech("a","ru","system",(i,s) -> audio(i == 0 ? 18000 : 3600),
                transcript(line(1000,1250),line(1800,1950)), () -> rate[0]);
        source.originalAudio().observe(ByteBuffer.allocate(12000), 999000, 24000, 1);
        source.originalAudio().observe(ByteBuffer.allocate(26400), 1250000, 24000, 1);
        source.load(0);
        rate[0] = 3;
        SpeechPcm second = source.load(1);
        assertEquals(23, second.samples[0]);
        assertEquals(-77, second.samples[17975]);
    }

    @Test public void recuttingAClipToALongerBudgetNeverAddsTrailingFrames() throws Exception {
        for (int n : new int[]{240, 12000}) {
            var source = speech(n, line(750, 1500));
            source.load(0);
            source.update(transcript(line(750, 1900)));
            SpeechPcm p = source.load(1);
            assertFalse(p.spoken[6000]);
            if (n > 6000) assertEquals(-77, p.samples[5999]);
            else assertFalse(p.spoken[0]);
        }
    }

    @Test public void aQuietLeadMustNotPullTheMiddleBeforeItsTarget() {
        short[] word = new short[14440];
        for (int i = 0; i < word.length; i++) word[i] = (short) (1 + i);
        int half = word.length / 2;
        // A 3610-sample lead leaves room for a natural first half. The
        // second half still has only 3610 samples until the video ends.
        short[] actual = SpeechPcm.fitDeadline(word, 10830, 7220);
        assertEquals(10830, actual.length);
        assertArrayEquals(Arrays.copyOf(word, half), Arrays.copyOf(actual, half));
        assertEquals(word[half], actual[half]);
        assertEquals(word[word.length - 1], actual[actual.length - 1]);
    }

    @Test public void synthesisRateLimitIsAppliedBeforeAHardDeadline() throws Exception {
        int count = 11875, budget = 7008;
        byte[] wav = audio(count);
        ByteBuffer data = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN);
        short[] raw = new short[count];
        for (int i = 0; i < count; i++) {
            raw[i] = (short) (1000 + (i * 71) % 2345);
            data.putShort(44 + 2 * i, raw[i]);
        }
        var voice = new GoogleSpeech("a","ru","system",(i,s) -> wav,
                transcript(line(0,budget / 24)), () -> 1.25);
        SpeechPcm tight = voice.load(0);
        assertEquals(raw[0], tight.samples[0]);
        assertEquals(raw[count - 1], tight.samples[budget - 1]);
        assertFalse(tight.spoken[budget]);
        voice.update(transcript(line(0, 330)));
        // At the hard deadline both halves fit exactly around the cue midpoint.
        int middle = raw.length / 2;
        short[] actual = voice.load(0).samples;
        assertArrayEquals(SpeechPcm.fit(Arrays.copyOf(raw, middle), 3960),
                Arrays.copyOf(actual, 3960));
        assertArrayEquals(SpeechPcm.fit(Arrays.copyOfRange(raw, middle, raw.length), 3960),
                Arrays.copyOfRange(actual, 3960, 7920));
        assertEquals(raw[middle - 1], actual[3959]);
        assertEquals(raw[middle], actual[3960]);
    }

    @Test public void aCancelledTranslationWaitMustObserveTheInterrupt() throws Exception {
        TranscriptTranslator.awaiting = true;
        var voice = speech(1000, line(0, 250));
        Thread.currentThread().interrupt();
        try {
            assertThrows(InterruptedException.class, () -> voice.load(0, () -> !Thread.currentThread().isInterrupted()));
        } finally {
            Thread.interrupted();
        }
    }


    private static Object clipValue(GoogleSpeech source, String name) throws Exception {
        var m = GoogleSpeech.class.getDeclaredField("recent");
        m.setAccessible(true);
        Object clip = ((java.util.Map<?,?>)m.get(source)).get(0);
        var field = clip.getClass().getDeclaredMethod(name);
        field.setAccessible(true);
        return field.invoke(clip);
    }

    @Test public void aRealGapRequiresANextCueStrictlyInsideTheVideo() throws Exception {
        for (long end : new long[]{0,500,599,600,601}) {
            VideoInformation.length = end;
            GoogleSpeech source = new GoogleSpeech("a", "ru", "system", (i, s) -> audio(i == 0 ? 7200 : 24),
                    transcript(line(100,300),line(600,800)), () -> 1.3);
            source.originalAudio().observe(ByteBuffer.allocate(14400),300000,24000,1);
            source.load(0);
            assertEquals(end == 0 || end > 600 ? 600L : 300L, clipValue(source,"deadline"));
        }
    }

    @Test public void neverTrimANonzeroLastSampleAtTheDitherThreshold() throws Exception {
        byte[] data = audio(2301);
        ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).putShort(data.length-2,(short)1);
        GoogleSpeech source = new GoogleSpeech("a","ru","system",(i,s)->data,
                transcript(line(30,180)), ()->1.1);
        SpeechPcm p = source.load(0);
        assertEquals(1,p.samples[30*24+2300]);
        assertFalse(p.spoken[30*24+2301]);
    }

    @Test public void aFractionalMillisecondOfBorrowedQuietRemainsReserved() throws Exception {
        for (int extra : new int[]{0,1,23,24,25,47,48,49}) {
            GoogleSpeech source = new GoogleSpeech("a","ru","system",(i,s)->audio(i==0 ? 7200+extra:60),
                    transcript(line(0,300),line(900,1000)),()->1);
            source.originalAudio().observe(ByteBuffer.allocate(28800),300000,24000,1);
            SpeechPcm p = source.load(0);
            for (int ms=299;ms<=304;ms++)
                assertEquals(ms>=300 && (ms-300)*24<extra,p.reserved(ms));
            assertEquals(-77,p.samples[7199+extra]);
            assertFalse(p.spoken[7200+extra]);
        }
    }

    @Test public void updatingOnlyTheClipDeadlineKeepsSentSamplesAndRefitsTheRest() throws Exception {
        int[] requests = {0};
        GoogleSpeech voice = new GoogleSpeech("a","ru","system",(i,s)->{
            requests[0]++;
            return audio(14400);
        },transcript(line(700,1600)),()->1);
        SpeechPcm previous = voice.load(0);
        short[] before = (short[])clipValue(voice,"data");
        short[] copy = before.clone();
        voice.update(transcript(line(700,1200)));
        SpeechPcm next = voice.load(1);
        assertEquals(1,requests[0]);
        assertEquals(-77,next.samples[4799]);
        assertFalse(next.spoken[4800]);
        assertEquals(111,previous.samples[700*24]);
        assertEquals(23,previous.samples[23999]);
        assertArrayEquals(copy,before);
        assertEquals(1200L,clipValue(voice,"deadline"));
        assertEquals(12000,((short[])clipValue(voice,"data")).length);
    }

    @Test public void aNewCueWithTheSameTextReplacesAnOldClipEvenAfterAnUnrelatedSeek() throws Exception {
        int[] requests={0};
        GoogleSpeech voice = new GoogleSpeech("a","ru","system",(i,s)->{
            requests[0]++;
            return audio(1680);
        },transcript(line(100,340)),()->1);
        voice.load(0);
        voice.load(8);
        voice.update(transcript(line(210,340)));
        SpeechPcm p = voice.load(0);
        assertEquals(2,requests[0]);
        assertEquals(111,p.samples[210*24]);
        assertFalse(p.spoken[100*24]);
        assertEquals(210L,clipValue(voice,"cue"));
    }

    @Test public void aShortFinalFormatHeaderOrOversizedChunkCannotBeRead() {
        for (int size : new int[]{-1,Integer.MIN_VALUE,Integer.MAX_VALUE,27}) {
            byte[] data = audio(1);
            ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).putInt(16,size);
            IOException ex = assertThrows(IOException.class,()->GoogleSpeech.wave(data));
            assertNotNull(ex.getMessage());
        }
        byte[] trailing = Arrays.copyOf(audio(1),46);
        ByteBuffer.wrap(trailing).order(ByteOrder.LITTLE_ENDIAN).putInt(40,0).putInt(36,0);
        assertThrows(IOException.class,()->GoogleSpeech.wave(trailing));
    }

    @Test public void lateCueCanUseOnlyTheObservedPartOfTheFollowingPause() throws Exception {
        for (int gap : new int[] {1, 19, 50, 99}) {
            GoogleSpeech source = new GoogleSpeech("a", "ru", "system",
                    (i, line) -> audio(i == 0 ? (101 + gap) * 24 : 96),
                    transcript(line(1100, 1200), line(1500, 1800)), () -> 1);
            source.originalAudio().observe(ByteBuffer.allocate(gap * 48), 1200000, 24000, 1);
            SpeechPcm result = source.load(1);
            int end = (200 + gap) * 24;
            assertEquals((100 + gap) * 24, ((short[]) clipValue(source, "data")).length);
            assertEquals(-77, result.samples[end - 1]);
            assertFalse(result.spoken[end]);
            assertTrue(result.reserved(199 + gap));
            assertFalse(result.reserved(200 + gap));
        }
    }

    @Test public void preserveEvenVeryWeakSpeechByUsingTheVerifiedPause() throws Exception {
        byte[] wave = audio(14400);
        ByteBuffer data = ByteBuffer.wrap(wave).order(ByteOrder.LITTLE_ENDIAN);
        for (int i = 0; i < 14400; i++) data.putShort(44 + 2 * i, (short) (i < 3500 ? 16000 : 2));
        GoogleSpeech source = new GoogleSpeech("a", "ru", "system", (i, line) -> i == 0 ? wave : audio(2400),
                transcript(line(100, 400), line(1000, 1100)), () -> 1);
        source.originalAudio().observe(ByteBuffer.allocate(24000), 400000, 24000, 1);
        SpeechPcm result = source.load(0);
        assertEquals(14400, ((short[]) clipValue(source, "data")).length);
        assertEquals(16000, result.samples[100 * 24 + 3499]);
        assertEquals(2, result.samples[400 * 24 - 1]);
        assertEquals(2, result.samples[700 * 24 - 1]);
        assertFalse(result.spoken[700 * 24]);
        assertTrue(result.reserved(400));
    }

    @Test public void equalClipStartCanBeReplannedWhenTheLimitChanges() throws Exception {
        int[] requests = {0};
        double[] rate = {1};
        GoogleSpeech source = new GoogleSpeech("a", "ru", "system", (i, line) -> {
            requests[0]++;
            return audio(i == 0 ? 9600 : 7200);
        }, transcript(line(1000, 1200), line(1500, 1700)), () -> rate[0]);
        source.originalAudio().observe(ByteBuffer.allocate(14400), 1200000, 24000, 1);
        source.load(1);
        source.load(0);
        rate[0] = 2;
        SpeechPcm result = source.load(1);
        assertEquals(1.5f, (float) clipValue(source, "rateLimit"), 0f);
        assertEquals(6400, ((short[]) clipValue(source, "data")).length);
        assertEquals(-77, result.samples[6399]);
        assertFalse(result.spoken[6400]);
    }

    @Test public void aColdSeekCanFinishOnlyTheSameActiveFetchInsideTheStallBudget() {
        var cue = line(105000,111000);
        var voice = new GoogleSpeech("a","ru","edge",null,transcript(cue),()->1);
        long retry = 12_000_000_000L, limit = 16_000_000_000L;
        assertTrue(voice.waitForEdge(retry-1,0,cue));
        assertFalse(voice.waitForEdge(retry,0,cue));
        TtsPrefetcher.active = new EdgeFetchQueue.Job(1,"a",0,105000,"edge","ru", cue.text);
        TtsPrefetcher.activeText = cue.text;
        assertTrue(voice.waitForEdge(retry,0,cue));
        assertTrue(voice.waitForEdge(limit-1,0,cue));
        assertFalse(voice.waitForEdge(limit,0,cue));
        assertFalse(voice.waitForEdge(retry,1,cue));
        assertFalse(voice.waitForEdge(retry,0,line(105001,111000)));
        TtsPrefetcher.rejected = true;
        assertFalse(voice.waitForEdge(0, 0, cue));
        assertFalse(voice.waitForEdge(retry, 0, cue));
        TtsPrefetcher.rejected = false;
        TtsPrefetcher.activeText = "replacement";
        assertFalse(voice.waitForEdge(retry,0,cue));
    }

    @Test public void reclaimOnlyExactSilenceBeforeSpeedingUp() throws Exception {
        short[] raw = new short[12000];
        Arrays.fill(raw, (short) 5);
        Arrays.fill(raw, 1000, 4000, (short) 0);
        Arrays.fill(raw, 6000, 9000, (short) 0);
        assertSame(raw, GoogleSpeech.reclaimSilence(raw, 12000));
        assertEquals(11760, GoogleSpeech.reclaimSilence(raw, 8000).length);
        assertEquals(11760, GoogleSpeech.reclaimSilence(raw, 7839).length);
        short[] compact = GoogleSpeech.reclaimSilence(raw, 7840);
        assertEquals(11760, compact.length);
        assertArrayEquals(Arrays.copyOf(raw, 1000), Arrays.copyOf(compact, 1000));
        assertArrayEquals(Arrays.copyOfRange(raw, 4000, 6000), Arrays.copyOfRange(compact, 3880, 5880));
        assertArrayEquals(Arrays.copyOfRange(raw, 9000, 12000), Arrays.copyOfRange(compact, 8760, 11760));
        raw[7000] = 1;
        assertEquals(11880, GoogleSpeech.reclaimSilence(raw, 7840).length);
        assertEquals(1, raw[7000]);
        byte[] data = audio(12000);
        Arrays.fill(data, 44 + 4000 * 2, 44 + 7360 * 2, (byte) 0);
        GoogleSpeech voice = new GoogleSpeech("a", "ru", "system", (i, line) -> data,
                transcript(line(0, 320)), () -> 1.5);
        SpeechPcm out = voice.load(0);
        assertEquals(111, out.samples[0]);
        assertEquals(-77, out.samples[7679]);
        assertFalse(out.spoken[7680]);
        assertTrue(out.compressed(0, 7680));
    }

    @Test public void recoverPrecedingDigitalPauseBeforeFittingTheNextLine() {
        short[] a = new short[24000], b = new short[26400];
        Arrays.fill(a, (short) 100);
        Arrays.fill(a, 1200, 6480, (short) 0);
        a[23999] = -1;
        Arrays.fill(b, (short) 201);
        var cues = List.of(new PreparedSpeech.Cue(0, 24000, a),
                new PreparedSpeech.Cue(24000, 48000, b));
        var plan = PreparedSpeech.prepare(cues, 0, 48000, true, () -> false);
        assertNotNull(plan);
        SpeechPcm first = plan.load(0), second = plan.load(1);
        assertFalse(first.compressed(0, 24000));
        assertFalse(second.compressed(0, 24000));
        assertEquals(0, first.samples[4079]);
        assertEquals(100, first.samples[4080]);
        assertEquals(-1, first.samples[21599]);
        assertEquals(201, first.samples[21600]);
        assertEquals(201, second.samples[23999]);
    }

    @Test public void useOnlyTheSafePartOfTheBedBeforeOneTerminalCue() throws Exception {
        VideoInformation.length = 1000;
        for (boolean edge : new boolean[]{true, false}) {
            int samples = 18 * 576;
            TtsCache.audio = edge ? new byte[18 * 144] : null;
            if (edge) Arrays.fill(TtsCache.audio, (byte) 117);
            GoogleSpeech voice = new GoogleSpeech("a", "ru", edge ? "edge" : "system",
                    edge ? null : (i, line) -> audio(samples),
                    transcript(line(750, 1000)), () -> 1.5);
            try {
                ByteBuffer packet = ByteBuffer.allocate(150 * 48).order(ByteOrder.LITTLE_ENDIAN);
                for (int i = 0; i < 150 * 24; i++) {
                    packet.putShort((short) (i < 50 * 24 ? 1100 : 0));
                }
                voice.originalAudio().observe(packet.flip(), 600000, 24000, 1);
                SpeechPcm out = voice.load(0);
                assertFalse(out.spoken[15815]);
                assertEquals(edge ? 117 : 111, out.samples[15816]);
                assertEquals(edge ? 117 : -77, out.samples[23999]);
                assertEquals(1, out.ending.atEntry(17088, () -> false).length);
                assertEquals(1, out.ending.atEntry(17089, () -> false).length);
            } finally {
                voice.close();
            }
        }
    }

    @Test public void neverBorrowUnobservedTimeBeforeTheSecondCue() throws Exception {
        VideoInformation.length = 2000;
        GoogleSpeech voice = new GoogleSpeech("a", "ru", "system",
                (i, line) -> audio(i == 0 ? 18000 : 27000),
                transcript(line(0, 900), line(1000, 2000)), () -> 1.5);
        try {
            SpeechPcm a = voice.load(0), b = voice.load(1);
            assertFalse(a.spoken[20999]);
            assertFalse(a.spoken[21000]);
            assertEquals(111, b.samples[0]);
            assertEquals(-77, b.samples[23999]);
            assertFalse(a.compressed(0, 24000));
            assertTrue(b.compressed(0, 24000));
        } finally {
            voice.close();
        }
    }

    @Test public void keepInteriorNoiseAndBothSidesOfDigitalSilence() {
        short[] data = new short[14400];
        Arrays.fill(data, 0, 2400, (short) 511);
        data[7200] = 1;
        Arrays.fill(data, 12000, 14400, (short) -511);
        short[] unchanged = data.clone();
        var cue = new PreparedSpeech.Cue(0, 12000, data);
        var plan = PreparedSpeech.prepare(List.of(cue), 0, 12000, true, () -> false);
        assertNotNull(plan);
        SpeechPcm first = plan.load(0);
        assertFalse(first.compressed(0, 12000));
        assertEquals(511, first.samples[2399]);
        assertEquals(1, first.samples[5280]);
        assertEquals(-511, first.samples[11999]);
        assertFalse(first.spoken[12000]);
        assertArrayEquals(unchanged, data);
    }

    @Test public void coldLeadOnAPartialBedCrossesTheNextSecond() throws Exception {
        VideoInformation.length = 1400;
        for (boolean edge : new boolean[]{false, true}) {
            int n = edge ? 22 * 576 : 12600;
            TtsCache.audio = edge ? new byte[22 * 144] : null;
            if (edge) Arrays.fill(TtsCache.audio, (byte) 117);
            GoogleSpeech src = new GoogleSpeech("a", "ru", edge ? "edge" : "system",
                    edge ? null : (i, line) -> audio(n), transcript(line(1100, 1400)), () -> 1.5);
            try {
                ByteBuffer bed = ByteBuffer.allocate(300 * 48).order(ByteOrder.LITTLE_ENDIAN);
                for (int i = 0; i < 300 * 24; i++) bed.putShort((short) (i < 50 * 24 ? 640 : 0));
                src.originalAudio().observe(bed.flip(), 800000, 24000, 1);
                SpeechPcm a = src.load(0), b = src.load(1);
                int start = 26400 - (n - 7200) / 2;
                assertFalse(a.spoken[start - 1]);
                assertEquals(edge ? 117 : 111, a.samples[start]);
                assertEquals(edge ? 117 : -77, b.samples[9599]);
                assertFalse(b.spoken[9600]);
                assertTrue(a.compressed(start, 24000));
                assertTrue(b.compressed(0, 9600));
                assertSame(a.ending, b.ending);
                SpeechPcm[] cold = a.ending.atEntry(23800, () -> false);
                assertEquals(2, cold.length);
                assertEquals(edge ? 117 : 111, cold[0].samples[23800]);
                assertEquals(edge ? 117 : -77, cold[1].samples[9599]);
            } finally {
                src.close();
            }
        }
    }

    @Test public void useTheObservedPauseOnceBetweenPlannedVoices() throws Exception {
        VideoInformation.length = 2000;
        for (int observed : new int[]{0, 1, 149, 150, 200}) {
            GoogleSpeech src = new GoogleSpeech("a", "ru", "system", (i, line) -> audio(i == 0 ? 22800 : 18000),
                    transcript(line(0, 800), line(1000, 2000)), () -> 1.5);
            try {
                if (observed > 0)
                    src.originalAudio().observe(ByteBuffer.allocate(observed * 48), 800000, 24000, 1);
                SpeechPcm first = src.load(0), last = src.load(1);
                int stop = Math.min(950, 800 + observed) * 24;
                assertEquals(-77, first.samples[stop - 1]);
                assertFalse(first.spoken[stop]);
                assertEquals(observed < 150, first.compressed(0, stop));
                assertEquals(111, last.samples[0]);
            } finally {
                src.close();
            }
        }
        var a = new PreparedSpeech.Cue(0, 19200, new short[22800], 24001);
        var b = new PreparedSpeech.Cue(24000, 48000, new short[18000]);
        assertThrows(IllegalArgumentException.class, () -> PreparedSpeech.plan(List.of(a, b), 0, 48000));
    }

    @Test public void revisitTheGapAfterCrossingTheHardLimit() {
        short[] data = new short[15000];
        Arrays.fill(data, 0, 2000, (short) 400);
        Arrays.fill(data, 10880, data.length, (short) -402);
        data[1999] = 1;
        data[10880] = -1;
        var line = new PreparedSpeech.Cue(0, 9000, data);
        var plan = PreparedSpeech.prepare(List.of(line), 0, 9000, true, () -> false);
        assertNotNull(plan);
        SpeechPcm block = plan.load(0);
        assertFalse(block.compressed(0, 9000));
        assertEquals(1, block.samples[1999]);
        for (int i = 2000; i < 4880; i++) assertEquals(0, block.samples[i]);
        assertEquals(-1, block.samples[4880]);
        assertEquals(-402, block.samples[8999]);
        assertFalse(block.spoken[9000]);
    }

    @Test public void refundUnusedPauseAfterTheEarlierVoiceFits() {
        short[] first = new short[18000], last = new short[15000];
        Arrays.fill(first, 0, 931, (short) 321);
        Arrays.fill(first, 11811, first.length, (short) -321);
        Arrays.fill(last, 0, 931, (short) 1);
        Arrays.fill(last, 13811, last.length, (short) -1);
        var a = new PreparedSpeech.Cue(0, 8000, first);
        var b = new PreparedSpeech.Cue(8000, 16000, last);
        var plan = PreparedSpeech.prepare(List.of(a, b), 0, 16000, true, () -> false);
        assertNotNull(plan);
        SpeechPcm out = plan.load(0);
        assertArrayEquals(SpeechPcm.compactPause(last, 7000), Arrays.copyOfRange(out.samples, 8000, 16000));
        assertEquals(-1, out.samples[15999]);
        assertFalse(out.spoken[16000]);
        assertFalse(out.compressed(8000, 16000));
    }

    @Test public void captionVisibilityMayOutliveThePlayer() throws Exception {
        VideoInformation.length = 3000;
        for (long captionEnd : new long[]{3000, 3001, 4500}) {
            var voice = new GoogleSpeech("a", "ru", "system",
                    (i, line) -> audio(i == 0 ? 24000 : 40000),
                    transcript(line(0, 2000), line(2000, captionEnd)), () -> 1.5);
            try {
                SpeechPcm first = voice.load(1), last = voice.load(2);
                assertNotNull(first.ending);
                assertSame(first.ending, last.ending);
                assertFalse(first.spoken[8000]);
                assertEquals(111, last.samples[0]);
                assertEquals(-77, last.samples[23999]);
                assertTrue(last.compressed(0, 24000));
                assertFalse(voice.load(3).spoken[0]);
            } finally {
                voice.close();
            }
        }
    }

    @Test public void planEndingOnTheDecoderPacketTimeline() throws Exception {
        for (int remainder : new int[]{0, 1, 3, 10, 19}) {
            int stop = 2007;
            VideoInformation.length = stop + remainder;
            var voice = new GoogleSpeech("a", "ru", "system",
                    (i, line) -> audio(i == 0 ? 24000 : 30000),
                    transcript(line(7, 1100), line(1100, 2120)), () -> 1.5);
            try {
                Object decoder = new Object();
                OriginalAudio audio = voice.originalAudio();
                ByteBuffer a = ByteBuffer.allocate(3840).order(ByteOrder.LITTLE_ENDIAN);
                ByteBuffer b = ByteBuffer.allocate(3840).order(ByteOrder.LITTLE_ENDIAN);
                audio.decoded(decoder, a, 7000, true);
                assertEquals(VideoInformation.length, audio.planningDeadline(VideoInformation.length));
                audio.decoded(decoder, b, 27000, false);
                assertEquals(stop, audio.planningDeadline(VideoInformation.length));
                assertEquals(0, audio.confirmedEnd());
                assertNotNull(voice.load(0).ending);
                SpeechPcm out = voice.load(2);
                assertEquals(-77, out.samples[167]);
                assertFalse(out.spoken[168]);
                audio.decoded(decoder, a, 47000, true);
                assertEquals(VideoInformation.length, audio.planningDeadline(VideoInformation.length));
            } finally {
                voice.close();
            }
        }
    }

    @Test public void partialDecoderPacketWinsOverAnEstimate() {
        var audio = new OriginalAudio();
        Object decoder = new Object();
        ByteBuffer a = ByteBuffer.allocate(3840).order(ByteOrder.LITTLE_ENDIAN);
        ByteBuffer b = ByteBuffer.allocate(3840).order(ByteOrder.LITTLE_ENDIAN);
        ByteBuffer shortPacket = ByteBuffer.allocate(9 * 192).order(ByteOrder.LITTLE_ENDIAN);
        audio.decoded(decoder, a, 0, true);
        audio.decoded(decoder, b, 20000, false);
        assertEquals(40, audio.planningDeadline(53));
        audio.decoded(decoder, shortPacket, 40000, false);
        assertEquals(53, audio.planningDeadline(53));
        audio.finished(decoder);
        assertEquals(53, audio.planningDeadline(53));
        audio.observe(a, 0, 48000, 2);
        assertEquals(49, audio.confirmedEnd());
        assertEquals(49, audio.planningDeadline(53));
    }
    @Test public void recoverAnEarlyMiddleWithoutMovingTheLastWord() {
        short[] a = new short[18000], b = new short[18000];
        Arrays.fill(a, (short) 111);
        Arrays.fill(b, (short) -77);
        var lines = List.of(new PreparedSpeech.Cue(0, 15000, a),
                new PreparedSpeech.Cue(15000, 26000, b));
        var fitted = PreparedSpeech.prepare(lines, 0, 26000, true, () -> false);
        assertNotNull(fitted);
        SpeechPcm first = fitted.load(0), last = fitted.load(1);
        assertEquals(111, first.samples[13499]);
        assertEquals(-77, first.samples[13500]);
        assertEquals(-77, last.samples[1999]);
        assertFalse(last.spoken[2000]);
        assertFalse(fitted.missedLead(13500));
        assertTrue(fitted.missedLead(13501));
        assertEquals(2, fitted.atEntry(14000, () -> false).length);
        assertEquals(2, fitted.atEntry(14001, () -> false).length);
    }

    @Test public void respectPauseAndMiddleWhenShiftingAnUnissuedBoundary() {
        short[] voice = new short[18000];
        for (int gap : new int[]{0, 1, 499, 500, 501}) {
            var group = List.of(new PreparedSpeech.Cue(2000, 13000, voice, 13000 + gap),
                    new PreparedSpeech.Cue(15000, 26000, voice));
            var slots = new PreparedSpeech.Slot[]{
                    new PreparedSpeech.Slot(0, 13000), new PreparedSpeech.Slot(13000, 13000)};
            PreparedSpeech.center(group, slots);
            int boundary = 13000 + Math.min(gap, 500);
            assertEquals(boundary, slots[0].length());
            assertEquals(boundary, slots[1].start());
            assertEquals(26000 - boundary, slots[1].length());
        }
    }

    @Test public void neverSpendAnAmbiguousGapInsideATerminalGroup() throws Exception {
        VideoInformation.length = 2000;
        for (short level : new short[]{0, 1, -1, 48, 1200}) {
            var voice = new GoogleSpeech("a", "ru", "system",
                    (i, line) -> audio(i == 0 ? 18000 : 39600),
                    transcript(line(0, 750), line(1000, 2000)), () -> 1.5);
            try {
                ByteBuffer gap = ByteBuffer.allocate(250 * 192).order(ByteOrder.LITTLE_ENDIAN);
                gap.putShort(gap.limit() - 4, level);
                gap.putShort(gap.limit() - 2, (short) -level);
                voice.originalAudio().observe(gap, 750000, 48000, 2);
                SpeechPcm a = voice.load(0), b = voice.load(1);
                assertEquals(-77, a.samples[17999]);
                if (level == 0) assertEquals(111, a.samples[18000]);
                else {
                    for (int i = 18000; i < 24000; i++) assertFalse(a.spoken[i]);
                    assertEquals(111, b.samples[0]);
                }
                assertEquals(-77, b.samples[23999]);
            } finally {
                voice.close();
            }
        }
    }
}

// Codec boundary only. Android exercises the production MP3 decoder.
final class YandexSpeech {
    interface Input { int read(long pos, byte[] out, int start, int count) throws IOException; }
    private final Input input;
    private final long length;
    private long next;
    static int open;

    YandexSpeech(Input input, long length) {
        this.input = input;
        this.length = length;
        open++;
    }

    // Each artificial 144-byte frame carries one sample marker.
    SpeechPcm load(long second) throws IOException {
        if (second != next++ || second * 24000 >= length / 144 * 576)
            throw new IOException("Outside encoded frames");
        SpeechPcm block = new SpeechPcm(second, true);
        byte[] marker = new byte[2];
        for (int i = 0; i < block.samples.length;) {
            long sample = second * 24000 + i;
            long offset = sample / 576 * 144;
            if (offset >= length) break;
            if (input.read(offset, marker, 1, 1) != 1 || marker[1] < 0) throw new IOException("Invalid marker");
            int end = Math.min(block.samples.length, i + 576 - (int) (sample % 576));
            Arrays.fill(block.samples, i, end, (short) marker[1]);
            i = end;
        }
        return block;
    }

    void close() { open--; }
}
