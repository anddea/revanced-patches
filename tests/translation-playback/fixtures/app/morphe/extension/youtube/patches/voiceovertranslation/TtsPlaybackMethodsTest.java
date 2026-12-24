package app.morphe.extension.youtube.patches.voiceovertranslation;

import org.junit.Before;
import org.junit.Test;
import java.util.concurrent.CountDownLatch;
import static org.junit.Assert.*;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.patches.voiceovertranslation.TtsPlaybackBoundaries.VideoInformation;

public class TtsPlaybackMethodsTest {
    private TtsPlaybackMethods engine;
    private TtsPlaybackMethods.MediaPlayer audio;

    @Before
    public void before() {
        Utils.mainThread = true;
        VideoInformation.ended = false;
        VideoInformation.playing = false;
        TtsPlaybackBoundaries.GoogleVoiceOverTranslationPatch.failures.clear();
        engine = new TtsPlaybackMethods();
        audio = new TtsPlaybackMethods.MediaPlayer();
        engine.currentPlayer = audio;
    }

    @Test
    public void speedCallbackCannotRestartSpeechAtTheEndOfTheVideo() {
        VideoInformation.playing = true;
        engine.startPreparedPlayback(1, 0, true);
        VideoInformation.ended = true;
        engine.setPlaybackRate(1.5f);
        assertFalse(audio.playing);
        assertEquals(1, audio.pauses);
        assertEquals(1, audio.rateChanges);
    }

    @Test
    public void duplicateSeekCompletionCannotRestartAPausedClip() {
        VideoInformation.playing = true;
        engine.startPreparedPlayback(1, 400, true);
        engine.pause();
        audio.finishSeek();
        assertFalse(audio.playing);
        assertEquals(1, audio.starts);
    }

    @Test
    public void delayedSpeechPreparationWaitsForVideoThenResumesAtRequestedPositionAndRate() {
        engine.startPreparedPlayback(1.5f, 350, true);
        assertFalse(audio.playing);
        assertEquals(0, audio.starts);
        assertEquals(0, audio.rateChanges);
        assertEquals(0, audio.pauses);
        assertEquals(350, audio.position);
        VideoInformation.playing = true;
        engine.resume();
        assertTrue(audio.playing);
        assertEquals(1, audio.starts);
        assertEquals(1.5f, audio.rate, 0);
        engine.resume();
        assertEquals(1, audio.starts);
    }

    @Test
    public void rateChangeCannotRestartPausedSpeechAndIsAppliedWhenVideoResumes() {
        VideoInformation.playing = true;
        engine.startPreparedPlayback(1, 0, true);
        engine.pause();
        VideoInformation.playing = false;
        engine.setPlaybackRate(2);
        engine.resume();
        assertFalse(audio.playing);
        assertEquals(1, audio.rateChanges);
        VideoInformation.playing = true;
        engine.resume();
        assertTrue(audio.playing);
        assertEquals(2, audio.rate, 0);
        assertEquals(2, audio.starts);
        engine.pause();
        engine.setPlaybackRate(1);
        engine.resume();
        assertEquals(1, audio.rate, 0);
    }

    @Test
    public void stalePlayingEventCannotResumeSpeechAgainstPausedBackend() {
        VideoInformation.playing = true;
        engine.startPreparedPlayback(1, 0, true);
        VideoInformation.playing = false;
        engine.resume();
        assertFalse(audio.playing);
        assertEquals(1, audio.starts);
    }

    @Test
    public void speedCallbackStopsSpeechWhenBackendHasPaused() {
        VideoInformation.playing = true;
        engine.startPreparedPlayback(1, 0, true);
        VideoInformation.playing = false;
        engine.setPlaybackRate(2);
        assertFalse(audio.playing);
        assertEquals(1, audio.rateChanges);
    }

    @Test
    public void speedChangeWaitsForExplicitAudioResumeEvenWhenVideoHasAlreadyResumed() {
        VideoInformation.playing = true;
        engine.startPreparedPlayback(1, 0, true);
        engine.pause();
        engine.setPlaybackRate(2);
        assertFalse(audio.playing);
        assertEquals(1, audio.rateChanges);
        engine.resume();
        assertTrue(audio.playing);
        assertEquals(2, audio.rate, 0);
    }

    @Test
    public void playingSpeechChangesSpeedNormally() {
        VideoInformation.playing = true;
        engine.startPreparedPlayback(1, 0, true);
        engine.setPlaybackRate(0.75f);
        assertTrue(audio.playing);
        assertEquals(0.75f, audio.rate, 0);
    }

    @Test
    public void voicePreviewStillPlaysWithoutVideo() {
        engine.startPreparedPlayback(1.25f, 0, false);
        assertTrue(audio.playing);
        assertEquals(1.25f, audio.rate, 0);
        engine.setPlaybackRate(1.5f);
        assertTrue(audio.playing);
        assertEquals(1.5f, audio.rate, 0);
    }

    @Test
    public void controlsBeforeAudioExistsAreHarmless() {
        engine.pause();
        assertEquals(0, audio.pauses);
        engine.currentPlayer = null;
        engine.pause();
        engine.resume();
        engine.setPlaybackRate(2);
        assertEquals(0, audio.starts);
        assertTrue(TtsPlaybackBoundaries.GoogleVoiceOverTranslationPatch.failures.isEmpty());
    }

