/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/4439
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.music.patches.lyrics;

import app.morphe.extension.shared.settings.SettingValues;
import app.morphe.extension.music.settings.LyricsSettings;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

import java.util.List;

import app.morphe.extension.music.patches.lyrics.Lyrics;
import app.morphe.extension.music.patches.lyrics.LyricsLine;
import app.morphe.extension.music.patches.lyrics.LyricsTextFormatter;
import app.morphe.extension.music.patches.lyrics.MiniLyricsFormatter;

/** Tests for the static display helpers of {@link LyricsPresentation}. The class holds mutable static state, so every test resets the cycle and panel mode and pins the settings first. */
public class MorpheLyricsPresentationTest {

    @Before
    public void setUp() {
        LyricsTestEnv.bootstrap();
        LyricsPresentation.resetTrackCycle();
        LyricsPresentation.setMainLineOnlyState(false, false, null, null);
        // Pin the settings these tests touch so shared JVM state from other test classes cannot leak in.
        LyricsSettings.lyricsForceCapitalize.setValue(false);
        LyricsSettings.lyricsStripTrailingPunctuation.setValue(false);
        LyricsSettings.lyricsHanForm.setValue(false);
        LyricsSettings.lyricsTranslationLanguage.setValue("DEFAULT");
        LyricsSettings.lyricsMiniTrackFormat.setValue(MiniLyricsFormatter.DEFAULT_TRACK_FORMAT);
        LyricsSettings.lyricsMiniEncapsulation.setValue(MiniLyricsFormatter.DEFAULT_ENCAPSULATION);
        SettingValues.save(LyricsSettings.lyricsMiniCharLimit, 0);
        SettingValues.save(LyricsSettings.lyricsMiniNextOffsetMs, -800);
        LyricsSettings.lyricsMiniInstrumental.setValue(MiniLyricsFormatter.DEFAULT_INSTRUMENTAL);
    }

    // ── isFormattingEnabled ──

    @Test
    public void isFormattingDisabledByDefault() {
        assertFalse(LyricsPresentation.isFormattingEnabled());
    }

    @Test
    public void isFormattingEnabledWhenCapitalizeOn() {
        LyricsSettings.lyricsForceCapitalize.setValue(true);
        assertTrue(LyricsPresentation.isFormattingEnabled());
    }

    @Test
    public void isFormattingEnabledWhenStripOn() {
        LyricsSettings.lyricsStripTrailingPunctuation.setValue(true);
        assertTrue(LyricsPresentation.isFormattingEnabled());
    }

    @Test
    public void isFormattingEnabledWhenHanFormOn() {
        LyricsSettings.lyricsHanForm.setValue(true);
        assertTrue(LyricsPresentation.isFormattingEnabled());
    }

    @Test
    public void isFormattingDisabledAfterTurningAllOff() {
        LyricsSettings.lyricsForceCapitalize.setValue(true);
        LyricsSettings.lyricsStripTrailingPunctuation.setValue(true);
        LyricsSettings.lyricsHanForm.setValue(true);
        LyricsSettings.lyricsForceCapitalize.setValue(false);
        LyricsSettings.lyricsStripTrailingPunctuation.setValue(false);
        LyricsSettings.lyricsHanForm.setValue(false);
        assertFalse(LyricsPresentation.isFormattingEnabled());
    }

    // ── formatText ──

    @Test
    public void formatTextReturnsRawWhenFormattingDisabled() {
        assertEquals("hello.", LyricsPresentation.formatText("hello."));
        assertEquals("", LyricsPresentation.formatText(""));
    }

    @Test
    public void formatTextCapitalizesWhenEnabled() {
        LyricsSettings.lyricsForceCapitalize.setValue(true);
        assertEquals("Hello.", LyricsPresentation.formatText("hello."));
    }

    @Test
    public void formatTextStripsTrailingWhenEnabled() {
        LyricsSettings.lyricsStripTrailingPunctuation.setValue(true);
        assertEquals("hello", LyricsPresentation.formatText("hello."));
    }

    // ── format (delegation) ──

    @Test
    public void formatDelegatesToFormatterWithDefaults() {
        LyricsTextFormatter.Result result = LyricsPresentation.format("hello.");
        assertEquals("hello.", result.text());
    }

    @Test
    public void formatDelegatesWithCapitalizeAndStrip() {
        LyricsSettings.lyricsForceCapitalize.setValue(true);
        LyricsSettings.lyricsStripTrailingPunctuation.setValue(true);
        LyricsTextFormatter.Result result = LyricsPresentation.format("hello.");
        assertEquals("Hello", result.text());
    }

    @Test
    public void formatWithHanModePassesThrough() {
        // Under the mockable jar the ICU Transliterator is null, so Han chars pass through.
        LyricsSettings.lyricsHanForm.setValue(true);
        LyricsSettings.lyricsTranslationLanguage.setValue("zh-Hans");
        LyricsTextFormatter.Result result = LyricsPresentation.format("你好");
        assertEquals("你好", result.text());
        assertEquals(0, result.offset(0));
        assertEquals(1, result.offset(1));
        assertEquals(2, result.offset(2));
    }

