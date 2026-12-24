package app.morphe.extension.youtube.patches.voiceovertranslation;

import static org.junit.Assert.*;
import static app.morphe.extension.youtube.patches.voiceovertranslation.YandexAudioMethods.*;
import app.morphe.extension.youtube.patches.voiceovertranslation.YandexAudioBoundaries.VoiceOverTranslationYandexSettings;
import org.junit.*;

public class YandexAudioMethodsTest {
    MediaPlayer audio;
    @Before public void before() {
        VoiceOverTranslationYandexSettings.votEnabled.value = true;
        mediaPlayer.set(audio = new MediaPlayer());
        translationRequestGeneration.set(1);
        currentTranslatedVideoId.set("a");
        pendingVideoId = "a";
        pendingSeekStartPlayer = null;
        directSource = null;
        mainHandler = new Handler();
        isPaused = shortsPlaybackPaused = RootView.shorts = false;
        lastAppliedPlaybackSpeed = 1;
        resetAudioSync(-1);
        SystemClock.now = 0;
        VideoInformation.id = "a";
        VideoInformation.time = 0;
        VideoInformation.length = 100000;
        VideoInformation.speed = VideoInformation.cachedSpeed = 1;
        VideoInformation.playing = true;
        deleted = 0;
    }
    @Test public void stoppedVideoCannotKeepTranslationAliveThroughTimeTicks() {
        VideoInformation.playing = false;
        setVideoTime(100000);
        mainHandler.drain();
        assertFalse(audio.playing);
        assertEquals(0, audio.rateChanges);
        assertEquals(0, audio.seeks);
        assertTrue(isPaused);
    }
    @Test public void endPositionCannotResumeBeforeBackendReportsEnded() {
        VideoInformation.time = 100000;
        audio.playing = false;
        isPaused = true;
        resumeAudio(-1);
        assertFalse(audio.playing);
        assertEquals(0, audio.starts);
    }
    @Test public void unchangedRateCannotRestartAudioThatFinishesBetweenChecks() {
        audio.finishBeforeRateChange = true;
        setVideoTime(1000);
        mainHandler.drain();
        assertEquals(0, audio.rateChanges);
        assertEquals(0, audio.starts);
    }
    @Test public void queuedTickCannotSeekAReplacementPlayer() {
        setVideoTime(80000);
        MediaPlayer replacement = new MediaPlayer();
        mediaPlayer.set(replacement);
        mainHandler.drain();
        assertEquals(0, replacement.seeks);
        assertEquals(0, replacement.rateChanges);
    }
    @Test public void completedShorterAudioCannotRestartAtOrBeyondItsEnd() {
        audio.duration = 90000;
        audio.playing = false;
        isPaused = true;
        resumeAudio(90000);
        resumeAudio(90001);
        assertFalse(audio.playing);
        assertEquals(0, audio.starts);
    }
    @Test public void realSpeedChangesAndBackwardSeeksStillWork() {
        VideoInformation.speed = 1.5f;
        setVideoTime(5000);
        mainHandler.drain();
        assertEquals(1.5f, audio.speed, 0);
        assertEquals(1, audio.rateChanges);
        lastVideoTimeMs = 10000;
        setVideoTime(1000);
        mainHandler.drain();
        assertEquals(1000, audio.position);
        assertEquals(1, audio.seeks);
    }
    @Test public void completionStopsAnImplicitRestartAndReplayStillWorks() {
        audio.position = 0;
        audio.playing = true; // A speed update won the race with the completion callback.
        onAudioCompleted(audio);
        assertFalse(audio.playing);
        assertTrue(isPaused);
        assertEquals(1, deleted);
        VideoInformation.time = 100000;
        resumeAudio(-1);
        assertFalse(audio.playing);
        VideoInformation.time = 0;
        resumeAudio(-1);
        assertTrue(audio.playing);
        assertEquals(0, audio.position);
        assertFalse(isPaused);
    }
    @Test public void directAndDownloadedAudioBothRegisterCompletionProtection() {
        for (boolean file : new boolean[] {false, true}) {
            before();
            if (file) fileCompletionSetup(audio); else directCompletionSetup(audio);
            assertNotNull(audio.completed);
            audio.completed.accept(audio);
            assertFalse(audio.playing);
            assertTrue(isPaused);
            assertEquals(1, deleted);
        }
    }
    @Test public void naturalCompletionCanBeFollowedByABackwardSeek() {
        audio.playing = false;
        audio.complete = true;
        audio.position = 100000;
        onAudioCompleted(audio);
        resumeAudio(99999);
        assertTrue(audio.playing);
        assertEquals(99999, audio.position);
    }
    @Test public void obsoleteCompletionCannotPauseOrCleanUpNewAudio() {
        onAudioCompleted(new MediaPlayer());
        assertTrue(audio.playing);
        assertFalse(isPaused);
        assertEquals(0, deleted);
    }
    @Test public void delayedResumeCannotSeekAReplacementPlayer() {
        isPaused = true;
        audio.playing = false;
        setVideoTime(80000);
        MediaPlayer replacement = new MediaPlayer();
        mediaPlayer.set(replacement);
        mainHandler.delayed.keySet().forEach(Runnable::run);
        assertEquals(0, replacement.seeks);
        assertEquals(0, replacement.starts);
    }
    @Test public void fallbackResumeIncludesQueueTimeExactlyOnceBeforeAColdSeek() {
        for (float speed : new float[]{0.5f, 1f, 1.5f, 2f, 0f}) {
            before();
            VideoInformation.cachedSpeed = speed;
            float rate = speed > 0 ? speed : 1;
            pauseAudio();
            audio.delaySeek = true;
            directSource = new YandexAudioBoundaries.VotCbrAudio();
            setVideoTime(10000);
            SystemClock.now = 86;
            mainHandler.delayed.keySet().iterator().next().run();
            assertEquals(10000 + Math.round(86 * rate), audio.pendingSeekPosition);
            directSource.loads++;
            SystemClock.now += 510;
            audio.finishSeek();
            assertEquals(10000 + Math.round(596 * rate), audio.position);
            assertEquals(1, audio.starts);
        }
    }

