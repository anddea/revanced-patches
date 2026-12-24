package app.morphe.extension.youtube.patches.voiceovertranslation;

import static app.morphe.extension.youtube.patches.voiceovertranslation.GoogleAudioMethods.*;
import static org.junit.Assert.*;
import org.junit.*;

public class GoogleAudioMethodsTest {
    @Before public void before() {
        original = new OriginalAudio();
        original.observe(java.nio.ByteBuffer.allocate(48000), 0, 8000, 1);
        isTestSpeaking = wasExplicitSeek = VideoInformation.ended = false;
        currentSpeechStartMs = Long.MAX_VALUE;
        voice = "voice";
        GoogleAudioMethods.TtsCache.duration = -1;
        GoogleAudioMethods.VoiceOverTranslationGoogleSettings.googleVotMaxSpeechRate = 1.5f;
        segments = java.util.List.of(new GoogleAudioMethods.TranscriptSegment(1000, 5000));
        lastSpokenIndex = stopped = checks = 0;
        ttsEngine = new TtsEngine();
        VideoInformation.time = 3000;
        VideoInformation.playing = true;
        VideoInformation.speed = 1.25f;
        GoogleAudioMethods.Utils.callback = null;
        checkedTime = -1;
        cancelSegmentCheck();
    }

    private static void gap(long previousEnd) {
        segments = java.util.List.of(new GoogleAudioMethods.TranscriptSegment(0, previousEnd),
                new GoogleAudioMethods.TranscriptSegment(3000, 5000));
    }

    @Test public void captionsDoNotProveSilence() {
        gap(2000);
        GoogleAudioMethods.TtsCache.duration = 3300;
        original = new OriginalAudio();
        assertEquals(3000, speechStartMs(1, 2400));
    }

    @Test public void useOnlyTheTimeNeededForNaturalSpeech() {
        gap(2000);
        for (long duration : new long[] {-1, 0, 1000, 1999, 2000}) {
            GoogleAudioMethods.TtsCache.duration = duration;
            assertEquals(3000, speechStartMs(1, 2900));
        }
        GoogleAudioMethods.TtsCache.duration = 2001;
        assertEquals(2999, speechStartMs(1, 2800));
        GoogleAudioMethods.TtsCache.duration = 3300;
        assertEquals(2000, speechStartMs(1, 2500));
        assertEquals(3000, segments.get(1).startMs);
        assertEquals(5000, segments.get(1).endMs);
        GoogleAudioMethods.VoiceOverTranslationGoogleSettings.googleVotMaxSpeechRate = 2;
        assertEquals(2000, speechStartMs(1, 2800));
    }

    @Test public void neverCrossSpeechEvenWithLongGaps() {
        GoogleAudioMethods.TtsCache.duration = 12000;
        gap(200);
        assertEquals(200, speechStartMs(1, 2200));
        gap(2941);
        assertEquals(2941, speechStartMs(1, 2900));
        for (long previousEnd : new long[] {-1, 3000, 3100}) {
            gap(previousEnd);
            assertEquals(3000, speechStartMs(1, 2850));
        }
        lastSpokenIndex = -1;
        assertEquals(0, speechStartMs(0, -1));
        gap(0);
        assertEquals(0, speechStartMs(1, 2400));
        for (long end : new long[] {3000, 2999}) {
            segments = java.util.List.of(new GoogleAudioMethods.TranscriptSegment(0, 2000),
                    new GoogleAudioMethods.TranscriptSegment(3000, end));
            assertEquals(3000, speechStartMs(1, 2850));
        }
    }

    @Test public void noEarlyStartWithBusyEngineTestSeekOrWrongVoice() {
        gap(2000);
        GoogleAudioMethods.TtsCache.duration = 3600;
        ttsEngine.speaking = true;
        assertEquals(3000, speechStartMs(1, 2700));
        ttsEngine.speaking = false;
        wasExplicitSeek = true;
        assertEquals(3000, speechStartMs(1, 2700));
        wasExplicitSeek = false;
        isTestSpeaking = true;
        assertEquals(3000, speechStartMs(1, 2700));
        isTestSpeaking = false;
        for (String unavailable : new String[] {null, "system", "other"}) {
            voice = unavailable;
            assertEquals(3000, speechStartMs(1, 2700));
        }
    }

    @Test public void noLeadAtOrAfterTheCaptionOrWithInvalidSettings() {
        gap(2000);
        GoogleAudioMethods.TtsCache.duration = 3600;
        assertEquals(3000, speechStartMs(1, 3000));
        assertEquals(3000, speechStartMs(1, 3200));
        for (float limit : new float[] {0, 0.9f, Float.NaN, Float.POSITIVE_INFINITY}) {
            GoogleAudioMethods.VoiceOverTranslationGoogleSettings.googleVotMaxSpeechRate = limit;
            assertEquals(3000, speechStartMs(1, 2750));
        }
        GoogleAudioMethods.VoiceOverTranslationGoogleSettings.googleVotMaxSpeechRate = 1f;
        assertEquals(2000, speechStartMs(1, 2750));
    }

