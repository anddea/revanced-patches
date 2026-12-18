/* SPDX-License-Identifier: GPL-3.0-only */
package app.morphe.extension.youtube.patches.voiceovertranslation;

import static org.junit.Assert.*;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import org.junit.Test;

public class SpeechAlignmentTest {
    private final OriginalAudio original = new OriginalAudio();
    private final SpeechAlignment alignment = new SpeechAlignment();
    private final SpeechPcm a = new SpeechPcm(0), b = new SpeechPcm(1);

    private void record(int start, int end, int amplitude) {
        ByteBuffer data = ByteBuffer.allocate(4 * 48 * (end - start)).order(ByteOrder.LITTLE_ENDIAN);
        for (int i = 0; i < data.capacity(); i += 4) {
            data.putShort(i, (short) amplitude);
            data.putShort(i + 2, (short) -amplitude);
        }
        original.observe(data, start * 1000L, 48000, 2);
    }

    private void voice(int start, int end) {
        for (int i = start * 24; i < end * 24; i++) {
            SpeechPcm p = i < 24000 ? a : b;
            p.samples[i % 24000] = (short) (i == start * 24 ? 13000 : i + 1 == end * 24 ? -7500 : 700);
            p.spoken[i % 24000] = true;
        }
    }

    private void block(int time) {
        alignment.prepare(original, time < 1000 ? a : b, time < 1000 ? b : null, time * 1000L, 960, 48000);
    }

    private void originalLine(int start, int end) {
        record(0, start, 0);
        record(start, end, 800);
        record(end, 2000, 0);
    }

    @Test public void prepareOnlyKnownAudioAndRecheckEveryFitBeforeReuse() {
        voice(750, 1410);
        alignment.prefetch(original, a, b);
        assertNull(alignment.cachedFit(a, b, 750, 1410, 555, 330 * 24));
        originalLine(510, 960);
        alignment.prefetch(original, a, b);
        short[] cached = alignment.cachedFit(a, b, 750, 1410, 555, 330 * 24);
        assertNotNull(cached);
        assertNull(alignment.cachedFit(a, b, 750, 1410, 555, 330 * 24 - 1));
        assertEquals(13000, cached[5 * 24]);
        assertEquals(-7500, cached[(555 + 5) * 24 - 1]);
        assertNull(alignment.cachedFit(a.copy(), b, 750, 1410, 555, 330 * 24));
        assertNull(alignment.cachedFit(a, b.copy(), 750, 1410, 555, 330 * 24));
        assertNull(alignment.cachedFit(a, b, 751, 1410, 555, 330 * 24));
        assertNull(alignment.cachedFit(a, b, 750, 1411, 555, 330 * 24));
        assertNull(alignment.cachedFit(a, b, 750, 1410, 556, 330 * 24));
        block(500);
        SpeechAlignment unprepared = new SpeechAlignment();
        unprepared.prepare(original, a, b, 500000L, 960, 48000);
        assertArrayEquals(unprepared.first().samples, alignment.first().samples);
        assertArrayEquals(unprepared.second().samples, alignment.second().samples);
        alignment.prefetch(original, a, null);
        assertNull(alignment.cachedFit(a, b, 750, 1410, 555, 330 * 24));
    }

    @Test public void doNotKeepAnEarlyStartWhenNaturalSpeechFits() {
        originalLine(510, 980);
        voice(330, 796);
        block(320);
        assertEquals(0, alignment.first().samples[330 * 24]);
        assertEquals(13000, alignment.first().samples[510 * 24]);
        assertEquals(-7500, alignment.first().samples[976 * 24 - 1]);
    }

    @Test public void movingAnEarlyGroupCannotCoverAQuietFollowingSound() {
        originalLine(510, 980);
        voice(330, 796);
        java.util.Arrays.fill(a.samples, 820 * 24, 920 * 24, (short) 58);
        java.util.Arrays.fill(a.spoken, 820 * 24, 920 * 24, true);
        block(320);
        assertSame(a, alignment.first());
        assertEquals(58, a.samples[872 * 24]);
    }

    @Test public void alignTheMidpointWhenTheLeadIsAvailable() {
        originalLine(510, 980);
        voice(310, 900);
        block(300);
        assertEquals(13000, alignment.first().samples[450 * 24]);
        assertEquals(-7500, alignment.first().samples[980 * 24 - 1]);
    }

    @Test public void verifiedPauseAcrossSecondsNeedsEveryMillisecondInBothWindows() {
        originalLine(550, 970);
        voice(550, 1160);
        a.reservePause(970, 1000);
        b.reservePause(0, 160);
        block(540);
        assertSame(a, alignment.first());
        assertSame(b, alignment.second());
        assertTrue(b.copy().reserved(159));
        assertFalse(b.copy().reserved(160));
        record(1020, 1021, 99);
        block(540);
        assertEquals(-7500, alignment.first().samples[970 * 24 - 1]);
    }

    @Test public void aChangedReleaseCannotUseTheOldLength() {
        originalLine(510, 960);
        voice(750, 1410);
        alignment.prefetch(original, a, b);
        record(940, 960, 0);
        block(490);
        assertEquals(-7500, alignment.first().samples[940 * 24 - 1]);
        assertEquals(0, alignment.first().samples[956 * 24 - 1]);
    }

    @Test public void firstPassCatchesADelayedAttackWithoutCuttingTheRelease() {
        record(0, 510, 0);
        record(510, 520, 500);
        voice(610, 1080);
        short[] x = a.samples.clone(), y = b.samples.clone();
        block(500);
        assertEquals(13000, alignment.first().samples[510 * 24]);
        assertEquals(-7500, alignment.first().samples[980 * 24 - 1]);
        assertEquals(0, alignment.second().samples[80 * 24 - 1]);
        assertArrayEquals(x, a.samples);
        assertArrayEquals(y, b.samples);
        for (int t = 520; t <= 1000; t += 20) block(t);
        assertEquals(0, alignment.first().samples[79 * 24]);
    }

    @Test public void replayPreservesBothEndsAndLeavesTheFollowingLineInPlace() {
        originalLine(510, 960);
        voice(750, 1410);
        voice(1650, 1850);
        block(500);
        assertEquals(13000, alignment.first().samples[505 * 24]);
        assertEquals(-7500, alignment.first().samples[960 * 24 - 1]);
        assertEquals(0, alignment.first().samples[960 * 24]);
        assertEquals(0, alignment.second().samples[409 * 24]);
        assertEquals(13000, alignment.second().samples[650 * 24]);
    }

    @Test public void silenceCanSaveSpeedButNoiseCannotBeBorrowed() {
        originalLine(650, 1200);
        voice(510, 1280);
        block(500);
        assertEquals(13000, alignment.first().samples[540 * 24]);
        assertEquals(-7500, alignment.second().samples[200 * 24 - 1]);
        record(520, 650, 52);
        block(1700);
        block(500);
        assertEquals(0, alignment.first().samples[510 * 24]);
        assertEquals(13000, alignment.first().samples[650 * 24]);
        assertEquals(-7500, alignment.second().samples[200 * 24 - 1]);
    }

    @Test public void discontinuityCannotCopyTheLastEditIntoAnUnrelatedWindow() {
        originalLine(510, 910);
        voice(750, 1150);
        block(500);
        assertNotSame(a, alignment.first());
        block(1500);
        assertSame(b, alignment.first());
        assertNull(alignment.second());
    }

    @Test public void missingHistoryMusicAndAnIsolatedImpulseCannotTriggerSpeech() {
        voice(610, 1080);
        record(510, 520, 500);
        block(500);
        assertSame(a, alignment.first());
        record(0, 510, 6000);
        block(500);
        assertSame(a, alignment.first());
        record(0, 520, 0);
        record(510, 511, 9000);
        block(500);
        assertSame(a, alignment.first());
    }

    @Test public void doNotRetireAnotherLineOrInventAReleaseOnSeek() {
        originalLine(510, 750);
        record(955, 1450, 3000);
        voice(610, 1100);
        block(500);
        assertSame(a, alignment.first());
        assertSame(b, alignment.second());
        alignment.prepare(original, a, null, 500000, 960, 48000);
        assertSame(a, alignment.first());
    }

    @Test public void neverAccelerateForADelayWithinTolerance() {
        originalLine(510, 930);
        voice(512, 930);
        block(500);
        assertEquals(13000, alignment.first().samples[510 * 24]);
        assertEquals(-7500, alignment.first().samples[928 * 24 - 1]);
    }

    @Test public void fullScaleAntiphaseIsNotQuietEvenAt192Khz() {
        ByteBuffer data = ByteBuffer.allocate(4 * 192).order(ByteOrder.LITTLE_ENDIAN);
        for (int i = 0; i < data.capacity(); i += 4) {
            data.putShort(i, Short.MAX_VALUE);
            data.putShort(i + 2, Short.MIN_VALUE);
        }
        original.observe(data, 0, 192000, 2);
        short[] levels = new short[2];
        original.levels(0, levels);
        assertTrue(levels[0] >= OriginalAudio.ACTIVE);
        assertEquals(OriginalAudio.UNKNOWN, levels[1]);
        assertEquals(1, original.earliest(0, 1));
    }