    @Test public void zeroIsARealStartButUnknownPositionUsesTheLatestPlayerTime() {
        for (int sample : new int[]{-1, 0}) {
            before();
            pauseAudio();
            SystemClock.now = 70000;
            VideoInformation.time = 32000;
            setVideoTime(sample);
            SystemClock.now += 92;
            mainHandler.delayed.keySet().iterator().next().run();
            assertEquals(sample < 0 ? 32000 : 92, audio.position);
            assertEquals(1, audio.starts);
        }
    }

    @Test public void staleFallbackAfterAnUnresponsiveUiDoesNotStartSpeech() {
        pauseAudio();
        setVideoTime(1234);
        SystemClock.now = 1500;
        mainHandler.delayed.keySet().iterator().next().run();
        assertEquals(0, audio.seeks);
        assertEquals(0, audio.starts);
    }

    @Test public void fallbackCannotAdvanceThroughPauseOrPastTheEnd() {
        pauseAudio();
        setVideoTime(10000);
        SystemClock.now = 80;
        VideoInformation.playing = false;
        mainHandler.delayed.keySet().iterator().next().run();
        assertEquals(0, audio.seeks);
        before();
        pauseAudio();
        audio.duration = 10080;
        setVideoTime(10000);
        SystemClock.now = 80;
        mainHandler.delayed.keySet().iterator().next().run();
        assertEquals(0, audio.seeks);
    }

