/* SPDX-License-Identifier: GPL-3.0-only */
package app.morphe.extension.youtube.patches.voiceovertranslation;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import org.junit.Test;
import static org.junit.Assert.*;

public class SpeechPcmTest {
    private static short[] finishInQuiet(short[] input, int deadline) {
        OriginalAudio original = new OriginalAudio();
        original.observe(ByteBuffer.allocate(input.length * 2), 0, 24000, 1);
        return SpeechPcm.finish(input, deadline, original, 0);
    }

    @Test public void aLouderPeakNeverRemovesAWeakAttack() {
        assertEquals(0, SpeechPcm.synthesisStart(new short[0]));
        assertEquals(48, SpeechPcm.synthesisStart(new short[48]));
        short[] clip = new short[1000];
        java.util.Arrays.fill(clip, 10, 90, (short) -3);
        clip[90] = 4;
        clip[200] = 12287;
        assertEquals(10, SpeechPcm.synthesisStart(clip));
        clip[200] = 12288;
        assertEquals(10, SpeechPcm.synthesisStart(clip));
        clip[200] = Short.MIN_VALUE;
        assertEquals(10, SpeechPcm.synthesisStart(clip));
        clip[20] = -4;
        assertEquals(10, SpeechPcm.synthesisStart(clip));
        clip[10] = Short.MIN_VALUE;
        assertEquals(10, SpeechPcm.synthesisStart(clip));
    }

    @Test public void neverBorrowTimeFromMusicOrMissingOriginalAtTheVideoEnd() {
        for (int level : new int[]{-1, 4200}) {
            OriginalAudio original = new OriginalAudio();
            if (level > 0) {
                ByteBuffer b = ByteBuffer.allocate(50000);
                for (int i = 0; i < 25000; i++) b.putShort(2 * i, (short) level);
                original.observe(b, 0, 24000, 1);
            }
            short[] in = new short[25000];
            Arrays.fill(in, 0, 14000, (short) 200);
            Arrays.fill(in, 20000, in.length, (short) 1000);
            in[24999] = 445;
            short[] out = SpeechPcm.finish(in, 24000, original, 0);
            assertArrayEquals(Arrays.copyOf(in, 20000), Arrays.copyOf(out, 20000));
            assertEquals(445, out[23999]);
            assertEquals(0, out[24000]);
        }
    }

    @Test public void deadlinesAndGaps() {
        assertEquals(5000, SpeechPcm.earliestStart(0, 5000, 8000, 2999));
        assertEquals(5000, SpeechPcm.earliestStart(0, 5000, 8000, 3000));
        assertEquals(4999, SpeechPcm.earliestStart(0, 5000, 8000, 3001));
        assertEquals(1000, SpeechPcm.earliestStart(0, 5000, 8000, 7000));
        assertEquals(1234, SpeechPcm.earliestStart(1234, 5000, 8000, 7000));
        for (long boundary : new long[]{-1, 5000, 5001})
            assertEquals(5000, SpeechPcm.earliestStart(boundary, 5000, 8000, 9000));
        assertEquals(5000, SpeechPcm.earliestStart(0, 5000, 5000, 1));
        assertEquals(5000, SpeechPcm.earliestStart(0, 5000, 8000, -1));
    }

    @Test public void crossingSecondPreservesCursorClipsAndLeavesSilenceAlone() {
        SpeechPcm a = new SpeechPcm(3525), b = new SpeechPcm(3526);
        a.samples[23999] = 32000;
        a.spoken[23999] = true;
        b.samples[0] = -32000;
        b.spoken[0] = true;
        ByteBuffer pcm = ByteBuffer.allocateDirect(24).order(ByteOrder.LITTLE_ENDIAN);
        for (short v : new short[]{111,222,32000,30000,-32000,-30000,37,38,39,40,41,42}) pcm.putShort(v);
        pcm.position(4).limit(16).mark();
        a.mix(pcm, 3525999959L, 24000, 2, b, .5f, 1f);
        assertEquals(4, pcm.position());
        assertEquals(16, pcm.limit());
        assertEquals(4, pcm.reset().position());
        assertEquals(111, pcm.getShort(0));
        assertEquals(Short.MAX_VALUE, pcm.getShort(4));
        assertEquals(Short.MAX_VALUE, pcm.getShort(6));
        assertEquals(Short.MIN_VALUE, pcm.getShort(8));
        assertEquals(Short.MIN_VALUE, pcm.getShort(10));
        assertEquals(37, pcm.getShort(12));
        assertEquals(38, pcm.getShort(14));
    }

    @Test public void absoluteImpulseAfterSeekIsWithinOneOutputSample() {
        for (long second : new long[]{0, 1200, 2555, 3525, 3700, 14399}) {
            for (int rate : new int[]{24000, 44100, 48000, 96000}) {
                SpeechPcm a = new SpeechPcm(second);
                Arrays.fill(a.spoken, true);
                a.samples[240] = 20000;
                ByteBuffer b = ByteBuffer.allocate(rate / 25).order(ByteOrder.LITTLE_ENDIAN);
                a.mix(b, second * 1000000 + 1000, rate, 1, null, 0, .5f);
                int peak = 0;
                for (int i = 0; i < b.limit() / 2; i++) if (b.getShort(i * 2) > b.getShort(peak * 2)) peak = i;
                assertTrue(Math.abs(peak - .009 * rate) <= 1);
                assertTrue(b.getShort(peak * 2) >= 7000);
                assertTrue(b.getShort(peak * 2) <= 10000);
            }
        }
    }

    @Test public void preserveLongWeakTailRegardlessOfPeak() {
        short[] voice = new short[24000];
        Arrays.fill(voice, (short) 4);
        voice[0] = Short.MIN_VALUE;
        voice[11999] = 17;
        assertEquals(0, SpeechPcm.trailingPadding(voice));
        voice[23000] = 18;
        voice[0] = 300;
        assertEquals(0, SpeechPcm.trailingPadding(voice));
    }

