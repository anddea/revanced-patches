/*
 * Copyright 2026 Morphe.
 * Adapted from the Morphe implementation by Arch and LisoUseInAIKyrios for RVX.
 * https://github.com/MorpheApp/morphe-patches/pull/5082
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.music.patches.applemusicartwork;

import android.content.Context;
import android.media.MediaMetadata;
import android.media.session.PlaybackState;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.Nullable;

import java.io.File;
import java.io.IOException;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import app.morphe.extension.music.settings.PlayerSettings;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.reseam.runtime.Export;

/**
 * Shows the animated album artwork of Apple Music over the player artwork.
 */
@SuppressWarnings("unused")
public final class AppleMusicArtworkPatch {

    private static final boolean ENABLED = PlayerSettings.appleMusicArtwork.getValue();

    private static final String CACHE_FOLDER_NAME = "apple_music_artwork";
    private static final int MAX_CACHED_ARTWORKS = 12;

    /**
     * Searches and downloads one artwork at a time.
     */
    private static final ExecutorService executor = new ThreadPoolExecutor(1, 1, 0, TimeUnit.MILLISECONDS,
            new ArrayBlockingQueue<>(1), new ThreadPoolExecutor.DiscardOldestPolicy());

    private static final class Song {
        final String title;
        final String artist;
        @Nullable
        final String album;
        final String key;

        Song(String title, String artist, @Nullable String album) {
            this.title = title;
            this.artist = artist;
            this.album = album;
            this.key = title.length() + ":" + title + artist.length() + ":" + artist + album;
        }

    }

    /**
     * Song that is played. Set on the main thread.
     */
    @Nullable
    private static volatile Song currentSong;

    private static volatile boolean musicPlaying;

    // Main thread only.

    /**
     * Downloaded artwork of the current song, or null if it has none or it is still searched.
     */
    @Nullable
    private static File artworkFile;

    /**
     * If the artwork of the current song already failed to play once.
     */
    private static boolean artworkRetried;
    private static int artworkVariant;

    private static WeakReference<ImageView> thumbnailRef = new WeakReference<>(null);

    private static WeakReference<AnimatedArtworkView> artworkViewRef = new WeakReference<>(null);

    /**
     * Injection point.
     *
     * @param thumbnail Artwork of the player.
     */
    @Export
    public static void setPlayerThumbnail(ImageView thumbnail) {
        if (!ENABLED) return;

        try {
            thumbnailRef = new WeakReference<>(thumbnail);
            updateArtworkView();
        } catch (Exception ex) {
            Logger.printException(() -> "setPlayerThumbnail failure", ex);
        }
    }

    /**
     * Injection point.
     */
    @Export
    public static void onSetMetadata(@Nullable MediaMetadata metadata) {
        if (!ENABLED || metadata == null) return;

        try {
            String title = getMetadataString(metadata, MediaMetadata.METADATA_KEY_TITLE);
            String artist = getMetadataString(metadata, MediaMetadata.METADATA_KEY_ARTIST);
            // The app also sets the metadata without the artist while a song plays.
            if (title == null || artist == null) return;

            Song song = new Song(title, artist, getMetadataString(metadata, MediaMetadata.METADATA_KEY_ALBUM));
            Utils.runOnMainThread(() -> setCurrentSong(song));
        } catch (Exception ex) {
            Logger.printException(() -> "onSetMetadata failure", ex);
        }
    }

    /**
     * Injection point.
     */
    @Export
    public static void onSetPlaybackState(@Nullable PlaybackState state) {
        if (!ENABLED || state == null) return;

        final int playbackState = state.getState();
        musicPlaying = playbackState == PlaybackState.STATE_PLAYING
                || playbackState == PlaybackState.STATE_BUFFERING;

        Utils.runOnMainThread(() -> {
            AnimatedArtworkView artworkView = artworkViewRef.get();
            if (artworkView != null) {
                artworkView.updatePlayback();
            }
        });
    }

    static boolean isMusicPlaying() {
        return musicPlaying;
    }

