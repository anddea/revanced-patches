/*
 * Copyright (C) 2026 lavinhoque33
 * Licensed under the GNU General Public License v3.0.
 * Written by lavinhoque33, 2026-12-10.
 */

package app.morphe.extension.youtube.patches.originaltitles;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class ClaimedPlayerTitleTest {
    private final ClaimedPlayerTitle claim = new ClaimedPlayerTitle("nextId", "Next video");

    @Test
    public void claimedTitleBelongsToTheVideoThatClaimedIt() {
        assertEquals("nextId", claim.videoIdOf("Next video"));
        assertEquals("nextId", claim.videoIdOf(new StringBuilder("Next video")));
    }

    @Test
    public void viewEmptiedByYouTubeIsFilledForTheVideoThatClaimedIt() {
        assertEquals("nextId", claim.videoIdOf(""));
    }

    @Test
    public void textOfAnotherVideoIsLeftToTheLastOpenedVideo() {
        assertNull(claim.videoIdOf("Previous video"));
        assertNull(claim.videoIdOf("Next video (live)"));
    }
}