    @Test public void endsWithLastConsonantAndNoTail() {
        short[] pcm = new short[24000];
        pcm[0] = 1234;
        pcm[16000] = 81;
        pcm[23801] = 5432;
        assertSame(pcm, finishInQuiet(pcm, 23802));
        short[] fixed = finishInQuiet(pcm, 22000);
        assertEquals(1234, fixed[0]);
        assertEquals(5432, fixed[21999]);
        for (int i = 22000; i < fixed.length; i++) assertEquals(0, fixed[i]);
        for (int size : new int[]{16000, 16001, 17999, 18000, 18001, 19103, 20191, 23999}) {
            pcm[23999] = -456;
            assertEquals(-456, SpeechPcm.fit(pcm, size)[size - 1]);
        }
    }

    @Test public void useOnlyTheNeededSilenceBeforeTheLastPhrase() {
        short[] input = new short[25000];
        Arrays.fill(input, 0, 14000, (short) 7);
        Arrays.fill(input, 19000, 25000, (short) 41);
        input[24999] = -10;
        short[] out = finishInQuiet(input, 24000);
        assertArrayEquals(Arrays.copyOf(input, 18500), Arrays.copyOf(out, 18500));
        assertEquals(41, out[18500]);
        assertEquals(41, out[21500]);
        assertEquals(-10, out[23999]);
        assertEquals(0, out[24000]);
        // A phrase entirely beyond the boundary still fits in preceding silence.
        short[] late = new short[25000];
        late[14000] = 73;
        Arrays.fill(late, 24100, late.length, (short) 42);
        out = finishInQuiet(late, 24000);
        assertEquals(73, out[14000]);
        assertEquals(0, out[23399]);
        assertEquals(42, out[23400]);
        assertEquals(42, out[23999]);
        assertEquals(0, out[24000]);
    }

    @Test public void compressOnlyWhatCannotFitInTheGap() {
        short[] input = new short[30000];
        Arrays.fill(input, 0, 14000, (short) 23);
        Arrays.fill(input, 18500, 30000, (short) 82);
        input[29999] = 31;
        short[] out = finishInQuiet(input, 24000);
        assertArrayEquals(Arrays.copyOf(input, 14000), Arrays.copyOf(out, 14000));
        assertEquals(0, out[15499]);
        assertEquals(82, out[15500]);
        assertEquals(31, out[23999]);
        assertEquals(0, out[24000]);
        assertEquals(31, input[29999]);
    }

    @Test public void continuousSpeechAtTheBoundary() {
        short[] pcm = new short[24000];
        Arrays.fill(pcm, (short) 31);
        pcm[23999] = -98;
        assertSame(pcm, finishInQuiet(pcm, 0));
        assertSame(pcm, finishInQuiet(pcm, pcm.length));
        assertSame(pcm, finishInQuiet(pcm, pcm.length + 1));
        short[] out = finishInQuiet(pcm, 22378);
        assertEquals(-98, out[22377]);
        assertEquals(0, out[22378]);
        assertEquals(0, out[23999]);
    }

    @Test(timeout = 4000) public void shortenOnlyWhenNeededAndKeepPitch() {
        short[] wave = new short[4800];
        for (int i = 0; i < wave.length; i++) wave[i] = (short) (10000 * Math.sin(i * Math.PI / 60));
        assertSame(wave, SpeechPcm.fit(wave, 4800));
        assertSame(wave, SpeechPcm.fit(wave, 8000));
        assertThrows(IllegalArgumentException.class, () -> SpeechPcm.fit(wave, 0));
        assertThrows(IllegalArgumentException.class, () -> SpeechPcm.fit(wave, 3199));
        short[] fitted = SpeechPcm.fit(wave, 3200);
        assertEquals(3200, fitted.length);
        int periods = 0;
        for (int i = 1; i < fitted.length; i++) if (fitted[i - 1] <= 0 && fitted[i] > 0) periods++;
        assertEquals(27, periods);
    }

    private static int originalLevel(SpeechPcm audio, int ms) {
        ByteBuffer pcm = ByteBuffer.allocate(2).order(ByteOrder.LITTLE_ENDIAN);
        pcm.putShort(0, (short) 10000);
        audio.mix(pcm, ms * 1000L, 24000, 1, null, .5f, 1);
        return pcm.getShort(0);
    }

    @Test public void pauseEnvelopePreservesBothEdgesAndFadesOverOneHundredMilliseconds() {
        SpeechPcm block = new SpeechPcm(0);
        Arrays.fill(block.spoken, true);
        short[] line = new short[7200];
        Arrays.fill(line, (short) 10);
        block.recoverDuringPauses(line, 2400);
        assertEquals(5000, originalLevel(block, 140));
        assertEquals(5050, originalLevel(block, 141));
        assertEquals(7500, originalLevel(block, 190));
        assertEquals(10000, originalLevel(block, 240));
        assertEquals(10000, originalLevel(block, 259));
        assertEquals(7500, originalLevel(block, 309));
        assertEquals(5050, originalLevel(block, 358));
        assertEquals(5000, originalLevel(block, 359));
    }

    @Test public void noRecoveryOnSpeechOrBriefQuiet() {
        SpeechPcm block = new SpeechPcm(0);
        Arrays.fill(block.spoken, true);
        short[] line = new short[7200];
        Arrays.fill(line, (short) 11);
        block.recoverDuringPauses(line, 0);
        assertEquals(5000, originalLevel(block, 150));
        Arrays.fill(line, (short) 1);
        line[0] = -33;
        block.recoverDuringPauses(line, 0);
        assertEquals(5000, originalLevel(block, 150));
        line[0] = -32;
        block.recoverDuringPauses(line, 0);
        assertEquals(10000, originalLevel(block, 150));
    }

