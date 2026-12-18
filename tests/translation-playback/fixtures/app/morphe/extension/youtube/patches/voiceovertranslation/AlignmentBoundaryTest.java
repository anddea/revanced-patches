/* SPDX-License-Identifier: GPL-3.0-only */
package app.morphe.extension.youtube.patches.voiceovertranslation;

import static org.junit.Assert.*;
import static app.morphe.extension.youtube.patches.voiceovertranslation.OriginalAudio.*;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import org.junit.Test;

/** Exact boundaries of the detectors, independent of the decoder's packet size. */
public class AlignmentBoundaryTest {
    static final short FULL = 60;
    final SpeechAlignment clock = new SpeechAlignment();
    final SpeechPcm a = new SpeechPcm(0), b = new SpeechPcm(1), c = new SpeechPcm(2);
    final short[] original = (short[])field("original").get(clock);
    final short[] dub = (short[])field("dub").get(clock);

    static Field field(String name) throws Exception {
        Field f = SpeechAlignment.class.getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }

    public AlignmentBoundaryTest() throws Exception {
        Arrays.fill(original, QUIET);
        Arrays.fill(dub, QUIET);
        set("raw", a);
        set("output", a);
        set("next", b);
        set("following", b);
        set("terminal", c);
        set("terminalOutput", c);
    }

    void set(String name, Object value) throws Exception {
        field(name).set(clock, value);
    }

    Object call(String name, Object... args) throws Exception {
        Class<?>[] types = new Class<?>[args.length];
        for (int i = 0; i < args.length; i++)
            types[i] = args[i] instanceof Integer ? int.class
                    : args[i] instanceof Long ? long.class : args[i].getClass();
        Method method = SpeechAlignment.class.getDeclaredMethod(name, types);
        method.setAccessible(true);
        return method.invoke(clock, args);
    }

    @Test public void onsetStopsAtUnseenAudioAndNeedsTwentyActiveQuarterMilliseconds() throws Exception {
        Arrays.fill(original, 600, 605, FULL);
        assertEquals(-1, call("onset", original, 0, 620));
        assertEquals(600, call("onset", original, 1, 620));
        original[600] = ACTIVE;
        original[605] = 28;
        assertEquals(600, call("onset", original, 1, 620));
        original[605] = 12;
        assertEquals(-1, call("onset", original, 1, 620));
        original[603] = UNKNOWN;
        Arrays.fill(original, 606, 614, FULL);
        assertEquals(false, call("attack", original, 600, 620));
        assertEquals(-1, call("onset", original, 599, 620));
    }

    @Test public void releaseWaitsForTwelveQuietMillisecondsAndNeverScansPastSixtyFour() throws Exception {
        assertEquals(-1, call("release", dub, -1, 200));
        Arrays.fill(dub, 0, 10, FULL);
        assertEquals(0, call("release", dub, 0, 100));
        dub[21] = ACTIVE;
        assertEquals(0, call("release", dub, 10, 33));
        assertEquals(22, call("release", dub, 10, 34));
        Arrays.fill(dub, 10, 62, FULL);
        assertEquals(62, call("release", dub, 10, 90));
        dub[62] = FULL;
        assertEquals(0, call("release", dub, 10, 90));
    }

    @Test public void endingRejectsClicksAndInsufficientEvidence() throws Exception {
        Arrays.fill(original, 10, 150, FULL);
        assertEquals(-1, call("ending", original, 10, 309));
        assertEquals(150, call("ending", original, 10, 310));
        original[173] = ACTIVE;
        assertEquals(174, call("ending", original, 10, 310));
        original[173] = QUIET;
        original[149] = QUIET;
        assertEquals(0, call("ending", original, 10, 400));
        Arrays.fill(original, 10, 150, QUIET);
        Arrays.fill(original, 10, 51, FULL);
        Arrays.fill(original, 110, 151, FULL);
        assertEquals(151, call("ending", original, 10, 400));
        original[110] = QUIET;
        assertEquals(0, call("ending", original, 10, 400));
    }

