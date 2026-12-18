/* SPDX-License-Identifier: GPL-3.0-only */
package app.morphe.extension.youtube.patches.voiceovertranslation;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import org.junit.Test;
import static org.junit.Assert.*;

/** First-packet timing, prefetch and replay use the same media clock. */
public class AcousticWindowTest {
    private static final class Window {
        final OriginalAudio source = new OriginalAudio();
        final SpeechAlignment align = new SpeechAlignment();
        final SpeechPcm a, b;
        final long base;

        Window(int seconds) {
            a = new SpeechPcm(seconds);
            b = new SpeechPcm(seconds + 1);
            base = 1000000L * seconds;
            record(0, 2000, 0);
        }

        void record(int start, int end, int level) {
            ByteBuffer data = ByteBuffer.allocate((end - start) * 48).order(ByteOrder.LITTLE_ENDIAN);
            for (int i = 0; i < data.capacity(); i += 2) data.putShort(i, (short)level);
            source.observe(data, base + start * 1000L, 24000, 1);
        }

        void voice(int start, int end) {
            for (int i = start * 24; i < end * 24; i++) {
                SpeechPcm p = i < 24000 ? a : b;
                p.spoken[i % 24000] = true;
                p.samples[i % 24000] = (short)(i == start * 24 ? 1821 : i == end * 24 - 1 ? -1789 : 820);
            }
        }

        void present(int start, int end) {
            align.prepare(source, a, b, base + start * 1000L, (end - start) * 48, 48000);
        }

        int sample(int i) {
            return (i < 24000 ? align.first() : align.second()).samples[i % 24000];
        }

        void check(int from, int until) {
            assertEquals(1821, sample(from * 24));
            assertEquals(-1789, sample(until * 24 - 1));
            assertEquals(0, sample(until * 24));
        }
    }

    @Test public void correctEvenSmallDelaysOutsideRoundingError() {
        for (int onset : new int[]{5, 159, 160, 161, 390, 880, 995, 1000, 1340}) {
            for (int lag : new int[]{1,2,23,24,25,26,83}) {
                Window w = new Window(0);
                w.record(onset, onset + 430, 1000);
                w.voice(onset + lag, onset + lag + 200);
                w.present(0, 1800);
                int expected = onset + (lag > 1 ? 0 : lag);
                w.check(expected, expected + 200);
                if (lag <= 1) {
                    assertSame(w.a, w.align.first());
                    assertSame(w.b, w.align.second());
                }
            }
        }
    }

    @Test public void reusingAWindowNeedsTheSameObjectsAndNativePacket() throws Exception {
        Window w = new Window(8);
        w.record(842, 1280, 1700);
        w.voice(926, 1500);
        w.align.prefetch(w.source, w.a, w.b);
        short[] cached = w.align.cachedFit(w.a,w.b,926,1500,506,287 * 24);
        assertNotNull(cached);
        assertEquals(523 * 24, cached.length);
        w.present(780, 890);
        w.check(785,1280);
        w.present(842, 862);
        assertEquals(false, AlignmentBoundaryTest.field("afterSeek").get(w.align));
        w.check(785,1280);
        w.align.prepare(w.source, w.b, null, w.base + 1020000, 960, 48000);
        assertEquals(false, AlignmentBoundaryTest.field("afterSeek").get(w.align));
        assertEquals(-1789, w.align.first().samples[280 * 24 - 1]);
        w.align.prefetch(w.source, w.a, new SpeechPcm(10));
        assertNull(w.align.cachedFit(w.a,w.b,926,1500,506,287 * 24));
        w.align.prefetch(w.source, w.a, null);
        w.align.prefetch(w.source, null, w.b);
    }

    @Test public void onlyAnAdjacentNextBlockCanSupplyAPrecomputedEdit() throws Exception {
        Window w = new Window(0);
        w.align.prepare(w.source,w.a,new SpeechPcm(4),0,960,48000);
        assertNull(w.align.second());
        w.present(20,40);
        assertSame(w.b,w.align.second());
        SpeechPcm replacements = new SpeechPcm(1);
        w.align.prepare(w.source,w.a,replacements,40000,960,48000);
        assertSame(replacements,w.align.second());
        w.align.prepare(w.source,w.a,null,60000,960,48000);
        assertNull(w.align.second());
    }

