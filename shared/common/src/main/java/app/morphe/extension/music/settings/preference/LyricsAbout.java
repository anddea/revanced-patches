/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.music.settings.preference;

import app.morphe.extension.music.settings.MusicSettingsStrings;

import app.reseam.runtime.Export;

/**
 * The notes on what the lyrics patch does and where it looks, with whatever the reading
 * dictionaries ask to be shown below them, as the About row's summary.
 */
public final class LyricsAbout {

    @Export
    public static String summary() {
        String notices = notices();
        return notices.isEmpty()
                ? MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsAboutSummary()
                : MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsAboutSummary() + "\n\n" + notices;
    }

    private static String notices() {
        StringBuilder joined = new StringBuilder();
        for (String notice : new String[] {
                LyricsDictionaryLicenses.CLDR_NOTICE.content(),
                LyricsDictionaryLicenses.PINYIN_PRO_DATA.content(),
                LyricsDictionaryLicenses.RIME_CANTONESE.content(),
                LyricsDictionaryLicenses.SUDACHI_NOTICE.content(),
                LyricsDictionaryLicenses.UNIHAN_NOTICE.content(),
                LyricsDictionaryLicenses.UNICODE_3.content(),
                LyricsDictionaryLicenses.APACHE_2.content()
        }) {
            if (notice == null) continue;
            if (joined.length() > 0) joined.append("\n\n");
            joined.append(notice);
        }
        return joined.toString();
    }
}
