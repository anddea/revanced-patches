/* SPDX-License-Identifier: GPL-3.0-only */
package app.morphe.extension.youtube.patches.voiceovertranslation;

import static org.junit.Assert.*;
import static app.morphe.extension.youtube.patches.voiceovertranslation.OriginalAudio.*;
import java.util.Arrays;
import org.junit.Before;
import org.junit.Test;

public class PhraseFitTest {
    private AlignmentBoundaryTest f;
    private SpeechPcm first;
    private short[] source, dub;
    private static final short VOICE = (short)(60 | STRONG | 15 * CORE);

    @Before public void reset() throws Exception { setup(false); }

    private void setup(boolean synthesized) throws Exception {
        f = new AlignmentBoundaryTest();
        first = new SpeechPcm(7, synthesized);
        f.set("raw", first);
        f.set("output", first);
        SpeechPcm next = new SpeechPcm(8, synthesized);
        f.set("next", next);
        f.set("following", next);
        source = f.original;
        dub = f.dub;
    }

    private void say(int from, int to) {
        Arrays.fill(dub, from, to, VOICE);
        Arrays.fill(first.samples, from * 24, to * 24, (short) 430);
        Arrays.fill(first.spoken, from * 24, to * 24, true);
        first.samples[from * 24] = 1100;
        first.samples[to * 24 - 1] = -995;
    }

    private SpeechPcm out(int begin, int end) throws Exception {
        assertEquals(7000L + begin, AlignmentBoundaryTest.field("editedFrom").get(f.clock));
        assertEquals(7000L + end, AlignmentBoundaryTest.field("editedThrough").get(f.clock));
        SpeechPcm output = (SpeechPcm)AlignmentBoundaryTest.field("output").get(f.clock);
        assertNotSame(first, output);
        return output;
    }

    private boolean finalWord(int start, int release, int voiced, int tail, int deadline) throws Exception {
        return (boolean)f.call("alignFinalAttack", start, 930, 920, release, voiced, tail * 24, deadline);
    }

    @Test public void delayAnEarlyWordOnlyIfItsReleaseStillFits() throws Exception {
        Arrays.fill(source, 400, 900, VOICE);
        say(300, 800);
        first.samples[803 * 24 - 1] = -133;
        Arrays.fill(first.spoken, 800 * 24, 803 * 24, true);
        assertFalse(finalWord(100, 901, 800, 803, 900));
        assertFalse(finalWord(100, 899, 800, 803, 899));
        assertFalse(finalWord(100, 900, 800, 803, 799));
        assertFalse(finalWord(100, 900, 800, 921, 900));
        assertFalse(finalWord(100, 900, 800, 841, 900));
        dub[800] = ACTIVE;
        assertFalse(finalWord(100, 900, 800, 803, 900));
        dub[800] = QUIET;
        assertTrue(finalWord(100, 900, 800, 803, 900));
        SpeechPcm output = out(295, 930);
        assertEquals(0, output.samples[300 * 24]);
        assertEquals(1100, output.samples[400 * 24]);
        assertEquals(-995, output.samples[900 * 24 - 1]);
        assertEquals(-133, output.samples[903 * 24 - 1]);
        assertEquals(0, output.samples[903 * 24]);
    }

    @Test public void retainExactlyTheAvailableRoomForPostSpeechNoise() throws Exception {
        Arrays.fill(source, 400, 900, VOICE);
        say(300, 800);
        Arrays.fill(first.spoken, 800 * 24, 830 * 24, true);
        first.samples[830 * 24 - 1] = -29;
        assertTrue(finalWord(140, 900, 800, 830, 800));
        assertEquals(-29, out(295, 930).samples[920 * 24 - 1]);
    }

    @Test public void distinguishSmallShiftsFromNoOpAndLag() throws Exception {
        say(300, 440);
        Arrays.fill(source, 310, 451, VOICE);
        assertFalse(finalWord(140, 450, 440, 440, 450));
        assertTrue(finalWord(140, 451, 440, 440, 451));
        assertEquals(1100, out(295, 930).samples[310 * 24]);
        Arrays.fill(source, 299, 451, VOICE);
        assertFalse(finalWord(100, 451, 440, 440, 451));
        Arrays.fill(source, 298, 451, VOICE);
        assertTrue(finalWord(100, 451, 440, 440, 451));
        assertEquals(1100, out(286, 930).samples[298 * 24]);
    }

    @Test public void noMatchWithMissingOrFragmentedSound() throws Exception {
        say(300, 700);
        assertFalse(finalWord(0, 840, 700, 700, 840));
        Arrays.fill(source, 270, 840, VOICE);
        Arrays.fill(source, 400, 600, QUIET);
        assertFalse(finalWord(0, 840, 700, 700, 840));
        Arrays.fill(source, 270, 840, VOICE);
        Arrays.fill(dub, 355, 523, QUIET);
        assertFalse(finalWord(0, 840, 700, 700, 840));
        Arrays.fill(dub, QUIET);
        assertFalse(finalWord(0, 840, 700, 700, 840));
    }

