/* SPDX-License-Identifier: GPL-3.0-only */
package app.morphe.extension.youtube.patches.voiceovertranslation;

import static org.junit.Assert.*;

import android.media.AudioTrack;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.shared.VideoInformation;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/** Stage the two decoded windows explicitly so no worker can race the renderer. */
public class RendererBoundaryTest {
    private final AudioTrack track = new AudioTrack();
    private final Object sink = new Object();
    private final OriginalAudio original = new OriginalAudio();
    private final SpeechPcm first = new SpeechPcm(0), second = new SpeechPcm(1);
    private final TranslationMixer.Source source = new TranslationMixer.Source() {
        public SpeechPcm load(long second) { throw new AssertionError(); }
        public OriginalAudio originalAudio() { return original; }
        public void close() {}
    };
    private int failures;
    private TranslationMixer mixer;

    static Field field(String name) throws Exception {
        Field f = TranslationMixer.class.getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }

    private void set(String name, Object value) throws Exception {
        field(name).set(mixer, value);
    }

    private Object get(String name) throws Exception {
        return field(name).get(mixer);
    }

    @Before public void before() throws Exception {
        new TranslationPlaybackControllerTest().before();
        VideoInformation.id = "a";
        VideoInformation.time = 0;
        VideoInformation.playing = true;
        var init = TranslationMixer.class.getDeclaredConstructor(TranslationMixer.Source.class, String.class, Runnable.class);
        init.setAccessible(true);
        mixer = init.newInstance(source, "a", (Runnable) () -> failures++);
        set("current", mixer);
        set("first", first);
        set("second", second);
        Arrays.fill(first.spoken, true);
        Arrays.fill(first.samples, (short) 400);
        Arrays.fill(second.spoken, true);
        Arrays.fill(second.samples, (short) 800);
        TranslationMixer.volume(source, 0, 1);
    }

    @After public void after() throws Exception {
        set("current", null);
        set("opening", null);
        ((ThreadLocal<?>)get("pending")).remove();
        Utils.queue.clear();
    }

    private static ByteBuffer input(int frames) {
        return ByteBuffer.allocateDirect(frames * 4).order(ByteOrder.LITTLE_ENDIAN);
    }

    private ByteBuffer read(long us, int frames) {
        ByteBuffer data = input(frames);
        assertFalse(TranslationMixer.waitForSpeech(sink, data, us, track));
        return TranslationMixer.buffer(data);
    }

    private SpeechPcm opening(long time, int n) throws Exception {
        Method m = TranslationMixer.class.getDeclaredMethod("opening", SpeechPcm.class, long.class, int.class, int.class);
        m.setAccessible(true);
        return (SpeechPcm)m.invoke(mixer, first, time, 48000, n);
    }

    @Test public void unmodifiedOpeningExpiresAfterTheLastEligiblePacket() throws Exception {
        Arrays.fill(first.samples, (short) 0);
        opening(0, 120);
        for (int time = 20000; time <= 180000; time += 20000) {
            assertSame(first, opening(time, 960));
            assertSame(first, get("openingRaw"));
            assertSame(first, get("openingFit"));
        }
        assertSame(first, opening(200000, 960));
        assertNull(get("openingRaw"));
        assertNull(get("openingFit"));
    }

    @Test public void fixOnlyOneTrimmedPacketAndContinueAtExactNextTime() throws Exception {
        first.samples[119] = 101;
        first.samples[120] = 202;
        for (int us : new int[]{20000, 20125, 21000}) {
            assertSame(first, opening(0, 239));
            SpeechPcm adjusted = opening(us, 960);
            assertNotSame(first, adjusted);
            assertEquals(202, adjusted.samples[us * 24 / 1000]);
            assertSame(adjusted, opening(us + 20000, 960));
            assertSame(first, opening(us + 40001, 960));
            assertSame(first, opening(us + 60000, 960));
        }
        for (int us : new int[]{19875, 20001, 21125}) {
            opening(0, 239);
            assertSame(first, opening(us, 960));
            assertSame(first, opening(20000, 960));
        }
        opening(0, 960);
        assertNull(get("openingRaw"));
    }