    @Test public void aSoftAttackMustNotMoveIntoAnUnverifiedMillisecond() {
        record(0, 509, 0);
        record(509, 510, 50);
        record(510, 520, 500);
        voice(610, 1080);
        java.util.Arrays.fill(a.samples, 609 * 24, 610 * 24, (short) 70);
        java.util.Arrays.fill(a.spoken, 609 * 24, 610 * 24, true);
        block(500);
        assertEquals(0, alignment.first().samples[509 * 24]);
        assertEquals(70, alignment.first().samples[510 * 24]);
        assertEquals(13000, alignment.first().samples[511 * 24]);
    }

    @Test public void jumpAcrossASecondCannotBringBackMovedAudio() {
        originalLine(510, 910);
        voice(750, 1150);
        block(500);
        assertEquals(0, alignment.second().samples[50 * 24]);
        block(1040);
        assertEquals(0, alignment.first().samples[50 * 24]);
        assertEquals(700, b.samples[50 * 24]);
    }

    @Test public void aNewLineAfterBothReleasesDoesNotBlockCorrection() {
        originalLine(510, 980);
        record(1250, 1650, 800);
        voice(610, 1180);
        voice(1380, 1680);
        block(500);
        assertEquals(13000, alignment.first().samples[505 * 24]);
        assertEquals(-7500, alignment.first().samples[980 * 24 - 1]);
        assertEquals(13000, alignment.second().samples[380 * 24]);
    }

    @Test public void faintAttackBelongsToTheSameWord() {
        originalLine(510, 940);
        voice(431, 1050);
        java.util.Arrays.fill(a.samples, 422 * 24, 424 * 24, (short) 165);
        java.util.Arrays.fill(a.spoken, 422 * 24, 424 * 24, true);
        record(400, 510, 55);
        block(400);
        assertEquals(0, alignment.first().samples[422 * 24]);
        assertEquals(165, alignment.first().samples[510 * 24]);
    }

    @Test public void theLastQuietConsonantStillFitsInsideTheDeadline() {
        originalLine(510, 940);
        voice(610, 1210);
        for (int i = 212; i < 244; i += 3) {
            java.util.Arrays.fill(b.samples, i * 24, (i + 1) * 24, (short) 180);
            java.util.Arrays.fill(b.spoken, i * 24, (i + 1) * 24, true);
        }
        block(500);
        assertEquals(180, alignment.first().samples[940 * 24 - 1]);
        for (int i = 940 * 24; i < 24000; i++) assertEquals(0, alignment.first().samples[i]);
        assertEquals(0, alignment.second().samples[242 * 24]);
    }

    @Test public void aSoftLeadInMustBeBudgetedWhenTheEndIsKnown() {
        originalLine(510, 940);
        record(505, 510, 97);
        voice(610, 1040);
        block(500);
        assertEquals(13000, alignment.first().samples[515 * 24]);
        assertEquals(-7500, alignment.first().samples[940 * 24 - 1]);
    }

    @Test public void doNotOverwriteABreathBeforeTheMovedClip() {
        originalLine(510, 940);
        voice(610, 1040);
        java.util.Arrays.fill(a.samples, 565 * 24, 605 * 24, (short) 65);
        java.util.Arrays.fill(a.spoken, 565 * 24, 605 * 24, true);
        block(500);
        assertEquals(65, alignment.first().samples[599 * 24]);
        assertEquals(13000, alignment.first().samples[610 * 24]);
    }

    @Test public void doNotEraseAQuietUnvoicedFinalSoundOutsideTheSplice() {
        originalLine(510, 950);
        voice(360, 1010);
        record(320, 510, 65);
        java.util.Arrays.fill(b.samples, 26 * 24, 49 * 24, (short) 65);
        java.util.Arrays.fill(b.spoken, 26 * 24, 49 * 24, true);
        block(340);
        assertEquals(65, alignment.second().samples[40 * 24]);
    }

    @Test public void aWeakSoundCannotMoveADistantPhraseOnFirstPass() {
        record(0, 510, 0);
        record(510, 520, 155);
        voice(945, 1680);
        block(500);
        assertSame(a, alignment.first());
        assertSame(b, alignment.second());
    }

    @Test public void aLoneSpikeInBackgroundNoiseDoesNotMarkAnAttack() {
        record(0, 510, 0);
        record(510, 520, 125);
        record(515, 516, 3100);
        voice(610, 1280);
        block(500);
        assertSame(a, alignment.first());
    }

    @Test public void keepAValidStartWhenTheEndIsUnknown() {
        record(0, 510, 0);
        record(510, 520, 600);
        voice(534, 1190);
        block(500);
        assertEquals(13000, alignment.first().samples[510 * 24]);
        assertEquals(-7500, alignment.second().samples[166 * 24 - 1]);
    }

    @Test public void boundaryAttackUsesOnlyUnplayedAudioAndNoCarry() {
        voice(650, 1160);
        voice(1450, 1700);
        record(0, 517, 0);
        record(517, 520, 800);
        block(500);
        assertSame(a, alignment.first());
        record(520, 540, 800);
        block(520);
        assertEquals(13000, alignment.first().samples[525 * 24]);
        assertEquals(-7500, alignment.second().samples[35 * 24 - 1]);
        assertEquals(13000, alignment.second().samples[450 * 24]);
        assertEquals(-7500, alignment.second().samples[700 * 24 - 1]);
    }

    @Test public void latePrefetchNeverConsumesTheFirstConsonant() {
        voice(650, 1160);
        record(0, 510, 0);
        record(510, 560, 800);
        alignment.prepare(original, a, null, 500000, 960, 48000);
        alignment.prepare(original, a, null, 520000, 960, 48000);
        block(540);
        assertSame(a, alignment.first());
    }

    @Test public void smallDelayIsSafeOnlyWhenTheReleaseFits() {
        originalLine(510, 930);
        voice(534, 931);
        block(500);
        assertEquals(13000, alignment.first().samples[510 * 24]);
        assertEquals(-7500, alignment.first().samples[907 * 24 - 1]);
    }

    @Test public void preserveANaturalShortPhraseInsideBothLimits() {
        originalLine(510, 930);
        voice(695, 1090);
        block(500);
        assertEquals(13000, alignment.first().samples[510 * 24]);
        assertEquals(-7500, alignment.first().samples[905 * 24 - 1]);
    }

    @Test public void seekingIntoVacatedSpaceCannotResurrectTheOldTail() {
        originalLine(310, 620);
        voice(420, 875);
        block(300);
        assertEquals(0, alignment.first().samples[710 * 24]);
        block(700);
        assertEquals(0, alignment.first().samples[710 * 24]);
        assertEquals(700, a.samples[710 * 24]);
    }

    @Test public void theQuietGapCanStraddleAWholeSecond() {
        record(0, 1010, 0);
        voice(1170, 1620);
        record(1010, 1020, 800);
        block(980);
        block(1000);
        assertEquals(13000, alignment.first().samples[10 * 24]);
        assertEquals(-7500, alignment.first().samples[460 * 24 - 1]);
    }

    @Test public void aSeekDoesNotInheritAnotherSecondsQuietGap() {
        record(0, 1010, 0);
        voice(1170, 1620);
        record(1010, 1020, 800);
        block(920);
        block(1000);
        assertSame(b, alignment.first());
    }

    @Test public void continuousRecordingDoesNotPumpOriginalGainInVacatedSpace() {
        record(0, 510, 0);
        record(510, 520, 500);
        voice(610, 1080);
        java.util.Arrays.fill(a.spoken, true);
        java.util.Arrays.fill(b.spoken, true);
        block(500);
        assertEquals(13000, alignment.first().samples[510 * 24]);
        assertTrue(alignment.second().spoken[24]);
        assertEquals(0, alignment.second().samples[24]);
    }

    private static ByteBuffer decodedBlock(int level) {
        ByteBuffer b = ByteBuffer.allocateDirect(3840).order(ByteOrder.LITTLE_ENDIAN);
        for (int i = 0; i < 3840; i += 2) b.putShort(i, (short) level);
        return b;
    }

    @Test public void coldSeekCanFitAReleaseBeforeSubmittingTheAttack() {
        Object owner = new Object();
        record(0, 500, 0);
        ByteBuffer now = decodedBlock(650);
        original.decoded(owner, now, 500000, true);
        for (int ms = 520; ms < 1440; ms += 20)
            original.decoded(owner, decodedBlock(ms < 920 ? 650 : 0), ms * 1000L, false);
        original.observe(now, 500000, 48000, 2);
        voice(610, 1200);
        block(500);
        assertEquals(13000, alignment.first().samples[500 * 24]);
        assertEquals(-7500, alignment.first().samples[920 * 24 - 1]);
        assertEquals(0, alignment.second().samples[180 * 24]);
        assertEquals(0, now.position());
    }