    @Test public void openingOnlyRecoversAudibleSamplesInsideTheTrimmedPacket() {
        SpeechPcm clip = new SpeechPcm(0, true);
        assertEquals(24000, clip.samples.length);
        assertEquals(24000, clip.spoken.length);
        clip.samples[201] = 500;
        clip.spoken[202] = true;
        assertSame(clip, clip.recoverOpening(200, 504));
        clip.spoken[201] = true;
        clip.samples[503] = -770;
        clip.spoken[503] = true;
        clip.samples[504] = 177;
        clip.spoken[504] = true;
        clip.samples[505] = 200;
        clip.samples[808] = 101;
        clip.spoken[808] = true;
        assertSame(clip, clip.recoverOpening(-1, 504));
        assertSame(clip, clip.recoverOpening(201, 201));
        assertSame(clip, clip.recoverOpening(201, 505));
        SpeechPcm fixed = clip.recoverOpening(200, 504);
        assertNotSame(clip, fixed);
        assertTrue(fixed.synthesized);
        assertEquals(177, clip.samples[504]);
        assertEquals(500, fixed.samples[504]);
        for (int i = 505; i < 806; i++) {
            assertEquals(0, fixed.samples[i]);
            assertTrue(fixed.spoken[i]);
        }
        assertEquals(-770, fixed.samples[806]);
        assertEquals(177, fixed.samples[807]);
        assertEquals(101, fixed.samples[808]);
        assertTrue(fixed.spoken[808]);
        SpeechPcm later = new SpeechPcm(1);
        later.spoken[201] = true;
        later.samples[201] = 1234;
        assertSame(later, later.recoverOpening(200, 504));
    }

    @Test public void openingUnderPressureUsesOnlyTheFirst125Milliseconds() {
        SpeechPcm clip = new SpeechPcm(0);
        Arrays.fill(clip.spoken, true);
        Arrays.fill(clip.samples, (short) 10);
        clip.samples[0] = 13000;
        clip.samples[3503] = -7400;
        clip.samples[3504] = 2500;
        SpeechPcm fixed = clip.recoverOpening(0, 504);
        assertEquals(13000, fixed.samples[504]);
        assertEquals(-7400, fixed.samples[3503]);
        assertEquals(2500, fixed.samples[3504]);
        assertTrue(fixed.spoken[3503]);
        assertEquals(10, clip.samples[504]);
    }

    @Test public void singlePassFitAndShortResamplingRespectTheRequestedBudget() {
        short[] input = new short[211];
        for (int i = 0; i < input.length; i++) input[i] = (short) (i * 83 - 12000);
        assertSame(input, SpeechPcm.fit(input, 211));
        assertThrows(IllegalArgumentException.class, () -> SpeechPcm.fit(input, -1));
        assertThrows(IllegalArgumentException.class, () -> SpeechPcm.fit(input, 140));
        short[] small = Arrays.copyOf(input, 48);
        for (int n = 47; n >= 32; n--) {
            short[] out = SpeechPcm.fit(small, n);
            assertEquals(n, out.length);
            assertEquals(small[0], out[0]);
            assertEquals(small[47], out[n - 1]);
            for (int i = 1; i < n; i++) assertTrue(out[i] > out[i - 1]);
        }
        assertThrows(IllegalArgumentException.class, () -> SpeechPcm.fit(small, 31));
        assertThrows(IllegalArgumentException.class, () -> SpeechPcm.fit(small, 0));
    }

    @Test public void anAsymmetricWaveMustLockTheLastOverlapToTheRelease() {
        // Three hops. The first is untouched, the second crossfades
        // into the final two hops of the input, the last is copied.
        for (int hop : new int[]{16, 17, 100, 299, 300}) {
            int skip = hop / 2;
            short[] wave = new short[3 * hop + skip];
            for (int i = 0; i < wave.length; i++) wave[i] = (short) ((i * 3571) % 20011 - 10500);
            short[] out = SpeechPcm.fit(wave, 3 * hop);
            for (int i = 0; i < hop; i++) {
                assertEquals(wave[i], out[i]);
                int sum = wave[hop + i] * (hop - i) + wave[hop + skip + i] * i;
                assertEquals(Math.abs(sum) < hop ? Integer.signum(sum) : sum / hop, out[hop + i]);
                assertEquals(wave[2 * hop + skip + i], out[2 * hop + i]);
            }
        }
    }

    @Test public void resamplingReadsBothSidesOfASecondAndPreservesUnspokenFrames() {
        SpeechPcm a = new SpeechPcm(67);
        SpeechPcm b = new SpeechPcm(68);
        ByteBuffer stereo = ByteBuffer.allocate(38).order(ByteOrder.LITTLE_ENDIAN);
        for (int i = 0; i < 19; i++) stereo.putShort(2 * i, (short) (10 + i));
        stereo.position(6).mark();
        a.samples[23999] = 1200;
        a.spoken[23999] = true;
        b.samples[0] = 2000;
        b.samples[1] = 3000;
        b.spoken[0] = true;
        a.mix(stereo, 67999875, 48000, 2, b, .5f, 1);
        assertEquals(6, stereo.reset().position());
        for (int i = 0; i < 11; i++) assertEquals(10 + i, stereo.getShort(2 * i));
        for (int i = 0; i < 4; i++) {
            int voice = new int[]{1200, 1600, 2000, 2500}[i];
            for (int c = 0; c < 2; c++) {
                int j = i * 2 + c + 11;
                assertEquals(voice + Math.round((10 + j) * .5f), stereo.getShort(2 * j));
            }
        }
        stereo.position(0).limit(12);
        a.mix(stereo, 67999875, 48000, 1, null, 0, 1);
        assertEquals(1200, stereo.getShort(10));
    }