    @Test public void openingUsesTheTotalFrameCountAcrossFractionalPackets() throws Exception {
        for (int start : new int[]{20000, 20125, 21000}) {
            for (int split = 1; split < 960; split++) {
                opening(0, 648);
                SpeechPcm adjusted = opening(start, split);
                assertNotSame(first, adjusted);
                int floor = split * 1000000 / 48000;
                assertSame(adjusted, opening(start + floor, 960 - split));
                assertSame(adjusted, opening(start + 20000, 960));
                assertSame(first, opening(start + 39999, 960));
            }
        }
    }

    @Test public void roundingUpAnIntermediateTimestampNeverMovesTheNextBoundary() throws Exception {
        for (int split : new int[]{1, 43, 248, 543, 959}) {
            opening(0, 648);
            SpeechPcm corrected = opening(21000, split);
            assertSame(corrected, opening(21000 + (split * 1000000 + 47999) / 48000, 960 - split));
            assertSame(corrected, opening(41000, 960));
            assertSame(first, opening(61001, 960));
        }
    }

    @Test public void openingRetainsTheEditedBlockUntilDiscontinuity() throws Exception {
        opening(0, 120);
        SpeechPcm adjusted = opening(20000, 960);
        for (int i = 40000; i <= 180000; i += 20000) assertSame(adjusted, opening(i, 960));
        assertSame(adjusted, opening(200000, 960));
        assertSame(first, opening(220001, 960));
    }

    @Test public void mixAtTheExactPacketLimitAndReuseTheSameSizedStorage() throws Exception {
        ByteBuffer mixed = read(0, 24000);
        assertEquals(400, mixed.getShort(0));
        assertSame(mixed, read(500000, 24000));
        assertEquals(600, mixed.getShort(mixed.limit() - 2)); // Halfway into the next block.
        assertEquals(true, get("needsNext"));
        assertEquals(0, failures);
        assertTrue(Utils.queue.isEmpty());
        assertFalse(TranslationMixer.waitForSpeech(sink, input(24001), 0, track));
        Utils.drain();
        assertEquals(1, failures);
    }

    @Test public void failedFramesAndDisplacedCallbacksFailAtMostOnce() throws Exception {
        Method m = TranslationMixer.class.getDeclaredMethod("fail");
        m.setAccessible(true);
        m.invoke(mixer);
        m.invoke(mixer);
        assertEquals(1, Utils.queue.size());
        set("current", null);
        Utils.drain();
        assertEquals(0, failures);
        TranslationMixer.volume(source, 1, 0);
    }

    @Test public void everyTimestampUsesItsOwnSourceGainAndBufferIdentity() throws Exception {
        TranslationMixer.volume(new TranslationMixer.Source() {
            public void close() {}
            public SpeechPcm load(long n) { throw new AssertionError(); }
        }, 1, 0);
        ByteBuffer data = input(960);
        assertFalse(TranslationMixer.waitForSpeech(sink, data, 999999000000L, track));
        assertSame(data, TranslationMixer.buffer(data));
        assertFalse(TranslationMixer.waitForSpeech(sink, data, 1000000000000L, track));
        assertEquals(400, TranslationMixer.buffer(data).getShort(0));
        assertFalse(TranslationMixer.waitForSpeech(sink, data, 1000001000000L, track));
        assertEquals(800, TranslationMixer.buffer(data).getShort(0));
        TranslationMixer.volume(source, 0, .5f);
        assertEquals(200, read(1000, 960).getShort(0));
        assertEquals(400, read(1000000, 960).getShort(0));
    }

    @Test public void uninitializedTrackCannotClaimADecodedWindowBeyondItsEdge() throws Exception {
        Object decoder = new Object();
        track.state = 0;
        track.rate = 0;
        track.channels = 0;
        set("second", null);
        ByteBuffer p = input(960);
        original.decoded(decoder, p, 980000, true);
        original.decoded(decoder, input(960), 1000000, false);
        assertTrue(TranslationMixer.waitForSpeech(sink, p, 980000, track));
        assertEquals(true, get("needsNext"));
        set("needsNext", false);
        ByteBuffer earlier = input(960);
        original.decoded(decoder, earlier, 960000, true);
        original.decoded(decoder, input(960), 980000, false);
        assertFalse(TranslationMixer.waitForSpeech(sink, earlier, 960000, track));
        assertEquals(false, get("needsNext"));
        track.state = AudioTrack.STATE_INITIALIZED;
        track.rate = 48000;
        track.channels = 2;
        TranslationMixer.trackReady(track);
        assertEquals(400, TranslationMixer.buffer(earlier).getShort(0));
    }