    @Test public void earlySpeechSurvivesPauseButNeverMovesAgainOrExtendsItsDeadline() {
        gap(2000);
        GoogleAudioMethods.TtsCache.duration = 3300;
        currentSpeechStartMs = Math.max(2800, speechStartMs(1, 2800));
        lastSpokenIndex = 1;
        assertEquals(3000, speechStartMs(1, 2800));
        assertFalse(isCurrentSpeechWindow(2799));
        assertTrue(isCurrentSpeechWindow(2800));
        VideoInformation.playing = false;
        resumeCurrentSpeech(2850);
        assertEquals(0, stopped + ttsEngine.resumes);
        VideoInformation.playing = true;
        GoogleAudioMethods.TtsCache.duration = -1;
        resumeCurrentSpeech(2890);
        assertEquals(1, ttsEngine.resumes);
        resumeCurrentSpeech(5000);
        assertEquals(1, stopped);
    }

    @Test public void nextCaptionHasNoExtraDelayAtNormalAndFractionalSpeed() {
        VideoInformation.speed = 1;
        scheduleSegmentCheck(900, 1000);
        assertEquals(100, GoogleAudioMethods.Utils.delay);
        VideoInformation.time = 1000;
        GoogleAudioMethods.Utils.callback.run();
        assertEquals(1000, checkedTime);
        VideoInformation.speed = 1.5f;
        scheduleSegmentCheck(1000, 1100);
        assertEquals(67, GoogleAudioMethods.Utils.delay);
        scheduleSegmentCheck(1200, 1201);
        assertEquals(1, GoogleAudioMethods.Utils.delay);
    }

    @Test public void timerIsNotEvidenceOfPlaybackProgress() {
        scheduleSegmentCheck(900, 1000);
        Runnable pending = GoogleAudioMethods.Utils.callback;
        scheduleSegmentCheck(950, 1000);
        assertSame(pending, GoogleAudioMethods.Utils.callback);
        VideoInformation.time = 999;
        pending.run();
        assertEquals(-1, checkedTime);
        assertEquals(-1, scheduledCheckForSegmentStartMs);
        scheduleSegmentCheck(990, 1000);
        VideoInformation.time = 1001;
        VideoInformation.playing = false;
        GoogleAudioMethods.Utils.callback.run();
        assertEquals(-1, checkedTime);
    }

    @Test public void oldWakeupCannotConsumeNewCheckAtTheSamePosition() {
        scheduleSegmentCheck(900, 1000);
        Runnable old = GoogleAudioMethods.Utils.callback;
        cancelSegmentCheck();
        assertEquals(-1, scheduledCheckForSegmentStartMs);
        scheduleSegmentCheck(920, 1000);
        old.run();
        assertEquals(-1, checkedTime);
        assertEquals(1000, scheduledCheckForSegmentStartMs);
        GoogleAudioMethods.Utils.callback.run();
        assertEquals(3000, checkedTime);
    }

    @Test public void invalidSpeedAndExpiredDeadlinesDoNotPost() {
        scheduleSegmentCheck(100, 100);
        scheduleSegmentCheck(101, 100);
        for (float speed : new float[] {0, -1, Float.NaN, Float.POSITIVE_INFINITY}) {
            VideoInformation.speed = speed;
            scheduleSegmentCheck(200, 300);
        }
        assertNull(GoogleAudioMethods.Utils.callback);
    }

    @Test public void pausedSpeechResumesOnlyInItsOwnWindow() {
        VideoInformation.playing = false;
        resumeCurrentSpeech(3000);
        assertEquals(0, ttsEngine.resumes);
        VideoInformation.playing = true;
        resumeCurrentSpeech(3000);
        assertEquals(1, ttsEngine.resumes);
        resumeCurrentSpeech(5000);
        assertEquals(1, ttsEngine.resumes);
        assertEquals(1, stopped);
        assertEquals(-1, lastSpokenIndex);
    }

    @Test public void longFirstClipCannotPushTheNextLineFourSecondsLate() {
        var first = new GoogleAudioMethods.TranscriptSegment(0, 2000);
        var second = new GoogleAudioMethods.TranscriptSegment(2000, 4000);
        segments = java.util.List.of(first, second);
        first.playbackEndMs = second.playbackStartMs = 6000;
        second.playbackEndMs = 7000;
        VideoInformation.time = 0;
        finishSynthesis(1, 0, new byte[36000], 1f, 0);
        assertEquals(1.5f, currentTtsBaseRate, 0);
        resumeCurrentSpeech(2000);
        assertEquals(1, stopped);
        lastSpokenIndex = 1;
        assertTrue(isCurrentSpeechWindow(2000));
        assertFalse(isCurrentSpeechWindow(4000));
        assertFalse(isCurrentSpeechWindow(6000));
    }