    @Test public void jumpingExactlyToTheEditEndMustDiscardIt() throws Exception {
        for (int offset : new int[]{294,295,296,599,600,601,687,688,689}) {
            Window w = new Window(13);
            w.record(300,740,1800);
            w.voice(376,676);
            w.present(220,370);
            w.check(300,600);
            w.present(offset, offset + 10);
            boolean jump = offset < 295 || offset >= 688;
            assertEquals(jump, AlignmentBoundaryTest.field("afterSeek").get(w.align));
        }
    }

    @Test public void primingOnlyAccountsForAKnownOpeningHole() throws Exception {
        for (int first : new int[]{0, 10000, 10500, 19500, 20000}) {
            for (int gap : new int[]{1000, 1001, 10000, 10001}) {
                var w = new Window(0);
                w.align.prepare(w.source,w.a,w.b,0,first * 48 / 1000,48000);
                int us = first + gap;
                w.align.prepare(w.source,w.a,w.b,us,960,48000);
                boolean priming = first > 0 && first < 20000 && gap > 1000 && gap <= 10000;
                assertEquals(priming ? first / 1000 : 0, AlignmentBoundaryTest.field("openingGapStart").get(w.align));
                assertEquals(priming ? (us + 999) / 1000 : 0, AlignmentBoundaryTest.field("openingGapEnd").get(w.align));
            }
        }
    }

    @Test public void nonzeroSecondsCarryOnlyTheCommonQuietSuffix() throws Exception {
        for (int quiet : new int[]{0, 1, 159, 160, 161, 600}) {
            for (boolean translated : new boolean[]{false,true}) {
                var w = new Window(7);
                if (translated) w.voice(0,1000 - quiet);
                else w.record(0,1000 - quiet,900);
                w.present(980,1000);
                w.align.prepare(w.source, w.b, null, w.base + 1000000, 960, 48000);
                assertEquals(Math.min(160, quiet), AlignmentBoundaryTest.field("quietSuffix").get(w.align));
            }
        }
    }

    @Test public void reserveOnlyTheExactGapNeededByASynthesizedCue() {
        for (int budget : new int[]{265,266,267,300,399,400}) {
            Window w = new Window(2);
            w.record(280,280 + budget,800);
            w.voice(350,750);
            w.present(275,420);
            if (budget < 267) assertSame(w.a,w.align.first());
            else w.check(280,280 + budget);
        }
    }

    @Test public void aSecondIsolatedPairInTheSamePacketHasItsOwnTimeBudget() {
        var w = new Window(2);
        w.record(250,590,1200);
        w.record(880,1330,1400);
        w.voice(290,490);
        w.voice(930,1450);
        w.present(0,1000);
        w.check(250,450);
        w.check(845,1330);
        assertEquals(1821, w.a.samples[290 * 24]);
        assertEquals(1821, w.a.samples[930 * 24]);
    }

    private static void finishAt(Window w, int first, int last, int stop) {
        Object owner = new Object();
        ByteBuffer head = null;
        for (int i = first; i < stop; i += 20) {
            ByteBuffer packet = ByteBuffer.allocate(3840).order(ByteOrder.LITTLE_ENDIAN);
            for (int pos = 0; pos < packet.capacity(); pos += 2)
                packet.putShort(pos, (short) (i + pos / 192 < last ? 720 : 0));
            w.source.decoded(owner,packet,w.base + i * 1000L,i == first);
            if (i == first) head = packet;
        }
        w.source.finished(owner);
        w.source.observe(head,w.base + first * 1000L,48000,2);
        assertEquals(w.base/1000 + stop,w.source.confirmedEnd());
    }

    @Test public void rendererDeadlineUsesTheRealDecoderEndAndTheNativeVideoDuration() throws Exception {
        for (int seconds : new int[]{0,9}) {
            for (int delta : new int[]{-251,-250,-249,0,249,250,251}) {
                Window w = new Window(seconds);
                w.voice(200, 725);
                w.present(200,220);
                finishAt(w,200,550,1000);
                long end = seconds * 1000L + 1000 + delta;
                w.align.finish(w.source,w.base + 200000,end);
                if (Math.abs(delta) > 250) assertSame(w.a,w.align.first());
                else {
                    w.check(200,550);
                    assertEquals(seconds * 1000L + 200, AlignmentBoundaryTest.field("editedFrom").get(w.align));
                    assertEquals(end,AlignmentBoundaryTest.field("editedThrough").get(w.align));
                }
            }
        }
    }

