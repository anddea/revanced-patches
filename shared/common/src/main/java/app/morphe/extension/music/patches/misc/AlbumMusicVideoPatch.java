package app.morphe.extension.music.patches.misc;

import app.morphe.extension.shared.settings.SettingValues;
import app.morphe.extension.music.settings.MiscellaneousSettings;
import android.view.View;

import androidx.annotation.GuardedBy;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

import app.morphe.extension.music.patches.misc.requests.PlaylistRequest;
import app.morphe.extension.music.patches.lyrics.LyricsManager;
import app.morphe.extension.music.shared.VideoInformation;
import app.morphe.extension.music.utils.VideoUtils;
import app.morphe.extension.shared.utils.Logger;
import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public class AlbumMusicVideoPatch {

    public enum RedirectType {
        REDIRECT,
        ON_CLICK,
        ON_LONG_CLICK
    }

    private static boolean isEnabled() {
        return MiscellaneousSettings.disableMusicVideoInAlbum.getValue()
                && !MiscellaneousSettings.playAlbumSongs.getValue();
    }

    private static RedirectType redirectType() {
        return SettingValues.enumValue(MiscellaneousSettings.disableMusicVideoInAlbumRedirectType, RedirectType.class);
    }

    private static final String YOUTUBE_MUSIC_ALBUM_PREFIX = "OLAK";

    private static volatile boolean isVideoLaunched = false;

    @NonNull
    private static volatile String currentVideoId = "";

    @GuardedBy("itself")
    private static final Map<String, String> lastVideoIds = new LinkedHashMap<>() {
        private static final int NUMBER_OF_LAST_VIDEO_IDS_TO_TRACK = 10;

        @Override
        protected boolean removeEldestEntry(Map.Entry eldest) {
            return size() > NUMBER_OF_LAST_VIDEO_IDS_TO_TRACK;
        }
    };

    /** Album metadata keyed by the music-video id the player exposes. */
    @GuardedBy("itself")
    private static final Map<String, PlaylistRequest.Song> lastSongs = new LinkedHashMap<>() {
        private static final int NUMBER_OF_LAST_VIDEO_IDS_TO_TRACK = 10;

        @Override
        protected boolean removeEldestEntry(Map.Entry eldest) {
            return size() > NUMBER_OF_LAST_VIDEO_IDS_TO_TRACK;
        }
    };

    /**
     * Injection point.
     */
    @Export
    public static void newPlayerResponse(@NonNull String videoId, @NonNull String playlistId, final int playlistIndex) {
        if (!isEnabled()) {
            return;
        }
        if (!playlistId.startsWith(YOUTUBE_MUSIC_ALBUM_PREFIX)) {
            return;
        }

        // Fetch.
        PlaylistRequest.fetchRequestIfNeeded(videoId, playlistId);
    }

    /**
     * Injection point.
     */
    @Export
    public static void newVideoLoaded(@NonNull String videoId) {
        if (!isEnabled()) {
            return;
        }
        if (currentVideoId.equals(videoId)) {
            return;
        }
        currentVideoId = videoId;
        PlaylistRequest.Song song = getSong(videoId);
        if (song != null && redirectType() == RedirectType.REDIRECT) openMusic(videoId, song.getVideoId(), RedirectType.REDIRECT);
    }

    /** Called by the lookup worker, regardless of whether the video-loaded hook ran first. */
    public static void onSongResolved(@NonNull String videoId, @NonNull PlaylistRequest.Song song) {
        if (!isEnabled()) return;
        synchronized (lastVideoIds) {
            lastVideoIds.put(videoId, song.getVideoId());
        }
        synchronized (lastSongs) {
            lastSongs.put(videoId, song);
        }
        LyricsManager.onAlbumSongResolved(videoId);
        if (currentVideoId.equals(videoId) && redirectType() == RedirectType.REDIRECT) {
            openMusic(videoId, song.getVideoId(), RedirectType.REDIRECT);
        }
    }

    /**
     * Returns album metadata already resolved for a music-video id.
     *
     * <p>The lyrics manager uses this non-blocking accessor on the main thread. The request itself
     * is populated by the lookup worker when the album recording is resolved.
     */
    @Nullable
    public static PlaylistRequest.Song getSong(@NonNull String videoId) {
        synchronized (lastSongs) {
            return lastSongs.get(videoId);
        }
    }

    /**
     * Injection point.
     */
    private static boolean openMusic() {
        if (isEnabled() && redirectType() == RedirectType.ON_CLICK) {
            try {
                String videoId = VideoInformation.getVideoId();
                synchronized (lastVideoIds) {
                    String songId = lastVideoIds.get(videoId);
                    if (songId != null) {
                        openMusic(videoId, songId, RedirectType.ON_CLICK);
                        return true;
                    }
                }
            } catch (Exception ex) {
                Logger.printException(() -> "openMusic failure", ex);
            }
        }
        return false;
    }

    /** Rechecked when the delayed action runs, so a mode change cancels an old request. */
    static boolean shouldRedirect(String sourceVideoId, RedirectType trigger) {
        return isEnabled() && redirectType() == trigger && sourceVideoId.equals(currentVideoId)
                && sourceVideoId.equals(VideoInformation.getVideoId());
    }

    private static void openMusic(@NonNull String sourceVideoId, @NonNull String songId, RedirectType trigger) {
        try {
            VideoUtils.runOnMainThreadDelayed(() -> {
                // A lookup or tap can complete after the user has moved to another track or mode.
                if (!shouldRedirect(sourceVideoId, trigger)) return;
                isVideoLaunched = true;
                currentVideoId = songId;
                VideoUtils.openInYouTubeMusic(songId);
                VideoUtils.runOnMainThreadDelayed(() -> isVideoLaunched = false, 3000);
            }, 1500);

        } catch (Exception ex) {
            Logger.printException(() -> "openMusic failure", ex);
        }
    }

    /**
     * Injection point.
     */
    @Export
    public static void installAudioVideoSwitchListeners(View view, @Nullable View.OnClickListener original) {
        // Synthetic listener classes are shared with other controls on 9.45. Wrap this view only.
        if (original != null) {
            view.setOnClickListener(v -> {
                if (!openMusic()) original.onClick(v);
            });
        }
        view.setOnLongClickListener(v -> {
            if (!isEnabled() || redirectType() != RedirectType.ON_LONG_CLICK) return false;
            try {
                String videoId = VideoInformation.getVideoId();
                synchronized (lastVideoIds) {
                    String songId = lastVideoIds.get(videoId);
                    if (songId == null) return false;
                    openMusic(videoId, songId, RedirectType.ON_LONG_CLICK);
                    return true;
                }
            } catch (Exception ex) {
                Logger.printException(() -> "onLongClickListener failure", ex);
                return false;
            }
        });
    }

    /**
     * Injection point.
     */
    @Export
    public static boolean hideSnackBar() {
        return isEnabled() && isVideoLaunched;
    }

}
