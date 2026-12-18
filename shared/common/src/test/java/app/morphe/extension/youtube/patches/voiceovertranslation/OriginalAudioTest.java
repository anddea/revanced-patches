/* SPDX-License-Identifier: GPL-3.0-only */
package app.morphe.extension.youtube.patches.voiceovertranslation;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import org.junit.Test;
import static org.junit.Assert.*;

public class OriginalAudioTest {
    private static ByteBuffer pcm(int frames, int channels, int level) {
        ByteBuffer b = ByteBuffer.allocateDirect(6 + frames * 2 * channels).order(ByteOrder.LITTLE_ENDIAN);
        b.position(6).mark();
        for (int i = 0; i < frames; i++) {
            b.putShort((short) level);
            if (channels == 2) b.putShort((short) -level);
        }
        b.reset();
        return b;
    }

    @Test public void quietPrefixMustBeContinuousAndStopAtTheRequestedLimit() {
        OriginalAudio audio = new OriginalAudio();
        assertEquals(990, audio.quietUntil(990, 1010));
        audio.observe(pcm(480, 2, 7), 990000, 48000, 2);
        assertEquals(-1, audio.quietUntil(-1, 1000));
        assertEquals(990, audio.quietUntil(990, 989));
        assertEquals(990, audio.quietUntil(990, 990));
        assertEquals(989, audio.quietUntil(989, 990));
        assertEquals(995, audio.quietUntil(990, 995));
        assertEquals(1000, audio.quietUntil(990, 1000));
        assertEquals(1000, audio.quietUntil(990, 1001));
        audio.observe(pcm(480, 2, 8), 1000000, 48000, 2);
        assertEquals(1010, audio.quietUntil(990, 1011));
        audio.observe(pcm(48, 2, 10000), 1003000, 48000, 2);
        assertEquals(1003, audio.quietUntil(990, 1100));
        assertEquals(1003, audio.quietUntil(1003, 1005));
        assertEquals(1010, audio.quietUntil(1004, 1030));
    }

    @Test public void sufficientQuietAndNoUnseenLead() {
        OriginalAudio audio = new OriginalAudio();
        assertEquals(2010, audio.earliest(0, 2010));
        ByteBuffer b = pcm(2400, 2, 8);
        audio.observe(b, 1960000, 48000, 2);
        assertEquals(6, b.position());
        assertEquals(1960, audio.earliest(0, 2010));
        assertEquals(1990, audio.earliest(1990, 2010));
        assertEquals(2011, audio.earliest(1900, 2011));
        assertEquals(2010, audio.earliest(-1, 2010));
        assertEquals(2010, audio.earliest(2020, 2010));
    }

    @Test public void musicIsNotSilenceEvenInOppositePhase() {
        OriginalAudio audio = new OriginalAudio();
        ByteBuffer b = pcm(4410, 2, 0);
        for (int i = 0; i < 4410; i++) {
            int v = (int) (8000 * Math.sin(2 * Math.PI * 440 * i / 44100));
            b.putShort(6 + 4 * i, (short) v);
            b.putShort(8 + 4 * i, (short) -v);
        }
        audio.observe(b, 0, 44100, 2);
        assertEquals(100, audio.earliest(0, 100));
        audio.observe(pcm(480, 1, 33), 100000, 48000, 1);
        assertEquals(110, audio.earliest(0, 110));
    }

    @Test public void aSingleLoudSampleCancelsOnlyTheEarlierPartOfTheGap() {
        OriginalAudio audio = new OriginalAudio();
        for (int channel = 0; channel < 2; channel++) {
            ByteBuffer b = pcm(4800, 2, 1);
            b.putShort(6 + 75 * 48 * 4 + 2 * channel, (short) -97);
            audio.observe(b, 1000000, 48000, 2);
            assertEquals(1076, audio.earliest(1000, 1100));
            assertEquals(1076, audio.earliest(1000, 1076));
            assertEquals(1000, audio.earliest(1000, 1075));
        }
    }

    @Test public void missingPartialAndOverwrittenWindowsAreNotTrusted() {
        OriginalAudio audio = new OriginalAudio();
        audio.observe(pcm(480, 1, 4), 500, 48000, 1);
        assertEquals(1, audio.earliest(0, 10));
        assertEquals(11, audio.earliest(0, 11));
        audio.observe(pcm(48, 1, 1100), 9000, 48000, 1);
        assertEquals(10, audio.earliest(0, 10));
        for (int i = 1; i <= 602; i++)
            audio.observe(pcm(48, 1, 1), i * 1000000L, 48000, 1);
        assertEquals(9, audio.earliest(0, 9));
    }

    private static short[] snapshot(OriginalAudio audio, int start, int count) {
        short[] levels = new short[count];
        java.util.Arrays.fill(levels, (short) -1);
        audio.levels(start, levels);
        return levels;
    }