    @Test public void aReleaseGuardCannotForceExcessiveCompression() {
        for (int length : new int[]{300,444,445,449,450,451,500,576,577}) {
            Window w = new Window(4);
            w.voice(200,200 + length);
            w.present(200,220);
            finishAt(w,200,500,1000);
            w.align.finish(w.source,w.base + 200000,5000);
            if (length > 450) assertSame(w.a,w.align.first());
            else w.check(200, Math.max(496, 200 + (length * 2 + 2) / 3));
        }
    }

    @Test public void shortUnvoicedBurstsNearTheLastVowelStayWithTheWord() {
        for (int gap : new int[]{1, 8, 11}) {
            Window w = new Window(1);
            w.voice(240,640);
            w.voice(640 + gap,641 + gap);
            w.present(240,260);
            finishAt(w,240,560,1000);
            w.align.finish(w.source,w.base + 240000,2000);
            w.check(240,556);
        }
    }

    @Test public void confirmedTailMustNotLeakAcrossTheEndOfTheMedia() {
        Window w = new Window(17);
        w.voice(240, 950);
        w.present(240,260);
        finishAt(w,240,900,900);
        w.align.finish(w.source,w.base + 240000,18000);
        w.check(240,900);
    }

    @Test public void incompleteDecoderHistoryVetoesAnEdit() {
        Window w = new Window(4);
        w.voice(240, 830);
        w.present(240,260);
        OriginalAudio sparse = new OriginalAudio();
        ByteBuffer p=ByteBuffer.allocate(3840).order(ByteOrder.LITTLE_ENDIAN);
        Object decoder = new Object();
        sparse.decoded(decoder,p,4880000,true);
        sparse.finished(decoder);
        sparse.observe(p,4880000,48000,2);
        assertEquals(4900,sparse.confirmedEnd());
        w.align.finish(sparse,w.base + 240000,5000);
        assertSame(w.a,w.align.first());
    }

    @Test public void clusteredReleaseAfterAFadingVowelKeepsTheVeryLastPulse() {
        Window w = new Window(4);
        w.voice(240,640);
        w.voice(663,664);
        w.voice(667,668);
        w.present(240,260);
        finishAt(w,240,560,1000);
        w.align.finish(w.source,w.base + 240000,5000);
        w.check(240,556);
    }


    @Test public void missingAudioNeverClosesAReleaseOrAddsStrengthToAnAttack() throws Exception {
        AlignmentBoundaryTest f = new AlignmentBoundaryTest();
        for (int i = 0; i <= 12; i++) {
            Arrays.fill(f.original, OriginalAudio.QUIET);
            f.original[600 + i] = OriginalAudio.UNKNOWN;
            assertEquals(i == 12 ? 600 : 0, f.call("release", f.original, 600, 1000));
        }
        Arrays.fill(f.original, OriginalAudio.QUIET);
        Arrays.fill(f.original, 600, 606, AlignmentBoundaryTest.FULL);
        for (int i : new int[]{601,602,603,608}) f.original[i] |= OriginalAudio.STRONG;
        f.original[607] = OriginalAudio.UNKNOWN;
        assertEquals(false, f.call("clearAttack", 600, 616));
        f.original[607] = OriginalAudio.QUIET;
        assertEquals(true, f.call("clearAttack", 600, 616));
        f.dub[340] = OriginalAudio.UNKNOWN;
        assertEquals(false, f.call("separated", 400));
        assertEquals(false, f.call("onePair", 20, 330, 40, 390, 1000));
    }

    @Test public void uncertainReleaseStillRespectsTheEarlierCutWithoutMovingTheAttack() throws Exception {
        for (int from : new int[]{240, 640, 734, 735, 800, 801}) {
            for (boolean sparse : new boolean[]{true, false}) {
                Window w = new Window(4);
                w.voice(from, 983);
                int offset = from * 24 + (from == 240 ? 1 : 0);
                if (sparse) {
                    w.a.samples[from * 24] = 0;
                    w.a.samples[offset] = 1821;
                } else {
                    Arrays.fill(w.a.samples, offset, 983 * 24, (short)12);
                    Arrays.fill(w.a.samples, from * 24, offset, (short)0);
                    w.a.samples[offset] = 15;
                    w.a.samples[983 * 24 - 1] = -16;
                }
                short[] backup = w.a.samples.clone();
                w.present(200,220);
                OriginalAudio data = sparse ? new OriginalAudio() : w.source;
                Object owner = new Object();
                ByteBuffer packet = ByteBuffer.allocate(3840).order(ByteOrder.LITTLE_ENDIAN);
                data.decoded(owner, packet, 4880000, true);
                data.finished(owner);
                data.observe(packet, 4880000, 48000, 2);
                w.align.finish(data, 4200000, 5000);
                if (from > 734) assertSame(w.a,w.align.first());
                else {
                    int cut = 900 * 24;
                    short[] expected = SpeechPcm.fit(Arrays.copyOfRange(backup, offset, 983 * 24), cut - offset);
                    assertArrayEquals(expected, Arrays.copyOfRange(w.align.first().samples, offset, cut));
                    assertEquals(backup[offset], w.sample(offset));
                    assertEquals(backup[983 * 24 - 1], w.sample(cut - 1));
                    assertEquals(0, w.sample(offset - 1));
                    assertEquals(0, w.sample(cut));
                    assertEquals(0, w.sample(983 * 24 - 1));
                    assertEquals(4000L + from, AlignmentBoundaryTest.field("editedFrom").get(w.align));
                    assertEquals(5000L, AlignmentBoundaryTest.field("editedThrough").get(w.align));
                }
                assertArrayEquals(backup,w.a.samples);
            }
        }
    }