    @Test public void staleBlocksCannotEscapeOnSeekAndStallDoesNotAccumulate() throws Exception {
        set("waitingSince", 1L);
        assertTrue(TranslationMixer.waitForSpeech(sink, input(960), 6000000, track));
        assertTrue((long)get("waitingSince") > 1);
        assertEquals(6L, get("wanted"));
        set("waitingSince", 1L);
        set("needsNext", false);
        assertFalse(TranslationMixer.waitForSpeech(sink, input(960), 6990000, track));
        assertEquals(true, get("needsNext"));
        Utils.drain();
        assertEquals(1, failures);
    }

    @Test public void videoProgressMustBeContinuousAndBelongToTheRightPlayer() throws Exception {
        VideoInformation.id = "other";
        TranslationMixer.onProgress(100);
        assertEquals(-1L, get("lastPosition"));
        VideoInformation.id = "a";
        TranslationMixer.onProgress(-40);
        assertEquals(-1L, get("lastPosition"));
        TranslationMixer.onProgress(0);
        TranslationMixer.onProgress(500);
        TranslationMixer.onProgress(500);
        assertEquals(0L, get("firstPosition"));
        TranslationMixer.onProgress(450);
        TranslationMixer.onProgress(1450);
        assertEquals(450L, get("firstPosition"));
        TranslationMixer.onProgress(2451);
        assertEquals(2451L, get("firstPosition"));
        set("receivedInput", true);
        TranslationMixer.onProgress(2501);
        assertEquals(2451L, get("lastPosition"));
    }

    private static void await(java.util.function.BooleanSupplier ready) throws Exception {
        long started = java.lang.System.nanoTime();
        while (!ready.getAsBoolean()) {
            if (java.lang.System.nanoTime() - started >= 1000000000L) fail("Worker did not reach the expected state");
            Thread.sleep(1);
        }
    }

    @Test public void replacingOrStoppingAWarmMixerRetiresItsIdleWorker() throws Exception {
        var audio = new TranslationMixer.Source() {
            volatile int closed;
            public void close() { closed++; }
            public SpeechPcm load(long n) { return new SpeechPcm(n); }
        };
        set("current", null);
        Thread previous = null, current = null;
        try {
            TranslationMixer.start(audio, "a", 1, 1, () -> fail("Unexpected fallback"));
            TranslationMixer one = (TranslationMixer)get("current");
            Thread old = previous = (Thread)field("worker").get(one);
            await(() -> old.getState() == Thread.State.WAITING);
            TranslationMixer.start(audio, "a", 1, 1, () -> fail("Unexpected fallback"));
            TranslationMixer two = (TranslationMixer)get("current");
            Thread worker = current = (Thread)field("worker").get(two);
            await(() -> worker.getState() == Thread.State.WAITING);
            old.join(1000);
            assertFalse(old.isAlive());
            TranslationMixer.stop(audio);
            worker.join(1000);
            assertFalse(worker.isAlive());
            assertEquals(2, audio.closed);
        } finally {
            set("current", null);
            if (previous != null) previous.interrupt();
            if (current != null) current.interrupt();
        }
    }

    @Test public void interruptionWhileWaitingPublishesFailureOnlyForTheCurrentMixer() throws Exception {
        Thread worker = (Thread)get("worker");
        worker.start();
        try {
            await(() -> worker.getState() == Thread.State.WAITING);
            worker.interrupt();
            worker.join(1000);
            assertFalse(worker.isAlive());
            Utils.drain();
            assertEquals(1, failures);
        } finally {
            set("current", null);
            worker.interrupt();
        }
    }