    @Test public void copiedRecoveryIsIndependentAndMultiplePausesDoNotResetEachOther() {
        SpeechPcm source = new SpeechPcm(0);
        Arrays.fill(source.spoken, true);
        source.recoverDuringPauses(new short[7200], -24 * 150);
        source.recoverDuringPauses(new short[7200], 24 * 850);
        SpeechPcm copy = source.copy();
        assertEquals(10000, originalLevel(copy, 0));
        assertEquals(10000, originalLevel(copy, 999));
        assertEquals(5000, originalLevel(copy, 500));
        copy.clearRecovery(999 * 24);
        assertEquals(5000, originalLevel(copy, 999));
        assertEquals(10000, originalLevel(source, 999));
        assertEquals(10000, originalLevel(copy, 998));
        ByteBuffer pcm = ByteBuffer.allocate(2).putShort(0, (short) 1000);
        source.mix(pcm, 0, 24000, 1, null, 0, 1);
        assertEquals(0, pcm.getShort(0));
        pcm.putShort(0, (short) 1000);
        source.mix(pcm, 0, 24000, 1, null, 1.5f, 1);
        assertEquals(1500, pcm.getShort(0));
    }

    @Test public void ditherAtTheExactEnergyLimitAndOneSampleOver() {
        for (short peak : new short[]{10, 11, 32, 33}) {
            short[] clip = new short[7200];
            Arrays.fill(clip, (short) -10);
            clip[400] = peak;
            SpeechPcm block = new SpeechPcm(0);
            Arrays.fill(block.spoken, true);
            block.recoverDuringPauses(clip, 0);
            assertEquals(peak == 10 ? 10000 : 5000, originalLevel(block, 150));
        }
    }

    @Test public void weakFadeIsNeverPadding() {
        short[] clip = new short[3400];
        clip[0] = 16000;
        clip[999] = -17;
        Arrays.fill(clip, 1000, 3400, (short) -16);
        assertEquals(0, SpeechPcm.trailingPadding(clip));
        Arrays.fill(clip, 1001, 3400, (short) 0);
        assertEquals(2399, SpeechPcm.trailingPadding(clip));
    }

    @Test public void exactGapBeforeDeadlineMovesOnlyTheUnplayedWord() {
        short[] clip = new short[9800];
        Arrays.fill(clip, 0, 2400, (short) 501);
        Arrays.fill(clip, 4800, 9800, (short) 601);
        clip[4800] = -14512;
        clip[9799] = 13009;
        OriginalAudio audio = new OriginalAudio();
        audio.observe(ByteBuffer.allocate(2400 * 2), 5100000, 24000, 1);
        short[] fixed = SpeechPcm.finish(clip, 7400, audio, 5000);
        assertArrayEquals(Arrays.copyOf(clip, 2400), Arrays.copyOf(fixed, 2400));
        assertEquals(0, fixed[3599]);
        assertEquals(-14512, fixed[3600]);
        assertEquals(13009, fixed[7399]);
        assertEquals(0, fixed[7400]);
        assertSame(clip, SpeechPcm.finish(clip, -1, audio, 5000));
        assertSame(clip, SpeechPcm.finish(clip, 0, audio, 5000));
        assertSame(clip, SpeechPcm.finish(clip, clip.length, audio, 5000));
    }

    @Test public void leadNeverCrossesThePreviousLineOrAnInvalidCue() {
        assertEquals(0, SpeechPcm.earliestStart(0, 700, 800, 800));
        assertEquals(700, SpeechPcm.earliestStart(0, 700, 700, 200));
        assertEquals(700, SpeechPcm.earliestStart(700, 700, 800, 200));
    }

    @Test public void unspokenSamplesMustNotLeakIntoTheRecoveredOpening() {
        SpeechPcm clip = new SpeechPcm(0);
        clip.samples[0] = 11;
        clip.spoken[0] = true;
        clip.samples[1] = 8765;
        clip.samples[2] = 22;
        clip.spoken[2] = true;
        clip.samples[482] = 41;
        clip.spoken[482] = true;
        SpeechPcm result = clip.recoverOpening(0, 480);
        assertEquals(11, result.samples[480]);
        assertEquals(0, result.samples[481]);
        assertEquals(22, result.samples[482]);
        assertEquals(41, result.samples[962]);
    }

    @Test public void pauseRecoveryCarriesOnlyAcrossContiguousDigitalQuiet() {
        short[] two = new short[14401];
        two[7200] = 33;
        Arrays.fill(two, 7201, two.length, (short) 10);
        SpeechPcm clip = new SpeechPcm(0);
        Arrays.fill(clip.spoken, true);
        clip.recoverDuringPauses(two, 23);
        assertEquals(10000, originalLevel(clip, 150));
        assertEquals(5000, originalLevel(clip, 301));
        assertEquals(10000, originalLevel(clip, 451));
        assertEquals(5000, originalLevel(clip, 601));
        SpeechPcm noisy = new SpeechPcm(0);
        Arrays.fill(noisy.spoken, true);
        two[8500] = -11;
        noisy.recoverDuringPauses(two, 23);
        assertEquals(5000, originalLevel(noisy, 451));
    }

    @Test public void fractionalSamplePositionsNeverDriftAcrossALongBuffer() {
        SpeechPcm clip = new SpeechPcm(600);
        Arrays.fill(clip.spoken, true);
        for (int i = 0; i < 24000; i++) clip.samples[i] = (short) (i % 2 == 0 ? -24000 : 24000);
        ByteBuffer pcm = ByteBuffer.allocate(24000 * 2);
        clip.mix(pcm, 600000000L, 48000, 1, null, 0, 1);
        for (int i = 0; i < 24000; i++) {
            int expected = i % 2 != 0 ? 0 : i % 4 == 0 ? -24000 : 24000;
            assertEquals(expected, pcm.getShort(i * 2));
        }
    }