    @Test public void noFitAcrossUnknownSoundCanUseUnboundedSpeedOrBorrowAPause() throws Exception {
        for (int length : new int[]{0,99,100,101,150,151,199,200,201,202}) {
            Window w = new Window(0);
            if (length > 0) w.voice(700,700+length);
            w.present(200,220);
            AlignmentBoundaryTest f = new AlignmentBoundaryTest();
            f.set("raw", w.a);
            f.set("output", w.a);
            f.call("fitToCutoff", 200, 800, 990);
            if (length <= 100 || length > 150) assertSame(w.a,f.clock.first());
            else {
                assertEquals(1821,f.clock.first().samples[700 * 24]);
                assertEquals(-1789,f.clock.first().samples[800 * 24 - 1]);
                assertEquals(0,f.clock.first().samples[800 * 24]);
            }
        }
    }


    @Test public void neverCutAnAlreadyOnTimeSoftAttackInsideTheVideo() {
        for (int start : new int[]{200, 670, 962, 1050}) {
            for (int amp : new int[]{17, 24, 29, 44, 88}) {
                Window w = new Window(7);
                w.record(start,start+580,1400);
                w.voice(start,start+480);
                for (int i=start*24; i<(start+86)*24; i++) {
                    SpeechPcm pcm = i < 24000 ? w.a : w.b;
                    pcm.samples[i%24000] = (short)(i%2==0 ? amp : -amp);
                }
                w.present(start-10,start+10);
                for (int i=start*24; i<(start+86)*24; i++)
                    assertEquals(i%2==0 ? amp : -amp, w.sample(i));
                assertEquals(820,w.sample((start+86)*24));
                assertEquals(-1789,w.sample((start+480)*24-1));
            }
        }
    }

    @Test public void aLateQuietConsonantTravelsWithItsVowelAcrossASecond() {
        for (int attack : new int[]{300,860,935,982,1112}) {
            Window w = new Window(8);
            w.record(attack,attack+520,670);
            w.voice(attack+87,attack+409);
            for (int i=(attack+87)*24;i<(attack+130)*24;i++)
                (i<24000?w.a:w.b).samples[i%24000] = (short)(i%2==0 ? -21 : 21);
            w.present(attack-10,attack+10);
            assertEquals(-21,w.sample(attack*24));
            assertEquals(21,w.sample((attack+43)*24-1));
            assertEquals(820,w.sample((attack+43)*24));
            assertEquals(-1789,w.sample((attack+322)*24-1));
        }
    }


    @Test public void anUnseenReleaseAllowsOnlyTheSafeAttackAfterATransient() {
        for (int noise : new int[]{394,395,396,398,399}) {
            Window w = new Window(4);
            OriginalAudio original = new OriginalAudio();
            ByteBuffer data = ByteBuffer.allocate(420 * 48).order(ByteOrder.LITTLE_ENDIAN);
            data.putShort(noise * 48, (short)110);
            for (int p=400*48; p<data.capacity(); p+=2) data.putShort(p,(short)1200);
            original.observe(data,4000000,24000,1);
            w.voice(570,930);
            w.align.prepare(original,w.a,w.b,4390000,1440,48000);
            if (noise == 394) w.check(400,760);
            else if (noise == 395) w.check(401,761);
            else assertSame(w.a,w.align.first());
        }
    }


