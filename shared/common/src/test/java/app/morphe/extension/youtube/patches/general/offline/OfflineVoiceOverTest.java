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
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.nio.charset.StandardCharsets;

public class OfflineVoiceOverTest {
    @Test
    public void theTagCarriesTheTitleAndTheArtistAsId3v24Frames() {
        byte[] tag = OfflineVoiceOver.id3Tag("Title", "Artist");

        assertEquals("ID3", new String(tag, 0, 3, StandardCharsets.US_ASCII));
        assertEquals(4, tag[3]);
        assertEquals(0, tag[4]);
        assertEquals(0, tag[5]);
        assertEquals(tag.length - 10, synchsafe(tag, 6));

        String frames = new String(tag, 10, tag.length - 10, StandardCharsets.UTF_8);
        assertTrue(frames.startsWith("TIT2"));
        assertTrue(frames.contains("Title"));
        assertTrue(frames.contains("TPE1"));
        assertTrue(frames.endsWith("Artist"));
    }

    @Test
    public void aFrameSizeCountsTheEncodingByteAndTheText() {
        byte[] tag = OfflineVoiceOver.id3Tag("Täst", null);

        int textBytes = "Täst".getBytes(StandardCharsets.UTF_8).length;
        assertEquals(textBytes + 1, synchsafe(tag, 14));
        assertEquals(3, tag[20]); // UTF-8 text encoding.
        assertEquals(10 + 10 + 1 + textBytes, tag.length);
    }

    @Test
    public void theLanguageInAFileNameKeepsLettersDigitsAndDashes() {
        assertEquals("ru", OfflineVoiceOver.fileNameLanguage("ru"));
        assertEquals("zh-Hans", OfflineVoiceOver.fileNameLanguage("zh-Hans"));
        assertEquals("ruevil", OfflineVoiceOver.fileNameLanguage("ru/../evil"));
        assertEquals("voiceover", OfflineVoiceOver.fileNameLanguage("///"));
    }

    private static int synchsafe(byte[] bytes, int offset) {
        return (bytes[offset] & 0x7F) << 21 | (bytes[offset + 1] & 0x7F) << 14
                | (bytes[offset + 2] & 0x7F) << 7 | (bytes[offset + 3] & 0x7F);
    }
}
