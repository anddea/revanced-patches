/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2269
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.music.patches.lyrics;

import android.media.MediaMetadata;
import android.media.session.PlaybackState;

import app.morphe.extension.music.patches.lyrics.LockScreenLyrics;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public final class LyricsPatch {

    private LyricsPatch() {
    }

    /**
     * Injection point.
     */
    @Export
    public static void onSetMetadata(MediaMetadata metadata) {
        try {
            LyricsManager.getInstance().onSetMetadata(metadata);
        } catch (Exception ex) {
            Logger.printException(() -> "onSetMetadata failure", ex);
        }
    }

    /**
     * Injection point. Immediately freezes word-sync when MedialibPlayer pauses audio.
     */
    @Export
    public static void onPauseVideo() {
        Utils.runOnMainThreadNowOrLater(() -> {
            try {
                LyricsManager.getInstance().onPauseVideo();
            } catch (Exception ex) {
                Logger.printException(() -> "onPauseVideo failure", ex);
            }
        });
    }

    /**
     * Injection point. Immediately resumes word-sync when MedialibPlayer resumes audio.
     */
    @Export
    public static void onPlayVideo() {
        Utils.runOnMainThreadNowOrLater(() -> {
            try {
                LyricsManager.getInstance().onPlayVideo();
            } catch (Exception ex) {
                Logger.printException(() -> "onPlayVideo failure", ex);
            }
        });
    }

    /**
     * Injection point.
     */
    @Export
    public static void onSetPlaybackState(PlaybackState playbackState) {
        try {
            LyricsManager.getInstance().onSetPlaybackState(playbackState);
        } catch (Exception ex) {
            Logger.printException(() -> "onSetPlaybackState failure", ex);
        }
        try {
            LockScreenLyrics.onPlaybackState(playbackState);
        } catch (Exception ex) {
            Logger.printException(() -> "onSetPlaybackState lock screen failure", ex);
        }
    }
}