    @Test public void pausedTickResumesOnlyItsOwnAudio() {
        isPaused = true;
        audio.playing = false;
        setVideoTime(1234);
        assertTrue(mainHandler.delayed.containsValue(80L));
        assertEquals(Long.valueOf(1500), mainHandler.delayed.get(pauseCheckRunnable));
        mainHandler.delayed.keySet().forEach(Runnable::run);
        assertTrue(audio.playing);
        assertEquals(1234, audio.position);
    }
    @Test public void negativePositionDoesNotRestartAndUnknownVideoLengthCanPlay() {
        isPaused = true;
        audio.playing = false;
        VideoInformation.time = -1;
        resumeAudio(-1);
        assertFalse(audio.playing);
        VideoInformation.length = 0;
        VideoInformation.time = 0;
        resumeAudio(-1);
        assertTrue(audio.playing);
    }
    @Test public void inactiveAndMissingAudioDoNotScheduleWork() {
        VoiceOverTranslationYandexSettings.votEnabled.value = false;
        setVideoTime(0);
        assertTrue(mainHandler.queue.isEmpty());
        assertTrue(mainHandler.delayed.isEmpty());
        VoiceOverTranslationYandexSettings.votEnabled.value = true;
        mediaPlayer.set(null);
        setVideoTime(0);
        assertTrue(mainHandler.queue.isEmpty());
        assertTrue(mainHandler.delayed.isEmpty());
        pauseAudio();
        resumeAudio(0);
        applyPlaybackSpeedToPlayer(null);
    }
    @Test public void completedAudioDoesNotReceiveQueuedSpeedUpdates() {
        audio.finishAfterRead = true;
        VideoInformation.speed = 2;
        setVideoTime(99999);
        mainHandler.drain();
        assertEquals(0, audio.rateChanges);
        audio.finishAfterRead = false;
        audio.playing = false;
        setVideoTime(99999);
        assertTrue(mainHandler.queue.isEmpty());
    }
    @Test public void regularTicksDoNotQueueResumeAndResetPauseDeadline() {
        setVideoTime(100);
        assertEquals(1, mainHandler.delayed.size());
        assertEquals(1, mainHandler.removed);
        mainHandler.drain();
        assertEquals(100, lastVideoTimeMs);
        assertEquals(0, audio.seeks);
    }
    @Test public void resumeRequiresPausedAudioAndAnActuallyPlayingVideo() {
        resumeAudio(100);
        assertEquals(0, audio.seeks);
        isPaused = true;
        audio.playing = false;
        VideoInformation.playing = false;
        resumeAudio(100);
        assertFalse(audio.playing);
        VideoInformation.playing = true;
        VideoInformation.speed = 2;
        VideoInformation.time = 600;
        resumeAudio(0);
        assertEquals(0, audio.position);
        assertEquals(2, audio.speed, 0);
        assertFalse(isPaused);
    }
    @Test public void videoEndGateAlsoProtectsLongerTranslationAudio() {
        audio.duration = 200000;
        VideoInformation.time = 100000;
        assertFalse(shouldPlayTranslationAudio());
        isPaused = true;
        audio.playing = false;
        resumeAudio(-1);
        assertFalse(audio.playing);
        VideoInformation.time = 99999;
        assertTrue(shouldPlayTranslationAudio());
    }
    @Test public void shortsUseTheirOwnPauseSignal() {
        RootView.shorts = true;
        VideoInformation.playing = false;
        assertTrue(shouldPlayTranslationAudio());
        shortsPlaybackPaused = true;
        assertFalse(shouldPlayTranslationAudio());
    }
    @Test public void redundantPauseAndReleasedAudioAreHarmless() {
        audio.playing = false;
        pauseAudio();
        assertEquals(0, audio.pauses);
        assertFalse(isPaused);
        audio.fail = true;
        pauseAudio();
        assertFalse(isPaused);
        audio.fail = false;
        isPaused = true;
        audio.failRate = true;
        VideoInformation.speed = 2;
        resumeAudio(0);
        assertEquals(1, audio.starts);
        assertEquals(1, lastAppliedPlaybackSpeed, 0);
        audio.failPosition = true;
        setVideoTime(1000);
        mainHandler.drain();
    }
    @Test public void speedFallbackAndClampsPreserveSupportedRates() {
        float[][] cases = {{-1, 1.5f, 1.5f}, {0, 0.75f, 0.75f},
                {-1, -1, 1}, {0, 0, 1}, {0.1f, 1, 0.25f}, {0.25f, 1, 0.25f},
                {2.5f, 1, 2.5f}, {3, 1, 2.5f}, {0.5f, 2, 0.5f}, {1, 2, 1}};
        for (float[] c : cases) {
            before();
            lastAppliedPlaybackSpeed = 1.25f;
            VideoInformation.speed = c[0]; VideoInformation.cachedSpeed = c[1];
            applyPlaybackSpeedToPlayer(audio);
            assertEquals(c[2], audio.speed, 0);
            assertEquals(c[2], lastAppliedPlaybackSpeed, 0);
            assertEquals(c[0] > 0 ? c[0] : c[1], VideoInformation.cachedSpeed, 0);
            applyPlaybackSpeedToPlayer(audio);
            assertEquals(1, audio.rateChanges);
        }
    }
    private void tick(int videoMs, int audioMs) {
        SystemClock.now += 1000;
        VideoInformation.time = videoMs;
        audio.position = audioMs;
        setVideoTime(videoMs);
        mainHandler.drain();
    }