    @Test public void endOfSeekRequiresEnoughSilenceOnBothChannels() throws Exception {
        setup(true);
        f.set("afterSeek", true);
        Arrays.fill(source, 320, 700, VOICE);
        say(360, 500);
        dub[300] = LOW;
        assertFalse(finalWord(300, 700, 500, 500, 700));
        dub[300] = QUIET;
        Arrays.fill(source, 300, 311, LOW);
        assertFalse(finalWord(300, 700, 500, 500, 700));
        source[310] = QUIET;
        assertTrue(finalWord(300, 700, 500, 500, 700));
        assertEquals(1100, out(310, 930).samples[322 * 24]);
        Arrays.fill(source, QUIET);
        Arrays.fill(source, 380, 700, VOICE);
        assertFalse(finalWord(300, 700, 500, 500, 700));
    }

    @Test public void aQuietPrefixCannotReachBeforeTheSeekOrDisappear() throws Exception {
        for (int offset : new int[] {0, 100}) {
            for (int deadline : new int[] {310, 325, 335, 450}) {
                setup(true);
                f.set("afterSeek", true);
                Arrays.fill(source, offset + 25, offset + 450, VOICE);
                say(offset + 90, offset + 350);
                int from = (offset + 40) * 24;
                int to = (offset + 350) * 24;
                Arrays.fill(first.spoken, from, from + 50 * 24, true);
                Arrays.fill(first.samples, from, from + 50 * 24, (short) 2);
                if (offset > 0) {
                    first.spoken[offset * 24 - 1] = true;
                    first.samples[offset * 24 - 1] = -123;
                }
                assertTrue(finalWord(offset, offset + 450, offset + 350, offset + 350, offset + deadline));
                int target = offset + Math.min(25, deadline - 310);
                SpeechPcm output = out(target, 930);
                short[] expected = first.samples.clone();
                Arrays.fill(expected, offset * 24, expected.length, (short) 0);
                System.arraycopy(first.samples, from, expected, target * 24, to - from);
                assertArrayEquals(expected, output.samples);
            }
        }
    }

    @Test public void aPossibleNextSyllablePreventsAdvancingTheLastWord() throws Exception {
        say(340, 480);
        Arrays.fill(source, 300, 700, VOICE);
        dub[505] = ACTIVE;
        assertFalse(finalWord(0, 700, 480, 506, 700));
        dub[505] = QUIET;
        Arrays.fill(dub, 480, 485, VOICE);
        assertFalse(finalWord(0, 700, 480, 485, 700));
        Arrays.fill(dub, 480, 485, QUIET);
        dub[504] = ACTIVE;
        assertTrue(finalWord(0, 440, 480, 505, 440));
        assertFalse(finalWord(0, 439, 480, 505, 439));
    }

    @Test public void advanceOnlyInsideACompleteQuietLeadIn() throws Exception {
        say(400, 600);
        assertFalse((boolean)f.call("advanceLastWord",0,400,300,600,399,500,14400,800,800));
        assertFalse((boolean)f.call("advanceLastWord",0,400,300,600,600,1501,14400,1600,1600));
        dub[288] = LOW;
        first.spoken[288 * 24] = true;
        first.samples[288 * 24] = -1;
        assertFalse((boolean)f.call("advanceLastWord",0,400,300,600,400,550,14400,800,800));
        dub[288] = QUIET;
        first.samples[288 * 24] = 0;
        dub[335] = LOW;
        assertFalse((boolean)f.call("advanceLastWord",0,400,300,600,500,550,14400,800,800));
        dub[335] = QUIET;
        assertTrue((boolean)f.call("advanceLastWord",0,400,300,600,434,500,14400,800,800));
        assertEquals(-995, out(288, 800).samples[434 * 24 - 1]);
    }

    private boolean overlap(int firstMs, int begin, int voiced, int deadline, int tail) throws Exception {
        return (boolean)f.call("resolveOverlap", firstMs, begin, voiced, deadline, tail * 24, 950, 920);
    }

    @Test public void overlappingWordsNeedStrongSourceAndAQuietMargin() throws Exception {
        say(100, 350);
        say(420, 680);
        Arrays.fill(source, 300, 780, (short)60);
        assertFalse(overlap(100,420,680,780,680));
        Arrays.fill(source, 300, 780, VOICE);
        Arrays.fill(source, 100, 221, LOW);
        assertFalse(overlap(100,420,680,780,680));
        source[220] = QUIET;
        source[295] = TRANSIENT;
        assertFalse(overlap(100,420,680,780,680));
        source[295] = QUIET;
        assertTrue(overlap(100,420,680,780,680));
        SpeechPcm output = out(100, 950);
        assertEquals(1100, output.samples[100 * 24]);
        assertEquals(1100, output.samples[300 * 24]);
        assertEquals(-995, output.samples[560 * 24 - 1]);
    }