    @Test public void speechDoesNotMoveIntoAnUnverifiedEndGap() {
        short[] input = new short[7200];
        Arrays.fill(input, 0, 2400, (short) 71);
        Arrays.fill(input, 4800, 7200, (short) 72);
        input[7199] = -9876;
        assertThrows(IllegalArgumentException.class,
                () -> SpeechPcm.finish(input, 4800, new OriginalAudio(), 99000));
        short[] shortened = SpeechPcm.finish(input, 6400, new OriginalAudio(), 99000);
        assertEquals(71, shortened[0]);
        assertEquals(-9876, shortened[6399]);
        for (int i = 6400; i < shortened.length; i++) assertEquals(0, shortened[i]);
    }

    @Test public void normalizedOverlapChoosesTheRightPhaseEvenIfAnotherPeakIsLouder() {
        // A pulse train with alternating amplitudes and a quiet harmonic.
        // The best match at the second hop is deliberately off-centre.
        for (int period : new int[]{29, 43, 137}) {
            short[] in = new short[1500];
            for (int i = 0; i < in.length; i++) {
                int phase = i % period;
                in[i] = (short) ((phase * phase * 109 % 199 - 99) * (1 + i / 41));
            }
            short[] out = SpeechPcm.fit(in, 1150);
            for (int i = 0; i < 300; i++) assertEquals(in[i], out[i]);
            int best = 0;
            double peak = Double.NEGATIVE_INFINITY;
            for (int offset = 351; offset <= 599; offset++) {
                long power = 1, dot = 0;
                for (int j = 0; j < 300; j += 4) {
                    int sample = in[offset + j];
                    dot += sample * in[300 + j];
                    power += sample * sample;
                }
                double score = dot / Math.sqrt(power);
                if (score > peak) {
                    best = offset;
                    peak = score;
                }
            }
            for (int i = 0; i < 300; i++) {
                int sum = in[300 + i] * (300 - i) + in[best + i] * i;
                int expected = Math.abs(sum) < 300 ? Integer.signum(sum) : sum / 300;
                assertEquals(expected, out[300 + i]);
            }
            assertEquals(in[1499], out[1149]);
        }
    }

    @Test public void trailingSilenceStopsAtTheLastSampleAboveTheChosenFloor() {
        assertEquals(0, SpeechPcm.trailingPadding(new short[0]));
        assertEquals(100, SpeechPcm.trailingPadding(new short[100]));
        assertEquals(0, SpeechPcm.trailingPadding(new short[]{0, Short.MIN_VALUE}));
        short[] ending = {Short.MIN_VALUE, 57, -16, 15, -1, 0};
        assertEquals(1, SpeechPcm.trailingPadding(ending));
    }

    @Test public void lookaheadStopsAtTheSameSampleOnBothSidesOfASeek() {
        // Add one noisy sample just outside the 300 ms context. It must
        // never cancel recovery at either end of the current second.
        for (int pos : new int[]{0, 38401}) {
            short[] line = new short[38402];
            Arrays.fill(line, (short) 10);
            line[pos] = 11;
            SpeechPcm current = new SpeechPcm(0, true);
            Arrays.fill(current.spoken, true);
            current.recoverDuringPauses(line, -7201);
            assertEquals(10000, originalLevel(current, 0));
            assertEquals(10000, originalLevel(current, 999));
        }
    }

    @Test public void aPartialMillisecondCannotUndoTheFadeOnAnEarlierLine() {
        SpeechPcm current = new SpeechPcm(0);
        Arrays.fill(current.spoken, true);
        current.recoverDuringPauses(new short[24000], 0);
        // The new quiet region starts a single sample into millisecond 200.
        current.recoverDuringPauses(new short[7300], 4801);
        assertEquals(10000, originalLevel(current, 200));
        assertEquals(5000, originalLevel(current, 201));
        assertEquals(10000, originalLevel(current, 504));
        current.reservePause(1, 15);
        current.reservePause(984, 1000);
        assertTrue(current.reserved(1));
        assertFalse(current.reserved(15));
        assertTrue(current.reserved(999));
    }

    @Test public void firstSyllableAtTheEdgeOfTheRecoveryWindowSurvives() {
        SpeechPcm clip = new SpeechPcm(0);
        Arrays.fill(clip.samples, 0, 3503, (short) 80);
        Arrays.fill(clip.spoken, 0, 3503, true);
        clip.samples[3502] = -155;
        SpeechPcm fixed = clip.recoverOpening(0, 504);
        assertEquals(-155, fixed.samples[3502]);
        assertEquals(0, fixed.samples[3503]);
    }

    @Test public void preserveTheFirstQuietConsonantWithoutDelayingTheNextVoice() {
        short[] quiet = new short[3100];
        quiet[0] = 999;
        Arrays.fill(quiet, 1, quiet.length, (short) 1);
        assertEquals(0, SpeechPcm.trailingPadding(quiet));
        quiet[0] = 0;
        quiet[72] = -4;
        quiet[200] = Short.MIN_VALUE;
        assertEquals(1, SpeechPcm.synthesisStart(quiet));
    }

    @Test public void tinyWaveformKeepsItsLastSampleAcrossTheRateBoundary() {
        short[] input = new short[49];
        for (int i = 0; i < input.length; i++) input[i] = (short) i;
        short[] intermediate = SpeechPcm.fit(input, 33);
        assertThrows(IllegalArgumentException.class, () -> SpeechPcm.fit(input, 32));
        assertEquals(48, intermediate[32]);
    }

