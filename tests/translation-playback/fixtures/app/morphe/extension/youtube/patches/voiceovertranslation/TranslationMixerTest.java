package app.morphe.extension.youtube.patches.voiceovertranslation;

import static org.junit.Assert.*;

import android.media.AudioTrack;
import app.morphe.extension.youtube.shared.VideoInformation;
import app.morphe.extension.youtube.settings.Settings;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import app.morphe.extension.shared.utils.Utils;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class TranslationMixerTest {
    private final AudioTrack track = new AudioTrack();
    private final Object sink = new Object();
    private final ByteBuffer input = ByteBuffer.allocateDirect(3840).order(ByteOrder.LITTLE_ENDIAN);
    private final TranslationMixer.Source source = new TranslationMixer.Source() {
        public SpeechPcm load(long second) {
            SpeechPcm data = new SpeechPcm(second);
            Arrays.fill(data.spoken, true);
            Arrays.fill(data.samples, (short) 123);
            return data;
        }
        public void close() {}
    };

    @Before public void before() throws Exception {
        new TranslationPlaybackControllerTest().before();
        VideoInformation.id = "a";
        VideoInformation.time = 3525000;
        input.putShort(0, (short) 9);
    }

    @After public void stop() {
        TranslationMixer.stop(source);
    }

    private ByteBuffer submit(long pts) throws Exception {
        for (int i = 0; i < 250; i++) {
            if (!TranslationMixer.waitForSpeech(sink, input, pts, track))
                return TranslationMixer.buffer(input);
            Thread.sleep(2);
        }
        throw new AssertionError("Audio was never released");
    }

    @Test public void enableDuringPausePreservesThePartiallyConsumedInput() throws Exception {
        long pts = 3525001000L;
        ByteBuffer partial = submit(pts);
        assertSame(input, partial);
        partial.position(192);
        TranslationMixer.start(source, "a", 0, 1, () -> fail("Unexpected fallback"));
        assertSame(partial, submit(pts));
        assertEquals(192, partial.position());
        partial.position(0);
        ByteBuffer translated = submit(pts + 20000);
        assertNotSame(input, translated);
        assertEquals(123, translated.getShort(0));
        assertEquals(9, input.getShort(0));
    }

    @Test public void disableAndReenableCannotReplaceAnAcceptedBuffer() throws Exception {
        long pts = 1003525001000L;
        TranslationMixer.start(source, "a", 0, 1, () -> fail("Unexpected fallback"));
        ByteBuffer partial = submit(pts);
        assertNotSame(input, partial);
        partial.position(320);
        TranslationMixer.stop(source);
        assertSame(partial, submit(pts));
        assertEquals(320, partial.position());
        ByteBuffer original = submit(pts + 20000);
        assertSame(input, original);
        TranslationMixer.start(source, "a", 0, 1, () -> fail("Unexpected fallback"));
        assertSame(original, submit(pts + 20000));
        assertNotSame(input, submit(pts + 40000));
    }

    private static final class SlowSource implements TranslationMixer.Source {
        final CountDownLatch started = new CountDownLatch(1);
        final CountDownLatch release = new CountDownLatch(1);
        final CountDownLatch closed = new CountDownLatch(1);
        boolean broken;
        public SpeechPcm load(long second) throws Exception {
            if (second == 3525) {
                started.countDown();
                release.await();
                if (broken) throw new java.io.IOException("range unavailable");
            }
            SpeechPcm data = new SpeechPcm(second);
            Arrays.fill(data.spoken, true);
            Arrays.fill(data.samples, (short) second);
            return data;
        }
        public void close() { closed.countDown(); }
    }

    private void ageWait(long millis) throws Exception {
        var current = TranslationMixer.class.getDeclaredField("current");
        current.setAccessible(true);
        var waiting = TranslationMixer.class.getDeclaredField("waitingSince");
        waiting.setAccessible(true);
        waiting.setLong(current.get(null), System.nanoTime() - millis * 1000000L);
    }

    @Test public void slowRangeKeepsTheFirstBufferOnTheSharedTimeline() throws Exception {
        SlowSource slow = new SlowSource();
        TranslationMixer.start(slow, "a", 0, 1, () -> fail("Premature fallback"));
        try {
            assertTrue(slow.started.await(1, TimeUnit.SECONDS));
            assertTrue(TranslationMixer.waitForSpeech(sink, input, 3525001000L, track));
            ageWait(7200);
            assertTrue(TranslationMixer.waitForSpeech(sink, input, 3525001000L, track));
            assertEquals(0, input.position());
            Utils.drain();
            slow.release.countDown();
            assertEquals(3525, submit(3525001000L).getShort(0));
        } finally {
            TranslationMixer.stop(slow);
        }
    }

    @Test public void failedOldRangeCannotCancelANewerSeek() throws Exception {
        SlowSource slow = new SlowSource();
        slow.broken = true;
        TranslationMixer.start(slow, "a", 0, 1, () -> fail("Stale fallback"));
        try {
            assertTrue(slow.started.await(1, TimeUnit.SECONDS));
            assertTrue(TranslationMixer.waitForSpeech(sink, input, 1200001000L, track));
            slow.release.countDown();
            assertEquals(1200, submit(1200001000L).getShort(0));
            Utils.drain();
        } finally {
            TranslationMixer.stop(slow);
        }
    }

    @Test public void realErrorOrHungWorkerReleasesPlaybackOnce() throws Exception {
        for (boolean broken : new boolean[]{true, false}) {
            SlowSource slow = new SlowSource();
            slow.broken = broken;
            int[] failures = {0};
            TranslationMixer.start(slow, "a", 0, 1, () -> failures[0]++);
            try {
                assertTrue(slow.started.await(1, TimeUnit.SECONDS));
                assertTrue(TranslationMixer.waitForSpeech(sink, input, 3525001000L, track));
                if (broken) {
                    slow.release.countDown();
                    assertTrue(slow.closed.await(1, TimeUnit.SECONDS));
                } else {
                    ageWait(20000);
                    assertFalse(TranslationMixer.waitForSpeech(sink, input, 3525001000L, track));
                }
                Utils.drain();
                assertEquals(1, failures[0]);
                assertFalse(TranslationMixer.active(slow));
            } finally {
                TranslationMixer.stop(slow);
            }
        }
    }

    @Test public void speculativeFailureDoesNotDiscardPlayableAudio() throws Exception {
        CountDownLatch firstFailure = new CountDownLatch(1);
        TranslationMixer.Source intermittent = new TranslationMixer.Source() {
            public SpeechPcm load(long second) throws Exception {
                if (second == 3526 && firstFailure.getCount() != 0) {
                    firstFailure.countDown();
                    throw new java.io.IOException("prefetch failed");
                }
                return source.load(second);
            }
            public void close() {}
        };
        TranslationMixer.start(intermittent, "a", 0, 1, () -> fail("Failed prefetch"));
        try {
            assertTrue(firstFailure.await(1, TimeUnit.SECONDS));
            assertEquals(123, submit(3525001000L).getShort(0));
            // The last half of this buffer needs the next second.
            assertEquals(123, submit(3525990000L).getShort(3000));
            Utils.drain();
        } finally {
            TranslationMixer.stop(intermittent);
        }
    }

    @Test public void historyResumeHoldsFirstBufferBeforeTheUiClockCatchesUp() throws Exception {
        Settings.VOT_ENABLED.value = true;
        Settings.VOT_AUTO_TRANSLATE.value = true;
        Settings.VOT_PAUSE_VIDEO_WHILE_PREPARING_TRANSLATION.value = true;
        TranslationPlaybackController.initialize(new Object());
        VoiceOverTranslationPatch.pending = "a";
        TranslationPlaybackController.newVideoLoaded("a");
        Utils.drain();
        long pts = 1000159001000L;
        assertTrue(TranslationPlaybackController.holdingAudio());
        assertTrue(TranslationMixer.waitForSpeech(sink, input, pts, track));
        assertEquals(0, input.position());
        TranslationMixer.start(source, "a", 0, 1, () -> fail("Unexpected fallback"));
        TranslationPlaybackController.ready(TranslationPlaybackState.YANDEX, "a");
        assertEquals(123, submit(pts).getShort(0));
    }

    @Test public void aSecondSeekDoesNotQueueBehindObsoleteTranslationOrEdgeAudio() throws Exception {
        for (boolean awaiting : new boolean[]{true, false}) {
            TranscriptSegment line = new TranscriptSegment();
            line.startMs = 159000;
            line.endMs = 160000;
            VideoInformation.time = line.startMs;
            TranscriptTranslator.awaiting = awaiting;
            TtsCache.audio = null;
            CountDownLatch enteredWait = new CountDownLatch(1);
            TtsPrefetcher.waiting = TranscriptTranslator.waiting = enteredWait;
            var audio = new GoogleSpeech("a", "ru", "edge", null, java.util.List.of(line), () -> 1);
            TranslationMixer.start(audio, "a", 0, 1, () -> fail("Superseded request"));
            try {
                assertTrue(enteredWait.await(1, TimeUnit.SECONDS));
                assertNotSame(input, submit(awaiting ? 2220001000L : 3050001000L));
                assertTrue(TranslationMixer.active(audio));
            } finally {
                TranslationMixer.stop(audio);
                TranscriptTranslator.awaiting = false;
                TtsPrefetcher.waiting = TranscriptTranslator.waiting = null;
            }
        }
    }

    @Test public void aPauseOrSeekIsNotProofOfAMissingSink() throws Exception {
        TranslationMixer.start(source, "a", 0, 1, () -> fail("Premature fallback"));
        for (int p = 0; p < 5000; p += 500) TranslationMixer.onProgress(p);
        VideoInformation.playing = true;
        TranslationMixer.onProgress(0);
        TranslationMixer.onProgress(159000);
        TranslationMixer.onProgress(159500);
        TranslationMixer.onProgress(20000);
        TranslationMixer.onProgress(21000);
        TranslationMixer.onProgress(22000);
        Utils.drain();
        assertEquals(123, submit(22001000L).getShort(0));
        for (int p = 23000; p < 30000; p += 500) TranslationMixer.onProgress(p);
        Utils.drain();
        assertTrue(TranslationMixer.active(source));
    }

    @Test public void unsupportedRouteFallsBackOnlyAfterContinuousPlayback() {
        int[] failures = {0};
        TranslationMixer.start(source, "a", 0, 1, () -> failures[0]++);
        VideoInformation.playing = true;
        for (int p = 159000; p < 162000; p += 500) TranslationMixer.onProgress(p);
        Utils.drain();
        assertTrue(TranslationMixer.active(source));
        TranslationMixer.onProgress(162000);
        Utils.drain();
        assertEquals(1, failures[0]);
        assertFalse(TranslationMixer.active(source));
    }

    @Test public void aTrimmedOpeningMustNotSkipTheFirstConsonant() throws Exception {
        VideoInformation.time = 0;
        SpeechPcm raw = new SpeechPcm(0);
        Arrays.fill(raw.spoken, true);
        for (int i = 324; i < 504; i++) raw.samples[i] = (short) (i + 100);
        raw.samples[3000] = 303;
        raw.samples[5000] = 505;
        TranslationMixer.Source opening = new TranslationMixer.Source() {
            public SpeechPcm load(long second) { return second == 0 ? raw : new SpeechPcm(second); }
            public void close() {}
        };
        TranslationMixer.start(opening, "a", 0, 1, () -> fail("Unexpected fallback"));
        try {
            input.limit(648 * 4);
            submit(0);
            input.clear();
            ByteBuffer adjusted = submit(21000);
            for (int i = 0; i < 180; i++) assertEquals(424 + i, adjusted.getShort(i * 8));
            assertEquals(0, raw.samples[504]);
            assertSame(adjusted, submit(21000));
            for (int i = 41; i < 201; i += 20) submit(i * 1000L);
            assertEquals(505, submit(201000).getShort((5000 - 201 * 24) * 8));
            assertEquals(0, submit(21000).getShort(0));
        } finally {
            TranslationMixer.stop(opening);
        }
    }

    private void beginHeldVideo() {
        Settings.VOT_ENABLED.value = true;
        Settings.VOT_AUTO_TRANSLATE.value = true;
        Settings.VOT_PAUSE_VIDEO_WHILE_PREPARING_TRANSLATION.value = true;
        TranslationPlaybackController.initialize(sink);
        VoiceOverTranslationPatch.pending = "a";
        TranslationPlaybackController.newVideoLoaded("a");
        Utils.drain();
        assertTrue(TranslationPlaybackController.holdingAudio());
    }

    private static class WithOriginal implements TranslationMixer.Source {
        final OriginalAudio audio = new OriginalAudio();
        public OriginalAudio originalAudio() { return audio; }
        public SpeechPcm load(long second) { return new SpeechPcm(second); }
        public void close() {}
    }

    private static ByteBuffer packet() {
        return ByteBuffer.allocateDirect(3840).order(ByteOrder.LITTLE_ENDIAN);
    }

    @Test public void heldOpeningRetainsOnlyVerifiedDecoderLookahead() throws Exception {
        beginHeldVideo();
        VideoInformation.time = 0;
        Object decoder = new Object();
        ByteBuffer second = packet();
        TranslationMixer.decoded(decoder, input, 1000000021000L, true);
        TranslationMixer.decoded(decoder, second, 1000000041000L, false);
        TranslationMixer.finished(decoder);
        assertTrue(TranslationMixer.waitForSpeech(sink, input, 21000, track));
        WithOriginal speech = new WithOriginal();
        TranslationMixer.start(speech, "a", 1, 1, () -> fail("Unexpected fallback"));
        try {
            assertEquals(21, speech.audio.quietUntil(21, 61));
            TranslationPlaybackController.ready(TranslationPlaybackState.YANDEX, "a");
            submit(21000);
            assertEquals(61, speech.audio.quietUntil(21, 61));
            assertEquals(61, speech.audio.confirmedEnd());
            assertEquals(0, second.position());
        } finally { TranslationMixer.stop(speech); }
    }

    @Test public void anotherVideoCannotInheritTheHeldPackets() {
        beginHeldVideo();
        TranslationMixer.decoded(sink, input, 21000, true);
        TranslationMixer.decoded(sink, packet(), 41000, false);
        WithOriginal speech = new WithOriginal();
        TranslationMixer.start(speech, "b", 1, 1, () -> fail("Unexpected fallback"));
        try {
            speech.audio.observe(input, 21000, 48000, 2);
            assertEquals(41, speech.audio.quietUntil(21, 61));
        } finally { TranslationMixer.stop(speech); }
    }

    @Test public void matchingPtsWithoutTheSameBufferCannotAuthorizeAnEarlyLine() {
        beginHeldVideo();
        TranslationMixer.decoded(sink, input, 21000, true);
        TranslationMixer.decoded(sink, packet(), 41000, false);
        WithOriginal speech = new WithOriginal();
        TranslationMixer.start(speech, "a", 1, 1, () -> fail("Unexpected fallback"));
        try {
            speech.audio.observe(input.duplicate().order(ByteOrder.LITTLE_ENDIAN), 21000, 48000, 2);
            assertEquals(41, speech.audio.quietUntil(21, 61));
        } finally { TranslationMixer.stop(speech); }
    }

    @Test public void sameVideoWithAnotherPlayerCannotReuseTheOldDecoderQueue() {
        beginHeldVideo();
        TranslationMixer.decoded(sink, input, 21000, true);
        TranslationMixer.decoded(sink, packet(), 41000, false);
        TranslationPlaybackController.initialize(new Object());
        WithOriginal speech = new WithOriginal();
        TranslationMixer.start(speech, "a", 1, 1, () -> fail("Unexpected fallback"));
        try {
            speech.audio.observe(input, 21000, 48000, 2);
            assertEquals(41, speech.audio.quietUntil(21, 61));
        } finally { TranslationMixer.stop(speech); }
    }

    @Test public void noOpeningQueueWhileTranslationIsOff() {
        TranslationMixer.decoded(sink, input, 21000, true);
        TranslationMixer.decoded(sink, packet(), 41000, false);
        beginHeldVideo();
        WithOriginal speech = new WithOriginal();
        TranslationMixer.start(speech, "a", 1, 1, () -> fail("Unexpected fallback"));
        try {
            speech.audio.observe(input, 21000, 48000, 2);
            assertEquals(41, speech.audio.quietUntil(21, 61));
        } finally { TranslationMixer.stop(speech); }
    }

    @Test public void aKnownPacketBeforeTrackCreationDoesNotWaitForAnUnrelatedLine() throws Exception {
        awaitUninitialized(2695801000L, true, false);
    }

    @Test public void aPacketWithNoFollowingTimestampStillUsesTheConservativeLimit() throws Exception {
        awaitUninitialized(2695801000L, false, true);
    }

    @Test public void theRealBoundaryStillRequiresBothSpeechWindows() throws Exception {
        awaitUninitialized(2695981000L, true, true);
    }

    private void awaitUninitialized(long pts, boolean following, boolean mustWait) throws Exception {
        VideoInformation.time = 2695801;
        CountDownLatch loadingNext = new CountDownLatch(1);
        CountDownLatch ready = new CountDownLatch(1);
        WithOriginal speech = new WithOriginal() {
            @Override public SpeechPcm load(long second) {
                if (second == 2696) {
                    loadingNext.countDown();
                    try { ready.await(); }
                    catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                }
                SpeechPcm samples = new SpeechPcm(second);
                Arrays.fill(samples.spoken, true);
                Arrays.fill(samples.samples, (short) 123);
                return samples;
            }
        };
        TranslationMixer.start(speech, "a", 0, 1, () -> fail("Unexpected fallback"));
        try {
            assertTrue(loadingNext.await(2, TimeUnit.SECONDS));
            TranslationMixer.decoded(sink, input, pts, true);
            ByteBuffer next = packet();
            if (following) TranslationMixer.decoded(sink, next, pts + 20000, false);
            assertEquals(mustWait, TranslationMixer.waitForSpeech(sink, input, pts, null));
            if (!mustWait) {
                TranslationMixer.trackReady(track);
                assertEquals(123, TranslationMixer.buffer(input).getShort(0));
                assertEquals(0, input.position());
                assertEquals(0, next.position());
            }
        } finally {
            ready.countDown();
            TranslationMixer.stop(speech);
        }
    }

    @Test public void optionalEndingDoesNotBlockEitherReadyWindowAndIsDecodedOnce() throws Exception {
        VideoInformation.length = 3527390;
        CountDownLatch loading = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        java.util.concurrent.atomic.AtomicInteger loads = new java.util.concurrent.atomic.AtomicInteger();
        TranslationMixer.Source ending = new TranslationMixer.Source() {
            private final OriginalAudio original = new OriginalAudio();
            public OriginalAudio originalAudio() { return original; }
            public SpeechPcm load(long second) throws Exception {
                if (second == 3527) {
                    loads.incrementAndGet();
                    loading.countDown();
                    release.await();
                }
                return source.load(second);
            }
            public void close() {}
        };
        TranslationMixer.start(ending, "a", 0, 1, () -> fail("Unexpected fallback"));
        try {
            assertTrue(loading.await(1, TimeUnit.SECONDS));
            assertEquals(123, submit(3525900000L).getShort(0));
            assertEquals(123, submit(3526100000L).getShort(0));
            release.countDown();
            assertEquals(123, submit(3526990000L).getShort(3000));
            assertEquals(1, loads.get());
        } finally {
            release.countDown();
            TranslationMixer.stop(ending);
        }
    }

    @Test public void unsupportedTracksKeepTheirOriginalBufferAndReleaseOnlyOnce() throws Exception {
        int[] fallbacks = {0};
        int sequence = 0;
        for (int[] config : new int[][]{
                {7999, 1, 8}, {192001, 2, 8}, {48000, 3, 12}, {48000, 0, 8},
                {48000, 2, 6}, {8000, 1, 8002}, {48000, 2, 8}, {48000, 2, 8}}) {
            track.rate = config[0];
            track.channels = config[1];
            if (sequence == 6) input.order(ByteOrder.BIG_ENDIAN);
            else input.order(ByteOrder.LITTLE_ENDIAN);
            if (sequence == 7) track.format = 0;
            ByteBuffer data = ByteBuffer.allocateDirect(config[2]).order(input.order());
            data.putShort(0, (short) 77);
            TranslationMixer.start(source, "a", 0, 1, () -> fallbacks[0]++);
            for (int i = 0; TranslationMixer.waitForSpeech(sink, data, 0, track); i++) {
                assertTrue(i < 250);
                Thread.sleep(2);
            }
            assertEquals(77, TranslationMixer.buffer(data).order(data.order()).getShort(0));
            TranslationMixer.trackReady(track);
            Utils.drain();
            assertEquals(++sequence, fallbacks[0]);
            assertFalse(TranslationMixer.active(source));
        }
    }

    @Test public void monoAndStereoAtTheSupportedRateBoundsWaitForTrackInitialization() throws Exception {
        TranslationMixer.start(source, "a", 0, 1, () -> fail("Supported track rejected"));
        long pts = 0;
        for (int rate : new int[]{8000, 192000}) {
            for (int channels : new int[]{1, 2}) {
                track.rate = rate;
                track.channels = channels;
                track.state = 0;
                ByteBuffer selected = submit(pts);
                assertNotSame(input, selected);
                assertEquals(9, selected.getShort(0));
                TranslationMixer.trackReady(null);
                assertEquals(9, selected.getShort(0));
                track.state = AudioTrack.STATE_INITIALIZED;
                TranslationMixer.trackReady(track);
                assertEquals(123, selected.getShort(0));
                assertEquals(123, selected.getShort(3838));
                assertEquals(9, input.getShort(0));
                pts += 250000;
            }
        }
        Utils.drain();
    }

    @Test public void decoderCompletionAndQuietLookupFollowTheActiveSourceOnly() throws Exception {
        Object decoder = new Object();
        WithOriginal speech = new WithOriginal();
        assertEquals(83, TranslationMixer.quietStart("a", 21, 83));
        TranslationMixer.start(speech, "a", 1, 0, () -> fail("Unexpected fallback"));
        try {
            ByteBuffer next = packet();
            TranslationMixer.decoded(decoder, input, 1000000021000L, true);
            TranslationMixer.decoded(decoder, next, 1000000041000L, false);
            TranslationMixer.finished(decoder);
            submit(21000);
            assertEquals(61, speech.audio.confirmedEnd());
            assertEquals(22, TranslationMixer.quietStart("a", 21, 61));
            assertEquals(61, TranslationMixer.quietStart("other", 21, 61));
            TranslationMixer.volume(source, 0, 0);
            TranslationMixer.stop(source);
            assertTrue(TranslationMixer.active(speech));
            assertEquals(9, submit(41000).getShort(0));
        } finally {
            TranslationMixer.stop(speech);
        }
        TranslationMixer.start(source, "a", 0, 1, () -> fail("Unexpected fallback"));
        TranslationMixer.finished(decoder);
        assertEquals(61, TranslationMixer.quietStart("a", 21, 61));
    }

    @Test public void switchingSourceBeforeTrackCreationRetiresThePendingMix() throws Exception {
        track.state = 0;
        TranslationMixer.start(source, "a", 0, 1, () -> fail("Unexpected fallback"));
        ByteBuffer old = submit(0);
        assertEquals(9, old.getShort(0));
        TranslationMixer.start(source, "a", 0, 1, () -> fail("Unexpected fallback"));
        track.state = AudioTrack.STATE_INITIALIZED;
        TranslationMixer.trackReady(track);
        assertEquals(9, old.getShort(0));
        assertEquals(123, submit(20000).getShort(0));
        assertFalse(TranslationMixer.waitForSpeech(sink, null, 40000, track));
        assertFalse(TranslationMixer.waitForSpeech(sink, ByteBuffer.allocate(0), 40000, track));
    }

    @Test public void keepOnlyTheLookaheadThatStillBelongsToTheRenderer() throws Exception {
        VideoInformation.time = 5000;
        VideoInformation.length = 8000;
        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        class Windows extends WithOriginal {
            volatile java.util.function.BooleanSupplier before, next, tail;
            @Override public SpeechPcm load(long second, java.util.function.BooleanSupplier obsolete) throws Exception {
                if (second == 5) before = obsolete;
                if (second == 6) next = obsolete;
                if (second == 7) {
                    tail = obsolete;
                    entered.countDown();
                    release.await();
                }
                return source.load(second);
            }
        }
        Windows windows = new Windows();
        TranslationMixer.start(windows, "a", 0, 1, () -> fail("Unexpected fallback"));
        try {
            assertTrue(entered.await(1, TimeUnit.SECONDS));
            assertNotNull(windows.before);
            assertNotNull(windows.next);
            assertFalse(windows.before.getAsBoolean());
            assertFalse(windows.next.getAsBoolean());
            assertFalse(windows.tail.getAsBoolean());
            assertEquals(123, submit(6020000).getShort(0));
            assertTrue(windows.before.getAsBoolean());
            assertFalse(windows.next.getAsBoolean());
            assertFalse(windows.tail.getAsBoolean());
            assertTrue(TranslationMixer.waitForSpeech(sink, input, 7020000, track));
            assertTrue(windows.next.getAsBoolean());
            assertFalse(windows.tail.getAsBoolean());
            assertTrue(TranslationMixer.waitForSpeech(sink, input, 8020000, track));
            assertTrue(windows.tail.getAsBoolean());
            assertTrue(TranslationMixer.waitForSpeech(sink, input, 4020000, track));
            assertTrue(windows.tail.getAsBoolean());
            assertEquals(123, submit(5020000).getShort(0));
            assertFalse(windows.tail.getAsBoolean());
        } finally {
            TranslationMixer.stop(windows);
            release.countDown();
        }
        assertTrue(windows.tail.getAsBoolean());
    }

    @Test public void coldCutRefitsFromUnplayedSamplesAndKeepsContiguousPlayback() throws Exception {
        short[] a = new short[18000], b = new short[30000];
        Arrays.fill(a, (short) 121);
        Arrays.fill(b, (short) 303);
        b[0] = 325;
        b[b.length - 1] = -233;
        var group = java.util.List.of(new PreparedSpeech.Cue(0, 21600, a),
                new PreparedSpeech.Cue(24000, 48000, b));
        PreparedSpeech plan = PreparedSpeech.prepare(group, 0, 48000, true, () -> false);
        assertNotNull(plan);
        VideoInformation.time = 850;
        VideoInformation.length = 2000;
        int[] fallback = {0};
        TranslationMixer.start(plan, "a", 0, 1, () -> fallback[0]++);
        try {
            for (int ms = 850; ms < 1990; ms += 20) {
                ByteBuffer out = submit(ms * 1000L);
                assertNotSame(input, out);
                assertEquals(ms == 850 ? 325 : 303, out.getShort(0));
            }
            assertEquals(0, fallback[0]);
            assertEquals(325, submit(750000).getShort(0));
            assertEquals(0, fallback[0]);
        } finally {
            TranslationMixer.stop(plan);
            VideoInformation.length = 0;
        }
    }
}