    @Test public void prefetchIncludesAnExactLastSecondButDoesNotReadPastIt() throws Exception {
        set("current", null);
        VideoInformation.length = 3000;
        final var requests = new java.util.concurrent.CopyOnWriteArrayList<Long>();
        var src = new TranslationMixer.Source() {
            public void close() {}
            public SpeechPcm load(long n) {
                requests.add(n);
                return new SpeechPcm(n);
            }
            public OriginalAudio originalAudio() { return original; }
        };
        Thread worker = null;
        try {
            TranslationMixer.start(src, "a", 1, 1, () -> fail("Unexpected fallback"));
            var active = (TranslationMixer)get("current");
            Thread actual = worker = (Thread)field("worker").get(active);
            await(() -> actual.getState() == Thread.State.WAITING);
            assertEquals(java.util.List.of(0L,1L,2L),requests);
            assertNotNull(field("lastWindow").get(active));
            assertFalse(TranslationMixer.waitForSpeech(sink,input(960),1990000,track));
        } finally {
            TranslationMixer.stop(src);
            if (worker != null) {
                worker.interrupt();
                worker.join(1000);
            }
            VideoInformation.length = 0;
        }
    }

    @Test public void partialPacketUsesItsOwnTimestampAndRate() throws Exception {
        track.channels = 1;
        track.rate = 24000;
        assertFalse(TranslationMixer.waitForSpeech(sink,input(3),0,track));
        var alignment = (SpeechAlignment)get("alignment");
        assertEquals(250L, AlignmentBoundaryTest.field("lastUs").get(alignment));
        track.channels = 2;
        track.rate = 48000;
        read(250,960);
        assertEquals(20250L, AlignmentBoundaryTest.field("lastUs").get(alignment));
    }

    @Test public void uninitializedSinkRequestsTheSecondWindowUsingTheConservativeRate() throws Exception {
        track.state = 0;
        set("second",null);
        assertTrue(TranslationMixer.waitForSpeech(sink,input(960),900000,track));
        assertEquals(true,get("needsNext"));
        set("needsNext",false);
        assertTrue(TranslationMixer.waitForSpeech(sink,input(960),900000,null));
        assertEquals(true,get("needsNext"));
    }

    @Test public void delayedRenderAfterStopMustRejectTheStaleMixer() throws Exception {
        set("current", null);
        Object pending = ((ThreadLocal<?>)get("pending")).get();
        Method render = TranslationMixer.class.getDeclaredMethod("render",pending.getClass(),
                ByteBuffer.class,long.class,AudioTrack.class);
        render.setAccessible(true);
        assertEquals(false,render.invoke(mixer,pending,input(960),0L,track));
        var mixed = pending.getClass().getDeclaredField("mixed");
        mixed.setAccessible(true);
        assertNull(mixed.get(pending));
    }

    @Test public void aStaleNextSecondCannotServeAsTheCurrentOne() throws Exception {
        set("first",null);
        assertTrue(TranslationMixer.waitForSpeech(sink,input(960),0,track));
        set("first",first);
        set("second",new SpeechPcm(3));
        assertTrue(TranslationMixer.waitForSpeech(sink,input(960),999000,track));
        assertTrue(TranslationMixer.waitForSpeech(sink,input(960),1000000,track));
    }

    @Test public void preOffsetTimestampIsRejectedByBothDecoderAndRenderer() throws Exception {
        Object owner = new Object();
        ByteBuffer head = input(960);
        TranslationMixer.decoded(owner,head,999999000000L,true);
        TranslationMixer.decoded(owner,input(960),999999020000L,false);
        assertFalse(original.isTwentyMsPacket(head,999999000000L));
        assertFalse(TranslationMixer.waitForSpeech(sink,head,999999000000L,track));
        assertSame(head,TranslationMixer.buffer(head));
    }

    @Test public void aDecoderEndMustInvokeTheFinalFitBeforeTheSinkReceivesAudio() throws Exception {
        Arrays.fill(first.samples,(short)0);
        Arrays.fill(first.samples,0,740 * 24,(short)520);
        first.samples[740 * 24 - 1] = -292;
        Object owner = new Object();
        ByteBuffer head = null;
        for (int i=0; i<1000; i+=20) {
            ByteBuffer p = input(960);
            if (i < 600) for (int j=0; j<p.capacity(); j+=2) p.putShort(j,(short)900);
            if (i == 0) head = p;
            TranslationMixer.decoded(owner,p,i * 1000L,i == 0);
        }
        VideoInformation.length = 1000;
        try {
            TranslationMixer.finished(owner);
            assertFalse(TranslationMixer.waitForSpeech(sink,head,0,track));
            assertEquals(1000,original.confirmedEnd());
            var adjusted = ((SpeechAlignment)get("alignment")).first();
            assertEquals(-292,adjusted.samples[596 * 24 - 1]);
            assertEquals(0,adjusted.samples[596 * 24]);
        } finally {
            VideoInformation.length = 0;
        }
    }