    @Test public void aTimestampAloneCannotAuthorizeFutureSound() {
        Object owner = new Object();
        ByteBuffer now = decodedBlock(650);
        original.decoded(owner, now, 500000, true);
        original.decoded(owner, decodedBlock(0), 520000, false);
        original.observe(decodedBlock(650), 500000, 48000, 2);
        assertEquals(520, original.quietUntil(520, 540));
        original.observe(now, 500000, 48000, 2);
        assertEquals(540, original.quietUntil(520, 540));
        original.observe(decodedBlock(850), 520000, 48000, 2);
        assertEquals(520, original.quietUntil(520, 540));
    }

    @Test public void aDifferentDecoderOrSeekDropsUnconfirmedQuiet() {
        for (int i = 0; i < 4; i++) {
            Object owner = new Object();
            OriginalAudio audio = new OriginalAudio();
            ByteBuffer now = decodedBlock(500);
            audio.decoded(owner, now, 0, true);
            audio.decoded(i == 0 ? new Object() : owner, decodedBlock(0), i == 1 ? 40000 : 20000, i == 2);
            audio.observe(now, 0, 48000, i == 3 ? 1 : 2);
            assertEquals(40000, audio.earliest(20000, 40000));
            assertEquals(40, audio.earliest(20, 40));
            assertEquals(60, audio.earliest(40, 60));
        }
    }

    private void terminalPackets(Object decoder, int voiceEnd, boolean EOS) {
        terminalPackets(decoder, voiceEnd, EOS, -1);
    }

    private void terminalPackets(Object decoder, int voiceEnd, boolean EOS, int click) {
        terminalPackets(decoder, voiceEnd, EOS, click, 0);
    }

    private void terminalPackets(Object decoder, int voiceEnd, boolean EOS, int click, int decay) {
        ByteBuffer first = null;
        for (int ms = 300; ms < 1180; ms += 20) {
            ByteBuffer data = decodedBlock(ms < 480 || ms >= voiceEnd ? 0 : 520);
            if (ms >= voiceEnd - decay && ms < voiceEnd) data = decodedBlock(130);
            if (ms == click) {
                for (int i = 0; i < 192; i += 2) data.putShort(i, (short) 4100);
            }
            if (first == null) first = data;
            original.decoded(decoder, data, ms * 1000L, ms == 300);
        }
        if (EOS) original.finished(decoder);
        original.observe(first, 300000, 48000, 2);
    }

    @Test public void anEditAtSampleZeroNeedsNoPrecedingFrame() {
        record(0, 300, 520);
        terminalPackets(new Object(), 1120, true);
        voice(0, 1213);
        block(0);
        alignment.finish(original, 0, 1213);
        assertEquals(13000, alignment.first().samples[0]);
        assertEquals(-7500, alignment.second().samples[116 * 24 - 1]);
    }

    @Test public void aLateClickIsNotTheLastSyllable() {
        terminalPackets(new Object(), 1100, true, 1140);
        voice(650, 1213);
        block(300);
        alignment.finish(original, 300000, 1213);
        assertEquals(-7500, alignment.second().samples[96 * 24 - 1]);
        assertEquals(0, alignment.second().samples[140 * 24]);
    }

    @Test public void aTerminalFitLeavesThePreviousLineAlone() {
        terminalPackets(new Object(), 1100, true);
        voice(340, 630);
        voice(740, 1213);
        block(300);
        alignment.finish(original, 300000, 1213);
        assertArrayEquals(java.util.Arrays.copyOf(a.samples, 740 * 24),
                java.util.Arrays.copyOf(alignment.first().samples, 740 * 24));
        assertEquals(13000, alignment.first().samples[740 * 24]);
        assertEquals(-7500, alignment.second().samples[96 * 24 - 1]);
    }

    @Test public void anUnvoicedTailStillNeedsRoomWhenTheVowelAlreadyFits() {
        terminalPackets(new Object(), 1120, true);
        voice(600, 1100);
        java.util.Arrays.fill(b.samples, 100 * 24, 213 * 24, (short) 51);
        java.util.Arrays.fill(b.spoken, 100 * 24, 213 * 24, true);
        b.samples[213 * 24 - 1] = 77;
        // Only 100 ms of context remain after a seek. No reliable
        // pair is available, so keep the attack and fit the release.
        block(380);
        alignment.finish(original, 380000, 1213);
        assertEquals(13000, alignment.first().samples[600 * 24]);
        assertEquals(-7500, alignment.second().samples[67 * 24 - 1]);
        assertEquals(77, alignment.second().samples[180 * 24 - 1]);
        assertEquals(0, alignment.second().samples[180 * 24]);
    }

    @Test public void anIsolatedWordCanKeepItsWholeUnvoicedTailAtNaturalSpeed() {
        terminalPackets(new Object(), 1120, true);
        voice(600, 1100);
        java.util.Arrays.fill(b.samples, 100 * 24, 213 * 24, (short) 51);
        java.util.Arrays.fill(b.spoken, 100 * 24, 213 * 24, true);
        b.samples[213 * 24 - 1] = 77;
        block(300);
        alignment.finish(original, 300000, 1213);
        assertEquals(13000, alignment.first().samples[480 * 24]);
        assertEquals(-7500, alignment.first().samples[980 * 24 - 1]);
        assertEquals(77, alignment.second().samples[93 * 24 - 1]);
        assertEquals(0, alignment.second().samples[93 * 24]);
    }

    @Test public void aLongFinalPauseDoesNotMoveTheDeadlineToTheVideoEnd() {
        terminalPackets(new Object(), 860, true);
        voice(510, 970);
        block(300);
        alignment.finish(original, 300000, 1213);
        assertEquals(-7500, alignment.first().samples[856 * 24 - 1]);
        assertEquals(0, alignment.first().samples[860 * 24]);
    }

    @Test public void anIsolatedLateLastLineCanStartOnTimeWithoutFitting() {
        terminalPackets(new Object(), 1120, true);
        voice(516, 1140);
        block(300);
        alignment.finish(original, 300000, 1213);
        assertEquals(13000, alignment.first().samples[480 * 24]);
        assertEquals(-7500, alignment.second().samples[104 * 24 - 1]);
        assertEquals(0, alignment.second().samples[104 * 24]);
    }

    @Test public void alignTheAttackEvenWhenTheFinalWordAlreadyEndsInTime() {
        terminalPackets(new Object(), 1120, true);
        voice(516, 1050);
        a.spoken[505 * 24] = true;
        a.samples[505 * 24] = 33;
        block(300);
        alignment.finish(original, 300000, 1213);
        assertEquals(33, alignment.first().samples[469 * 24]);
        assertEquals(13000, alignment.first().samples[480 * 24]);
        assertEquals(-7500, alignment.second().samples[14 * 24 - 1]);
    }

    @Test public void aTickBeforeAConnectedConsonantMovesWithTheWholePrefix() {
        terminalPackets(new Object(), 1120, true);
        voice(516, 1050);
        a.samples[505 * 24] = 33;
        a.spoken[505 * 24] = true;
        java.util.Arrays.fill(a.samples, 511 * 24, 516 * 24, (short) 21);
        java.util.Arrays.fill(a.spoken, 511 * 24, 516 * 24, true);
        block(300);
        alignment.finish(original, 300000, 1213);
        assertEquals(33, alignment.first().samples[474 * 24]);
        for (int i = 480 * 24; i < 485 * 24; i++) assertEquals(21, alignment.first().samples[i]);
        assertEquals(13000, alignment.first().samples[485 * 24]);
        assertEquals(-7500, alignment.second().samples[19 * 24 - 1]);
    }

    @Test public void preserveAQuietConsonantBeforeTheLoudVowel() {
        terminalPackets(new Object(), 1120, true);
        voice(620, 1050);
        java.util.Arrays.fill(a.samples, 566 * 24, 620 * 24, (short) 70);
        java.util.Arrays.fill(a.spoken, 566 * 24, 620 * 24, true);
        block(300);
        alignment.finish(original, 300000, 1213);
        assertEquals(0, alignment.first().samples[480 * 24 - 1]);
        for (int i = 480 * 24; i < 534 * 24; i++) assertEquals(70, alignment.first().samples[i]);
        assertEquals(13000, alignment.first().samples[534 * 24]);
        assertEquals(-7500, alignment.first().samples[964 * 24 - 1]);
    }

    @Test public void keepALaterVocalBurstSeparateFromAnIsolatedWord() {
        terminalPackets(new Object(), 1120, true);
        voice(550, 900);
        voice(1030, 1032);
        block(300);
        alignment.finish(original, 300000, 1213);
        assertSame(a, alignment.first());
        assertSame(b, alignment.second());
    }

    @Test public void doNotPullAWordAcrossAnEarlierSoftSound() {
        terminalPackets(new Object(), 1120, true);
        voice(650, 1030);
        java.util.Arrays.fill(a.samples, 510 * 24, 580 * 24, (short) 60);
        java.util.Arrays.fill(a.spoken, 510 * 24, 580 * 24, true);
        block(300);
        alignment.finish(original, 300000, 1213);
        assertSame(a, alignment.first());
        assertSame(b, alignment.second());
    }

    @Test public void doNotPairTwoDisjointSoundsAtTheEnd() {
        terminalPackets(new Object(), 780, true);
        voice(830, 1130);
        block(300);
        alignment.finish(original, 300000, 1213);
        assertEquals(0, alignment.first().samples[480 * 24]);
        assertEquals(13000, alignment.first().samples[830 * 24]);
    }