    @Test public void quarterMillisecondThresholdsApplyToEitherChannelAndEveryBin() {
        int[] levels = {0, 31, 32, 33, 64, 65, 96, 97, 99, 100, 159, 160, 299, 300, 32767};
        for (int channels : new int[]{1, 2}) {
            for (int channel = 0; channel < channels; channel++) {
                ByteBuffer b = pcm(48 * levels.length * 4, channels, 0);
                short[] expected = new short[4 * levels.length];
                for (int i = 0; i < expected.length; i++) {
                    int quarter = i % 4;
                    int volume = levels[i / 4];
                    for (int j = 0; j < 12; j++) {
                        int frame = 48 * i + quarter * 12 + j;
                        b.putShort(6 + 2 * (frame * channels + channel), (short) -volume);
                    }
                    // One active quarter gives half the full-millisecond RMS.
                    expected[i] = (short) (volume < 100
                            ? (volume <= 64 ? 1 : volume <= 96 ? 2 : 3)
                            : ((4 << quarter) | (volume >= 160 ? 128 << quarter : 0)
                            | (volume >= 300 ? 64 : 0)
                            | (channels == 2 && volume < 400 ? OriginalAudio.SIDE_ONLY : 0)));
                }
                OriginalAudio audio = new OriginalAudio();
                audio.observe(b, 2000000, 48000, channels);
                assertArrayEquals(expected, snapshot(audio, 2000, expected.length));
                assertEquals(6, b.position());
            }
        }
    }

    @Test public void confirmOnlyIdenticalCompleteOpusPacketsInOrder() {
        Object decoder = new Object();
        OriginalAudio audio = new OriginalAudio();
        ByteBuffer a = pcm(960, 2, 160), b = pcm(960, 2, 0), c = pcm(960, 2, 301);
        audio.decoded(decoder, a, 945000, false);
        audio.decoded(decoder, b, 965000, false);
        audio.decoded(decoder, c, 985000, false);
        assertTrue(audio.isTwentyMsPacket(a, 945000));
        assertTrue(audio.isTwentyMsPacket(b, 965000));
        assertFalse(audio.isTwentyMsPacket(b, 965001));
        assertFalse(audio.isTwentyMsPacket(a, 965000));
        assertFalse(audio.isTwentyMsPacket(b, 966000));
        assertFalse(audio.isTwentyMsPacket(c, 985000));
        assertFalse(audio.isTwentyMsPacket(a.duplicate().order(ByteOrder.LITTLE_ENDIAN), 945000));
        b.order(ByteOrder.BIG_ENDIAN);
        assertFalse(audio.isTwentyMsPacket(b, 965000));
        b.order(ByteOrder.LITTLE_ENDIAN);
        b.position(10);
        assertFalse(audio.isTwentyMsPacket(b, 965000));
        b.reset();
        assertFalse(audio.observed(0));
        audio.finished(decoder);
        assertEquals(0, audio.confirmedEnd());
        audio.observe(a, 945000, 48000, 2);
        assertEquals(1005, audio.confirmedEnd());
        assertEquals(985, audio.quietUntil(965, 1010));
        assertEquals(965, audio.earliest(0, 985));
        assertTrue(audio.observed(1));
        short[] expected = new short[1010];
        java.util.Arrays.fill(expected, 945, 965, (short) (60 | 1920 | OriginalAudio.SIDE_ONLY));
        java.util.Arrays.fill(expected, 965, 985, (short) 1);
        java.util.Arrays.fill(expected, 985, 1005, (short) (60 | 1920 | 64 | OriginalAudio.SIDE_ONLY));
        assertArrayEquals(expected, snapshot(audio, 0, 1010));
        audio.observe(b, 965000, 48000, 2);
        assertArrayEquals(expected, snapshot(audio, 0, 1010));
        audio.decoded(new Object(), a, 1005000, false);
        java.util.Arrays.fill(expected, 985, 1005, (short) 0);
        assertArrayEquals(expected, snapshot(audio, 0, 1010));
        assertEquals(0, audio.confirmedEnd());
    }

    @Test public void aDifferentSinkInvalidatesAllUnplayedPagesButKeepsThePast() {
        for (int mismatch = 0; mismatch < 6; mismatch++) {
            OriginalAudio audio = new OriginalAudio();
            Object owner = new Object();
            ByteBuffer a = pcm(960, 2, 0), b = pcm(960, 2, 0), c = pcm(960, 2, 0);
            audio.decoded(owner, a, 957000, true);
            audio.decoded(owner, b, 977000, false);
            audio.decoded(owner, c, 997000, false);
            audio.finished(owner);
            audio.observe(a, 957000, 48000, 2);
            assertEquals(1017, audio.quietUntil(957, 2000));
            if (mismatch == 1) b.limit(6 + 1920);
            audio.observe(mismatch == 0 ? pcm(960, 2, 0) : b,
                    mismatch == 2 ? 977001 : mismatch == 3 ? 976000 : 977000,
                    mismatch == 4 ? 96000 : 48000, mismatch == 5 ? 4 : 2);
            assertEquals(0, audio.confirmedEnd());
            assertEquals(0, snapshot(audio, 1000, 17)[16]);
            assertEquals(1017, audio.earliest(957, 1017));
            assertEquals(977, audio.quietUntil(957, 977));
            assertTrue(audio.quietUntil(957, 1017) <= 997);
        }
    }

    @Test public void rejectedPacketsBreakLookaheadAndCannotEstablishAnEnd() {
        for (int reason = 0; reason < 7; reason++) {
            OriginalAudio audio = new OriginalAudio();
            Object owner = new Object();
            ByteBuffer a = pcm(960, 2, 0), b = pcm(960, 2, 0);
            if (reason == 0) a.order(ByteOrder.BIG_ENDIAN);
            if (reason == 1) a.limit(3845);
            long time = reason == 2 ? -1000 : reason == 3 ? 1 : 0;
            audio.decoded(reason == 4 ? null : owner, reason == 5 ? null : a, time, false);
            a.limit(a.capacity()).order(ByteOrder.LITTLE_ENDIAN);
            audio.decoded(owner, b, reason == 6 ? 21000 : 20000, false);
            assertFalse(audio.isTwentyMsPacket(a, 0));
            audio.observe(a, 0, 48000, 2);
            assertEquals(20, audio.quietUntil(0, 40));
            assertEquals(0, audio.confirmedEnd());
        }
    }