    @Test public void anUnmatchedRemainderBeforeTheAttackCannotBeErased() throws Exception {
        say(100, 350);
        say(420, 680);
        Arrays.fill(source, 300, 780, VOICE);
        first.samples[380 * 24] = 8;
        first.spoken[380 * 24] = true;
        assertFalse(overlap(100,420,680,780,680));
        first.samples[380 * 24] = 0;
        first.samples[408 * 24] = 13;
        first.spoken[408 * 24] = true;
        source[288] = LOW;
        assertFalse(overlap(100,420,680,780,680));
        source[288] = QUIET;
        assertTrue(overlap(100,420,680,780,680));
        assertEquals(13, out(100,950).samples[288 * 24]);
    }

    @Test public void splitOnlyBetweenWordsAndKeepBothEndpoints() throws Exception {
        say(100, 350);
        say(390, 690);
        Arrays.fill(source, 300, 500, VOICE);
        assertFalse(overlap(100,390,690,499,690));
        assertTrue(overlap(100,390,690,500,690));
        SpeechPcm output = out(100,950);
        assertEquals(1100, output.samples[100 * 24]);
        assertEquals(-995, output.samples[300 * 24 - 1]);
        assertEquals(1100, output.samples[300 * 24]);
        assertEquals(-995, output.samples[500 * 24 - 1]);
        assertEquals(0, output.samples[500 * 24]);
    }

    @Test public void aSyntheticPauseCanContainLowLevelEncoderNoise() throws Exception {
        setup(true);
        say(100, 350);
        say(510, 809);
        Arrays.fill(source, 300, 500, VOICE);
        Arrays.fill(first.spoken, 350 * 24, 510 * 24, true);
        Arrays.fill(first.samples, 350 * 24, 510 * 24, (short)6);
        assertFalse(overlap(100,510,809,500,809));
        Arrays.fill(first.samples, 350 * 24, 510 * 24, (short)5);
        first.samples[350 * 24] = 16;
        first.samples[350 * 24 + 1] = 17;
        assertFalse(overlap(100,510,809,500,809));
        first.samples[350 * 24] = first.samples[350 * 24 + 1] = 5;
        assertFalse(overlap(100,510,809,500,809));
        Arrays.fill(first.samples, 350 * 24, 510 * 24, (short) 0);
        assertTrue(overlap(100,510,809,500,809));
        assertEquals(-995, out(100,950).samples[500 * 24 - 1]);
    }

    @Test public void splittingNeedsTwoRealSoundsAndOneHundredMillisecondsForEach() throws Exception {
        say(100,200);
        say(300,400);
        assertFalse((boolean) f.call("fitParts",100,275,400,475,9600,800,800,4799,7200));
        assertFalse((boolean) f.call("fitParts",100,275,400,475,9600,800,800,4800,7201));
        assertTrue((boolean) f.call("fitParts",100,275,400,475,9600,800,800,4800,7200));
        Arrays.fill(dub,100,200,QUIET);
        assertFalse((boolean) f.call("fitParts",100,275,400,475,9600,800,800,4800,7200));
    }

    @Test public void overlapRequiresSpaceForThePriorVoiceAndTheLastSample() throws Exception {
        say(100,260);
        say(420,680);
        Arrays.fill(source,300,780,VOICE);
        assertFalse(overlap(100,420,680,780,680));
        say(100,350);
        source[298]=TRANSIENT;
        assertFalse(overlap(100,420,680,780,680));
        source[298]=QUIET;
        assertFalse(overlap(100,420,680,473,680));
        assertFalse((boolean) f.call("resolveOverlap",100,420,680,780,840 * 24 + 1,920,720));
        assertTrue((boolean) f.call("resolveOverlap",100,420,680,780,840 * 24,920,720));
    }

    @Test public void overlappingNoiseCannotActAsIsolationAndTinySoundsAreNotWords() throws Exception {
        say(300,500);
        Arrays.fill(source,350,700,VOICE);
        Arrays.fill(source,140,270,LOW);
        assertFalse(finalWord(0,700,500,500,700));
        Arrays.fill(source,0,300,QUIET);
        assertFalse(finalWord(0,700,439,439,700));
        Arrays.fill(source,340,350,VOICE);
        Arrays.fill(dub,440,500,QUIET);
        assertTrue(finalWord(0,700,440,440,700));
    }
}
