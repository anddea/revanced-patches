/*
 * Copyright 2026 Morphe.
 * Adapted for the Reseam RVX workspace, 2026-12-10.
 * https://github.com/MorpheApp/morphe-patches/pull/4891
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.music.patches.casting;

import android.media.AudioManager;
import android.media.AudioTrack;
import android.media.MediaMetadata;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.view.View;

import androidx.annotation.Nullable;

import java.nio.ByteBuffer;

import app.morphe.extension.music.settings.CastingSettings;
import app.morphe.extension.shared.utils.Logger;

@SuppressWarnings("unused")
public final class CastingPatch {

    /**
     * Set while the Google Cast entry of the speaker sheet clicks the Cast button.
     */
    private static boolean openingCastDialog;

    private CastingPatch() {
    }

    /**
     * Injection point.
     *
     * @param isAvailable If Cast devices are available.
     * @return If the Cast buttons are shown.
     */
    @app.reseam.runtime.Export
    public static boolean isCastButtonAvailable(boolean isAvailable) {
        return isAvailable || CastingSettings.enabled.getValue();
    }

    /**
     * Injection point.
     *
     * @return If the click was handled and the Cast dialog of the app must not open.
     */
    @app.reseam.runtime.Export
    public static boolean onCastButtonClick(View castButton) {
        try {
            if (!showsSpeakerSheetOnClick()) {
                return false;
            }

            SpeakerBottomSheet.show(castButton);
            return true;
        } catch (Exception ex) {
            Logger.printException(() -> "onCastButtonClick failure", ex);
            return false;
        }
    }

    /**
     * If a Cast button click now shows the speaker sheet instead of the Cast dialog.
     */
    @app.reseam.runtime.Export
    public static boolean showsSpeakerSheetOnClick() {
        return CastingSettings.enabled.getValue() && !openingCastDialog;
    }

    /**
     * If the current Cast button click comes from the Google Cast entry of the speaker sheet.
     * Crossfade shows its casting disclaimer in between, and must click through the same way.
     */
    @app.reseam.runtime.Export
    public static boolean isOpeningCastDialog() {
        return openingCastDialog;
    }

    /**
     * If the phone audio is streamed to a speaker. The phone is muted then, and only one
     * player's audio is streamed, so Crossfade turns itself off like when casting.
     */
    @app.reseam.runtime.Export
    public static boolean isStreamingToSpeaker() {
        return CastingSettings.enabled.getValue() && SpeakerManager.isConnected();
    }

    /**
     * Opens the Cast dialog of the app.
     */
    @app.reseam.runtime.Export
    public static void openCastDialog(View castButton) {
        openingCastDialog = true;
        try {
            castButton.performClick();
        } finally {
            openingCastDialog = false;
        }
    }

    /**
     * Injection point. Replaces the AudioTrack write of the ExoPlayer audio sink.
     */
    @app.reseam.runtime.Export
    public static int writeAudio(AudioTrack track, ByteBuffer buffer, int sizeInBytes, int writeMode) {
        if (!SpeakerManager.isConnected()) {
            return track.write(buffer, sizeInBytes, writeMode);
        }

        final int position = buffer.position();
        final int written = track.write(buffer, sizeInBytes, writeMode);
        if (written > 0) {
            try {
                ByteBuffer audio = buffer.duplicate();
                audio.position(position);
                audio.limit(position + written);
                SpeakerManager.onAudioWritten(track, audio);
            } catch (Exception ex) {
                Logger.printException(() -> "writeAudio failure", ex);
            }
        }
        return written;
    }

    /**
     * Injection point. Replaces the AudioTrack volume change of the ExoPlayer audio sink.
     */
    @app.reseam.runtime.Export
    public static int setVolume(AudioTrack track, float volume) {
        if (!CastingSettings.enabled.getValue()) {
            return track.setVolume(volume);
        }

        return track.setVolume(SpeakerManager.onPlayerVolume(track, volume));
    }

    /**
     * Injection point.
     */
    @app.reseam.runtime.Export
    public static boolean deferAudioFocusChange(AudioManager.OnAudioFocusChangeListener listener, int focusChange) {
        return SpeakerManager.deferAudioFocusChange(listener, focusChange);
    }

    /**
     * Injection point.
     */
    @app.reseam.runtime.Export
    public static void onSetMetadata(MediaSession session, @Nullable MediaMetadata metadata) {
        if (!CastingSettings.enabled.getValue()) {
            return;
        }

        try {
            SpeakerManager.onMetadata(session, metadata);
        } catch (Exception ex) {
            Logger.printException(() -> "onSetMetadata failure", ex);
        }
    }

    /**
     * Injection point.
     */
    @app.reseam.runtime.Export
    public static void onSetPlaybackState(PlaybackState state) {
        if (!CastingSettings.enabled.getValue()) {
            return;
        }

        try {
            SpeakerManager.onPlaybackState(state);
        } catch (Exception ex) {
            Logger.printException(() -> "onSetPlaybackState failure", ex);
        }
    }
}
