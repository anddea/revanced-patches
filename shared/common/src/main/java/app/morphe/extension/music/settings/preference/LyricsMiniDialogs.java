/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/4002
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.music.settings.preference;

import app.morphe.extension.music.settings.MusicSettingsStrings;
import static app.morphe.extension.music.settings.preference.LyricsFieldsDialog.text;

import android.content.Context;
import android.text.InputType;
import android.widget.EditText;

import app.morphe.extension.music.settings.LyricsSettings;
import app.morphe.extension.shared.utils.Utils;
import app.reseam.runtime.Export;

/**
 * The miniplayer and MediaSession lyrics rows that edit several values in one dialog: the track
 * format with the artist timings, and the line length limits.
 */
public final class LyricsMiniDialogs {

    private static final int MAX_CHAR_LIMIT = 10000;

    private LyricsMiniDialogs() {
    }

    @Export
    public static void showTrackFormat(Context context) {
        LyricsFieldsDialog dialog = new LyricsFieldsDialog(context);
        EditText template = dialog.addInput(MusicSettingsStrings.INSTANCE.getMorpheMusicLyricsMiniTrackFormatSummary(),
                LyricsSettings.lyricsMiniTrackFormat.getValue(),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        template.setSingleLine(false);
        template.setMinLines(3);
        template.setMaxLines(6);
        EditText minimum = dialog.addNumberInput(MusicSettingsStrings.INSTANCE.getMorpheMusicLyricsMiniArtistMinLabel(),
                Integer.parseInt(LyricsSettings.lyricsMiniArtistMinMs.getValue()), false);
        EditText maximum = dialog.addNumberInput(MusicSettingsStrings.INSTANCE.getMorpheMusicLyricsMiniArtistMaxLabel(),
                Integer.parseInt(LyricsSettings.lyricsMiniArtistMaxMs.getValue()), false);
        dialog.addNoteLabel(MusicSettingsStrings.INSTANCE.getMorpheMusicLyricsMiniArtistTimingExplanation());
        dialog.show(MusicSettingsStrings.INSTANCE.getMorpheMusicLyricsMiniTrackFormatTitle(), () -> {
            final int min;
            final int max;
            try {
                min = Integer.parseInt(text(minimum));
                max = Integer.parseInt(text(maximum));
            } catch (NumberFormatException ex) {
                Utils.showToastShort(MusicSettingsStrings.INSTANCE.getMorpheMusicLyricsMiniArtistTimingInvalid());
                return;
            }
            if (min < 0 || max <= 0 || max < min) {
                Utils.showToastShort(MusicSettingsStrings.INSTANCE.getMorpheMusicLyricsMiniArtistTimingInvalid());
                return;
            }
            LyricsSettings.lyricsMiniArtistMinMs.setValue(String.valueOf(min));
            LyricsSettings.lyricsMiniArtistMaxMs.setValue(String.valueOf(max));
            LyricsSettings.lyricsMiniTrackFormat.setValue(template.getText().toString());
        }, () -> {
            LyricsSettings.lyricsMiniTrackFormat.reset();
            LyricsSettings.lyricsMiniArtistMinMs.reset();
            LyricsSettings.lyricsMiniArtistMaxMs.reset();
        });
    }

    @Export
    public static void showLineLimits(Context context) {
        LyricsFieldsDialog dialog = new LyricsFieldsDialog(context);
        EditText lyrics = dialog.addNumberInput(MusicSettingsStrings.INSTANCE.getMorpheMusicLyricsMiniLineLimitsLyrics(),
                Integer.parseInt(LyricsSettings.lyricsMiniCharLimit.getValue()), false);
        EditText artist = dialog.addNumberInput(MusicSettingsStrings.INSTANCE.getMorpheMusicLyricsMiniLineLimitsArtist(),
                Integer.parseInt(LyricsSettings.lyricsMiniArtistCharLimit.getValue()), false);
        EditText weight = dialog.addNumberInput(MusicSettingsStrings.INSTANCE.getMorpheMusicLyricsMiniLineLimitsWeight(),
                Float.parseFloat(LyricsSettings.lyricsMiniFullWidthMultiplier.getValue()), true);
        dialog.show(MusicSettingsStrings.INSTANCE.getMorpheMusicLyricsMiniLineLimitsTitle(), () -> {
            final int lyricLimit;
            final int artistLimit;
            final float multiplier;
            try {
                lyricLimit = Integer.parseInt(text(lyrics));
                artistLimit = Integer.parseInt(text(artist));
                multiplier = Float.parseFloat(text(weight));
            } catch (NumberFormatException ex) {
                Utils.showToastShort(MusicSettingsStrings.INSTANCE.getMorpheMusicLyricsMiniLineLimitsInvalid());
                return;
            }
            if (!isValidLimit(lyricLimit) || !isValidLimit(artistLimit)
                    || !Float.isFinite(multiplier) || multiplier <= 0) {
                Utils.showToastShort(MusicSettingsStrings.INSTANCE.getMorpheMusicLyricsMiniLineLimitsInvalid());
                return;
            }
            LyricsSettings.lyricsMiniCharLimit.setValue(String.valueOf(lyricLimit));
            LyricsSettings.lyricsMiniArtistCharLimit.setValue(String.valueOf(artistLimit));
            LyricsSettings.lyricsMiniFullWidthMultiplier.setValue(String.valueOf(multiplier));
        }, () -> {
            LyricsSettings.lyricsMiniCharLimit.reset();
            LyricsSettings.lyricsMiniArtistCharLimit.reset();
            LyricsSettings.lyricsMiniFullWidthMultiplier.reset();
        });
    }

    private static boolean isValidLimit(int limit) {
        return limit >= 0 && limit <= MAX_CHAR_LIMIT;
    }
}