    @Test public void leadingSilenceNeverConsumesAnInvalidCueOrAnEarlierLine() {
        assertEquals(100, SpeechPcm.earliestStart(0, 100, 100, 160));
        assertEquals(0, SpeechPcm.earliestStart(0, 100, 110, 110));
        assertEquals(100, SpeechPcm.earliestStart(100, 100, 105, 50));
        assertEquals(100, SpeechPcm.earliestStart(0, 100, 200, 0));
    }

    @Test public void weakNegativeAttackAndClippedPeakKeepTheirOwnPositions() {
        short[] clip = new short[3600];
        clip[12] = -4;
        clip[1000] = Short.MIN_VALUE;
        assertEquals(12, SpeechPcm.synthesisStart(clip));
        clip[12] = -3;
        assertEquals(12, SpeechPcm.synthesisStart(clip));
        clip[12] = 4;
        assertEquals(12, SpeechPcm.synthesisStart(clip));
        clip[12] = 3;
        assertEquals(12, SpeechPcm.synthesisStart(clip));
        Arrays.fill(clip, (short) 0);
        clip[0] = 999;
        assertEquals(3599, SpeechPcm.trailingPadding(clip));
    }

    @Test public void preserveAnUnspokenHoleAtTheEndOfTheOpeningBudget() {
        SpeechPcm speech = new SpeechPcm(0);
        int first = 478, to = 480;
        Arrays.fill(speech.samples, first, 3481, (short) 72);
        Arrays.fill(speech.spoken, first, 3481, true);
        speech.spoken[908] = false;
        speech.samples[3479] = -2000;
        speech.samples[3480] = 666;
        assertSame(speech, speech.recoverOpening(first, first));
        SpeechPcm edited = speech.recoverOpening(first, to);
        assertEquals(-2000, edited.samples[3479]);
        assertEquals(666, edited.samples[3480]);
        assertEquals(72, speech.samples[to]);
        speech.spoken[909] = false;
        edited = speech.recoverOpening(first, to);
        assertEquals(72, edited.samples[909]);
        assertEquals(-2000, edited.samples[3479]);
    }

    @Test public void noGainRecoveryWhenMutedEvenInsideALongSilentInterval() {
        SpeechPcm block = new SpeechPcm(0);
        Arrays.fill(block.spoken, true);
        block.recoverDuringPauses(new short[24000], 0);
        for (float gain : new float[]{0f, .25f, 1f}) {
            ByteBuffer pcm = ByteBuffer.allocate(2).order(ByteOrder.LITTLE_ENDIAN);
            pcm.putShort(0, (short) 4000);
            block.mix(pcm, 500000, 24000, 1, null, gain, 1f);
            assertEquals(gain == 0 ? 0 : 4000, pcm.getShort(0));
        }
    }

    @Test public void deadlineCannotDiscardTheFirstSoundOrFitTheNextWordTwice() {
        for (int silence : new int[]{2399, 2400, 2401}) {
            int begin = silence + 1000;
            short[] clip = new short[begin + 1201];
            Arrays.fill(clip, 0, 1000, (short) 888);
            Arrays.fill(clip, begin, clip.length, (short) 444);
            clip[0] = -222;
            clip[clip.length - 1] = 999;
            int deadline = clip.length - 1200;
            short[] result = finishInQuiet(clip, deadline);
            assertEquals(-222, result[0]);
            assertEquals(999, result[deadline - 1]);
            assertEquals(0, result[deadline]);
            if (silence >= 2400) {
                assertEquals(888, result[999]);
                assertEquals(0, result[1000]);
                assertEquals(0, result[deadline - 802]);
                assertEquals(444, result[deadline - 801]);
            }
            assertSame(clip, finishInQuiet(clip, clip.length));
            assertSame(clip, finishInQuiet(clip, 0));
        }
    }

    @Test public void fractionalTailMustNotOverwriteThePriorConsonant() {
        for (int i = 1; i <= 24; i++) {
            int start = 12000 + i;
            short[] clip = new short[start + 5000];
            clip[start - 2401] = -431;
            Arrays.fill(clip, start, clip.length, (short) 502);
            clip[start] = 302;
            clip[clip.length-1] = -399;
            short[] tight = SpeechPcm.finish(clip, start + 3333, new OriginalAudio(), 0);
            assertEquals(-431, tight[start - 2401]);
            assertEquals(302, tight[start]);
            assertEquals(-399, tight[start + 3332]);
            assertEquals(0, tight[start + 3333]);
            short[] atDeadline = SpeechPcm.finish(clip, start + 3334, new OriginalAudio(), 0);
            assertEquals(-431, atDeadline[start - 2401]);
            assertEquals(302, atDeadline[start]);
            assertEquals(-399, atDeadline[start + 3333]);
        }
    }

    @Test public void aFlatCorrelationUsesTheEarliestCandidateWithinHalfAHop() {
        // Zero overlap yields a tie. Put a unique ramp beyond the previous
        // overlap so the selected phase is visible after the crossfade.
        int hop = 300;
        for (int count : new int[]{1200, 1220, 1500}) {
            short[] input = new short[count + 480];
            for (int j = hop * 2; j < input.length; j++) input[j] = (short) j;
            short[] wave = SpeechPcm.fit(input, count);
            int earliest = hop * (input.length - 2 * hop) / (count - 2 * hop) - hop / 2;
            // Reserve enough coverage to reach the last sample even on a tie.
            int remaining = (count - 1) / hop - 2;
            int first = Math.max(earliest, hop + 480 - remaining * (hop - 1));
            assertEquals(first + hop, wave[2 * hop]);
            assertEquals(input[input.length - 1], wave[count - 1]);
        }
    }