    @Test public void strongAttackIsLocalAndCannotJumpOverSilence() throws Exception {
        Arrays.fill(original, 10, 80, FULL);
        Arrays.fill(original, 62, 66, (short)(FULL | STRONG));
        assertEquals(false, call("clearAttack", 49, 80));
        assertEquals(true, call("clearAttack", 50, 80));
        assertEquals(true, call("sustainedAttack", 10, 80));
        assertEquals(false, call("sustainedAttack", 9, 80));
        original[33] = QUIET;
        assertEquals(false, call("sustainedAttack", 10, 80));
        assertEquals(true, call("sustainedAttack", 62, 67));
        Arrays.fill(original, QUIET);
        assertEquals(false, call("sustainedAttack", 10, 11));
    }

    @Test public void matchingNeedsOverlapAndAnObservedGapBeyondBothLines() throws Exception {
        assertEquals(true, call("onePair", 40, 200, 100, 250, 410));
        assertEquals(false, call("onePair", 40, 200, 101, 250, 410));
        assertEquals(false, call("onePair", 40, 200, 100, 250, 409));
        original[250] = UNKNOWN;
        assertEquals(true, call("onePair", 40, 200, 100, 250, 410));
        original[249] = UNKNOWN;
        assertEquals(false, call("onePair", 40, 200, 100, 250, 410));
        Arrays.fill(original, 200, 206, FULL);
        Arrays.fill(dub, 200, 206, FULL);
        assertEquals(false, call("onePair", 40, 200, 100, 250, 410));
        assertEquals(false, call("onePair", 40, 250, 100, 200, 410));
        Arrays.fill(original, QUIET);
        Arrays.fill(dub, QUIET);
        for (short[] channel : new short[][]{original, dub}) {
            channel[200] = ACTIVE;
            Arrays.fill(channel, 250, 255, FULL);
            boolean source = channel == original;
            assertEquals(true, call("onePair", 40, source ? 200 : 250, 100, source ? 250 : 200, 410));
            channel[249] = ACTIVE;
            assertEquals(false, call("onePair", 40, source ? 200 : 250, 100, source ? 250 : 200, 410));
            Arrays.fill(channel, QUIET);
        }
    }

    @Test public void isolationNeedsFortySharedQuietBins() throws Exception {
        Arrays.fill(original, 0, 200, LOW);
        assertEquals(true, call("separated", 120));
        assertEquals(false, call("separated", 121));
        Arrays.fill(original, 0, 40, QUIET);
        assertEquals(true, call("separated", 160));
        original[160] = UNKNOWN;
        assertEquals(true, call("separated", 160));
        original[12] = UNKNOWN;
        assertEquals(false, call("separated", 160));
        Arrays.fill(original, QUIET);
        for (short[] channel : new short[][]{original, dub}) {
            channel[0] = ACTIVE;
            Arrays.fill(channel, 1, 5, FULL);
            channel[5] = 28;
            assertEquals(false, call("separated", 160));
            Arrays.fill(channel, QUIET);
        }
    }

    @Test public void decayAndClicksHaveFiniteLookahead() throws Exception {
        assertEquals(10, call("terminalRelease", original, 10, 20, CORE));
        Arrays.fill(original, 10, 15, (short)(FULL | 15 * CORE));
        assertEquals(15, call("terminalRelease", original, 10, 15, CORE));
        original[39] = CORE;
        assertEquals(40, call("terminalRelease", original, 10, 60, CORE));
        original[39] = QUIET;
        original[40] = CORE;
        assertEquals(15, call("terminalRelease", original, 10, 60, CORE));
        Arrays.fill(original, 15, 120, FULL);
        assertEquals(15, call("beforeDecay", 10, 104));
        assertEquals(105, call("beforeDecay", 10, 105));
        Arrays.fill(original, 35, 46, QUIET);
        assertEquals(15, call("beforeDecay", 10, 104));
        original[46] = QUIET;
        assertEquals(104, call("beforeDecay", 10, 104));
        Arrays.fill(original, 0, 180, FULL);
        assertEquals(130, call("beforeDecay", 20, 130));
    }