    @Test public void finalPreviewMustMatchTheExactSecondWindow() throws Exception {
        Object owner = new Object();
        ByteBuffer head = null;
        for (int i = 200; i < 2220; i += 20) {
            ByteBuffer p = input(960);
            if (head == null) head = p;
            TranslationMixer.decoded(owner,p,i * 1000L,i == 200);
        }
        TranslationMixer.finished(owner);
        VideoInformation.length = 2220;
        var ctor = field("lastWindow").getType().getDeclaredConstructor(SpeechPcm.class,SpeechPcm.class);
        ctor.setAccessible(true);
        var last = new SpeechPcm(2);
        set("lastWindow",ctor.newInstance(second,last));
        try {
            assertFalse(TranslationMixer.waitForSpeech(sink,head,200000,track));
            assertEquals(2220,original.confirmedEnd());
            assertSame(last,AlignmentBoundaryTest.field("terminal").get(get("alignment")));
        } finally {
            VideoInformation.length = 0;
        }
    }


    @Test public void packetWithoutDataCannotNotifyOrStageTheMixer() throws Exception {
        for (ByteBuffer packet : new ByteBuffer[]{null,input(0)}) {
            assertFalse(TranslationMixer.waitForSpeech(sink,packet,4100000,track));
            assertEquals(false, get("receivedInput"));
            assertEquals(0L,get("wanted"));
        }
    }

    @Test public void beforeOffsetAndAtOffsetProduceDifferentDecoderTimelines() {
        Object owner = new Object();
        long before = 999998979000L;
        ByteBuffer p = input(960);
        TranslationMixer.decoded(owner,p,before,true);
        TranslationMixer.decoded(owner,input(960),before + 20000,false);
        assertTrue(original.isTwentyMsPacket(p,before));
        TranslationMixer.decoded(owner,p,1000000000000L,true);
        TranslationMixer.decoded(owner,input(960),1000000020000L,false);
        assertTrue(original.isTwentyMsPacket(p,0));
    }

    @Test public void initializedTrackDoesNotUseTheConservativeDurationForAValidBuffer() throws Exception {
        set("second",null);
        for (int us : new int[]{760000, 870000, 979999, 980000}) {
            set("needsNext",false);
            assertEquals(us >= 980000, TranslationMixer.waitForSpeech(sink,input(960),us,track));
            assertEquals(us >= 980000, get("needsNext"));
        }
        set("needsNext",false);
        track.state = 0;
        assertTrue(TranslationMixer.waitForSpeech(sink,input(960),760000,track));
        assertTrue((boolean)get("needsNext"));
        set("needsNext",false);
        assertTrue(TranslationMixer.waitForSpeech(sink,input(960),760000,null));
        assertTrue((boolean)get("needsNext"));
    }

    @Test public void changingFromAReadyCrossingToAShortPacketDoesNotWithdrawDemand() throws Exception {
        set("needsNext",true);
        assertFalse(TranslationMixer.waitForSpeech(sink,input(960),41000,track));
        assertEquals(true,get("needsNext"));
        set("needsNext",false);
        assertFalse(TranslationMixer.waitForSpeech(sink,input(960),41000,track));
        assertEquals(false,get("needsNext"));
        set("first",null);
        assertTrue(TranslationMixer.waitForSpeech(sink,input(960),999999,track));
        assertEquals(true,get("needsNext"));
    }

    @Test public void aMissingFirstWindowCanUseTheReadySuccessorOnlyAtItsOwnTimestamp() throws Exception {
        set("first", null);
        assertEquals(800, read(1000000,960).getShort(0));
        set("first", first);
        assertEquals(400, read(0,960).getShort(0));
        assertEquals(800, read(1000000,960).getShort(0));
        set("first", null);
        set("second", null);
        assertTrue(TranslationMixer.waitForSpeech(sink,input(960),0,track));
    }

