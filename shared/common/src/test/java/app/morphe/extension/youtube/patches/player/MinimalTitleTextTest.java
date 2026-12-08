/*
 * Copyright (C) 2026 lavinhoque33
 * Licensed under the GNU General Public License v3.0.
 * Written by lavinhoque33, 2026-12-10.
 */

package app.morphe.extension.youtube.patches.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.view.View;

import org.junit.Test;

import app.morphe.extension.youtube.shared.LoadedVideoMetadata;

public class MinimalTitleTextTest {
    @Test
    public void missingMetadataPreservesNativeTitle() {
        assertFalse(MinimalTitleText.needsWrite("", "video", null, null, "Native title"));
    }

    @Test
    public void newTitleIsWritten() {
        assertTrue(MinimalTitleText.needsWrite("Next video", "next", null, null, ""));
        assertTrue(MinimalTitleText.needsWrite("Next video", "next", "Previous video", "previous", "Previous video"));
    }

    @Test
    public void titleThatYouTubeEmptiedAfterItWasWrittenIsWrittenAgain() {
        assertTrue(MinimalTitleText.needsWrite("Next video", "next", "Next video", "next", ""));
        assertTrue(MinimalTitleText.needsWrite("Next video", "next", "Next video", "next", null));
    }

    @Test
    public void titleThatIsShownIsNotWrittenAgain() {
        assertFalse(MinimalTitleText.needsWrite("Next video", "next", "Next video", "next", "Next video"));
    }

    @Test
    public void replacedTitleIsNotFoughtOver() {
        // RestoreOriginalTitlesPatch and DeArrow change what the view shows after it was written.
        assertFalse(MinimalTitleText.needsWrite(
                "Translated title", "next", "Translated title", "next", "Original title"));
    }

    @Test
    public void unknownTitleDoesNotRewriteAnEmptyView() {
        assertFalse(MinimalTitleText.needsWrite("", "", "", "", ""));
    }

    @Test
    public void titleWrittenForTheWrongVideoIsWrittenAgainForTheRightOne() {
        // The title replacing it is the one of the video it was written for: the video that ended while the
        // next one started, if it was not known yet.
        assertTrue(MinimalTitleText.needsWrite("Next video", "next", "Next video", "previous", "Previous video"));
        assertTrue(MinimalTitleText.needsWrite("Next video", "next", "Next video", null, "Next video"));
    }

    @Test
    public void titleStaysWhenOnlyTheVideoBecameUnknown() {
        assertFalse(MinimalTitleText.needsWrite("Next video", "", "Next video", "next", "Original title"));
    }

    private static void load(LoadedVideoMetadata loaded, String videoId) {
        loaded.remember(videoId, "Title of " + videoId, "Channel of " + videoId);
    }

    private static void assertShows(String videoId, LoadedVideoMetadata.Entry shown) {
        assertNotNull(shown);
        assertEquals("Title of " + videoId, shown.title);
        assertEquals("Channel of " + videoId, shown.channelName);
    }

    @Test
    public void videoThatTheUserOpenedShowsItsOwnTitle() {
        var loaded = new LoadedVideoMetadata(8);
        load(loaded, "opened");

        assertShows("opened", MinimalTitleText.metadataOfBarVideo(false, "opened", loaded));
    }

    @Test
    public void responseOfAnotherVideoWhileOneIsPlayingIsNotTaken() {
        var loaded = new LoadedVideoMetadata(8);
        load(loaded, "playing");
        // The video that follows by itself is loaded in advance, and its title is the last one that was loaded.
        load(loaded, "next");

        assertShows("playing", MinimalTitleText.metadataOfBarVideo(false, "playing", loaded));
    }

    @Test
    public void videoThatNeverGotItsResponseKeepsWhatTheBarShows() {
        var loaded = new LoadedVideoMetadata(8);
        load(loaded, "another");

        assertNull(MinimalTitleText.metadataOfBarVideo(false, "unknown", loaded));
        assertNull(MinimalTitleText.metadataOfBarVideo(false, "", loaded));
    }

    @Test
    public void nothingIsTakenWhileAShortIsOpen() {
        var loaded = new LoadedVideoMetadata(8);
        load(loaded, "regular");
        loaded.markShort("short");
        load(loaded, "short");

        // The Shorts player opens while the video of the bar is still the one that plays, and with the Short.
        assertNull(MinimalTitleText.metadataOfBarVideo(true, "regular", loaded));
        assertNull(MinimalTitleText.metadataOfBarVideo(true, "short", loaded));
    }

    @Test
    public void shortThatWasClosedThenPrefetchOfAnotherVideoKeepsTheVideoOfTheBar() {
        var loaded = new LoadedVideoMetadata(8);
        load(loaded, "regular");
        loaded.markShort("short");
        load(loaded, "short");
        // The Short was closed and a response of a regular video arrives for a video that is not played.
        load(loaded, "prefetched");

        assertShows("regular", MinimalTitleText.metadataOfBarVideo(false, "regular", loaded));
    }

    @Test
    public void shortThatIsStillTheVideoInformationAfterItWasClosedIsNotTaken() {
        var loaded = new LoadedVideoMetadata(8);
        loaded.markShort("short");
        load(loaded, "short");
        load(loaded, "prefetched");

        assertNull(MinimalTitleText.metadataOfBarVideo(false, "short", loaded));
    }

    @Test
    public void videoThatStartsByItselfShowsItsTitleOnceItPlays() {
        var loaded = new LoadedVideoMetadata(8);
        load(loaded, "ended");
        load(loaded, "next");
        // Another one is loaded in advance after that, so the last loaded title is not the one of the next video.
        load(loaded, "afterNext");

        assertShows("ended", MinimalTitleText.metadataOfBarVideo(false, "ended", loaded));
        assertShows("next", MinimalTitleText.metadataOfBarVideo(false, "next", loaded));
    }

    @Test
    public void videoThatStartsBeforeItsResponseIsLoadedShowsItWhenItArrives() {
        var loaded = new LoadedVideoMetadata(8);
        load(loaded, "ended");

        assertNull(MinimalTitleText.metadataOfBarVideo(false, "next", loaded));

        load(loaded, "next");

        assertShows("next", MinimalTitleText.metadataOfBarVideo(false, "next", loaded));
    }

    @Test
    public void hiddenTitleStaysHidden() {
        assertEquals(View.GONE, MinimalTitleText.visibilityFor(true, "Next video", View.VISIBLE));
        assertEquals(View.GONE, MinimalTitleText.visibilityFor(true, "", View.GONE));
    }

    @Test
    public void titleThatYouTubeHidThroughVisibilityIsShown() {
        assertEquals(View.VISIBLE, MinimalTitleText.visibilityFor(false, "Next video", View.INVISIBLE));
        assertEquals(View.VISIBLE, MinimalTitleText.visibilityFor(false, "Next video", View.GONE));
    }

    @Test
    public void unknownTitleLeavesVisibilityAlone() {
        assertEquals(View.INVISIBLE, MinimalTitleText.visibilityFor(false, "", View.INVISIBLE));
    }
}