    @Test public void spokenUsesOnlyAdjacentBlocksAndTheirOwnFlags() throws Exception {
        for (int pos : new int[]{-1,0,23999,24000,47999,48000,71999,72000})
            assertEquals(false, call("spoken", pos));
        for (SpeechPcm p : new SpeechPcm[]{a,b,c}) p.spoken[0] = p.spoken[23999] = true;
        for (int pos : new int[]{0,23999,24000,47999,48000,71999})
            assertEquals(true, call("spoken", pos));
        set("terminal", new SpeechPcm(4));
        assertEquals(false, call("spoken", 48000));
    }

    @Test public void applyPreservesContextAndRejectsNoOpOrOverwrittenNeighbours() throws Exception {
        assertEquals(false, call("apply", 0, 300, 40, 240, 40, 200, 200 * 12));
        dub[35] = dub[251] = LOW;
        assertEquals(true, call("apply", 0, 252, 40, 240, 40, 180, 180 * 12));
        dub[34] = LOW;
        a.spoken[34 * 24] = true;
        a.samples[34 * 24] = 1;
        assertEquals(false, call("apply", 0, 300, 40, 240, 20, 200, 200 * 12));
        dub[34] = QUIET;
        a.samples[34 * 24] = 0;
        dub[252] = LOW;
        a.spoken[252 * 24] = true;
        a.samples[252 * 24] = 1;
        assertEquals(false, call("apply", 0, 300, 40, 240, 20, 200, 200 * 12));
        dub[252] = QUIET;
        a.samples[252 * 24] = 0;
        set("planning", new java.util.ArrayList<>());
        assertEquals(true, call("apply", 0, 300, 40, 240, 20, 200, 200 * 12));
        assertTrue(((java.util.List<?>)field("planning").get(clock)).isEmpty());
        assertEquals(true, call("apply", 0, 300, 40, 240, 20, 190, 190 * 12));
        assertEquals(1, ((java.util.List<?>)field("planning").get(clock)).size());
    }

    @Test public void moveTheQuietReleaseWithTheWordAcrossAWindowBoundary() throws Exception {
        Arrays.fill(a.spoken, 780 * 24, 24000, true);
        Arrays.fill(a.samples, 780 * 24, 980 * 24, (short) 600);
        Arrays.fill(a.samples, 980 * 24, 24000, (short) -1);
        Arrays.fill(b.spoken, 0, 17 * 24, true);
        Arrays.fill(b.samples, 0, 17 * 24, (short) 1);
        b.samples[17 * 24 - 1] = -4;
        assertEquals(0, call("intactRelease", 980, 1176));
        assertEquals(1017, call("intactRelease", 980, 1177));
        assertEquals(false, call("apply", 715, 1016, 780, 980, 720, 200, 2400));
        assertEquals(true, call("apply", 715, 1017, 780, 980, 720, 200, 2400));
        assertArrayEquals(Arrays.copyOfRange(a.samples, 780 * 24, 24000),
                Arrays.copyOfRange(clock.first().samples, 720 * 24, 940 * 24));
        assertArrayEquals(Arrays.copyOfRange(b.samples, 0, 17 * 24),
                Arrays.copyOfRange(clock.first().samples, 940 * 24, 957 * 24));
        assertEquals(0, clock.first().samples[957 * 24]);
        assertEquals(0, clock.second().samples[17 * 24 - 1]);
        assertEquals(-4, b.samples[17 * 24 - 1]);
    }

    @Test public void anIsolatedSoundCannotBeAppendedToTheRelease() throws Exception {
        for (int gap = 11; gap <= 12; gap++) {
            int at = 540 + gap;
            a.spoken[at * 24] = true;
            a.samples[at * 24] = 1;
            assertEquals(gap == 11 ? 552 : 0, call("intactRelease", 540, 1000));
            dub[at] = ACTIVE;
            assertEquals(0, call("intactRelease", 540, 1000));
            a.samples[at * 24] = 0;
            dub[at] = QUIET;
        }
    }