    @Test public void lowEnergySplicesMaximizeNormalizedCorrelationIncludingTheLastPhase() {
        // 96 -> 64 frames. The first overlap is 21 frames and its source
        // center is capped at 41 to keep coverage. Frame 42 identifies the chosen
        // phase before the final crossfade starts. Compare rational squares
        // so neither a tie nor the reference depends on a floating root.
        java.util.Random random = new java.util.Random(471010);
        for (int trial = 0; trial < 128; trial++) {
            short[] in = new short[96];
            for (int i = 0; i < in.length; i++) in[i] = (short)(random.nextInt(5) - 2);
            int best = -1, energy = 1, dot = 0;
            boolean tie = false;
            for (int phase = 33; phase <= 41; phase++) {
                int d = 0, e = 1;
                for (int j = 0; j <= 20; j += 4) {
                    d += in[phase + j] * in[21 + j];
                    e += in[phase + j] * in[phase + j];
                }
                int cmp = Integer.compare(d * Math.abs(d) * energy, dot * Math.abs(dot) * e);
                if (best < 0 || cmp > 0) {
                    best = phase;
                    dot = d;
                    energy = e;
                    tie = false;
                } else if (cmp == 0) tie = true;
            }
            if (!tie) assertEquals(in[best + 21], SpeechPcm.fit(in,64)[42]);
        }
    }

    @Test public void aQuietRunEndingJustOutsideTheRecoveryBudgetCannotChangeItsSplice() {
        SpeechPcm pcm = new SpeechPcm(0);
        Arrays.fill(pcm.spoken,true);
        for (int j = 0; j < 3001; j++) pcm.samples[j] = (short)(100+j);
        short[] expected = SpeechPcm.fit(Arrays.copyOf(pcm.samples, 3240), 3000);
        SpeechPcm adjusted = pcm.recoverOpening(0,240);
        assertArrayEquals(expected,Arrays.copyOfRange(adjusted.samples,240,3240));
        assertEquals(0, adjusted.samples[3239]);
        assertEquals(3100, pcm.samples[3000]);
    }

    @Test public void aSingleMissingFrameOfQuietEndsTheLeadAtTheNextWholeMillisecond() {
        for (int from : new int[]{2401, 2423, 2424, 4799, 4800}) {
            int deadline = from+2400;
            short[] data = new short[deadline+1200];
            Arrays.fill(data,from,data.length,(short)1231);
            data[from] = -528;
            data[data.length-1] = 2562;
            OriginalAudio audio = new OriginalAudio();
            long base=3600001;
            audio.observe(ByteBuffer.allocate(2*data.length),base*1000,24000,1);
            int ms = (from+23)/24-2;
            audio.observe(ByteBuffer.allocate(48).order(ByteOrder.LITTLE_ENDIAN).putShort(0,(short)3000),
                    (base+ms)*1000,24000,1);
            short[] result = SpeechPcm.finish(data,deadline,audio,base);
            assertEquals(-528,result[(ms+1)*24]);
            assertEquals(2562,result[deadline-1]);
            assertEquals(0,result[deadline]);
        }
    }

    @Test public void limitTheJoinToFeasibleWholeSamples() {
        short[] input = new short[12000];
        input[5999] = 101;
        input[6000] = -102;
        // At 1.5x there is exactly one feasible split.
        short[] exact = SpeechPcm.fitAtMidpoint(input, 8000, 4000);
        assertEquals(101, exact[3999]);
        assertEquals(-102, exact[4000]);

        // A late target cannot stretch the first half.
        short[] late = SpeechPcm.fitAtMidpoint(input, 11000, 6001);
        assertEquals(101, late[5999]);
        assertEquals(-102, late[6000]);

        // The halves need 4001 + 4002 samples, but the whole fits in 8002.
        short[] odd = Arrays.copyOf(input, 12003);
        odd[12002] = 103;
        assertArrayEquals(SpeechPcm.fit(odd, 8002), SpeechPcm.fitAtMidpoint(odd, 8002, 4001));
    }

    @Test public void anchorBothHalvesAndKeepOneRateBudget() {
        short[] input = new short[12001];
        input[0] = 71;
        input[5999] = 72;
        input[6000] = 73;
        input[12000] = 74;
        assertSame(input, SpeechPcm.fitAtMidpoint(input, input.length, 0));
        for (int mid : new int[]{0, 4000, 4499, 4500, 4501, 4799, 4800, 4801, 4999, 6000}) {
            short[] out = SpeechPcm.fitAtMidpoint(input, 9000, mid);
            int split = Math.max(4000, Math.min(4999, mid));
            assertEquals(71, out[0]);
            assertEquals(72, out[split - 1]);
            assertEquals(73, out[split]);
            assertEquals(74, out[8999]);
        }
        for (int n = 0; n <= 24000; n++) {
            int minimum = (2 * n + 2) / 3;
            assertEquals(minimum, SpeechPcm.minimumLength(n));
            assertTrue(SpeechPcm.canFit(n, minimum));
            assertFalse(SpeechPcm.canFit(n, minimum - 1));
        }
    }

    @Test public void compressionFollowsCopiesButCannotLeakAcrossIntervals() {
        SpeechPcm block = new SpeechPcm(0);
        assertFalse(block.compressed(0, 24000));
        block.markCompressed(100, 200);
        SpeechPcm copy = block.copy();
        assertFalse(copy.compressed(50, 100));
        assertTrue(copy.compressed(99, 101));
        assertTrue(copy.compressed(199, 200));
        assertFalse(copy.compressed(200, 201));
        assertFalse(copy.compressed(105, 105));
        copy.markCompressed(0, 10);
        assertFalse(block.compressed(0, 10));
    }