    @Test public void explicitSeeksStillApplyImmediatelyInEitherDirection() {
        long[][] cases = {{-1, 1000, 0}, {0, 3001, 1},
                {10000, 9500, 0}, {10000, 9499, 1},
                {10000, 13000, 0}, {10000, 13001, 1}};
        for (long[] c : cases) {
            before();
            lastVideoTimeMs = c[0];
            tick((int)c[1], (int)c[1]);
            assertEquals(java.util.Arrays.toString(c), c[2], audio.seeks);
            assertEquals(c[1], lastVideoTimeMs);
        }
    }

    @Test public void coldResumeWaitsForAudioProgressThenCatchesUpToTheCurrentFrame() {
        audio.duration = 3900000;
        VideoInformation.length = 3900000;
        lastVideoTimeMs = 11000;
        audio.playing = false;
        isPaused = true;
        resumeAudio(2800000);
        assertEquals(1, audio.seeks);
        for (int i = 1; i <= 3; i++) tick(2800000 + i * 1000, 2800000);
        assertEquals("do not keep moving the target during buffering", 1, audio.seeks);
        tick(2804010, 2801020);
        assertEquals(2, audio.seeks);
        assertEquals(2804010, audio.position);
        for (int i = 1; i <= 300; i++) tick(2804010 + i * 1000, 2803970 + i * 1000);
        assertEquals(2, audio.seeks);
        assertEquals(0, audio.rateChanges);
    }

    @Test public void sustainedDriftOfEitherSignSeeksToTheLiveVideoPosition() {
        for (int offset : new int[]{-20001, -3100, -750, -220, 220, 750, 3100, 20001}) {
            before();
            tick(30000, 30000 + offset);
            tick(31000, 31000 + offset);
            assertEquals("drift " + offset, 1, audio.seeks);
            assertEquals(31000, audio.position);
            assertEquals(0, audio.starts);
        }
    }

    @Test public void bothSamplesMustExceedTheJitterBoundOnTheSameSide() {
        for (int sign : new int[]{-1, 1}) {
            for (int first : new int[]{100, 101}) {
                for (int second : new int[]{100, 101}) {
                    before();
                    tick(1000, 1000 + sign * first);
                    tick(2000, 2000 + sign * second);
                    assertEquals(first == 101 && second == 101 ? 1 : 0, audio.seeks);
                    if (audio.seeks != 0) assertEquals(-1, lastAudioTimeMs);
                }
            }
        }
    }