    @Test public void aSeparateSoftSyllableIsNotPartOfTheFade() {
        Object decoder = new Object();
        ByteBuffer first = decodedBlock(0);
        for (int ms = 300; ms < 1180; ms += 20) {
            int level = ms < 480 || ms >= 1120 || ms == 1060 ? 0 : ms >= 1080 ? 130 : 520;
            original.decoded(decoder, ms == 300 ? first : decodedBlock(level), ms * 1000L, ms == 300);
        }
        original.finished(decoder);
        original.observe(first, 300000, 48000, 2);
        voice(480, 1213);
        block(300);
        alignment.finish(original, 300000, 1213);
        assertEquals(-7500, alignment.second().samples[116 * 24 - 1]);
    }

    @Test public void matchingFadesKeepTheNaturalWaveformAcrossPackets() {
        terminalPackets(new Object(), 1120, true, -1, 40);
        voice(480, 1120);
        java.util.Arrays.fill(b.samples, 80 * 24, 120 * 24, (short) 130);
        for (int time = 300; time < 1180; time += 20) {
            block(time);
            alignment.finish(original, time * 1000L, 1213);
            if (time < 1000) assertArrayEquals(a.samples, alignment.first().samples);
            assertArrayEquals(b.samples, (time < 1000 ? alignment.second() : alignment.first()).samples);
        }
    }

    @Test public void sameEndWithALouderDubStillNeedsTheEarlierDeadline() {
        terminalPackets(new Object(), 1120, true, -1, 40);
        voice(480, 1120);
        block(300);
        alignment.finish(original, 300000, 1213);
        assertEquals(-7500, alignment.second().samples[76 * 24 - 1]);
        assertEquals(0, alignment.second().samples[76 * 24]);
    }

    @Test public void aShortFadeWithAReleaseWindowUsesTheLastStrongSound() {
        terminalPackets(new Object(), 1120, true, -1, 80);
        voice(460, 1213);
        block(300);
        alignment.finish(original, 300000, 1213);
        assertEquals(-7500, alignment.second().samples[36 * 24 - 1]);
    }

    @Test public void aShorterLastWordKeepsItsNaturalDurationAndEverySample() {
        record(0, 300, 0);
        terminalPackets(new Object(), 1120, true);
        voice(320, 885);
        block(0);
        alignment.finish(original, 0, 1213);
        assertEquals(0, alignment.first().samples[320 * 24]);
        assertEquals(13000, alignment.first().samples[480 * 24]);
        assertEquals(-7500, alignment.second().samples[45 * 24 - 1]);
        assertEquals(0, alignment.second().samples[45 * 24]);
        for (int i = 0; i < 565 * 24; i++) {
            int j = i + 480 * 24;
            SpeechPcm output = j < 24000 ? alignment.first() : alignment.second();
            assertEquals(a.samples[320 * 24 + i], output.samples[j % 24000]);
        }
    }

    @Test public void aShortWordCanFinishEarlyWithoutChangingSpeed() {
        record(0, 300, 0);
        terminalPackets(new Object(), 1120, true);
        voice(320, 620);
        block(0);
        alignment.finish(original, 0, 1213);
        assertEquals(13000, alignment.first().samples[480 * 24]);
        assertEquals(-7500, alignment.first().samples[780 * 24 - 1]);
        assertEquals(0, alignment.first().samples[780 * 24]);
    }

    @Test public void anOnTimeShortLineDoesNotFillThePauseOrMoveTheNextLine() {
        originalLine(350, 1650);
        voice(350, 650);
        voice(1770, 1940);
        block(340);
        assertSame(a, alignment.first());
        assertSame(b, alignment.second());
        assertEquals(-7500, alignment.first().samples[650 * 24 - 1]);
        assertEquals(13000, alignment.second().samples[770 * 24]);
    }

    @Test public void lateShortLineStartsWithTheSpeakerWithoutStretching() {
        originalLine(350, 1600);
        voice(780, 1060);
        block(340);
        assertEquals(13000, alignment.first().samples[350 * 24]);
        assertEquals(-7500, alignment.first().samples[630 * 24 - 1]);
        assertEquals(0, alignment.first().samples[630 * 24]);
    }

    @Test public void aSilentOriginalDoesNotHideTheLastOutputFrame() {
        terminalPackets(new Object(), 300, true);
        voice(580, 1213);
        block(300);
        alignment.finish(original, 300000, 1213);
        assertEquals(13000, alignment.first().samples[580 * 24]);
        assertEquals(-7500, alignment.second().samples[180 * 24 - 1]);
        assertEquals(0, alignment.second().samples[180 * 24]);
    }

    @Test public void anEarlyEndingCannotDelayTheNextLineOrReuseItsSilence() {
        record(0, 300, 0);
        terminalPackets(new Object(), 1120, true);
        voice(320, 885);
        voice(940, 1116);
        block(0);
        alignment.finish(original, 0, 1213);
        assertSame(a, alignment.first());
        assertSame(b, alignment.second());
    }

    @Test public void aSoftReleaseAfterAStrongEndingDoesNotSetTheFinalDeadline() {
        terminalPackets(new Object(), 1120, true, -1, 40);
        voice(620, 1213);
        block(300);
        alignment.finish(original, 300000, 1213);
        assertEquals(-7500, alignment.second().samples[76 * 24 - 1]);
    }

    @Test public void aQuietWordIsNotAnEcho() {
        terminalPackets(new Object(), 1120, true, -1, 260);
        voice(620, 1213);
        block(300);
        alignment.finish(original, 300000, 1213);
        assertEquals(-7500, alignment.second().samples[116 * 24 - 1]);
    }

    private void afterSeek(int gap) {
        Object decoder = new Object();
        ByteBuffer first = decodedBlock(640);
        for (int ms = 300; ms < 1180; ms += 20) {
            ByteBuffer data = ms == 300 ? first :
                    decodedBlock(ms < 580 - gap || ms >= 580 && ms < 1120 ? 520 : 0);
            original.decoded(decoder, data, ms * 1000L, ms == 300);
        }
        original.finished(decoder);
        original.observe(first, 300000, 48000, 2);
        voice(270, 650);
        voice(710, 1213);
        block(300);
        alignment.finish(original, 300000, 1213);
    }

    @Test public void aSeekInsideThePreviousWordCanStillAlignTheLastOnset() {
        afterSeek(160);
        assertEquals(13000, alignment.first().samples[270 * 24]);
        assertEquals(-7500, alignment.first().samples[570 * 24 - 1]);
        for (int i = 0; i < 503 * 24; i++) {
            int from = 710 * 24 + i;
            int to = 580 * 24 + i;
            assertEquals((from < 24000 ? a : b).samples[from % 24000],
                    (to < 24000 ? alignment.first() : alignment.second()).samples[to % 24000]);
        }
        assertEquals(0, alignment.second().samples[83 * 24]);
    }

    @Test public void anInternalBreakAfterSeekingIsNotASecondOnset() {
        afterSeek(140);
        assertEquals(-7500, alignment.first().samples[650 * 24 - 1]);
        assertEquals(13000, alignment.first().samples[710 * 24]);
        assertEquals(-7500, alignment.second().samples[116 * 24 - 1]);
    }

    @Test public void aLatePriorWordCannotPushTheFinalWordPastItsOnset() {
        terminalPackets(new Object(), 1120, true);
        voice(270, 550);
        voice(690, 1213);
        block(300);
        alignment.finish(original, 300000, 1213);
        assertEquals(13000, alignment.first().samples[270 * 24]);
        assertEquals(-7500, alignment.first().samples[470 * 24 - 1]);
        assertEquals(13000, alignment.first().samples[480 * 24]);
        assertEquals(-7500, alignment.second().samples[3 * 24 - 1]);
        assertEquals(0, alignment.second().samples[3 * 24]);
    }

    @Test public void aSoftAttackFollowsTheLastWordWithoutTruncation() {
        terminalPackets(new Object(), 1120, true);
        voice(270, 550);
        voice(690, 1213);
        a.spoken[680 * 24] = true;
        a.samples[680 * 24] = 22;
        block(300);
        alignment.finish(original, 300000, 1213);
        assertEquals(-7500, alignment.first().samples[465 * 24 - 1]);
        assertEquals(22, alignment.first().samples[470 * 24]);
        assertEquals(13000, alignment.first().samples[480 * 24]);
        assertEquals(-7500, alignment.second().samples[3 * 24 - 1]);
    }

    @Test public void anOverlapCannotForceAnExtremeSpeedupOfThePriorWord() {
        terminalPackets(new Object(), 1120, true);
        voice(270, 660);
        voice(780, 1213);
        block(300);
        alignment.finish(original, 300000, 1213);
        assertEquals(-7500, alignment.first().samples[660 * 24 - 1]);
        assertEquals(13000, alignment.first().samples[780 * 24]);
        assertEquals(-7500, alignment.second().samples[116 * 24 - 1]);
    }