    @Test public void trimmedOpeningKeepsThePreviouslyFittedPrefix() {
        for (int from : new int[]{0, 324, 479}) {
            SpeechPcm clip = new SpeechPcm(0);
            int to = 504, gap = to - from, fixed = 1261;
            int stop = fixed + gap + SpeechPcm.RATE / 8;
            Arrays.fill(clip.spoken, true);
            for (int i = 0; i < clip.samples.length; i++)
                clip.samples[i] = (short) (i % 2021 + 1);
            clip.markCompressed(from, fixed);
            short[] input = clip.samples.clone();
            SpeechPcm out = clip.recoverOpening(from, to);
            assertArrayEquals(input, clip.samples);
            assertArrayEquals(Arrays.copyOf(input, from), Arrays.copyOf(out.samples, from));
            assertArrayEquals(Arrays.copyOfRange(input, from, fixed),
                    Arrays.copyOfRange(out.samples, to, fixed + gap));
            assertArrayEquals(SpeechPcm.fit(Arrays.copyOfRange(input, fixed, stop), SpeechPcm.RATE / 8),
                    Arrays.copyOfRange(out.samples, fixed + gap, stop));
            assertArrayEquals(Arrays.copyOfRange(input, stop, input.length),
                    Arrays.copyOfRange(out.samples, stop, input.length));
            assertTrue(out.compressed(stop - 1, stop));
            assertFalse(out.compressed(stop, stop + 1));
        }
    }

    @Test public void trimmedOpeningWillNotRefitOrBorrowFromAnotherLine() {
        for (int blocked = 0; blocked < 4; blocked++) {
            SpeechPcm clip = new SpeechPcm(0);
            Arrays.fill(clip.spoken, true);
            Arrays.fill(clip.samples, (short) 101);
            clip.markCompressed(324, blocked == 0 ? SpeechPcm.RATE : 1500);
            if (blocked == 1) clip.spoken[1700] = false;
            if (blocked == 2) clip.reservePause(50, 56);
            if (blocked == 3) Arrays.fill(clip.samples, 1400, 1424, (short) 0);
            assertSame(clip, clip.recoverOpening(324, 504));
        }
    }

    @Test public void onlyTheContiguousSilentSuffixCanBeSpent() {
        OriginalAudio audio = new OriginalAudio();
        java.nio.ByteBuffer input = java.nio.ByteBuffer.allocate(200 * 192)
                .order(java.nio.ByteOrder.LITTLE_ENDIAN);
        for (int i = 0; i < 200 * 48; i++) {
            input.putShort((short) (i < 120 * 48 ? 1100 : 0));
            input.putShort((short) (i < 120 * 48 ? 1100 : 0));
        }
        audio.observe(input.flip(), 50000, 48000, 2);
        assertEquals(170, audio.silentFrom(0, 250));
        assertEquals(170, audio.earliest(0, 250));
        assertEquals(251, audio.silentFrom(0, 251));
        assertEquals(170, audio.silentFrom(169, 250));
        assertEquals(170, audio.silentFrom(170, 250));
        short[] raw = new short[14400];
        java.util.Arrays.fill(raw, 6000, raw.length, (short) 1000);
        raw[899] = 1;
        SpeechPcm block = new SpeechPcm(0);
        short[] output = SpeechPcm.finish(raw, 12000, audio, 0, new SpeechPcm[]{block});
        assertEquals(1, output[899]);
        assertEquals(0, output[4799]);
        assertEquals(1000, output[4800]);
        assertEquals(1000, output[11999]);
        assertEquals(0, output[12000]);
        assertFalse(block.ending.missedLead(4800));
        assertTrue(block.ending.missedLead(4801));
        PreparedSpeech plan = block.ending;
        raw[6000] = 0;
        SpeechPcm[] retry = plan.atEntry(5000, () -> false);
        assertEquals(1, retry.length);
        assertFalse(retry[0].synthesized);
        assertFalse(retry[0].spoken[4999]);
        assertEquals(1000, retry[0].samples[5000]);
        assertEquals(1000, retry[0].samples[11999]);
        assertFalse(retry[0].spoken[12000]);
        assertEquals(1, plan.atEntry(6000, () -> false).length);
        assertEquals(0, plan.atEntry(6001, () -> false).length);
    }

    @Test public void noHoleBetweenOverlapsEvenAtTheLastSplice() {
        for (int length : new int[]{48, 72, 96, 211, 900, 1350, 1800}) {
            short[] wave = new short[length];
            for (int i = 0; i < length; i++) {
                wave[i] = (short) ((i & 1) == 0 ? 1 : -1);
                short[] out = SpeechPcm.fit(wave, SpeechPcm.minimumLength(length));
                boolean retained = false;
                for (short sample : out) if (sample == wave[i]) retained = true;
                assertTrue("Missing sample " + i + " of " + length, retained);
                wave[i] = 0;
            }
        }
    }

    @Test public void preserveBothSidesOfTheMiddleWhenOnePassCannotFit() {
        short[] wave = new short[144868];
        wave[0] = 42;
        wave[72433] = -1;
        wave[72434] = 1;
        wave[144867] = -73;
        short[] out = SpeechPcm.fitDeadline(wave, 55368, 27684);
        assertEquals(55368, out.length);
        assertEquals(42, out[0]);
        assertEquals(-1, out[27683]);
        assertEquals(1, out[27684]);
        assertEquals(-73, out[55367]);
    }

    @Test public void aSingleQuietSampleInvalidatesAnEarlierSilentObservation() {
        OriginalAudio audio = new OriginalAudio();
        ByteBuffer pcm = ByteBuffer.allocate(4 * 48 * 10).order(ByteOrder.LITTLE_ENDIAN);
        audio.observe(pcm, 995000, 48000, 2);
        assertEquals(995, audio.silentFrom(990, 1005));
        ByteBuffer part = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN);
        part.putShort(2, (short) -1);
        audio.observe(part, 1001500, 48000, 2);
        assertEquals(1002, audio.silentFrom(990, 1005));
        assertEquals(1006, audio.silentFrom(990, 1006));
    }
}