    @Test public void hourOfPlaybackWithRepeatedPausesDoesNotBuildUpDelay() {
        VideoInformation.length = audio.duration = 3705000;
        for (int second = 1; second <= 3704; second++) {
            int time = second * 1000;
            int phase = second % 300;
            if (phase == 0) {
                VideoInformation.playing = false;
                pauseAudio();
                SystemClock.now += 30000;
                assertFalse(audio.playing);
                VideoInformation.playing = true;
                VideoInformation.time = time;
                resumeAudio(time);
                assertEquals(time, audio.position);
            }
            int before = audio.seeks;
            boolean buffered = second > 300 && (phase == 1 || phase == 2);
            tick(time, buffered ? time - 900 : time - 25);
            assertEquals(second > 300 && phase == 2 ? 1 : 0, audio.seeks - before);
            if (phase == 2 && second > 300) assertEquals(time, audio.position);
        }
        assertEquals(24, audio.seeks);
        tick(3705000, 3704975);
        assertFalse(audio.playing);
    }

    @Test public void samplesAtTimeZeroAndAtTheExactAgeLimitAreValid() {
        setVideoTime(0);
        SystemClock.now += 100;
        mainHandler.drain();
        assertEquals(0, lastVideoTimeMs);
        setVideoTime(500);
        SystemClock.now += 101;
        mainHandler.drain();
        assertEquals(0, lastVideoTimeMs);
        tick(1000, 0);
        tick(2000, 800);
        assertEquals(1, audio.seeks);
    }

    @Test public void aRepeatedVideoTimeIsNotDriftAndAnUnknownDurationIsSeekable() {
        audio.duration = 0;
        tick(5000, 3000);
        tick(5000, 3050);
        assertEquals(0, audio.seeks);
        tick(5500, 3500);
        assertEquals(1, audio.seeks);
    }

    @Test public void aSingleLateSampleOrJitterDoesNotInterruptSpeech() {
        tick(12000, 12000);
        tick(13000, 12200);
        tick(14000, 14000);
        tick(15000, 14600);
        tick(16000, 16400);
        for (int i = 17; i < 70; i++) tick(i * 1000, i * 1000 + 42);
        assertEquals(0, audio.seeks);
        assertEquals(0, audio.rateChanges);
    }

    @Test public void stalledAudioCannotTriggerASeekLoopEvenDuringALongOutage() {
        for (int i = 1; i <= 35; i++) tick(i * 1000, 1000);
        assertEquals(0, audio.seeks);
        tick(36000, 2000);
        assertEquals(1, audio.seeks);
        assertEquals(36000, audio.position);
    }

    @Test public void aSlowSeekDoesNotCauseRepeatedCorrections() {
        tick(9000, 7000);
        audio.delaySeek = true;
        tick(10000, 8000);
        tick(11000, 8000);
        tick(12000, 8000);
        assertEquals(1, audio.seeks);
        audio.finishSeek();
        assertEquals(10000, audio.position);
        assertEquals(0, audio.starts);
    }

    @Test public void pauseRetiresDriftAndTheLastPrePauseTick() {
        tick(10000, 8000);
        setVideoTime(11000);
        pauseAudio();
        resumeAudio(20000);
        mainHandler.drain();
        assertEquals(1, audio.seeks);
        assertEquals(20000, audio.position);
        tick(21000, 20800);
        tick(22000, 22000);
        assertEquals(1, audio.seeks);
    }

    @Test public void neverCorrectToAnInvalidOrExhaustedPosition() {
        audio.duration = 50000;
        tick(49000, 47000);
        tick(50000, 48000);
        tick(51000, 49000);
        tick(-1, 49000);
        assertEquals(0, audio.seeks);
    }

    @Test public void staleMainThreadSamplesDoNotMoveThePlayerBack() {
        tick(10000, 8000);
        setVideoTime(11000);
        SystemClock.now += 500;
        audio.position = 9500;
        mainHandler.drain();
        assertEquals(0, audio.seeks);
        assertEquals(10000, lastVideoTimeMs);
    }