    @Test public void previouslyRenderedSpeechIsUntouchedByAnOverlap() {
        terminalPackets(new Object(), 1120, true);
        voice(270, 550);
        voice(690, 1213);
        block(420);
        alignment.finish(original, 420000, 1213);
        assertEquals(-7500, alignment.first().samples[550 * 24 - 1]);
        assertEquals(13000, alignment.first().samples[690 * 24]);
    }

    @Test public void aQuietConsonantBetweenTwoWordsCannotBeRemoved() {
        terminalPackets(new Object(), 1120, true);
        voice(270, 550);
        voice(690, 1213);
        a.spoken[600 * 24] = true;
        a.samples[600 * 24] = 22;
        block(300);
        alignment.finish(original, 300000, 1213);
        assertEquals(-7500, alignment.first().samples[550 * 24 - 1]);
        assertEquals(22, alignment.first().samples[600 * 24]);
        assertEquals(13000, alignment.first().samples[690 * 24]);
    }

    @Test public void anEndOfStreamCannotCostTheLastConsonant() {
        terminalPackets(new Object(), 1120, true);
        voice(600, 1213);
        alignment.prepare(original, a, b, 300000, 960, 48000);
        alignment.finish(original, 300000, 1213);
        assertEquals(13000, alignment.first().samples[600 * 24]);
        assertEquals(-7500, alignment.second().samples[116 * 24 - 1]);
        for (int i = 116 * 24; i < 24000; i++) assertEquals(0, alignment.second().samples[i]);
        assertEquals(-7500, b.samples[213 * 24 - 1]);
    }

    @Test public void aStallOrAnotherDecodersEndDoesNotShortenASentence() {
        terminalPackets(new Object(), 1120, false);
        original.finished(new Object());
        voice(600, 1213);
        alignment.prepare(original, a, b, 300000, 960, 48000);
        alignment.finish(original, 300000, 1213);
        assertSame(b, alignment.second());
    }

    @Test public void noLateAdjustmentAfterASeekOrUnknownDuration() {
        terminalPackets(new Object(), 1120, true);
        voice(600, 1213);
        for (int duration : new int[]{0, 9300}) {
            alignment.prepare(original, a, b, 300000, 960, 48000);
            alignment.finish(original, 300000, duration);
            assertSame(b, alignment.second());
        }
        alignment.prepare(original, a, b, 1130000, 960, 48000);
        alignment.finish(original, 1130000, 1213);
        assertSame(b, alignment.second());
        original.decoded(new Object(), decodedBlock(0), 300000, true);
        alignment.prepare(original, a, b, 300000, 960, 48000);
        alignment.finish(original, 300000, 1213);
        assertSame(b, alignment.second());
    }

    @Test public void openingUsesTheActualMediaBoundaryAndKeepsTheQuietConsonant() {
        originalLine(42, 700);
        voice(100, 640);
        for (int i = 100 * 24; i < 175 * 24; i++) a.samples[i] = 22;
        block(0);
        block(20);
        short[] output = alignment.first().samples;
        assertEquals(0, output[42 * 24 - 1]);
        for (int i = 0; i < 540 * 24; i++) assertEquals(a.samples[100 * 24 + i], output[42 * 24 + i]);
        assertEquals(0, output[582 * 24]);
        assertEquals(0, output[640 * 24 - 1]);
    }

    @Test public void shortFirstOpusPacketCanBeFollowedByAPrimingGap() {
        record(0, 13, 0);
        record(21, 42, 0);
        record(42, 700, 800);
        record(700, 2000, 0);
        voice(100, 640);
        alignment.prepare(original, a, b, 0, 648, 48000);
        block(21);
        assertEquals(13000, alignment.first().samples[42 * 24]);
        assertEquals(-7500, alignment.first().samples[582 * 24 - 1]);
    }

    @Test public void aShortGapInTheMapAloneIsNotAConfirmedPacketBoundary() {
        record(0, 13, 0);
        record(21, 42, 0);
        record(42, 700, 800);
        record(700, 2000, 0);
        voice(100, 640);
        block(0);
        block(20);
        block(40);
        assertSame(a, alignment.first());
    }

    @Test public void openingWithTwoDistinctPhrasesKeepsTheFollowingWordInPlace() {
        originalLine(60, 595);
        record(740, 1740, 800);
        voice(344, 700);
        voice(803, 1740);
        block(40);
        short[] output = alignment.first().samples;
        assertEquals(13000, output[60 * 24]);
        assertEquals(-7500, output[416 * 24 - 1]);
        assertEquals(0, output[700 * 24 - 1]);
        assertEquals(13000, output[803 * 24]);
    }

    @Test public void openingCannotMergeTwoLinesOrCutOffAnOngoingSound() {
        originalLine(60, 595);
        record(740, 1740, 800);
        voice(344, 1560);
        block(40);
        block(60);
        assertSame(a, alignment.first());
    }

    @Test public void openingDoesNotInventQuietBeforeAMissingOrLateFirstPacket() {
        record(21, 42, 0);
        record(42, 700, 800);
        record(700, 2000, 0);
        voice(100, 640);
        block(21);
        block(41);
        assertSame(a, alignment.first());
    }

    @Test public void openingAdvancesTheQuietFirstSampleWithTheWord() {
        originalLine(42, 700);
        voice(66, 640);
        for (int i = 66 * 24; i < 175 * 24; i++) a.samples[i] = 22;
        block(20);
        block(40);
        assertEquals(22, alignment.first().samples[42 * 24]);
        assertEquals(-7500, alignment.first().samples[616 * 24 - 1]);
    }

    private SpeechPcm finalWindow(boolean overlap) {
        return finalWindow(overlap, false);
    }

    private SpeechPcm finalWindow(boolean overlap, boolean previous) {
        Object decoder = new Object();
        ByteBuffer first = null;
        for (int ms = 300; ms < 2360; ms += 20) {
            int level = ms < (previous ? 760 : 680) || ms >= (previous ? 1760 : overlap ? 1420 : 1660)
                    ? 0 : ms == 680 ? 160 : 520;
            ByteBuffer data = decodedBlock(previous && ms < 440 ? 600 : level);
            original.decoded(decoder, data, ms * 1000L, ms == 300);
            if (first == null) first = data;
        }
        original.finished(decoder);
        original.observe(first, 300000, 48000, 2);
        if (overlap) voice(280, 868);
        voice(overlap ? 1400 : 300, 2000);
        SpeechPcm c = new SpeechPcm(2);
        java.util.Arrays.fill(c.spoken, 0, 300 * 24, true);
        java.util.Arrays.fill(c.samples, 0, 300 * 24, (short) 910);
        c.samples[300 * 24 - 1] = -6400;
        return c;
    }

    @Test public void aLongLastPhraseCanSpanThreeDecoderWindows() {
        SpeechPcm c = finalWindow(false);
        block(300);
        alignment.finish(original, 300000, 2390, c);
        assertEquals(13000, alignment.first().samples[300 * 24]);
        assertEquals(-6400, alignment.second().samples[656 * 24 - 1]);
        assertEquals(0, alignment.second().samples[656 * 24]);
        assertEquals(-6400, c.samples[300 * 24 - 1]);
        for (int ms = 320; ms <= 2000; ms += 20) {
            alignment.prepare(original, ms < 1000 ? a : ms < 2000 ? b : c,
                    ms < 1000 ? b : ms < 2000 ? c : null, ms * 1000L, 960, 48000);
            if (ms == 1000) assertEquals(-6400, alignment.first().samples[656 * 24 - 1]);
            if (ms >= 1000 && ms < 2000) assertEquals(0, alignment.second().samples[0]);
        }
        assertEquals(0, alignment.first().samples[0]);
    }

    @Test public void bothPhrasesFitAndNoPriorSamplesAreRewritten() {
        SpeechPcm c = finalWindow(true);
        block(300);
        alignment.finish(original, 300000, 2390, c);
        SpeechPcm output = alignment.first();
        assertEquals(13000, output.samples[280 * 24]);
        assertEquals(-7500, output.samples[680 * 24 - 1]);
        assertEquals(13000, output.samples[680 * 24]);
        assertEquals(-6400, alignment.second().samples[420 * 24 - 1]);
    }

    @Test public void finalWindowNeedsTheRightTimestampAndBothEarlierBlocks() {
        SpeechPcm c = finalWindow(false);
        block(300);
        alignment.finish(original, 300000, 2390, new SpeechPcm(3));
        assertSame(a, alignment.first());
        assertSame(b, alignment.second());
        alignment.prepare(original, a, null, 360000, 960, 48000);
        alignment.finish(original, 360000, 2390, c);
        assertSame(a, alignment.first());
        assertNull(alignment.second());
    }

    @Test public void noCompressionAcrossANonzeroGapOrAnUnplayablePrefix() {
        SpeechPcm c = finalWindow(true);
        voice(900, 1300);
        block(300);
        alignment.finish(original, 300000, 2390, c);
        assertSame(a, alignment.first());
        assertSame(b, alignment.second());
    }

    private SpeechPcm synthesized(SpeechPcm source) {
        SpeechPcm copy = new SpeechPcm(source.second, true);
        System.arraycopy(source.samples, 0, copy.samples, 0, SpeechPcm.RATE);
        System.arraycopy(source.spoken, 0, copy.spoken, 0, SpeechPcm.RATE);
        assertTrue(copy.copy().synthesized);
        return copy;
    }