    @Test public void skipOldDecoderPacketsAndKeepExactlyTheLast104Slots() {
        OriginalAudio audio = new OriginalAudio();
        Object owner = new Object();
        ByteBuffer[] data = new ByteBuffer[105];
        for (int i = 0; i < data.length; i++) {
            data[i] = pcm(960, 2, i == 103 ? 101 : 0);
            audio.decoded(owner, data[i], i * 20000L, i == 0);
        }
        assertFalse(audio.isTwentyMsPacket(data[0], 0));
        assertTrue(audio.isTwentyMsPacket(data[1], 20000));
        assertTrue(audio.isTwentyMsPacket(data[102], 2040000));
        audio.finished(owner);
        audio.observe(data[2], 40000, 48000, 2);
        assertEquals(2100, audio.confirmedEnd());
        assertEquals(2060, audio.quietUntil(40, 2100));
        assertEquals(2080, audio.earliest(40, 2100));
        audio.decoded(owner, data[1], 2100000, true);
        assertEquals(0, audio.confirmedEnd());
        assertEquals(60, audio.quietUntil(40, 2100));
        assertEquals(2100, audio.earliest(40, 2100));
        assertEquals(40, audio.earliest(0, 60));
    }

    @Test public void openingRetainsOwnerAndEndButCannotReplaceAnObservedOrActiveDecoder() {
        Object owner = new Object();
        ByteBuffer a = pcm(960, 2, 0), b = pcm(960, 2, 0);
        OriginalAudio staged = new OriginalAudio();
        staged.decoded(owner, a, 0, false);
        staged.decoded(owner, b, 20000, false);
        staged.finished(owner);
        OriginalAudio adopted = new OriginalAudio();
        adopted.takeOpening(staged);
        adopted.observe(a, 0, 48000, 2);
        assertEquals(40, adopted.confirmedEnd());
        assertEquals(40, adopted.quietUntil(0, 60));
        OriginalAudio observed = new OriginalAudio();
        observed.observe(a, 2000000, 48000, 2);
        observed.takeOpening(staged);
        assertFalse(observed.isTwentyMsPacket(a, 0));
        OriginalAudio active = new OriginalAudio();
        active.decoded(owner, null, 0, true);
        active.takeOpening(staged);
        assertFalse(active.isTwentyMsPacket(a, 0));
        OriginalAudio continued = new OriginalAudio();
        continued.takeOpening(staged);
        continued.decoded(owner, pcm(960, 2, 0), 40000, false);
        assertTrue(continued.isTwentyMsPacket(b, 20000));
        continued.observe(a, 0, 48000, 2);
        assertEquals(0, continued.confirmedEnd());
        continued.finished(new Object());
        assertEquals(0, continued.confirmedEnd());
        continued.finished(owner);
        assertEquals(60, continued.confirmedEnd());
    }

    @Test public void previewCrossesAPageAndASeekErasesOnlyUnplayedMilliseconds() {
        OriginalAudio map = new OriginalAudio();
        Object owner = new Object();
        ByteBuffer first = pcm(960, 2, 0), crossing = pcm(960, 2, 0), last = pcm(960, 2, 0);
        crossing.putShort(6 + (19 * 48 + 47) * 4, (short) -30000);
        map.decoded(owner, first, 1961000, true);
        map.decoded(owner, crossing, 1981000, false);
        map.decoded(owner, last, 2001000, false);
        assertFalse(map.isTwentyMsPacket(first, 1960000));
        assertTrue(map.isTwentyMsPacket(crossing, 1981000));
        map.finished(owner);
        map.observe(first, 1961000, 48000, 2);
        assertFalse(map.isTwentyMsPacket(first, 1961000));
        assertEquals(2021, map.confirmedEnd());
        assertEquals(2000, map.quietUntil(1961, 2001));
        assertEquals(2001, map.earliest(1961, 2001));
        assertEquals(2001, map.earliest(1961, 2021));
        assertEquals(2021, map.quietUntil(2001, 3000));
        map.decoded(owner, pcm(960, 2, 0), 2021000, false);
        assertEquals(0, map.confirmedEnd());
        map.decoded(owner, first, 9000000, true);
        assertEquals(1981, map.quietUntil(1961, 2021));
        assertEquals(2021, map.earliest(1961, 2021));
        assertArrayEquals(new short[3001], snapshot(map, 2000, 3001));
        assertEquals(1, snapshot(map, 1000, 981)[980]);
    }

    @Test public void anUnobservedMillisecondImmediatelyAfterAPageBlocksBothDirections() {
        OriginalAudio map = new OriginalAudio();
        map.observe(pcm(96, 1, 0), 1998000, 48000, 1);
        assertEquals(2000, map.quietUntil(1998, 2001));
        assertEquals(2001, map.earliest(1998, 2001));
        assertEquals(2000, map.quietUntil(2000, 2001));
        map.observe(pcm(48, 1, 1), 2000000, 48000, 1);
        assertEquals(2001, map.quietUntil(2000, 2001));
        assertEquals(1998, map.earliest(1998, 2001));
        map.observe(pcm(48, 1, 8000), 2000000, 48000, 1);
        assertEquals(2000, map.quietUntil(1998, 2001));
        assertEquals(2001, map.earliest(1998, 2001));
    }