    @Test public void throttleOnlyAutomaticRetriesAndResetOnResume() {
        tick(10000, 8000);
        tick(11000, 9000);
        assertEquals(1, audio.seeks);
        tick(12000, 11000);
        tick(13000, 12000);
        assertEquals(1, audio.seeks);
        tick(14000, 13000);
        assertEquals(2, audio.seeks);
        tick(30000, 14000);
        assertEquals(3, audio.seeks);
        pauseAudio();
        resumeAudio(30000);
        tick(31000, 30000);
        tick(32000, 31000);
        assertEquals(5, audio.seeks);
    }

    @Test public void shortPauseCancelsEvenTheFallbackResumeOfThePreviousPause() {
        pauseAudio();
        setVideoTime(10000);
        pauseAudio();
        mainHandler.delayed.keySet().forEach(Runnable::run);
        assertEquals(0, audio.seeks);
        assertEquals(0, audio.starts);
    }

    @Test public void audioAndVideoNeedToAdvanceBeforeCorrection() {
        tick(30000, 25000);
        tick(30000, 26000);
        tick(30000, 27000);
        assertEquals(0, audio.seeks);
        tick(31000, 28000);
        assertEquals(1, audio.seeks);
        assertEquals(31000, audio.position);
    }

    private void beginColdSeek(int time) {
        audio.playing = false;
        isPaused = true;
        audio.delaySeek = true;
        directSource = new YandexAudioBoundaries.VotCbrAudio();
        resumeAudio(time);
        directSource.loads++;
    }

    @Test public void coldSeekStartsAtTheMovingVideoClockAtEachPlaybackSpeed() {
        for (float speed : new float[]{0.5f, 1f, 1.5f, 2f, 0f}) {
            before();
            VideoInformation.cachedSpeed = speed;
            beginColdSeek(40000);
            SystemClock.now = 729;
            assertEquals(0, audio.starts);
            audio.finishSeek();
            assertEquals(2, audio.seeks);
            assertEquals(40000 + Math.round(729 * (speed == 0 ? 1 : speed)), audio.position);
            assertEquals(audio.position, lastVideoTimeMs);
            assertEquals(1, audio.starts);
            assertFalse(isPaused);
        }
    }

    @Test public void newerVideoSampleWinsOverElapsedTimeWhileTheRangeLoads() {
        beginColdSeek(12000);
        SystemClock.now = 700;
        setVideoTime(12500);
        SystemClock.now = 740;
        audio.finishSeek();
        assertEquals(12540, audio.position);
        assertEquals(2, audio.seeks);
        assertEquals(1, audio.starts);
        assertEquals(1, mainHandler.delayed.size());
    }

    @Test public void cachedSeekDoesNotCorrectForAStalledUiThread() {
        beginColdSeek(12000);
        directSource.loads--;
        SystemClock.now = 729;
        audio.finishSeek();
        assertEquals(1, audio.seeks);
        assertEquals(12000, audio.position);
    }

    @Test public void samePositionAndExhaustedAudioNeverQueueAnotherSeek() {
        beginColdSeek(10000);
        SystemClock.now = 500;
        setVideoTime(10000);
        audio.finishSeek();
        assertEquals(1, audio.seeks);
        assertEquals(1, audio.starts);
        for (long wait : new long[]{500, 501}) {
            before();
            beginColdSeek(99500);
            SystemClock.now = wait;
            audio.finishSeek();
            assertEquals(1, audio.seeks);
            assertEquals(0, audio.starts);
            assertNull(pendingSeekStartPlayer);
            assertTrue(isPaused);
        }
    }

    @Test public void aCorrectionQueuedBehindAReadWaitsForTheUpdatedPosition() {
        directSource = new YandexAudioBoundaries.VotCbrAudio();
        directSource.loading = true;
        audio.delaySeek = true;
        tick(10000, 9800);
        tick(11000, 10800);
        assertTrue(isPaused);
        assertFalse(audio.playing);
        assertEquals(1, audio.seeks);
        directSource.loading = false;
        directSource.loads++;
        SystemClock.now += 300;
        audio.finishSeek();
        assertEquals(11300, audio.position);
        assertEquals(1, audio.starts);
    }