    @Test public void queuedActivityCanVetoAnAdvanceButNeverCertifySilence() {
        for (boolean copy : new boolean[]{false, true}) {
            OriginalAudio audio = new OriginalAudio();
            Object owner = new Object();
            java.nio.ByteBuffer[] packets = new java.nio.ByteBuffer[50];
            for (int i = 0; i < packets.length; i++) {
                java.nio.ByteBuffer pcm = java.nio.ByteBuffer.allocate(3840).order(java.nio.ByteOrder.LITTLE_ENDIAN);
                if (i == 10 || (i >= 14 && i < 26)) {
                    while (pcm.hasRemaining()) pcm.putShort((short) 700);
                    pcm.flip();
                }
                packets[i] = pcm;
                audio.decoded(owner, pcm, i * 20000L, i == 0);
            }
            SpeechPcm line = new SpeechPcm(0, true);
            Arrays.fill(line.spoken, 300 * 24, 516 * 24, true);
            Arrays.fill(line.samples, 300 * 24, 516 * 24, (short) 550);
            for (int i = 0; i < 10; i++) {
                audio.observe(packets[i].duplicate().order(java.nio.ByteOrder.LITTLE_ENDIAN), i * 20000L, 48000, 2);
            }
            java.nio.ByteBuffer sink = packets[10];
            if (copy) sink = sink.duplicate().order(java.nio.ByteOrder.LITTLE_ENDIAN);
            audio.observe(sink, 200000, 48000, 2);
            SpeechAlignment alignment = new SpeechAlignment();
            alignment.prepare(audio, line, b, 200000, 960, 48000);
            assertArrayEquals(line.samples, alignment.first().samples);
            short[] observed = new short[1000];
            audio.levels(0, observed);
            assertEquals(copy ? UNKNOWN : QUIET, observed[230]);
            assertEquals(copy ? 220 : 280, audio.quietUntil(220, 280));
        }
    }

    @Test public void aVacatedPauseMustActuallyBeEmpty() throws Exception {
        SpeechPcm moved = new SpeechPcm(0);
        set("output", moved);
        set("editedFrom", 220L);
        set("editedThrough", 240L);
        Method cleared = SpeechAlignment.class.getDeclaredMethod("clearedByPriorEdit", long.class, int.class);
        cleared.setAccessible(true);
        assertEquals(false, cleared.invoke(clock, 0L, 219));
        assertEquals(true, cleared.invoke(clock, 0L, 220));
        assertEquals(true, cleared.invoke(clock, 0L, 239));
        assertEquals(false, cleared.invoke(clock, 0L, 240));
        moved.samples[240 * 24 - 1] = -1;
        assertEquals(false, cleared.invoke(clock, 0L, 239));
        set("output", a);
        assertEquals(false, cleared.invoke(clock, 0L, 220));
    }

    @Test public void aShortPauseRequiresASustainedNextLine() throws Exception {
        for (int gap : new int[]{89, 90, 159}) {
            for (int duration : new int[]{159, 160}) {
                Arrays.fill(dub, QUIET);
                Arrays.fill(a.samples, (short) 0);
                Arrays.fill(a.spoken, true);
                Arrays.fill(a.samples, 200 * 24, 235 * 24, (short) -1);
                int next = 235 + gap;
                Arrays.fill(a.samples, next * 24, (next + duration) * 24, (short) 750);
                Arrays.fill(dub, next, next + duration, FULL);
                assertEquals(gap >= 90 && duration >= 160 ? 235 : 0, call("intactRelease", 200, 1000));
            }
        }
    }

    @Test public void matchingEdgesKeepTheSoftAttackAtNaturalRate() {
        for (int offset : new int[]{21, 47, 63}) {
            int start = 235;
            int vowel = start + 12;
            int end = vowel + 355;
            OriginalAudio audio = new OriginalAudio();
            java.nio.ByteBuffer pcm = java.nio.ByteBuffer.allocate(48000).order(java.nio.ByteOrder.LITTLE_ENDIAN);
            for (int i = start * 24; i < end * 24; i++) {
                short sample = (short) (i < vowel * 24 ? (i % 2 == 0 ? 70 : -70) : 610);
                pcm.putShort(2 * i, sample);
                a.spoken[i + offset * 24] = true;
                a.samples[i + offset * 24] = sample;
            }
            audio.observe(pcm, 0, 24000, 1);
            SpeechAlignment alignment = new SpeechAlignment();
            alignment.prepare(audio, a, b, 220000, 1440, 48000);
            short[] out = alignment.first().samples;
            assertArrayEquals(Arrays.copyOfRange(a.samples, (start + offset) * 24, (end + offset) * 24),
                    Arrays.copyOfRange(out, start * 24, end * 24));
            assertEquals(0, out[start * 24 - 1]);
            assertEquals(0, out[end * 24]);
            Arrays.fill(a.spoken, false);
            Arrays.fill(a.samples, (short) 0);
        }
    }