    private void lastSynthesizedWord(int from, boolean buzz, boolean consonant) {
        Object owner = new Object();
        ByteBuffer first = decodedBlock(from < 480 ? 0 : 520);
        for (int ms = from; ms < 1180; ms += 20) {
            original.decoded(owner, ms == from ? first : decodedBlock(ms < 480 || ms >= 1120 ? 0 : 520),
                    ms * 1000L, ms == from);
        }
        original.finished(owner);
        original.observe(first, from * 1000L, 48000, 2);
        voice(620, 1090);
        if (buzz) {
            for (int i = 0; i < 54 * 24; i++) {
                int at = 566 * 24 + i;
                a.samples[at] = (short) Math.round(92 * Math.sin(i * 2 * Math.PI / 960));
                a.spoken[at] = true;
            }
            if (consonant) a.samples[577 * 24] = -125;
            a.samples[615 * 24] = 71;
        }
        alignment.prepare(original, synthesized(a), synthesized(b), from * 1000L, 960, 48000);
        alignment.finish(original, from * 1000L, 1213);
    }

    @Test public void weakLowFrequencyLeadInKeepsTheConsonantAndNaturalVowel() {
        lastSynthesizedWord(300, true, false);
        int start = 480 * 24;
        short[] pcm = alignment.first().samples;
        while (start < pcm.length && pcm[start] != 13000) start++;
        assertTrue(start >= 480 * 24 && start <= 520 * 24);
        for (int i = -12 * 24; i < 470 * 24; i++) {
            int at = 620 * 24 + i;
            assertEquals((at < 24000 ? a : b).samples[at % 24000], pcm[start + i]);
        }
        assertEquals(0, pcm[start + 470 * 24]);
    }

    @Test public void doNotCompressAWeakConsonantInFrontOfTheVowel() {
        lastSynthesizedWord(300, true, true);
        short[] pcm = alignment.first().samples;
        int marker = 480 * 24;
        while (marker < pcm.length && pcm[marker] != -125) marker++;
        assertTrue(marker < 504 * 24);
        assertEquals(13000, pcm[marker + 43 * 24]);
        assertEquals(71, pcm[marker + 38 * 24]);
    }

    @Test public void seekBeforeTheLastSyntheticWordUsesTheObservedGap() {
        lastSynthesizedWord(440, false, false);
        assertEquals(13000, alignment.first().samples[480 * 24]);
        assertEquals(-7500, alignment.first().samples[950 * 24 - 1]);
    }

    @Test public void seekInsideTheAttackCannotInventAQuietPrefix() {
        lastSynthesizedWord(480, false, false);
        assertEquals(13000, alignment.first().samples[620 * 24]);
        assertEquals(-7500, alignment.second().samples[90 * 24 - 1]);
    }

    @Test public void softSpeechWithNoStrongVowelKeepsItsFullAttack() {
        terminalPackets(new Object(), 1120, true);
        voice(620, 950);
        for (int i = 0; i < 54 * 24; i++) {
            a.samples[566 * 24 + i] = (short) Math.round(92 * Math.sin(i * 2 * Math.PI / 960));
            a.spoken[566 * 24 + i] = true;
        }
        a.samples[620 * 24] = 710;
        alignment.prepare(original, synthesized(a), synthesized(b), 300000, 960, 48000);
        alignment.finish(original, 300000, 1213);
        int start = 480 * 24;
        short[] pcm = alignment.first().samples;
        while (start < pcm.length && pcm[start] != 710) start++;
        assertTrue(start > 528 * 24 && start <= 534 * 24);
        for (int i = 1; i <= 48 * 24; i++) assertEquals(a.samples[620 * 24 - i], pcm[start - i]);
    }

    private void withDither(int amplitude, boolean synthetic) {
        SpeechPcm c = finalWindow(true);
        for (int i = 868 * 24; i < 1400 * 24; i++) {
            SpeechPcm p = i < 24000 ? a : b;
            p.spoken[i % 24000] = true;
            p.samples[i % 24000] = (short) (i % 2 == 0 ? amplitude : -amplitude);
        }
        if (synthetic) {
            alignment.prepare(original, synthesized(a), synthesized(b), 300000, 960, 48000);
            alignment.finish(original, 300000, 2390, synthesized(c));
        } else {
            block(300);
            alignment.finish(original, 300000, 2390, c);
        }
    }

    @Test public void unidentifiedSynthesizedSoundStaysIntact() {
        withDither(4, true);
        assertArrayEquals(a.samples, alignment.first().samples);
        assertArrayEquals(b.samples, alignment.second().samples);
    }

    @Test public void recordedNoiseCannotBeTreatedAsSyntheticPadding() {
        withDither(4, false);
        assertSame(a, alignment.first());
        assertSame(b, alignment.second());
    }

    @Test public void energyAboveTheDitherFloorIsKept() {
        withDither(7, true);
        assertEquals(-7500, alignment.first().samples[868 * 24 - 1]);
        assertEquals(13000, alignment.second().samples[400 * 24]);
    }

    @Test public void anInternalBreathCanStayInsideTheFirstPartOfASentence() {
        SpeechPcm c = finalWindow(true, true);
        voice(940, 1400);
        alignment.prepare(original, synthesized(a), synthesized(b), 300000, 960, 48000);
        alignment.finish(original, 300000, 2390, synthesized(c));
        assertEquals(13000, alignment.first().samples[765 * 24]);
        assertEquals(-6400, alignment.second().samples[756 * 24 - 1]);
    }

    @Test public void onlyKnownQuietCanHelpAnOverlongSynthesizedEnding() {
        SpeechPcm c = finalWindow(false);
        java.util.Arrays.fill(a.samples, 300 * 24, 600 * 24, (short) 0);
        alignment.prepare(original, synthesized(a), synthesized(b), 300000, 960, 48000);
        alignment.finish(original, 300000, 2390, synthesized(c));
        assertEquals(0, alignment.first().samples[300 * 24]);
        assertEquals(-6400, alignment.second().samples[656 * 24 - 1]);
    }

    @Test public void musicInThePrefixPreventsBorrowingItForTheLastWord() {
        SpeechPcm c = finalWindow(false);
        java.util.Arrays.fill(a.samples, 300 * 24, 600 * 24, (short) 0);
        record(300, 600, 1200);
        alignment.prepare(original, synthesized(a), synthesized(b), 300000, 960, 48000);
        alignment.finish(original, 300000, 2390, synthesized(c));
        assertEquals(0, alignment.first().samples[600 * 24 - 1]);
        assertEquals(700, alignment.second().samples[999 * 24]);
    }

    private int attackAfterSeek(int gap, int quiet, int prefix, int vibration,
                                int period, boolean synthetic, boolean confirmed) {
        return attackAfterSeek(gap, quiet, prefix, vibration, period, synthetic, confirmed, null);
    }

    private int attackAfterSeek(int gap, int quiet, int prefix, int vibration,
                                int period, boolean synthetic, boolean confirmed, short[] signal) {
        Object decoder = new Object();
        int from = 480 - gap;
        ByteBuffer packet = null;
        for (int ms = from; ms < 1180; ms += 20) {
            ByteBuffer pcm = decodedBlock(ms < 480 || ms >= 1120 ? 0 : 520);
            for (int j = 0; j < 20; j++) {
                if (ms + j < 480 && ms + j >= from + quiet) {
                    for (int i = 0; i < 96; i++) pcm.putShort(2 * (96 * j + i), (short) 50);
                }
            }
            if (ms == from) packet = pcm;
            original.decoded(decoder, pcm, ms * 1000L, ms == from);
        }
        if (confirmed) original.finished(decoder);
        original.observe(packet, from * 1000L, 48000, 2);
        voice(620, 1090);
        for (int i = 0; i < prefix * 24; i++) {
            int at = (620 - prefix) * 24 + i;
            a.samples[at] = (short) Math.round(vibration * Math.cos(i * 2 * Math.PI / period));
            a.spoken[at] = true;
        }
        if (signal != null) {
            System.arraycopy(signal, 0, a.samples, (620 - prefix) * 24, signal.length);
        }
        SpeechPcm left = synthetic ? synthesized(a) : a;
        SpeechPcm right = synthetic ? synthesized(b) : b;
        alignment.prepare(original, left, right, from * 1000L, 960, 48000);
        alignment.finish(original, from * 1000L, 1180);
        int first = -1, last = -1;
        for (int i = 0; i < 1180 * 24; i++) {
            SpeechPcm pcm = i < 24000 ? alignment.first() : alignment.second();
            int value = pcm.samples[i % 24000];
            if (value == 13000) {
                assertEquals(-1, first);
                first = i;
            }
            if (value == -7500) {
                assertEquals(-1, last);
                last = i;
            }
        }
        assertTrue(first >= 480 * 24);
        if (signal != null) first -= 20 * 24;
        assertEquals(470 * 24, last + 1 - first);
        if (signal != null) {
            // A changed prefix must never touch the consonant or the vowel.
            for (int j = -12 * 24; j <= 20 * 24; j++) {
                assertEquals(signal[prefix * 24 + j], alignment.first().samples[first + j]);
            }
        }
        return first / 24;
    }