    @Test public void earlyOpeningNoiseNeedsBothAnObservedReleaseAndAQuietMargin() {
        for (int first : new int[]{0, 40, 41, 65, 66, 67}) {
            for (boolean transientSound : new boolean[]{false,true}) {
                Window w = new Window(0);
                w.record(41,641,950);
                w.voice(164,560);
                if (transientSound) w.record(38,39,97);
                w.a.spoken[first*24] = true;
                w.a.samples[first*24] = 5;
                w.present(20,61);
                if (transientSound || first == 40 || first == 41) assertSame(w.a,w.align.first());
                else if (first<=41) w.check(41,437);
                else {
                    assertEquals(5, w.sample(41*24));
                    assertEquals(1821,w.sample((41+164-first)*24));
                }
            }
        }
    }

    @Test public void theBoundaryFrameOfTheVowelCannotCloseAPrecedingBreak() throws Exception {
        AlignmentBoundaryTest f = new AlignmentBoundaryTest();
        Arrays.fill(f.a.spoken,true);
        for (int n : new int[]{119,120,121}) {
            Arrays.fill(f.a.samples,(short)65);
            Arrays.fill(f.a.samples,120*24-n,120*24+1,(short)0);
            assertEquals(n>=120,f.call("splitAttack",70,120));
        }
    }

    @Test public void uncertainFitOnlyReadsUnplayedSamplesAtEveryChannelBoundary() throws Exception {
        for (int first : new int[]{199,303,897,999,1030}) {
            AlignmentBoundaryTest f = new AlignmentBoundaryTest();
            int limit=first+290;
            for (int i = 0; i<(limit+10)*24; i++) {
                SpeechPcm block=i<24000?f.a:f.b;
                block.samples[i%24000]=(short)(i<first*24?34:i==first*24?1504:770);
                block.spoken[i%24000]=true;
            }
            f.call("fitToCutoff",first,limit,limit+10);
            SpeechPcm[] output={f.clock.first(),f.clock.second()};
            assertEquals(34,output[(first-1)/1000].samples[(first*24-1)%24000]);
            assertEquals(1504,output[first/1000].samples[(first*24)%24000]);
            assertEquals(770,output[(limit-1)/1000].samples[(limit*24-1)%24000]);
            assertEquals(0,output[limit/1000].samples[(limit*24)%24000]);
        }
    }

    @Test public void aContinuousSoftPrefixCountsTowardsDurationButCannotStandInForAVowel() {
        for (int start : new int[]{60, 223, 878, 1040}) {
            for (int weak : new int[]{50, 64, 94, 121}) {
                for (int full : new int[]{62, 105, 139}) {
                    Window w = new Window(start == 60 ? 0 : 3);
                    w.record(start, start + 505, 740);
                    int voice = start + 102;
                    w.voice(voice, voice + weak + full);
                    for (int i = voice * 24; i < (voice + weak) * 24; i++)
                        (i < 24000 ? w.a : w.b).samples[i % 24000] = (short) (i % 2 == 0 ? 20 : -20);
                    w.present(start - 10, start + 10);
                    int expected = full < 80 ? voice : start;
                    assertEquals(20, w.sample(expected * 24));
                    assertEquals(-20, w.sample((expected + weak) * 24 - 1));
                    assertEquals(820, w.sample((expected + weak) * 24));
                    assertEquals(-1789, w.sample((expected + weak + full) * 24 - 1));
                    assertEquals(0, w.sample((expected + weak + full) * 24));
                }
            }
        }
    }

    @Test public void lowLevelFricativeStaysIntactAcrossTheSecondBoundary() {
        for (int floor : new int[]{0, 1, 3}) {
            for (int level : new int[]{7, 12, 16}) {
                Window w = new Window(3);
                w.record(814, 1480, 760);
                w.voice(957, 1310);
                for (int i = 0; i < 1040 * 24; i++) {
                    SpeechPcm block = i < 24000 ? w.a : w.b;
                    block.spoken[i % 24000] = true;
                    int magnitude = i < 957 * 24 ? floor : level;
                    block.samples[i % 24000] = (short) (i % 2 == 0 ? magnitude : -magnitude);
                }
                w.present(800, 840);
                if (floor != 0) {
                    assertSame(w.a, w.align.first());
                    assertSame(w.b, w.align.second());
                    continue;
                }
                for (int i = 0; i < 83 * 24; i++)
                    assertEquals(i % 2 == 0 ? level : -level, w.sample(814 * 24 + i));
                assertEquals(820, w.sample(897 * 24));
                assertEquals(-1789, w.sample(1167 * 24 - 1));
            }
        }
    }
}
