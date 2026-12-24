/*
 * Copyright (C) 2026 lavinhoque33
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Licensed under the GNU General Public License v3.0.
 * Written by lavinhoque33, 2026-11-30.
 */

package app.morphe.extension.youtube.patches.general.offline;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

public class OfflineFileNamesTest {
    private static final String ID = "abc12345678";

    @Test
    public void prefixesChannelWhenAvailable() {
        assertEquals("A_B - Song [abc12345678]", OfflineFileNames.baseName("A/B", "Song", ID, true));
        assertEquals("Band - Song", OfflineFileNames.baseName("Band", "Song", ID, false));
        assertEquals("Song [abc12345678]", OfflineFileNames.baseName("  ", "Song", ID, true));
        assertTrue(OfflineFileNames.baseName("界".repeat(100), "Song", ID, true).endsWith(" - Song [abc12345678]"));
    }

    @Test
    public void theVideoIdIsPartOfTheNameUnlessTheSettingLeavesItOut() {
        assertEquals("Song [abc12345678]", OfflineFileNames.baseName("Song", ID, true));
        assertEquals("Song", OfflineFileNames.baseName("Song", ID, false));
    }

    @Test
    public void unsafeCharactersWhitespaceAndLeadingDotsAreCleaned() {
        assertEquals("a_b_c_d", OfflineFileNames.baseName("a/b:c*d", ID, false));
        assertEquals("one two", OfflineFileNames.baseName("one    two", ID, false));
        assertEquals("one__two", OfflineFileNames.baseName("one\n\ttwo", ID, false));
        assertEquals("_hidden", OfflineFileNames.baseName(".hidden", ID, false));
        assertEquals("_._bad_title__ . [abc12345678]", OfflineFileNames.baseName("../bad:title?* . ", ID, true));
    }

    @Test
    public void aNameWithoutTheIdNeverEndsInADotOrASpace() {
        assertEquals("Wait", OfflineFileNames.baseName("Wait... ", ID, false));
        assertEquals("Wait... [abc12345678]", OfflineFileNames.baseName("Wait... ", ID, true));
    }

    @Test
    public void aTitleWithNothingLeftFallsBackToVideo() {
        assertEquals("video", OfflineFileNames.baseName("", ID, false));
        // A leading dot would hide the file, so the dots stay a name of their own.
        assertEquals("_", OfflineFileNames.baseName("...", ID, false));
        assertEquals("video", OfflineFileNames.baseName("  ", ID, false));
        assertEquals("video [abc12345678]", OfflineFileNames.baseName("", ID, true));
    }

    @Test
    public void longTitlesAreCutByCharactersAndBytesWithoutSplittingACharacter() {
        assertEquals(120, OfflineFileNames.baseName("a".repeat(500), ID, false).length());

        String emoji = OfflineFileNames.baseName("🎬".repeat(200), ID, false);
        byte[] bytes = emoji.getBytes(StandardCharsets.UTF_8);
        assertTrue(bytes.length <= 140);
        assertEquals(emoji, new String(bytes, StandardCharsets.UTF_8));
        assertFalse(emoji.contains("\uFFFD"));

        String full = OfflineFileNames.baseName("🎬".repeat(200), ID, true) + ".en.auto.srt";
        assertTrue(full.getBytes(StandardCharsets.UTF_8).length <= 255);
    }

    @Test
    public void takenNamesGetTheFirstFreeNumber() {
        Set<String> taken = new HashSet<>();
        assertEquals("Song", OfflineFileNames.uniqueBaseName("Song", "mp4", taken::contains));

        taken.add("Song.mp4");
        assertEquals("Song (2)", OfflineFileNames.uniqueBaseName("Song", "mp4", taken::contains));

        taken.add("Song (2).mp4");
        taken.add("Song (4).mp4");
        assertEquals("Song (3)", OfflineFileNames.uniqueBaseName("Song", "mp4", taken::contains));

        // Another extension is another file.
        assertEquals("Song", OfflineFileNames.uniqueBaseName("Song", "m4a", taken::contains));
    }

    @Test
    public void everyNumberTakenEndsWithATimestampInsteadOfLooping() {
        String name = OfflineFileNames.uniqueBaseName("Song", "mp4", candidate -> true);
        assertTrue(name.startsWith("Song ("));
        assertTrue(Long.parseLong(name.substring(6, name.length() - 1)) > OfflineFileNames.MAX_NUMBERED_NAMES);
    }

    @Test
    public void theExtensionIsStrippedOnlyAtTheLastDot() {
        assertEquals("Mr. Smith [abc12345678]", OfflineFileNames.stripExtension("Mr. Smith [abc12345678].mp4"));
        assertEquals("Song", OfflineFileNames.stripExtension("Song"));
        assertEquals(".hidden", OfflineFileNames.stripExtension(".hidden"));
    }
}