    @Test public void recentReadsProtectAPageOnlyUntilItsNextEviction() {
        OriginalAudio map = new OriginalAudio();
        ByteBuffer packet = pcm(48, 1, 0);
        for (int i = 0; i < 600; i++) map.observe(packet, i * 1000000L, 48000, 1);
        assertEquals(1, map.quietUntil(0, 1));
        assertTrue(map.observed(1));
        map.observe(packet, 600000000, 48000, 1);
        assertFalse(map.observed(1));
        assertTrue(map.observed(0));
        assertTrue(map.observed(600));
        for (int i = 601; i < 1200; i++) map.observe(packet, i * 1000000L, 48000, 1);
        assertFalse(map.observed(0));
        assertTrue(map.observed(600));
    }

    @Test public void matchingDecoderWithAnEmptyQueueHasNoEndOrInheritedOpening() {
        Object owner = new Object();
        OriginalAudio map = new OriginalAudio(), staged = new OriginalAudio();
        ByteBuffer first = pcm(960, 2, 0);
        map.decoded(owner, null, 0, true);
        map.finished(owner);
        assertEquals(0, map.confirmedEnd());
        staged.decoded(owner, first, 0, true);
        staged.decoded(owner, pcm(960, 2, 0), 20000, false);
        map.takeOpening(staged);
        assertFalse(map.isTwentyMsPacket(first, 0));
        map.decoded(owner, first, -20000, true);
        map.decoded(owner, pcm(960, 2, 0), 0, false);
        assertFalse(map.isTwentyMsPacket(first, -20000));
    }

    @Test public void skippingAnUnplayedPacketInvalidatesOldPredictions() {
        OriginalAudio map = new OriginalAudio();
        Object owner = new Object();
        ByteBuffer first = pcm(960, 2, 0), third = pcm(960, 2, 1000);
        map.decoded(owner, first, 0, true);
        map.decoded(owner, pcm(960, 2, 0), 20000, false);
        map.decoded(owner, third, 40000, false);
        map.decoded(owner, pcm(960, 2, 0), 60000, false);
        map.observe(first, 0, 48000, 2);
        assertEquals(40, map.quietUntil(0, 80));
        map.observe(third, 40000, 48000, 2);
        assertEquals(20, map.quietUntil(0, 80));
        assertEquals(60, map.earliest(0, 80));
        assertEquals(80, map.quietUntil(60, 100));
    }

    @Test public void decoderPreviewsExpireAtTheExactMillisecondOnLongTracks() {
        Object owner = new Object();
        for (int start : new int[]{1000, 1980, 1981, 1999, 3600980, 3600981}) {
            OriginalAudio audio = new OriginalAudio();
            ByteBuffer now = pcm(960, 2, 0);
            ByteBuffer next = pcm(960, 2, 0);
            // Only one sample vetoes the last millisecond before the break.
            next.putShort(next.position() + 19 * 48 * 4, (short) 97);
            // A previously played page beyond the preview must survive a rewind.
            int later = (start / 1000 + 2) * 1000;
            audio.observe(pcm(48, 2, 0), later * 1000L, 48000, 2);
            audio.decoded(owner, now, start * 1000L, false);
            audio.decoded(owner, next, (start + 20) * 1000L, false);
            assertTrue(audio.isTwentyMsPacket(now, start * 1000L));
            audio.observe(now, start * 1000L, 48000, 2);
            assertEquals(start + 39, audio.quietUntil(start, start + 40));
            assertEquals(start, audio.earliest(start - 1, start + 39));
            audio.decoded(owner, next, (start + 400) * 1000L, true);
            assertEquals(start + 20, audio.quietUntil(start, start + 40));
            assertEquals(start + 39, audio.earliest(start, start + 39));
            assertEquals(start, audio.earliest(start - 1, start + 20));
            assertEquals(later + 1, audio.quietUntil(later, later + 2));
        }
    }

    @Test public void fractionalMillisecondAtTheSinkCannotPromoteADecoderPreview() {
        OriginalAudio audio = new OriginalAudio();
        Object owner = new Object();
        ByteBuffer first = pcm(960, 2, 0);
        ByteBuffer next = pcm(960, 2, 0);
        audio.decoded(owner, first, 0, false);
        audio.decoded(owner, next, 20000, false);
        audio.observe(first, 1, 48000, 2);
        assertEquals(20, audio.quietUntil(1, 40));
        assertEquals(0, audio.quietUntil(0, 40));
    }

    @Test public void includeTheFirstFrameOfTheNextMillisecondEvenAtExactSampleRates() {
        OriginalAudio audio = new OriginalAudio();
        ByteBuffer input = pcm(96, 1, 0);
        input.putShort(input.position() + 47 * 2, (short) 97);
        audio.observe(input, 0, 48000, 1);
        assertEquals(1, audio.earliest(0, 2));
        // Exactly 1025 units squared on average, one above the quiet limit.
        ByteBuffer floor = pcm(48, 1, 32);
        for (int i = 0; i < 24; i++) {
            floor.putShort(floor.position() + i * 4, (short) 31);
            floor.putShort(floor.position() + i * 4 + 2, (short) 33);
        }
        audio.observe(floor, 0, 48000, 1);
        assertEquals(OriginalAudio.LOW, snapshot(audio, 0, 1)[0]);
    }