    @Test public void ordinaryCorrectionDoesNotPauseTheCachedPlayer() {
        directSource = new YandexAudioBoundaries.VotCbrAudio();
        tick(10000, 9800);
        tick(11000, 10800);
        assertEquals(1, audio.seeks);
        assertEquals(0, audio.pauses);
    }

    @Test public void activeJumpCannotStartSpeechAtTheOldFrame() {
        directSource = new YandexAudioBoundaries.VotCbrAudio();
        lastVideoTimeMs = 30000;
        audio.delaySeek = true;
        setVideoTime(64000);
        mainHandler.drain();
        assertEquals(1, audio.pauses);
        assertFalse(audio.playing);
        assertTrue(isPaused);
        SystemClock.now = 450;
        directSource.loads++;
        audio.finishSeek();
        assertEquals(64450, audio.position);
        assertEquals(1, audio.starts);
    }

    @Test public void delayedCorrectionCannotSurviveAManualPauseOrStartTwice() {
        for (boolean cancel : new boolean[]{false, true}) {
            before();
            beginColdSeek(45000);
            SystemClock.now = 420;
            var first = audio.seekCompleted;
            first.accept(audio);
            assertEquals(45420, audio.pendingSeekPosition);
            assertEquals(0, audio.starts);
            first.accept(audio);
            assertEquals(0, audio.starts);
            if (cancel) pauseAudio();
            directSource.loads++;
            SystemClock.now = 900;
            audio.finishSeek();
            assertEquals(2, audio.seeks);
            assertEquals(cancel ? 0 : 1, audio.starts);
            assertNull(pendingSeekStartPlayer);
        }
    }

    @Test public void failedCorrectionCanRetryFromTheNewVideoTime() {
        beginColdSeek(30000);
        SystemClock.now = 400;
        audio.failSeek = true;
        audio.finishSeek();
        assertEquals(0, audio.starts);
        assertNull(pendingSeekStartPlayer);
        audio.failSeek = false;
        resumeAudio(31000);
        assertEquals(31000, audio.position);
        assertTrue(audio.playing);
    }

    @Test public void delayedResumeWaitsForSeekCompletionBeforeStarting() {
        audio.playing = false;
        audio.delaySeek = true;
        isPaused = true;
        resumeAudio(5000);
        assertEquals(1, audio.seeks);
        assertEquals(0, audio.starts);
        assertFalse(audio.playing);
        assertTrue(isPaused);
        audio.finishSeek();
        assertEquals(5000, audio.position);
        assertEquals(1, audio.starts);
        assertTrue(audio.playing);
        assertFalse(isPaused);
    }

    @Test public void seekCompletionCannotOverrideAPauseOrStartWithoutALaterResume() {
        audio.playing = false;
        audio.delaySeek = true;
        isPaused = true;
        resumeAudio(5000);
        VideoInformation.playing = false;
        audio.finishSeek();
        assertEquals(0, audio.starts);
        assertFalse(audio.playing);
        assertTrue(isPaused);
        VideoInformation.playing = true;
        resumeAudio(6000);
        assertEquals(6000, audio.position);
        assertEquals(1, audio.starts);
        assertTrue(audio.playing);
    }

    @Test public void delayedSeekCannotStartAReplacementOrRetiredPlayer() {
        for (boolean retireGeneration : new boolean[] {false, true}) {
            before();
            audio.playing = false;
            audio.delaySeek = true;
            isPaused = true;
            resumeAudio(5000);
            MediaPlayer replacement = new MediaPlayer();
            replacement.playing = false;
            if (retireGeneration) translationRequestGeneration.incrementAndGet();
            else mediaPlayer.set(replacement);
            audio.finishSeek();
            assertEquals(0, audio.starts);
            assertFalse(audio.playing);
            assertEquals(0, replacement.starts);
            assertFalse(replacement.playing);
        }
    }