    @Test public void backwardSeekRetiresSpeechEvenWhenItIsNotALargeJump() {
        resumeCurrentSpeech(999);
        assertEquals(1, stopped);
        assertEquals(0, ttsEngine.resumes);
    }

    @Test public void stopAtVideoEndEvenIfSegmentExtendsPastVideo() {
        VideoInformation.ended = true;
        resumeCurrentSpeech(2000);
        assertEquals(1, stopped);
        assertEquals(0, ttsEngine.resumes);
    }

    @Test public void timingChecksLeavePreviewAlone() {
        isTestSpeaking = true;
        resumeCurrentSpeech(6000);
        assertEquals(0, stopped);
        assertEquals(0, ttsEngine.resumes);
    }

    @Test public void speechWindowsAreHalfOpenAndRequireAValidIndex() {
        assertTrue(isCurrentSpeechWindow(1000));
        assertFalse(isCurrentSpeechWindow(5000));
        resumeCurrentSpeech(-1);
        assertEquals(0, stopped);
        resumeCurrentSpeech(0);
        assertEquals(1, stopped);
        assertFalse(isCurrentSpeechWindow(3000));
        resumeCurrentSpeech(3000);
        assertEquals(1, stopped);
        lastSpokenIndex = segments.size();
        assertFalse(isCurrentSpeechWindow(3000));
    }

    @Test public void unavailableTimeUsesTheRateLimit() {
        assertEquals(1.5f, calculateSpeechRate(0, 0), 0);
        assertEquals(1f, calculateSpeechRate(1, 1), 0);
        assertEquals(1.5f, calculateSpeechRate(1, -1), 0);
    }

    @Test public void mismatchedIndexAndExhaustedAudioCannotExtendTheSpeechClock() {
        ttsEndVideoTimeMs = 1234;
        finishSynthesis(1, 1, new byte[6000], 1f, 0);
        assertEquals(0, ttsEngine.plays);
        assertEquals(0, ttsEndVideoTimeMs);
        finishSynthesis(1, 0, new byte[6000], 1f, 1001);
        assertEquals(VideoInformation.time, ttsEndVideoTimeMs);
    }

    @Test public void edgeResultFitsRemainingWindowAtCurrentSpeed() {
        finishSynthesis(1, 0, new byte[21000], 1f, 500);
        assertEquals(1, ttsEngine.plays);
        assertEquals(1.5f * 1.25f, ttsEngine.rate, 0);
        assertEquals(5000, ttsEndVideoTimeMs);
    }

    @Test public void neverExceedTheConfiguredRateOrResumeAnOverlongSegment() {
        VideoInformation.time = 4500;
        finishSynthesis(1, 0, new byte[24000], 1f, 0);
        assertEquals(1, ttsEngine.plays);
        assertEquals(1.5f * 1.25f, ttsEngine.rate, 0);
        resumeCurrentSpeech(5000);
        assertEquals(1, stopped);
        assertEquals(0, ttsEngine.resumes);
    }

    @Test public void shortClipsKeepTheirNaturalRateEvenWithTimeToSpare() {
        finishSynthesis(1, 0, new byte[6000], 1f, 0);
        assertEquals(1.25f, ttsEngine.rate, 0);
        assertEquals(4000, ttsEndVideoTimeMs);
    }

    @Test public void failureAndExpiredSpeechFreeTheEngine() {
        for (int i = 0; i < 5; i++) {
            before();
            if (i == 2) VideoInformation.time = 5000;
            if (i == 3) VideoInformation.ended = true;
            if (i == 4) lastSpokenIndex = -1;
            finishSynthesis(1, 0, i == 0 ? null : new byte[i == 1 ? 0 : 6000], 1f, 0);
            assertEquals(0, ttsEngine.plays);
            assertEquals(1, ttsEngine.clears);
            assertEquals(1, checks);
        }
    }

    @Test public void delayedSpeechCannotReleaseOrPlayOverANewerSegment() {
        resumeCurrentSpeech(5200);
        finishSynthesis(1, 0, new byte[6000], 1f, 0);
        assertEquals(0, ttsEngine.plays + ttsEngine.clears + checks);
    }

    @Test public void everySeekInvalidatesExactlyOneGenerationOfCallbacks() {
        segmentCheckGeneration = 31;
        scheduleSegmentCheck(10, 20);
        assertEquals(32, segmentCheckGeneration);
        Runnable first = GoogleAudioMethods.Utils.callback;
        assertNotNull(first);
        long before = segmentCheckGeneration;
        cancelSegmentCheck();
        assertEquals(before + 1, segmentCheckGeneration);
        VideoInformation.time = 100;
        first.run();
        assertEquals(-1, checkedTime);
    }
}