    @Test public void exactPacketIdentityIsRequiredEvenAtTheFirstMillisecond() {
        OriginalAudio audio = new OriginalAudio();
        Object owner = new Object();
        ByteBuffer first = pcm(960, 2, 0), next = pcm(960, 2, 0);
        audio.decoded(owner, first, 0, true);
        audio.decoded(owner, next, 20000, false);
        assertFalse(audio.isTwentyMsPacket(first, 1));
        assertFalse(audio.isTwentyMsPacket(first, 999));
        assertTrue(audio.isTwentyMsPacket(first, 0));
        audio.observe(first, 0, 48000, 2);
        assertEquals(40, audio.quietUntil(0, 40));
        audio.decoded(owner, pcm(960, 2, 800), 40000, false);
        audio.observe(next, 20000, 48000, 2);
        assertEquals(40, audio.quietUntil(0, 60));
        assertTrue(snapshot(audio, 0, 60)[40] >= OriginalAudio.ACTIVE);
    }

    @Test public void previewIsDiscardedAtPageBoundaryWithoutErasingConfirmedSamples() {
        for (long base : new long[]{0, 1000, 11000}) {
            OriginalAudio audio = new OriginalAudio();
            Object owner = new Object();
            ByteBuffer first = pcm(960, 2, 0);
            audio.decoded(owner, first, (base + 950) * 1000, true);
            audio.decoded(owner, pcm(960, 2, 0), (base + 970) * 1000, false);
            audio.decoded(owner, pcm(960, 2, 0), (base + 990) * 1000, false);
            audio.finished(owner);
            audio.observe(first, (base + 950) * 1000, 48000, 2);
            assertEquals(base + 1010, audio.confirmedEnd());
            audio.decoded(owner, pcm(960, 2, 0), (base + 2000) * 1000, true);
            assertEquals(0, audio.confirmedEnd());
            assertEquals(base + 970, audio.quietUntil(base + 950, base + 1010));
            assertEquals(base + 1010, audio.earliest(base + 950, base + 1010));
        }
    }

    @Test public void aStagedQueueMustNeverReplaceARealDecoderOrAnObservedPage() {
        Object owner = new Object();
        OriginalAudio staged = new OriginalAudio();
        ByteBuffer first = pcm(960, 2, 0), next = pcm(960, 2, 0);
        staged.decoded(owner, first, 0, true);
        staged.decoded(owner, next, 20000, false);
        OriginalAudio active = new OriginalAudio();
        active.decoded(new Object(), null, 0, true);
        active.takeOpening(staged);
        assertFalse(active.isTwentyMsPacket(first, 0));
        active = new OriginalAudio();
        active.observe(pcm(48,2,0), 0, 48000, 2);
        active.takeOpening(staged);
        assertFalse(active.isTwentyMsPacket(first, 0));
    }

    @Test public void crossesAFullSecondAtFortyFourPointOneWithoutShorteningTheEnd() {
        OriginalAudio audio = new OriginalAudio();
        audio.observe(pcm(44100, 1, 0), 0, 44100, 1);
        assertEquals(1000, audio.quietUntil(0, 1001));
        assertEquals(0, audio.earliest(0, 1000));
        audio.observe(pcm(44100, 1, 0), 1000999, 44100, 1);
        assertEquals(2000, audio.quietUntil(1001, 2001));
        assertEquals(1001, audio.earliest(0, 2000));
        assertEquals(1000, audio.quietUntil(0, 2001));
    }

    @Test public void aStalePacketCannotVouchForANewerBufferAtTheSameTimestamp() {
        Object owner = new Object();
        for (int kind = 0; kind < 5; kind++) {
            OriginalAudio audio = new OriginalAudio();
            ByteBuffer first = pcm(960, 2, 0), second = pcm(960, 2, 0);
            audio.decoded(owner, first, 19000, true);
            audio.decoded(owner, second, 39000, false);
            audio.finished(owner);
            if (kind == 0) first.limit(first.limit() - 4);
            audio.observe(kind == 1 ? pcm(960,2,0) : first, kind == 2 ? 19001 : 19000,
                    kind == 3 ? 44100 : 48000, kind == 4 ? 1 : 2);
            assertEquals(0, audio.confirmedEnd());
        }
    }


    @Test public void lookaheadRequiresAlignedMillisecondPositionsAtEverySecond() {
        for (long ms : new long[]{0,999,1000,1001,3599999,3600000}) {
            Object owner = new Object();
            OriginalAudio map = new OriginalAudio();
            ByteBuffer head = pcm(960,2,0);
            map.decoded(owner,head,ms*1000,true);
            map.decoded(owner,pcm(960,2,0),(ms+20)*1000,false);
            map.finished(owner);
            assertTrue(map.isTwentyMsPacket(head,ms*1000));
            assertFalse(map.isTwentyMsPacket(head,ms*1000+1));
            map.observe(head,ms*1000,48000,2);
            assertEquals(ms+40, map.confirmedEnd());
            assertEquals(ms+40,map.quietUntil(ms,ms+80));
            assertEquals(ms,map.earliest(ms-1<0 ? 0 : ms-1,ms+40));
            map.decoded(owner,pcm(960,2,0),(ms+40)*1000,false);
            assertEquals(0,map.confirmedEnd());
        }
    }