    @Test
    public void formatWithHanTraditionalModePassesThrough() {
        LyricsSettings.lyricsHanForm.setValue(true);
        LyricsSettings.lyricsTranslationLanguage.setValue("zh-Hant");
        LyricsTextFormatter.Result result = LyricsPresentation.format("你好");
        assertEquals("你好", result.text());
    }

    // ── trackLabel / resetTrackCycle ──

    @Test
    public void trackLabelHidesVariantSegmentWithDefaultFormat() {
        // No version means the {v} segment is hidden, leaving "Title - Artist".
        assertEquals("Song - Artist", LyricsPresentation.trackLabel("Song", "Artist"));
    }

    @Test
    public void trackLabelMultiLineFormatReturnsFirstFrame() {
        LyricsSettings.lyricsMiniTrackFormat.setValue("{t}\n{a}");
        assertEquals("Song", LyricsPresentation.trackLabel("Song", "Artist"));
    }

    @Test
    public void trackLabelReturnsFirstFrameAfterReset() {
        LyricsSettings.lyricsMiniTrackFormat.setValue("{t}\n{a}");
        LyricsPresentation.resetTrackCycle();
        assertEquals("Song", LyricsPresentation.trackLabel("Song", "Artist"));
    }

    @Test
    public void trackLabelDifferentTrackReturnsFirstFrame() {
        LyricsSettings.lyricsMiniTrackFormat.setValue("{t}\n{a}");
        assertEquals("Song", LyricsPresentation.trackLabel("Song", "Artist"));
        // A different track produces different frames, so the cycle resets to the first.
        assertEquals("Other", LyricsPresentation.trackLabel("Other", "Artist"));
    }

    // ── miniLine ──

    @Test
    public void miniLineReturnsVocalText() {
        Lyrics lyrics = LyricsFixtures.synced(new LyricsLine(0, 5000, "hello world", List.of()));
        // selectionPosition = 1000 + 800 = 1800, inside the vocal; hidden :(x{n}): leaves a trailing space.
        assertEquals("hello world ", LyricsPresentation.miniLine(lyrics, 10000, 1000, "Song", "Artist"));
    }

    @Test
    public void miniLineKeepsPreviousLineAfterVocalEnds() {
        Lyrics lyrics = LyricsFixtures.synced(new LyricsLine(0, 2000, "hello", List.of()));
        // Past the vocal end, the previous line is kept; encapsulate leaves a trailing space.
        assertEquals("hello ", LyricsPresentation.miniLine(lyrics, 10000, 5000, "Song", "Artist"));
    }

    @Test
    public void miniLineReturnsInstrumentalDuringGap() {
        Lyrics lyrics = LyricsFixtures.synced(
                new LyricsLine(0, 2000, "hello", List.of()),
                new LyricsLine(5000, 7000, "world", List.of()));
        // Gap is [2000, 5000). Position 3000 → selectionPosition 3800 → instrumental frame 1.
        assertEquals("♪♪", LyricsPresentation.miniLine(lyrics, 10000, 3000, "Song", "Artist"));
    }

    @Test
    public void miniLineReturnsInstrumentalBeforeFirstLine() {
        Lyrics lyrics = LyricsFixtures.synced(new LyricsLine(5000, 7000, "hello", List.of()));
        // Gap is [0, 5000). Position 0 → selectionPosition 800 → instrumental frame 0.
        assertEquals("♪", LyricsPresentation.miniLine(lyrics, 10000, 0, "Song", "Artist"));
    }

    @Test
    public void miniLineReturnsNullForEmptyLyrics() {
        Lyrics empty = new Lyrics(List.of(), "TestProvider", false,
                null, null, null, null, null, null, null);
        assertNull(LyricsPresentation.miniLine(empty, 10000, 1000, "Song", "Artist"));
    }

    // ── setMainLineOnlyState ──

    @Test
    public void setMainLineOnlyStateShowsTranslation() {
        Lyrics lyrics = LyricsFixtures.synced(new LyricsLine(0, 5000, "hello", List.of()));
        List<String> translatedLines = List.of("translated text");
        LyricsPresentation.setMainLineOnlyState(true, false, translatedLines, null);
        // Translation replaces the text; hidden :(x{n}): leaves a trailing space.
        assertEquals("translated text ",
                LyricsPresentation.miniLine(lyrics, 10000, 1000, "Song", "Artist"));
    }

    @Test
    public void setMainLineOnlyStateFallsBackToOriginalWithoutTranslation() {
        Lyrics lyrics = LyricsFixtures.synced(new LyricsLine(0, 5000, "hello", List.of()));
        // translationOnly is true but the translation list is null → original text is shown.
        LyricsPresentation.setMainLineOnlyState(true, false, null, null);
        assertEquals("hello ", LyricsPresentation.miniLine(lyrics, 10000, 1000, "Song", "Artist"));
    }
}