    @Test public void twoSynthesizedLinesDoNotShareTheSameShift() {
        OriginalAudio audio = new OriginalAudio();
        java.nio.ByteBuffer pcm = java.nio.ByteBuffer.allocate(192000).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        SpeechPcm voice = new SpeechPcm(0, true);
        for (int index = 0; index < 2; index++) {
            int speech = index == 0 ? 195 : 563;
            int at = speech + (index == 0 ? 85 : 38);
            for (int i = 0; i < 186 * 24; i++) {
                int start = (speech * 24 + i) * 8;
                pcm.putInt(start, 0x02000200).putInt(start + 4, 0x02000200);
                voice.spoken[at * 24 + i] = true;
                voice.samples[at * 24 + i] = (short) (i < 155 * 24 ? 651 + index : -1);
            }
        }
        audio.observe(pcm, 0, 48000, 2);
        SpeechAlignment alignment = new SpeechAlignment();
        alignment.prepare(audio, voice, b, 0, 48000, 48000);
        short[] out = alignment.first().samples;
        for (int index = 0; index < 2; index++) {
            int speech = index == 0 ? 195 : 563;
            int at = speech + (index == 0 ? 85 : 38);
            int offset = speech * 24;
            while (offset < out.length && out[offset] == 0) offset++;
            assertTrue(offset <= (speech + 25) * 24);
            assertArrayEquals(Arrays.copyOfRange(voice.samples, at * 24, (at + 186) * 24),
                    Arrays.copyOfRange(out, offset, offset + 186 * 24));
            assertEquals(0, out[offset - 1]);
        }
    }

    @Test public void aWeakRiseNeedsAnObservedBedAndACompleteVowel() throws Exception {
        for (int mode = 0; mode < 7; mode++) {
            Arrays.fill(original, LOW);
            Arrays.fill(original, 200, 208, (short) (CENTER | FULL));
            original[195] = TRANSIENT;
            if (mode == 1) original[40] = UNKNOWN;
            if (mode == 2) original[175] = TRANSIENT;
            if (mode == 3) original[207] = LOW;
            if (mode == 4) Arrays.fill(original, 190, 194, (short) (CENTER | FULL));
            if (mode == 5) Arrays.fill(original, 192, 200, (short) (SIDE_ONLY | FULL));
            if (mode == 6) original[199] = (short) (CENTER | FULL);
            assertEquals(mode == 0, call("risingOverLow", 200, 208));
            assertEquals(false, call("risingOverLow", 200, 207));
        }
    }

    @Test public void aBriefPeakNeedsAnUnbrokenReleaseEvenAcrossBlocks() throws Exception {
        int end = 978, stop = 1016;
        Arrays.fill(a.spoken, end * 24, 24000, true);
        Arrays.fill(a.samples, end * 24, 24000, (short) -2);
        Arrays.fill(b.spoken, 0, 16 * 24, true);
        Arrays.fill(b.samples, 0, 16 * 24, (short) 2);
        Arrays.fill(b.samples, 15 * 24 + 5, 16 * 24, (short) 840);
        dub[stop - 1] = FULL;
        assertEquals(stop, call("intactRelease", end, 1200));
        for (int gap : new int[] {0, 15 * 24 + 4, 15 * 24 + 7}) {
            short saved = b.samples[gap];
            b.samples[gap] = 0;
            assertEquals(0, call("intactRelease", end, 1200));
            b.samples[gap] = saved;
        }
        a.samples[23999] = 0;
        assertEquals(0, call("intactRelease", end, 1200));
        a.samples[23999] = -2;
        Arrays.fill(b.samples, 11 * 24, 16 * 24, (short) 840);
        Arrays.fill(dub, stop - 5, stop, FULL);
        assertEquals(0, call("intactRelease", end, 1200));
    }