    @Test public void unalignedFramesCannotCreateAnExtraMillisecondOfSilence() {
        for (int rate : new int[]{8000,11025,16000,22050,24000,32000,44100,48000,96000,192000}) {
            for (int n : new int[]{rate/50,rate/10,rate/5,rate/2}) {
                OriginalAudio map = new OriginalAudio();
                long us = 987654321000L + 999 - ((long)n * 1000000 / rate) % 1000;
                long end = (us + (long)n * 1000000 / rate) / 1000;
                map.observe(pcm(n,1,0),us,rate,1);
                assertEquals(end,map.quietUntil((us+999)/1000,end+2));
                assertEquals((us+999)/1000,map.earliest(0,end));
            }
        }
    }

    @Test public void playbackMayCrossASecondWithoutTrustingTheNextUnobservedPage() {
        for (long ms : new long[]{1000,5000,1000000,43200000}) {
            OriginalAudio map = new OriginalAudio();
            map.observe(pcm(960,2,0),ms*1000,48000,2);
            assertEquals(ms,map.earliest(0,ms+1));
            assertEquals(ms+20,map.quietUntil(ms,ms+1000));
            assertEquals(ms+19,map.quietUntil(ms+19,ms+19));
            assertEquals(ms+18,map.earliest(ms+18,ms+18));
            assertEquals(ms+18,map.earliest(ms+18,ms+19));
            assertEquals(ms+20,map.quietUntil(ms+19,ms+20));
        }
    }

    @Test public void aShortFinalBufferNeverEndsAtThePreviousPacket() {
        Object owner = new Object();
        for (int ms = 1; ms < 20; ms++) {
            OriginalAudio audio = new OriginalAudio();
            ByteBuffer first = pcm(960, 2, 0);
            ByteBuffer tail = pcm(ms * 48, 2, 0);
            tail.putShort(tail.limit() - 2, (short) 2000);
            audio.decoded(owner, first, 979000, true);
            audio.decoded(owner, tail, 999000, false);
            audio.finished(owner);
            assertEquals(0, audio.confirmedEnd());
            audio.observe(first, 979000, 48000, 2);
            assertEquals(999 + ms, audio.confirmedEnd());
            assertEquals(998 + ms, audio.quietUntil(979, 1020));
            audio.observe(tail, 999000, 48000, 2);
            assertEquals(999 + ms, audio.confirmedEnd());
            assertEquals(998 + ms, audio.quietUntil(979, 1020));
        }
    }

    @Test public void anUnsupportedTailCannotCertifyThePreviousEnd() {
        Object owner = new Object();
        for (int frames : new int[]{0, 1, 47, 49, 959, 961, 1008}) {
            OriginalAudio audio = new OriginalAudio();
            ByteBuffer a = pcm(960, 2, 0), b = pcm(960, 2, 0);
            audio.decoded(owner, a, 1200000, true);
            audio.decoded(owner, b, 1220000, false);
            audio.observe(a, 1200000, 48000, 2);
            audio.decoded(owner, pcm(frames, 2, 0), 1240000, false);
            audio.finished(owner);
            assertEquals(0, audio.confirmedEnd());
            assertEquals(1220, audio.quietUntil(1200, 1250));
            audio.observe(b, 1220000, 48000, 2);
            assertEquals(0, audio.confirmedEnd());
        }
    }

    @Test public void changedShortPacketCannotEstablishAnEndOrAnInitialRate() {
        Object owner = new Object();
        for (int reason = 0; reason < 4; reason++) {
            OriginalAudio audio = new OriginalAudio();
            ByteBuffer a = pcm(960, 2, 0), b = pcm(480, 2, 0);
            audio.decoded(owner, a, 0, true);
            audio.decoded(owner, b, 20000, false);
            audio.finished(owner);
            assertTrue(audio.isTwentyMsPacket(a, 0));
            assertFalse(audio.isTwentyMsPacket(b, 20000));
            audio.observe(a, 0, 48000, 2);
            assertEquals(30, audio.confirmedEnd());
            if (reason == 0) b.limit(b.limit() - 4);
            if (reason == 1) b.order(ByteOrder.BIG_ENDIAN);
            if (reason == 2) b.position(4).limit(b.limit() - 2);
            if (reason == 3) b = pcm(480, 2, 0);
            audio.observe(b, 20000, 48000, 2);
            assertEquals(0, audio.confirmedEnd());
            assertEquals(30, audio.quietUntil(30, 50));
        }
    }

    @Test public void theFirstMillisecondCannotSignalEndByItself() {
        OriginalAudio audio = new OriginalAudio();
        Object owner = new Object();
        ByteBuffer first = pcm(48, 2, 0);
        audio.decoded(owner, first, 0, true);
        audio.observe(first, 0, 48000, 2);
        assertEquals(0, audio.confirmedEnd());
    }

    @Test public void anImpulseInTheFirstMillisecondDoesNotMaskTheRestOfTheTail() {
        OriginalAudio audio = new OriginalAudio();
        Object owner = new Object();
        ByteBuffer first = pcm(960, 2, 0), last = pcm(480, 2, 0);
        last.putShort(last.position(), (short) 1200);
        audio.decoded(owner, first, 0, true);
        audio.decoded(owner, last, 20000, false);
        audio.finished(owner);
        audio.observe(first, 0, 48000, 2);
        assertEquals(20, audio.quietUntil(0, 30));
        assertEquals(30, audio.quietUntil(21, 31));
        assertEquals(21, audio.earliest(0, 30));
    }