    @Test public void aCroppedPauseNeedsBothEnoughQuietAndAConfirmedSyntheticEnding() {
        for (int gap : new int[]{20, 40, 80, 140}) {
            for (int quiet : new int[]{gap / 2 - 1, gap / 2, gap}) {
                int onset = new SpeechAlignmentTest().attackAfterSeek(gap, quiet, 0, 0, 1, true, true);
                // Keep the twelve milliseconds before the vowel when the
                // preceding samples are too loud for early speech.
                assertEquals(quiet * 2 < gap ? 620 : quiet == gap ? 480 : 492, onset);
            }
        }
        assertEquals(620, new SpeechAlignmentTest().attackAfterSeek(20, 20, 0, 0, 1, false, true));
        assertEquals(620, new SpeechAlignmentTest().attackAfterSeek(20, 20, 0, 0, 1, true, false));
    }

    @Test public void aWeakOscillationIsNotAlwaysSynthesizerNoise() {
        for (int prefix : new int[]{24, 25, 48, 64, 65}) {
            int onset = new SpeechAlignmentTest().attackAfterSeek(180, 180, prefix, 90, 480, true, true);
            assertEquals(prefix > 64 ? 620 : prefix > 24 ? 492 + (2 * (prefix - 12) + 2) / 3 : 480 + prefix, onset);
        }
        // The same level can be part of speech. Preserve high frequency
        // consonants, faint low voices and original recorded attacks.
        for (int period : new int[]{12, 48, 96}) {
            assertEquals(534, new SpeechAlignmentTest().attackAfterSeek(180, 180, 54, 90, period, true, true));
        }
        assertEquals(534, new SpeechAlignmentTest().attackAfterSeek(180, 180, 54, 64, 480, true, true));
        assertEquals(534, new SpeechAlignmentTest().attackAfterSeek(180, 180, 54, 90, 480, false, true));
    }

    private static int softAttack(int low, int high, int step, int rise, int offset) {
        short[] signal = new short[74 * 24 + 1];
        for (int i = 0; i < 42 * 24; i++) {
            double wave = Math.cos(i * 2 * Math.PI / 480);
            signal[i] = (short) Math.round(wave * (wave < 0 ? low : high));
        }
        signal[1] = (short) (high - step);
        // An abrupt step belongs to the consonant, not the noise estimate.
        signal[42 * 24] = -1200;
        java.util.Arrays.fill(signal, 54 * 24, signal.length, (short) 600);
        signal[54 * 24 + offset] = (short) -rise;
        signal[74 * 24] = 13000;
        return new SpeechAlignmentTest().attackAfterSeek(180, 180, 54, 0, 1, true, true, signal);
    }

    @Test public void isolatedStepsAndOneSidedDriftKeepTheEntireAttack() {
        assertEquals(520, softAttack(65, 65, 12, 900, 0));
        assertEquals(534, softAttack(65, 65, 13, 900, 0));
        assertEquals(534, softAttack(65, 64, 0, 900, 0));
        assertEquals(534, softAttack(64, 65, 0, 900, 0));
    }

    @Test public void theVowelMustRiseAboveBothPolaritiesWithinTwentyMilliseconds() {
        for (int low : new int[]{65, 90}) {
            int high = 155 - low;
            assertEquals(520, softAttack(low, high, 0, 900, 479));
            assertEquals(534, softAttack(low, high, 0, 899, 479));
            assertEquals(534, softAttack(low, high, 0, 900, 480));
        }
    }

    @Test public void aShortPeakAtTheNoiseCeilingMustNotHideAConsonant() {
        for (int peak : new int[]{160, 161}) {
            short[] signal = new short[74 * 24 + 1];
            for (int i = 0; i < 42 * 24; i++) {
                int wave = (int) Math.round(90 * Math.cos(i * 2 * Math.PI / 480));
                signal[i] = (short) Math.max(wave, peak - 10 * Math.abs(i - 480));
            }
            java.util.Arrays.fill(signal, 54 * 24, signal.length, (short) 950);
            signal[74 * 24] = 13000;
            int actual = new SpeechAlignmentTest().attackAfterSeek(180, 180, 54, 0, 1, true, true, signal);
            // Raising the vowel above the peak ratio makes the absolute
            // ceiling the deciding factor.
            assertEquals(534, actual);
            java.util.Arrays.fill(signal, 54 * 24, 74 * 24, (short) 1700);
            actual = new SpeechAlignmentTest().attackAfterSeek(180, 180, 54, 0, 1, true, true, signal);
            assertEquals(peak == 160 ? 520 : 534, actual);
        }
    }

    @Test public void energyAtTheExactDifferenceLimitIsNotNoise() {
        // Seven identical cycles. The two small steps per cycle put
        // the first-difference energy exactly on the decision boundary.
        short[] signal = new short[74 * 24 + 1];
        long energy = 0, delta = 0;
        for (int i = 0; i < 42 * 24; i++) {
            int phase = i % 144;
            int value = (int) Math.round(65 * Math.cos((phase + .5) * 2 * Math.PI / 144));
            if (phase == 1) value -= 8;
            if (phase == 14) value += 4;
            signal[i] = (short) value;
            int step = i == 0 ? 0 : value - signal[i - 1];
            energy += value * value;
            delta += step * step;
        }
        assertEquals(energy, 400 * delta);
        java.util.Arrays.fill(signal, 54 * 24, signal.length, (short) 950);
        signal[74 * 24] = 13000;
        assertEquals(534, attackAfterSeek(180, 180, 54, 0, 1, true, true, signal));
    }

    @Test public void stereoBackgroundDoesNotAuthorizeEarlySpeechOrHideWeakEdges() {
        for (int bed : new int[]{60, 440}) {
            for (int span : new int[]{7, 8, 150}) {
                ByteBuffer data = ByteBuffer.allocate(4 * 48000).order(ByteOrder.LITTLE_ENDIAN);
                for (int frame = 0; frame < 48000; frame++) {
                    int ms = frame / 48;
                    int signal = ms >= 240 && ms < 240 + span ? 930 : 0;
                    data.putShort((short) (signal + bed)).putShort((short) (signal - bed));
                }
                OriginalAudio audio = new OriginalAudio();
                audio.observe(data.flip(), 0, 48000, 2);
                assertEquals(240, audio.earliest(0, 240));
                SpeechAlignment clock = new SpeechAlignment();
                voice(320, 620);
                a.spoken[319 * 24] = a.spoken[621 * 24] = true;
                a.samples[319 * 24] = -1;
                a.samples[621 * 24] = 1;
                short[] expected = a.samples.clone();
                clock.prepare(audio, a, b, 230000, 960, 48000);
                if (span < 8) {
                    assertArrayEquals(expected, clock.first().samples);
                } else {
                    int start = 241 * 24;
                    assertEquals(0, clock.first().samples[start - 1]);
                    assertArrayEquals(java.util.Arrays.copyOfRange(expected, 319 * 24, 622 * 24),
                            java.util.Arrays.copyOfRange(clock.first().samples, start, start + 303 * 24));
                    assertEquals(0, clock.first().samples[621 * 24]);
                }
                assertArrayEquals(expected, a.samples);
            }
        }
    }

    private static void checkFinalRise(boolean synthesized, int duration, int lead, int expected) {
        OriginalAudio audio = new OriginalAudio();
        SpeechAlignment clock = new SpeechAlignment();
        SpeechPcm speech = new SpeechPcm(0, synthesized);
        ByteBuffer packet = ByteBuffer.allocate(800 * 48 * 4).order(ByteOrder.LITTLE_ENDIAN);
        for (int frame = 0; frame < 800 * 48; frame++) {
            int ms = frame / 48;
            int x = frame % 2 == 0 ? 40 : -40;
            int y = -x;
            if (ms >= 180 && ms < 180 + duration) {
                x = frame % 12 == 0 ? 105 : x;
                y = x;
            }
            if (ms >= 280 && ms < 600) x = y = 710;
            packet.putShort((short) x).putShort((short) y);
        }
        packet.flip();
        ByteBuffer firstBlock = null;
        for (int ms = 0; ms < 800; ms += 20) {
            ByteBuffer part = packet.duplicate().position(ms * 192).limit((ms + 20) * 192)
                    .slice().order(ByteOrder.LITTLE_ENDIAN);
            if (ms == 0) firstBlock = part;
            audio.decoded(speech, part, ms * 1000L, ms == 0);
        }
        audio.finished(speech);
        audio.observe(firstBlock, 0, 48000, 2);
        assertEquals(800, audio.confirmedEnd());
        java.util.Arrays.fill(speech.spoken, (280 - lead) * 24, 650 * 24, true);
        java.util.Arrays.fill(speech.samples, (280 - lead) * 24, 280 * 24, (short) 20);
        java.util.Arrays.fill(speech.samples, 280 * 24, 650 * 24, (short) 630);
        clock.prepare(audio, speech, null, 0, 960, 48000);
        clock.finish(audio, 0, 800);
        short[] out = clock.first().samples;
        int first = 0, last = out.length;
        while (first < out.length && out[first] == 0) first++;
        while (last > 0 && out[last - 1] == 0) last--;
        assertEquals(expected * 24, first);
        if (expected == 181) {
            assertArrayEquals(java.util.Arrays.copyOfRange(speech.samples, (280 - lead) * 24, 650 * 24),
                    java.util.Arrays.copyOfRange(out, first, last));
        } else {
            assertEquals(596 * 24, last);
            assertArrayEquals(java.util.Arrays.copyOfRange(speech.samples, (280 - lead) * 24, 280 * 24),
                    java.util.Arrays.copyOfRange(out, first, 280 * 24));
        }
    }