    @Test public void copyOnWriteKeepsNeighboursAndDuckingAtBlockBoundaries() throws Exception {
        a.spoken[24 * 800 - 1] = b.spoken[0] = true;
        call("write", 800, 1000, 801 * 24, new short[]{11});
        SpeechPcm p = (SpeechPcm)field("output").get(clock);
        assertNotSame(a, p);
        assertSame(b, field("following").get(clock));
        assertTrue(p.spoken[800 * 24]);
        assertEquals(11, p.samples[801 * 24]);
        assertEquals(0, a.samples[801 * 24]);
        set("output", a);
        call("write", 1000, 2000, 1000 * 24, new short[]{12});
        assertSame(a, field("output").get(clock));
        assertSame(c, field("terminalOutput").get(clock));
        SpeechPcm second = (SpeechPcm)field("following").get(clock);
        assertFalse(second.spoken[1]);
        assertEquals(12, second.samples[0]);
    }


    @Test public void noTerminalSearchCanReadEvenASingleBinPastTheCutoff() throws Exception {
        for (int stop : new int[]{20, 200, 970, 1000, 1999, 2000, 2999, 3000}) {
            for (int bit : new int[]{ACTIVE,CORE}) {
                Arrays.fill(original,(short)(15*bit));
                assertEquals(stop,call("terminalRelease",original,stop-5,stop,bit));
                assertEquals(stop-4,call("terminalRelease",original,stop-4,stop,bit));
            }
        }
    }

    @Test public void aNewLineInARecoveredGapRestoresDuckingOnlyForTheMovedSamples() throws Exception {
        Arrays.fill(a.spoken,true);
        a.recoverDuringPauses(new short[24000],0);
        call("write",300,500,350*24,new short[49]);
        Field recovery = SpeechPcm.class.getDeclaredField("recovery");
        recovery.setAccessible(true);
        byte[] old = (byte[])recovery.get(a);
        byte[] data = (byte[])recovery.get(clock.first());
        for (int ms=295;ms<505;ms++) {
            assertEquals(100,old[ms]);
            assertEquals(ms>=350 && ms<=352 ? 0 : 100,data[ms]);
        }
    }

    @Test public void everySoftLeadInRequiresAFullyObservedMargin() throws Exception {
        for (int i=0; i<=6; i++) {
            for (short level : new short[]{UNKNOWN,QUIET,LOW,TRANSIENT,FULL}) {
                Arrays.fill(original,QUIET);
                Arrays.fill(dub,QUIET);
                original[150-i] = level;
                boolean outside = i==0 || i==6;
                assertEquals(outside || level==QUIET || level==LOW,call("safeMargin",150,250,150));
                dub[250-i] = LOW;
                assertEquals(outside || level==QUIET,call("safeMargin",150,250,150));
            }
        }
    }

    @Test public void weakStereoRiseDoesNotGrantQuietOrMoveAnIsolatedClick() throws Exception {
        for (int duration : new int[]{1, 5, 8}) {
            OriginalAudio audio = new OriginalAudio();
            java.nio.ByteBuffer input = java.nio.ByteBuffer.allocate(240 * 48 * 4)
                    .order(java.nio.ByteOrder.LITTLE_ENDIAN);
            for (int frame = 0; frame < 240 * 48; frame++) {
                int ms = frame / 48;
                int x = frame % 2 == 0 ? 40 : -40;
                int y = -x;
                if (ms >= 180 && ms < 180 + duration) {
                    x = frame % 12 == 0 ? 105 : x;
                    y = x;
                }
                input.putShort((short) x).putShort((short) y);
            }
            input.flip();
            audio.observe(input, 0, 48000, 2);
            audio.levels(0, original);
            set("observations", audio);
            assertTrue(audio.faint(180));
            assertEquals(TRANSIENT, original[180]);
            assertEquals(180L, audio.quietUntil(180, 200));
            assertEquals(duration == 8, call("softRise", 180, 188, 0L));
            assertEquals(false, call("softRise", 180, 187, 0L));
            original[88] = UNKNOWN;
            assertEquals(false, call("softRise", 180, 188, 0L));
            input.clear();
            for (int i = 0; i < input.limit(); i++) input.put(i, (byte) 0);
            audio.observe(input, 0, 48000, 2);
            assertFalse(audio.faint(180));
        }
    }