    @Test public void aShortPacketNeedsAnEndMarkerBeforeLookahead() {
        OriginalAudio audio = new OriginalAudio();
        Object owner = new Object();
        ByteBuffer first = pcm(960, 2, 0), shortPacket = pcm(480, 2, 0);
        audio.decoded(owner, first, 0, true);
        audio.decoded(owner, shortPacket, 20000, false);
        audio.observe(first, 0, 48000, 2);
        assertEquals(20, audio.quietUntil(0, 30));
        assertEquals(0, audio.confirmedEnd());
        ByteBuffer next = pcm(960, 2, 0);
        audio.decoded(owner, next, 30000, false);
        audio.finished(owner);
        audio.observe(shortPacket, 20000, 48000, 2);
        assertEquals(0, audio.confirmedEnd());
        assertEquals(30, audio.quietUntil(0, 50));
        audio.observe(next, 30000, 48000, 2);
        assertEquals(50, audio.confirmedEnd());
    }

    @Test public void aPartialReplayInvalidatesBothEdgesAcrossPages() {
        OriginalAudio audio = new OriginalAudio();
        for (int channels : new int[]{1, 2}) {
            audio.observe(pcm(240, channels, 0), 998000, 48000, channels);
            ByteBuffer replay = pcm(96, channels, 0);
            replay.putShort(replay.position(), (short) 2000);
            replay.putShort(replay.limit() - 2, (short) -2000);
            audio.observe(replay, 999500, 48000, channels);
            assertEquals(999, audio.quietUntil(998, 1003));
            assertEquals(1002, audio.earliest(998, 1003));
            assertEquals(OriginalAudio.UNKNOWN, snapshot(audio, 0, 1000)[999]);
            assertArrayEquals(new short[]{OriginalAudio.QUIET, OriginalAudio.UNKNOWN,
                    OriginalAudio.QUIET}, snapshot(audio, 1000, 3));
        }
    }

    @Test public void aPartialReplayCannotKeepAnOldAttackOrQuietGap() {
        for (int sample : new int[]{0, 5000}) {
            OriginalAudio audio = new OriginalAudio();
            audio.observe(pcm(240, 2, sample), 38000, 48000, 2);
            audio.observe(pcm(1, 2, 200), 40000, 48000, 2);
            assertEquals(OriginalAudio.UNKNOWN, snapshot(audio, 0, 43)[40]);
            audio.observe(pcm(48, 2, 0), 40000, 48000, 2);
            assertEquals(41, audio.quietUntil(40, 41));
            audio.observe(pcm(24, 2, 33), 40500, 48000, 2);
            assertEquals(40, audio.quietUntil(40, 41));
            assertEquals(OriginalAudio.UNKNOWN, snapshot(audio, 0, 43)[40]);
        }
    }

    @Test public void aFractionOfAMicrosecondStillOverlapsTheNextBin() {
        OriginalAudio audio = new OriginalAudio();
        audio.observe(pcm(240, 1, 0), 8000, 48000, 1);
        // One 44.1 kHz frame lasts just over 22 microseconds.
        audio.observe(pcm(1, 1, 2000), 9978, 44100, 1);
        assertEquals(9, audio.quietUntil(8, 13));
        assertEquals(11, audio.earliest(8, 13));
        assertEquals(OriginalAudio.UNKNOWN, snapshot(audio, 0, 13)[10]);
    }

    @Test public void anExactReplayEndAndAnEmptyReadPreserveAdjacentBins() {
        OriginalAudio audio = new OriginalAudio();
        audio.observe(pcm(240, 1, 0), 5000, 48000, 1);
        audio.observe(pcm(0, 1, 0), 5500, 48000, 1);
        assertEquals(10, audio.quietUntil(5, 10));
        audio.observe(pcm(48, 1, 0), 6000, 48000, 1);
        assertEquals(10, audio.quietUntil(5, 10));
        audio.observe(pcm(24, 1, 1000), 6500, 48000, 1);
        assertEquals(7, audio.earliest(5, 10));
        assertEquals(6, audio.quietUntil(5, 10));
    }

    @Test public void zeroFragmentsOnlyPreservePreviouslyConfirmedQuiet() {
        OriginalAudio audio = new OriginalAudio();
        audio.observe(pcm(96, 2, 0), 9000, 48000, 2);
        audio.observe(pcm(48, 2, 5000), 11000, 48000, 2);
        audio.observe(pcm(144, 2, 0), 8500, 48000, 2);
        assertEquals(11, audio.quietUntil(9, 15));
        assertEquals(9, audio.earliest(0, 11));
        assertEquals(OriginalAudio.UNKNOWN, snapshot(audio, 0, 12)[11]);
        audio.observe(pcm(2, 2, 0), 9980, 48000, 2);
        assertEquals(11, audio.quietUntil(9, 15));
    }

    @Test public void anImpulseInTheMiddleDoesNotInvalidateTheQuietEdges() {
        OriginalAudio audio = new OriginalAudio();
        audio.observe(pcm(240, 2, 0), 9000, 48000, 2);
        ByteBuffer part = pcm(96, 2, 0);
        part.putShort(part.position() + 24 * 4, (short) 12000);
        part.putShort(part.position() + 72 * 4 - 2, (short) -12000);
        audio.observe(part, 10500, 48000, 2);
        assertEquals(11, audio.quietUntil(9, 14));
        assertEquals(12, audio.earliest(9, 14));
        assertEquals(6, part.position());
    }

