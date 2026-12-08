/*
 * Copyright (C) 2026 lavinhoque33
 * Licensed under the GNU General Public License v3.0.
 * Written by lavinhoque33, 2026-12-10.
 */

package app.morphe.extension.youtube.shared;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class LoadedVideoMetadataTest {
    @Test
    public void everyVideoKeepsItsOwnTitleAndChannel() {
        var loaded = new LoadedVideoMetadata(4);
        loaded.remember("a", "Title A", "Channel A");
        loaded.remember("b", "Title B", "Channel B");

        assertEquals("Title A", loaded.get("a").title);
        assertEquals("Channel A", loaded.get("a").channelName);
        assertEquals("Title B", loaded.get("b").title);
        assertNull(loaded.get("c"));
    }

    @Test
    public void aResponseWithoutVideoIdIsNotRemembered() {
        var loaded = new LoadedVideoMetadata(4);
        loaded.remember("", "Title", "Channel");

        assertNull(loaded.get(""));
    }

    @Test
    public void theOldestVideoIsForgottenFirst() {
        var loaded = new LoadedVideoMetadata(2);
        loaded.remember("a", "Title A", "Channel A");
        loaded.remember("b", "Title B", "Channel B");
        loaded.remember("c", "Title C", "Channel C");

        assertNull(loaded.get("a"));
        assertEquals("Title B", loaded.get("b").title);
        assertEquals("Title C", loaded.get("c").title);
    }

    @Test
    public void aVideoThatIsAskedForIsKeptOverOnesThatWereLoadedAfterIt() {
        var loaded = new LoadedVideoMetadata(2);
        loaded.remember("playing", "Title", "Channel");
        loaded.remember("b", "Title B", "Channel B");
        // The bar asks for the video that plays whenever it is refreshed.
        loaded.get("playing");
        loaded.remember("c", "Title C", "Channel C");

        assertEquals("Title", loaded.get("playing").title);
        assertNull(loaded.get("b"));
    }

    @Test
    public void aLoadedAgainVideoTakesTheLatestResponse() {
        var loaded = new LoadedVideoMetadata(2);
        loaded.remember("a", "Old title", "Channel");
        loaded.remember("a", "New title", "Channel");

        assertEquals("New title", loaded.get("a").title);
    }

    @Test
    public void shortsAreRemembered() {
        var loaded = new LoadedVideoMetadata(2);
        loaded.markShort("short");
        loaded.markShort("");

        assertTrue(loaded.isShort("short"));
        assertFalse(loaded.isShort("regular"));
        assertFalse(loaded.isShort(""));
    }
}