    @Test public void nullAndDuplicateSeekStartsDoNotQueueExtraWork() {
        startPlaybackAfterSeek(null, 0, 1, "a");
        audio.playing = false;
        audio.delaySeek = true;
        isPaused = true;
        startPlaybackAfterSeek(audio, 1000, 1, "a");
        startPlaybackAfterSeek(audio, 2000, 1, "a");
        assertEquals(1, audio.seeks);
        audio.finishSeek();
        assertEquals(1000, audio.position);
        assertEquals(1, audio.starts);
        assertTrue(audio.playing);
    }

    @Test public void anotherPendingPlayerDoesNotBlockTheNewSeekStart() {
        pendingSeekStartPlayer = new MediaPlayer();
        audio.playing = false;
        audio.delaySeek = true;
        isPaused = true;
        startPlaybackAfterSeek(audio, 1000, 1, "a");
        assertSame(audio, pendingSeekStartPlayer);
        audio.finishSeek();
        assertEquals(1, audio.starts);
        assertTrue(audio.playing);
    }

    @Test public void failedSeekDoesNotStartOrBlockALaterRetry() {
        audio.playing = false;
        audio.failSeek = true;
        isPaused = true;
        resumeAudio(0);
        assertNull(pendingSeekStartPlayer);
        assertEquals(0, audio.starts);
        assertFalse(audio.playing);
        audio.failSeek = false;
        resumeAudio(0);
        assertEquals(1, audio.starts);
        assertTrue(audio.playing);
    }

    @Test public void delayedSeekMustStillBelongToTheVisibleVideoAndRequest() {
        for (int change = 0; change < 5; change++) {
            before();
            audio.playing = false;
            audio.delaySeek = true;
            String id = change == 3 ? "" : "a";
            VideoInformation.id = pendingVideoId = id;
            long generation = change == 4 ? 0 : 1;
            translationRequestGeneration.set(generation);
            startPlaybackAfterSeek(audio, 4000, generation, id);
            if (change == 0) VideoInformation.id = "b";
            if (change == 1) pendingVideoId = "b";
            if (change == 2) translationRequestGeneration.incrementAndGet();
            audio.finishSeek();
            assertFalse(audio.playing);
            assertEquals(0, audio.starts);
        }
    }

    @Test public void stoppedVideoDoesNotEvenIssueAResumeSeek() {
        pauseAudio();
        VideoInformation.playing = false;
        resumeAudio(1000);
        assertEquals(0, audio.seeks);
        assertEquals(-1, lastVideoTimeMs);
        assertTrue(isPaused);
    }

    @Test public void speedChangeAfterAColdSeekUsesTheLatestPositionEvenWhenItIsZero() {
        beginColdSeek(10000);
        SystemClock.now = 600;
        VideoInformation.cachedSpeed = 1.5f;
        setVideoTime(0);
        SystemClock.now = 640;
        setVideoTime(-1);
        SystemClock.now = 700;
        audio.finishSeek();
        assertEquals(150, audio.position);
        assertEquals(150, lastVideoTimeMs);
        assertEquals(1, audio.starts);
    }

    @Test public void cachedRangesAlreadyReadDoNotTriggerAnotherCorrection() {
        audio.playing = false;
        isPaused = true;
        audio.delaySeek = true;
        directSource = new YandexAudioBoundaries.VotCbrAudio();
        directSource.loads = 11;
        resumeAudio(7000);
        SystemClock.now = 333;
        audio.finishSeek();
        assertEquals(7000, audio.position);
        assertEquals(1, audio.seeks);
        assertEquals(1, audio.starts);
    }

    @Test public void unknownDurationIsNotEvidenceThatTheSeekPassedTheEnd() {
        beginColdSeek(5000);
        audio.duration = 0;
        SystemClock.now = 77;
        audio.finishSeek();
        assertEquals(5077, audio.position);
        assertEquals(1, audio.starts);
    }

    @Test public void everySeekInvalidatesExactlyOneGenerationOfCallbacks() {
        syncGeneration = 31;
        long before = syncGeneration;
        resetAudioSync(707);
        assertEquals(before + 1, syncGeneration);
    }
}