    @Test
    public void playbackControlsTolerateReleasedAudio() {
        audio.fail = true;
        var failures = TtsPlaybackBoundaries.GoogleVoiceOverTranslationPatch.failures;
        engine.pause();
        assertEquals(1, failures.size());
        engine.resume();
        assertEquals(2, failures.size());
        engine.setPlaybackRate(2);
        assertEquals(3, failures.size());
        for (Exception failure : failures) assertEquals("released audio", failure.getMessage());
        assertEquals(0, audio.starts);
    }

    @Test
    public void preparationFailureReachesTheOwnerThatReleasesTheWaitingSynthesisThread() {
        audio.fail = true;
        VideoInformation.playing = true;
        assertThrows(IllegalStateException.class,
                () -> engine.startPreparedPlayback(1, 0, true));
        assertEquals(0, audio.starts);
    }

    @Test
    public void preparationSeeksOnlyWhenPositionIsPositive() {
        engine.startPreparedPlayback(1, 0, true);
        assertEquals(0, audio.seeks);
        engine.startPreparedPlayback(1, 1, true);
        assertEquals(1, audio.seeks);
        assertEquals(1, audio.position);
        assertEquals(0, audio.starts);
    }

    @Test
    public void audioControlsRequireMainThread() {
        Utils.mainThread = false;
        try {
            assertThrows(IllegalStateException.class, () -> engine.pause());
            assertThrows(IllegalStateException.class, () -> engine.resume());
            assertThrows(IllegalStateException.class, () -> engine.setPlaybackRate(2));
        } finally {
            Utils.mainThread = true;
        }
    }

    @Test public void completedSpeechCannotRestartBeforeDeferredRelease() {
        for (boolean followVideo : new boolean[] {false, true}) {
            before();
            VideoInformation.playing = true;
            engine.startPreparedPlayback(1, 0, followVideo);
            audio.playing = false;
            var latch = new CountDownLatch(1);
            engine.completionSetup(audio, latch);
            assertNotNull(audio.completed);
            audio.completed.accept(audio);
            assertEquals(0, latch.getCount());
            engine.resume();
            engine.setPlaybackRate(2);
            assertFalse(audio.playing);
            assertEquals(1, audio.starts);
            assertEquals(1, audio.rateChanges);
            // The next native/Edge segment is allowed to start normally.
            engine.currentPlayer = audio = new TtsPlaybackMethods.MediaPlayer();
            engine.startPreparedPlayback(2, 0, followVideo);
            assertTrue(audio.playing);
            assertEquals(2, audio.rate, 0);
        }
    }

    @Test public void completedPlayerCannotBeRestartedByRateChangeEvenIfItRacedWithEos() {
        VideoInformation.playing = true;
        engine.startPreparedPlayback(1, 0, true);
        engine.onPlaybackCompleted(audio, new CountDownLatch(1));
        assertFalse(audio.playing);
        audio.playing = true;
        engine.setPlaybackRate(2);
        assertEquals(1, audio.rateChanges);
    }

    @Test public void oldCompletionReleasesItsWaiterWithoutPausingReplacement() {
        VideoInformation.playing = true;
        engine.startPreparedPlayback(1, 0, true);
        var latch = new CountDownLatch(1);
        engine.onPlaybackCompleted(new TtsPlaybackMethods.MediaPlayer(), latch);
        assertEquals(0, latch.getCount());
        assertTrue(audio.playing);
        assertFalse(engine.currentPlaybackCompleted);
    }

    @Test public void seekMustFinishBeforeRateOrStartAndCannotOverridePause() {
        audio.delayed = VideoInformation.playing = true;
        engine.startPreparedPlayback(1.2f, 900, true);
        engine.resume();
        engine.setPlaybackRate(1.4f);
        assertEquals(0, audio.rateChanges);
        assertEquals(0, audio.starts);
        VideoInformation.playing = false;
        audio.finishSeek();
        assertEquals(0, audio.starts);
        VideoInformation.playing = true;
        engine.resume();
        assertEquals(1, audio.starts);
        assertEquals(1.4f, audio.rate, 0);
    }

    @Test public void seekCompletionCannotStartOrUnblockAReplacement() {
        VideoInformation.playing = audio.delayed = true;
        engine.startPreparedPlayback(1, 500, true);
        var replacement = new TtsPlaybackMethods.MediaPlayer();
        replacement.delayed = true;
        engine.currentPlayer = replacement;
        engine.startPreparedPlayback(1, 700, true);
        audio.finishSeek();
        engine.resume();
        assertEquals(0, replacement.starts);
        replacement.finishSeek();
        assertEquals(1, replacement.starts);
    }

    @Test public void videoEndingDuringSeekBlocksSpeechButNotVoicePreview() {
        VideoInformation.playing = audio.delayed = true;
        engine.startPreparedPlayback(1, 500, true);
        VideoInformation.ended = true;
        audio.finishSeek();
        engine.resume();
        assertEquals(0, audio.starts);
        engine.startPreparedPlayback(1, 0, false);
        assertEquals(1, audio.starts);
    }
}
