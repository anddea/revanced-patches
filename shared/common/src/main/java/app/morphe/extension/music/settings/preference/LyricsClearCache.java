/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3851
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.music.settings.preference;

import app.morphe.extension.music.settings.MusicSettingsStrings;

import android.content.Context;
import android.view.WindowManager;

import androidx.annotation.Nullable;

import java.util.Locale;

import app.morphe.extension.music.patches.lyrics.LyricsCache;
import app.morphe.extension.shared.settings.BaseAppSettings;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.shared.ui.CustomDialog;
import app.reseam.runtime.Export;
import app.reseam.runtime.Reseam;

/**
 * The stored lyrics are in the app's own files, so a cache clear no longer reclaims them and this
 * is the only way to. Clearing app data would take the reading dictionaries with it.
 */
public final class LyricsClearCache {
    @Nullable
    private static volatile String summary;

    /**
     * Measuring thousands of files is too slow for the main thread, so the row shows the size
     * from the last measure while a new one runs, and the size it finds once it is known.
     */
    @Nullable
    @Export
    public static String summary() {
        Utils.runOnBackgroundThread(LyricsClearCache::measure);
        return summary;
    }

    private static void measure() {
        final String measured = MusicSettingsStrings.INSTANCE.revancedMusicLyricsClearCacheSummary(megabytes(LyricsCache.size()));
        if (measured.equals(summary)) return;
        summary = measured;
        Utils.runOnMainThread(() -> Reseam.bundle(BaseAppSettings.debug.getBundle()).refreshRows());
    }

    @Export
    public static void show(Context context) {
        // Thousands of files can be stored, so the size is measured off the main thread.
        Utils.runOnBackgroundThread(() -> {
            final String size = megabytes(LyricsCache.size());
            Utils.runOnMainThread(() -> {
                try {
                    CustomDialog.create(context,
                            MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsClearCacheTitle(),
                            MusicSettingsStrings.INSTANCE.revancedMusicLyricsClearCacheSummary(size),
                            null,
                            null,
                            LyricsClearCache::clear,
                            () -> { },
                            null,
                            null,
                            true).first.show();
                } catch (WindowManager.BadTokenException ex) {
                    Logger.printException(() -> "Could not show the clear cache dialog", ex);
                }
            });
        });
    }

    /** Thousands of files can be stored, so they are deleted off the main thread. */
    private static void clear() {
        Utils.runOnBackgroundThread(() -> {
            final String freed = megabytes(LyricsCache.clear());
            measure();
            Utils.runOnMainThread(() -> Utils.showToastShort(MusicSettingsStrings.INSTANCE.revancedMusicLyricsClearCacheDone(freed)));
        });
    }

    /** A byte count too long to read at a glance. */
    private static String megabytes(long bytes) {
        return String.format(Locale.getDefault(), "%.1f", bytes / (1024.0 * 1024.0));
    }
}