    @Test public void preservingQuietRequiresAnUpperBoundOnEverySample() {
        for (int old : new int[]{32, 33, 96}) {
            for (int newer : new int[]{0, 1, 32, 33}) {
                OriginalAudio audio = new OriginalAudio();
                ByteBuffer previous = pcm(96, 2, 0);
                previous.putShort(previous.limit() - 2, (short) -old);
                audio.observe(previous, 23000, 48000, 2);
                assertEquals(25, audio.quietUntil(23, 26));
                audio.observe(pcm(23, 2, newer), 24000, 48000, 2);
                boolean safe = newer == 0 || old <= 32 && newer <= 32;
                assertEquals(safe ? 25 : 24, audio.quietUntil(23, 26));
            }
        }
    }

    @Test public void aChangedAttackAndASubQuarterFragmentAreUnknown() {
        for (int frames : new int[]{1, 2, 3, 4, 5, 22}) {
            for (int amplitude : new int[]{1, 130, 200, 1000}) {
                OriginalAudio audio = new OriginalAudio();
                audio.observe(pcm(48, 2, 1000), 41000, 48000, 2);
                short initial = snapshot(audio, 0, 42)[41];
                audio.observe(pcm(frames, 2, amplitude), 41000, 48000, 2);
                boolean same = frames >= 4 && amplitude == 1000;
                assertEquals(same ? initial : OriginalAudio.UNKNOWN, snapshot(audio, 0, 42)[41]);
                assertEquals(41, audio.quietUntil(41, 42));
            }
        }
    }

    @Test public void aReplayOnlyTouchesOverlappingQuartersOfAnAttack() {
        // A frame crossing the page edge cannot touch a fifth quarter.
        OriginalAudio edge = new OriginalAudio();
        ByteBuffer attack = pcm(48, 1, 0);
        for (int i = 0; i < 12; i++) attack.putShort(6 + i * 2, (short) 1000);
        edge.observe(attack, 999000, 48000, 1);
        short[] levels = new short[1000];
        edge.levels(0, levels);
        short edgeLevel = levels[999];
        edge.observe(pcm(1, 1, 0), 999978, 44100, 1);
        edge.levels(0, levels);
        assertEquals(edgeLevel, levels[999]);

        for (int part = 0; part < 4; part++) {
            for (int first = 0; first < 4; first++) {
                OriginalAudio audio = new OriginalAudio();
                ByteBuffer b = pcm(48, 2, 0);
                for (int frame = 0; frame < 12; frame++)
                    b.putShort(b.position() + (12 * part + frame) * 4, (short) 500);
                audio.observe(b, 123000, 48000, 2);
                short before = snapshot(audio, 0, 124)[123];
                assertTrue(before >= OriginalAudio.ACTIVE);
                audio.observe(pcm(12, 2, 0), 123000 + first * 250L, 48000, 2);
                assertEquals(part == first ? OriginalAudio.UNKNOWN : before, snapshot(audio, 0, 124)[123]);
            }
        }
    }

    @Test public void fractionalWritesRequireOneContinuousStereoMillisecond() {
        for (int split = 1; split < 48; split++) {
            for (int round : new int[]{0, 47}) {
                OriginalAudio map = new OriginalAudio();
                ByteBuffer first = pcm(split, 2, 7);
                map.observe(first, 999000, 48000, 2);
                assertEquals(999, map.quietUntil(999, 1001));
                ByteBuffer last = pcm(96 - split, 2, 7);
                map.observe(last, 999000 + (split * 1000 + round) / 48, 48000, 2);
                assertEquals(1001, map.quietUntil(999, 1002));
                assertEquals(6, first.position());
                assertEquals(6, last.position());
            }
        }
        for (int shift : new int[]{-1000, -1, 1, 1000}) {
            OriginalAudio map = new OriginalAudio();
            map.observe(pcm(24, 2, 0), 1000000, 48000, 2);
            map.observe(pcm(24, 2, 0), 1000500 + shift, 48000, 2);
            assertEquals(1000, map.quietUntil(1000, 1001));
        }
        for (int loud = 0; loud < 3; loud++) {
            OriginalAudio map = new OriginalAudio();
            for (int i = 0; i < 3; i++) {
                ByteBuffer piece = pcm(16, 2, 0);
                if (i == loud) piece.putShort(6 + 15 * 4 + 2, (short) 3000);
                map.observe(piece, i * 1000 / 3, 48000, 2);
            }
            short[] levels = new short[1];
            map.levels(0, levels);
            assertTrue(levels[0] >= OriginalAudio.ACTIVE);
            assertEquals(0, map.quietUntil(0, 1));
        }
    }

    @Test public void stereoEvidenceMustNeverGrantSilence() {
        for (int left : new int[]{-32768, -300, -100, 0, 100, 300, 32767}) {
            for (int right : new int[]{-32768, -300, -100, 0, 100, 300, 32767}) {
                ByteBuffer frame = pcm(48, 2, 0);
                for (int i = 0; i < 48; i++) {
                    frame.putShort(6 + 4 * i, (short) left);
                    frame.putShort(8 + 4 * i, (short) right);
                }
                OriginalAudio audio = new OriginalAudio();
                audio.observe(frame, 0, 48000, 2);
                short flags = snapshot(audio, 0, 1)[0];
                boolean quiet = left == 0 && right == 0;
                boolean side = !quiet && Math.abs(left + right) < 200;
                assertEquals(quiet ? 1 : 0, audio.quietUntil(0, 1));
                assertEquals(side, (flags & OriginalAudio.SIDE_ONLY) != 0);
                assertEquals(!quiet && !side && 6L * left * right >= (long) left * left + (long) right * right,
                        (flags & OriginalAudio.CENTER) != 0);
            }
        }
    }
}