    @Nullable
    private static String getMetadataString(MediaMetadata metadata, String key) {
        String value = metadata.getString(key);
        if (value == null) return null;
        value = value.trim();
        return value.isEmpty() ? null : value;
    }

    private static void setCurrentSong(Song song) {
        Song previousSong = currentSong;
        if (previousSong != null && previousSong.key.equals(song.key)) return;

        currentSong = song;
        artworkFile = null;
        artworkRetried = false;
        artworkVariant = 0;
        updateArtworkView();

        executor.execute(() -> findArtwork(song, 0));
    }

    /**
     * Adds, replaces or removes the artwork view to match the current artwork and player.
     */
    private static void updateArtworkView() {
        ImageView thumbnail = thumbnailRef.get();
        File file = artworkFile;

        AnimatedArtworkView artworkView = artworkViewRef.get();
        if (artworkView != null && !artworkView.shows(thumbnail, file)) {
            artworkView.remove();
            artworkView = null;
        }

        if (artworkView == null && thumbnail != null && thumbnail.getParent() instanceof ViewGroup && file != null) {
            artworkView = AnimatedArtworkView.addAbove(thumbnail, file);
        }

        artworkViewRef = new WeakReference<>(artworkView);
    }

    /**
     * Called when the artwork view could not play its file.
     */
    static void onArtworkPlaybackError(AnimatedArtworkView artworkView) {
        if (artworkView != artworkViewRef.get()) return;

        artworkView.remove();
        artworkViewRef = new WeakReference<>(null);

        if (!artworkRetried) {
            artworkRetried = true;
            updateArtworkView();
            return;
        }

        Song song = currentSong;
        File file = artworkFile;
        artworkFile = null;
        if (song == null || file == null) return;

        final int nextVariant = artworkVariant + 1;
        executor.execute(() -> {
            file.delete();
            if (nextVariant < 3) findArtwork(song, nextVariant);
        });
    }

    private static void findArtwork(Song song, int variant) {
        try {
            if (song != currentSong) return;

            Context context = Utils.getContext();
            String songId = getSongId(song);
            File folder = new File(context.getCacheDir(), CACHE_FOLDER_NAME);
            File file = new File(folder, songId + "_" + variant + ".mp4");

            if (!file.exists()) {
                String playlistUrl = AppleMusicCatalog.findMotionArtwork(song.title, song.artist, song.album);
                if (playlistUrl == null) {
                    return;
                }
                if (song != currentSong) return;

                List<String> variantUrls = HlsDownloader.getVariantUrls(playlistUrl);
                if (variant >= variantUrls.size()) {
                    return;
                }

                if (!folder.isDirectory() && !folder.mkdirs()) {
                    throw new IOException("Could not create folder: " + folder);
                }
                HlsDownloader.download(variantUrls.get(variant), file);

                trimCache(folder);
            }

            Utils.runOnMainThread(() -> {
                if (song != currentSong) return;
                artworkFile = file;
                artworkVariant = variant;
                updateArtworkView();
            });
        } catch (Exception ex) {
            Logger.printDebug(() -> "Apple Music artwork lookup failed: " + ex.getClass().getSimpleName());
        }
    }

    private static String getSongId(Song song) throws NoSuchAlgorithmException {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(song.key.getBytes(StandardCharsets.UTF_8));
        StringBuilder builder = new StringBuilder(digest.length * 2);
        for (byte b : digest) {
            builder.append(Character.forDigit((b >> 4) & 0xF, 16));
            builder.append(Character.forDigit(b & 0xF, 16));
        }
        return builder.toString();
    }

    /**
     * Deletes the oldest artworks.
     */
    private static void trimCache(File folder) {
        File[] files = folder.listFiles();
        if (files == null || files.length <= MAX_CACHED_ARTWORKS) return;

        Arrays.sort(files, Comparator.comparingLong(File::lastModified));
        for (int i = 0, count = files.length - MAX_CACHED_ARTWORKS; i < count; i++) {
            files[i].delete();
        }
    }
}