    @Test public void heldQueueIsAppendedUntilTheIdOrPlayerChanges() throws Exception {
        set("current",null);
        var init = TranslationMixerTest.class.getDeclaredMethod("beginHeldVideo");
        init.setAccessible(true);
        init.invoke(new TranslationMixerTest());
        Object owner = new Object();
        ByteBuffer packet = input(960);
        TranslationMixer.decoded(owner,packet,0,true);
        Object initial = get("opening");
        assertNotNull(initial);
        TranslationMixer.decoded(owner,input(960),20000,false);
        assertSame(initial,get("opening"));
        VideoInformation.id = "b";
        TranslationMixer.decoded(owner,input(960),40000,false);
        assertNotNull(get("opening"));
        assertNotSame(initial,get("opening"));
        VideoInformation.id = "";
        TranslationMixer.decoded(owner,input(960),60000,false);
        assertNull(get("opening"));
    }


    @Test public void exactNegativePrerollIsNotAHighMediaTimestamp() {
        Object owner = new Object();
        long negative = 999999000000L;
        ByteBuffer p = input(960);
        TranslationMixer.decoded(owner,p,negative,true);
        TranslationMixer.finished(owner);
        original.observe(p,negative,48000,2);
        assertEquals(0,original.confirmedEnd());
    }

    @Test public void awaitingAStaleWindowRereadsDemandAfterAcquiringTheMonitor() throws Exception {
        set("current",null);
        java.util.concurrent.CountDownLatch sought = new java.util.concurrent.CountDownLatch(1);
        var src = new TranslationMixer.Source() {
            public void close() {}
            public SpeechPcm load(long n) {
                if (n == 4) sought.countDown();
                return new SpeechPcm(n);
            }
        };
        var init = TranslationMixer.class.getDeclaredConstructor(TranslationMixer.Source.class,String.class,Runnable.class);
        init.setAccessible(true);
        mixer = init.newInstance(src,"a",(Runnable)()->fail("Seek failed"));
        set("current",mixer);
        set("first",first);
        set("second",second);
        Thread worker=(Thread)get("worker");
        try {
            synchronized (mixer) {
                worker.start();
                await(()->worker.getState()==Thread.State.BLOCKED);
                set("wanted",4L);
            }
            assertTrue(sought.await(1,java.util.concurrent.TimeUnit.SECONDS));
            await(()->worker.getState()==Thread.State.WAITING);
            assertEquals(4L,((SpeechPcm)get("first")).second);
            assertEquals(5L,((SpeechPcm)get("second")).second);
        } finally {
            TranslationMixer.stop(src);
            worker.join(1000);
            assertFalse(worker.isAlive());
        }
    }

    @Test public void prefetchPlansAnObservedPhraseWithoutLoadingPastTheEnd() throws Exception {
        set("current",null);
        VideoInformation.length=2000;
        Arrays.fill(first.samples,(short)0);
        Arrays.fill(second.samples,(short)0);
        Arrays.fill(first.samples,926*24,24000,(short)450);
        Arrays.fill(second.samples,0,500*24,(short)600);
        ByteBuffer data = input(96000);
        for (int i=842*192; i<1280*192; i+=2) data.putShort(i,(short)1700);
        original.observe(data,0,48000,2);
        var calls = new java.util.concurrent.CopyOnWriteArrayList<Long>();
        var src = new TranslationMixer.Source() {
            public void close() {}
            public OriginalAudio originalAudio() { return original; }
            public SpeechPcm load(long n) {
                calls.add(n);
                return n == 0 ? first : n == 1 ? second : null;
            }
        };
        Thread worker=null;
        try {
            TranslationMixer.start(src,"a",1,1,()->fail("Unexpected failure"));
            TranslationMixer active=(TranslationMixer)get("current");
            Thread t=worker=(Thread)field("worker").get(active);
            await(()->t.getState()==Thread.State.WAITING);
            var align=(SpeechAlignment)field("alignment").get(active);
            assertNotNull(align.cachedFit(first,second,926,1500,506,287 * 24));
            assertEquals(java.util.List.of(0L,1L),calls);
        } finally {
            TranslationMixer.stop(src);
            if (worker!=null) worker.join(1000);
            VideoInformation.length=0;
        }
    }
}
