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

import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * File names of the built-in downloader. Every file of one download (video or audio, thumbnail,
 * subtitles, voice-over) shares one base name: channel and video title, with the video id behind it unless the
 * setting leaves it out.
 */
final class OfflineFileNames {
    private static final Pattern UNSAFE_CHARACTERS = Pattern.compile("[\\\\/:*?\"<>|\\p{Cntrl}]");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");
    private static final Pattern TRAILING_DOTS_AND_SPACES = Pattern.compile("[. ]+$");

    private static final int MAX_TITLE_CHARACTERS = 120;
    /** File systems allow 255 bytes per name, and the id, a number suffix and the extensions come on top. */
    private static final int MAX_TITLE_BYTES = 140;
    static final int MAX_NUMBERED_NAMES = 999;
    private static final String FALLBACK_TITLE = "video";

    private OfflineFileNames() {
    }

    static String baseName(String channel, String title, String videoId, boolean includeVideoId) {
        if (channel == null || channel.isBlank()) return baseName(title, videoId, includeVideoId);

        // Reserve at least half the filename budget for the title before adding the ID.
        String prefix = truncate(cleanTitle(channel), MAX_TITLE_CHARACTERS / 2 - 3, MAX_TITLE_BYTES / 2 - 3).trim();
        return baseName(prefix + " - " + cleanTitle(title), videoId, includeVideoId);
    }

    /**
     * @param includeVideoId {@code Title [videoId]} instead of just {@code Title}.
     * @return A name that is safe on every file system, without an extension.
     */
    static String baseName(String title, String videoId, boolean includeVideoId) {
        String clean = cleanTitle(title);
        if (includeVideoId) return clean + " [" + videoId + "]";

        // The title ends the name now, and a trailing dot or space is not allowed on some file systems.
        clean = TRAILING_DOTS_AND_SPACES.matcher(clean).replaceAll("");
        return clean.isEmpty() ? FALLBACK_TITLE : clean;
    }

    private static String cleanTitle(String title) {
        String clean = WHITESPACE.matcher(UNSAFE_CHARACTERS.matcher(title).replaceAll("_")).replaceAll(" ").trim();
        if (clean.startsWith(".")) clean = "_" + clean.substring(1);

        clean = truncate(clean, MAX_TITLE_CHARACTERS, MAX_TITLE_BYTES).trim();
        return clean.isEmpty() ? FALLBACK_TITLE : clean;
    }

    /** Cuts after whole characters only, so no surrogate pair or multi-byte sequence is split. */
    private static String truncate(String text, int maxCharacters, int maxBytes) {
        int end = 0;
        int bytes = 0;
        int characters = 0;
        while (end < text.length() && characters < maxCharacters) {
            int codePoint = text.codePointAt(end);
            int width = utf8Width(codePoint);
            if (bytes + width > maxBytes) break;

            bytes += width;
            characters++;
            end += Character.charCount(codePoint);
        }
        return text.substring(0, end);
    }

    private static int utf8Width(int codePoint) {
        if (codePoint <= 0x7F) return 1;
        if (codePoint <= 0x7FF) return 2;
        return codePoint <= 0xFFFF ? 3 : 4;
    }

    /** The {@code number}th name for {@code base}: {@code base}, then {@code base (2)}, {@code base (3)}... */
    static String numbered(String base, int number) {
        return number <= 1 ? base : base + " (" + number + ")";
    }

    /**
     * Finds a base name no other file of this kind uses, so nothing is ever overwritten.
     *
     * @param exists Tells whether a file with this complete display name (with extension) is taken.
     */
    static String uniqueBaseName(String base, String extension, Predicate<String> exists) {
        for (int number = 1; number <= MAX_NUMBERED_NAMES; number++) {
            String candidate = numbered(base, number);
            if (!exists.test(candidate + "." + extension)) return candidate;
        }
        // Every number is taken: a timestamp cannot repeat.
        return base + " (" + System.currentTimeMillis() + ")";
    }

    /** {@code Title [id].mp4} to {@code Title [id]}. A name without an extension is returned as it is. */
    static String stripExtension(String displayName) {
        int dot = displayName.lastIndexOf('.');
        return dot > 0 ? displayName.substring(0, dot) : displayName;
    }
}