    @Test public void diffuseRiseRequiresAContinuousNewCenterAndNoEarlierCluster() throws Exception {
        for (int variant = 0; variant < 7; variant++) {
            OriginalAudio audio = new OriginalAudio();
            java.nio.ByteBuffer pcm = java.nio.ByteBuffer.allocate(200 * 48 * 4)
                    .order(java.nio.ByteOrder.LITTLE_ENDIAN);
            for (int frame = 0; frame < 200 * 48; frame++) {
                int ms = frame / 48;
                int common = frame % 12 < 6 ? 180 : -180;
                int side = frame % 6 < 3 ? 180 : -180;
                if (ms == 156 || (variant == 1 && ms >= 153 && ms < 156)) common = 0;
                if (variant == 2 && ms >= 130 && ms < 133) side = 0;
                if (ms >= 180 && ms < 184) {
                    if (variant == 3) common = frame % 2 == 0 ? 180 : -180;
                    side = frame % 6 < 3 ? 140 : -140;
                }
                if (ms >= 184 && ms < (variant == 4 ? 187 : 188)) side = 0;
                if (variant == 5 && ms == 182) common = 0;
                pcm.putShort((short)(common + side)).putShort((short)(common - side));
            }
            audio.observe(pcm.flip(), 0, 48000, 2);
            audio.levels(0, original);
            set("observations", audio);
            if (variant == 6) original[100] = UNKNOWN;
            assertEquals("variant " + variant, variant == 0, call("diffuseRise", 180, 0L));
            assertEquals(180L, audio.quietUntil(180, 188));
        }
    }

    @Test public void observedCueAfterAHoleCanStillVetoAnEarlyStart() throws Exception {
        SpeechPcm voice = new SpeechPcm(0, true);
        Arrays.fill(voice.spoken, 300 * 24, 520 * 24, true);
        set("raw", voice);
        set("observations", new OriginalAudio());
        Arrays.fill(original, 200, 212, FULL);
        Arrays.fill(original, 220, 268, UNKNOWN);
        Arrays.fill(original, 280, 300, FULL);
        assertTrue((boolean) call("laterAttackMatchesCue", 200, 300));
        original[268] = UNKNOWN;
        assertFalse((boolean) call("laterAttackMatchesCue", 200, 300));
        original[268] = QUIET;
        Arrays.fill(original, 284, 300, UNKNOWN);
        assertFalse((boolean) call("laterAttackMatchesCue", 200, 300));
        original[284] = FULL;
        assertTrue((boolean) call("laterAttackMatchesCue", 200, 300));
    }

    @Test public void nearCueRequiresBothEndsAndUnoccupiedTime() throws Exception {
        Arrays.fill(original, 200, 212, FULL);
        Arrays.fill(original, 220, 250, UNKNOWN);
        Arrays.fill(original, 280, 500, (short) (FULL | CENTER));
        Arrays.fill(dub, 300, 520, FULL);
        for (int block = 0; block <= 7; block++) {
            SpeechPcm line = new SpeechPcm(0, true);
            Arrays.fill(line.spoken, 7200, 12480, true);
            for (int i = 7200; i < 12480; i++) line.samples[i] = (short) (i + 1);
            set("raw", line);
            set("output", line);
            if (block == 1) line.reservePause(290, 291);
            if (block == 2) line.spoken[290 * 24 + 3] = true;
            if (block == 3) line.spoken[410 * 24] = false;
            if (block == 4) line.spoken[12480] = true;
            original[499] = block == 5 ? QUIET : (short) (FULL | CENTER);
            original[560] = block == 6 ? UNKNOWN : QUIET;
            boolean changed = (boolean) call("alignNearbyCue", 280, block == 7 ? 281 : 280, 1000, 0L);
            assertEquals("case " + block, block == 0, changed);
            if (changed) {
                assertArrayEquals(Arrays.copyOfRange(line.samples, 7200, 12480),
                        Arrays.copyOfRange(clock.first().samples, 281 * 24, 501 * 24));
                assertArrayEquals(new short[19 * 24], Arrays.copyOfRange(clock.first().samples, 501 * 24, 520 * 24));
            } else assertSame(line, clock.first());
        }
    }
}