    @Test public void detachedStereoEffectCannotStartTheLastWord() {
        for (boolean synthesized : new boolean[]{false, true}) {
            for (int duration : new int[]{8, 88}) {
                checkFinalRise(synthesized, duration, 0, 280);
                checkFinalRise(synthesized, duration, 24, 256);
            }
        }
    }

    @Test public void connectedQuietAttackKeepsTheCompleteWordAtNaturalSpeed() {
        for (int duration : new int[]{89, 100}) {
            checkFinalRise(false, duration, 0, 181);
            checkFinalRise(false, duration, 24, 181);
        }
    }

    private int firstAndLast(int gap, int from, int quiet, boolean confirmed) {
        return firstAndLast(gap, from, quiet, confirmed, 400);
    }

    private int firstAndLast(int gap, int from, int quiet, boolean confirmed, int length) {
        Object decoder = new Object();
        ByteBuffer first = null;
        int attack = from + gap;
        for (int ms = from; ms < from + 920; ms += 20) {
            ByteBuffer pcm = decodedBlock(0);
            for (int j = 0; j < 20; j++) {
                int t = ms + j;
                short level = (short) (t < from + quiet ? 0 : t < attack ? 60 : t < attack + 500 ? 520 : 0);
                for (int at = j * 192; at < (j + 1) * 192; at += 2) pcm.putShort(at, level);
            }
            original.decoded(decoder, pcm, ms * 1000L, ms == from);
            if (first == null) first = pcm;
        }
        if (confirmed) original.finished(decoder);
        original.observe(first, from * 1000L, 48000, 2);
        voice(attack + 60, attack + 60 + length);
        block(from);
        alignment.finish(original, from * 1000L, from + 920);
        short[] pcm = alignment.first().samples;
        int pos = 0;
        while (pos < pcm.length && pcm[pos] == 0) pos++;
        assertEquals(13000, pcm[pos]);
        assertEquals(-7500, pcm[pos + length * 24 - 1]);
        assertEquals(0, pcm[pos + length * 24]);
        for (int j = 1; j < length * 24 - 1; j++) assertEquals(700, pcm[pos + j]);
        return pos / 24 - attack;
    }

    @Test public void oneLineAtMediaStartCanUseTheObservedOpeningGap() {
        for (int gap : new int[]{90, 120, 159, 160}) {
            assertEquals(gap < 160 ? 1 : 0, new SpeechAlignmentTest().firstAndLast(gap, 0, gap, true));
        }
        assertEquals(60, new SpeechAlignmentTest().firstAndLast(89, 0, 89, true));
        assertEquals(60, new SpeechAlignmentTest().firstAndLast(120, 200, 120, true));
        assertEquals(60, new SpeechAlignmentTest().firstAndLast(120, 0, 120, false));
        assertEquals(60, new SpeechAlignmentTest().firstAndLast(120, 0, 59, true));
        assertEquals(1, new SpeechAlignmentTest().firstAndLast(120, 0, 60, true));
    }

    @Test public void recordedOpeningUsesTheQuietTailAtNaturalSpeed() {
        assertEquals(1, firstAndLast(120, 0, 120, true, 510));
    }

    @Test public void matchingReleasesKeepTheEntireOpeningAtNormalSpeed() {
        Object decoder = new Object();
        ByteBuffer[] packets = new ByteBuffer[50];
        for (int i = 0; i < packets.length; i++) {
            int ms = 20 * i;
            ByteBuffer pcm = decodedBlock(ms < 120 || ms >= 480 ? 0 : ms < 460 ? 520 : 130);
            original.decoded(decoder, pcm, ms * 1000L, i == 0);
            packets[i] = pcm;
        }
        original.finished(decoder);
        voice(180, 540);
        java.util.Arrays.fill(a.samples, 520 * 24, 540 * 24, (short) 130);
        short[] expected = java.util.Arrays.copyOfRange(a.samples, 180 * 24, 540 * 24);
        for (int i = 0; i <= 7; i++) {
            original.observe(packets[i], i * 20000L, 48000, 2);
            block(20 * i);
        }
        short[] out = alignment.first().samples;
        assertEquals(0, out[120 * 24 - 1]);
        assertEquals(0, out[480 * 24]);
        assertArrayEquals(expected, java.util.Arrays.copyOfRange(out, 120 * 24, 480 * 24));
    }

    private static ByteBuffer stereo(int frames, int gain) {
        ByteBuffer data = ByteBuffer.allocate(4 * frames).order(ByteOrder.LITTLE_ENDIAN);
        for (int i = 0; i < frames; i++) data.putShort((short) gain).putShort((short) (gain * 2));
        return data.flip();
    }

    @Test public void fractionalPreviewRequiresTheActualBufferAndContiguousFrames() {
        Object owner = new Object();
        ByteBuffer prefix = stereo(35, 7), suffix = stereo(61, 19);
        original.decoded(owner, prefix, 0, true);
        original.decoded(owner, suffix, 729, false);
        float[] power = new float[2];
        assertFalse(original.envelope(0, power, 2));
        original.observe(stereo(35, 7), 0, 48000, 2);
        assertFalse(original.envelope(0, power, 2));
        original.observe(prefix, 0, 48000, 2);
        assertTrue(original.envelope(0, power, 2));
        assertEquals((35 * 98 + 13 * 722) / 48f, power[0], 0);
        assertEquals(722, power[1], 0);
        assertFalse(original.envelope(1, power, 1));
        assertFalse(original.envelope(0, power, 3));
        assertEquals(0, original.confirmedEnd());
        original.decoded(owner, prefix, 3000, false);
        assertFalse(original.envelope(0, power, 2));
        original.decoded(owner, suffix, 3729, true);
        original.observe(prefix, 3000, 48000, 2);
        assertFalse(original.envelope(3, power, 2));
    }

    @Test public void stagedPowerDoesNotTransferQuietOrStalePackets() {
        Object decoder = new Object();
        OriginalAudio staged = new OriginalAudio();
        ByteBuffer head = stereo(48, 120), tail = stereo(48, 490);
        staged.decoded(decoder, head, 0, true);
        staged.decoded(decoder, tail, 1000, false);
        original.takeOpening(staged);
        float[] power = new float[2];
        staged.observe(head, 0, 48000, 2);
        assertFalse(staged.envelope(0, power, 2));
        original.observe(head, 0, 48000, 2);
        assertTrue(original.envelope(0, power, 2));
        assertEquals(480200f, power[1], 0);
        assertEquals(1L, original.quietUntil(1, 2));
        original.decoded(new Object(), head, 2000, false);
        assertFalse(original.envelope(0, power, 2));
    }

    @Test public void uniquePowerMatchPreservesQuietEdgesAcrossSecondBoundary() {
        verifyCopy(true);
    }

    @Test public void flatNoiseCannotIdentifyAnIsolatedWord() {
        verifyCopy(false);
    }

    private void verifyCopy(boolean modulate) {
        Object decoder = new Object();
        int delayed = 208, origin = 147, length = 745;
        int first = delayed * 24;
        java.util.Random random = new java.util.Random(10);
        for (int k = 0; k < length * 24; k++) {
            int magnitude = k < 72 || k >= length * 24 - 72 ? 7 : random.nextInt(8000) + 1;
            if (modulate && k / 240 % 2 == 0) magnitude = Math.max(1, magnitude / 4);
            a.spoken[first + k] = true;
            a.samples[first + k] = (short) (k % 2 == 0 ? magnitude : -magnitude);
        }
        ByteBuffer head = null;
        for (int pos = 0; pos < 48000; pos += 454) {
            ByteBuffer chunk = stereo(Math.min(454, 48000 - pos), 0);
            if (pos == 0) head = chunk;
            for (int j = 0; j < chunk.capacity() / 4; j++) {
                int index = (pos + j) / 2 + (delayed - origin) * 24;
                int value = index < 24000 ? a.samples[index] / 2 : 0;
                chunk.putShort(4 * j, (short) (value + 31));
                chunk.putShort(4 * j + 2, (short) (value - 31));
            }
            original.decoded(decoder, chunk, pos * 1000L / 48, pos == 0);
        }
        original.observe(head, 0, 48000, 2);
        short[] expected = new short[24000];
        System.arraycopy(a.samples, first, expected, modulate ? origin * 24 : first, length * 24);
        alignment.prepare(original, a, b, 0, 454, 48000);
        assertArrayEquals(expected, alignment.first().samples);
        assertSame(b, alignment.second());
    }
}
