package app.morphe.extension.music.patches.misc;

import app.morphe.extension.shared.settings.SettingValues;
import app.morphe.extension.music.settings.MiscellaneousSettings;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import androidx.annotation.GuardedBy;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;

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
    private static volatile boolean automaticRedirectLaunched;

    @Nullable
    private static volatile PendingRedirect pendingRedirect;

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
        pendingRedirect = null;
        automaticRedirectLaunched = false;
        currentVideoId = videoId;
        PlaylistRequest.Song song = getSong(videoId);
        if (song != null && redirectType() == RedirectType.REDIRECT) openMusic(videoId, song.getVideoId(), RedirectType.REDIRECT);
    }

    /** Called by the lookup worker, regardless of whether the video-loaded hook ran first. */
    public static void onSongResolved(@NonNull String videoId, @NonNull PlaylistRequest.Song song) {
        if (!isEnabled()) return;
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

    // A tap can arrive while the album lookup is still running. Keep one gesture
    // for this playback and fall back to the native tap if no recording matches.
    private static final class PendingRedirect {
        final String videoId;
        final RedirectType trigger;
        final Runnable fallback;

        PendingRedirect(String videoId, RedirectType trigger, Runnable fallback) {
            this.videoId = videoId;
            this.trigger = trigger;
            this.fallback = fallback;
        }

        void complete(@Nullable PlaylistRequest.Song song) {
            if (pendingRedirect != this) return;
            pendingRedirect = null;
            if (!shouldRedirect(videoId, trigger)) return;
            if (song == null) fallback.run();
            else openMusic(videoId, song.getVideoId(), trigger);
        }
    }

    private static boolean openMusic(RedirectType trigger, Runnable fallback) {
        String videoId = VideoInformation.getVideoId();
        if (!shouldRedirect(videoId, trigger)) return false;

        PlaylistRequest request = PlaylistRequest.getRequestForVideoId(videoId);
        PlaylistRequest.Song song = getSong(videoId);
        if (song != null) {
            pendingRedirect = null;
            openMusic(videoId, song.getVideoId(), trigger);
            return true;
        }
        if (request == null) return false;
        PendingRedirect existing = pendingRedirect;
        if (existing != null && existing.videoId.equals(videoId) && existing.trigger == trigger) return true;

        PendingRedirect pending = new PendingRedirect(videoId, trigger, fallback);
        pendingRedirect = pending;
        VideoUtils.runOnBackgroundThread(() -> {
            PlaylistRequest.Song resolved = request.getSong();
            VideoUtils.runOnMainThread(() -> {
                if (PlaylistRequest.getRequestForVideoId(videoId) == request) pending.complete(resolved);
                else if (pendingRedirect == pending) pendingRedirect = null;
            });
        });
        return true;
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
                if (trigger == RedirectType.REDIRECT) {
                    if (automaticRedirectLaunched) return;
                    automaticRedirectLaunched = true;
                }
                isVideoLaunched = true;
                // Only newVideoLoaded can confirm that playback actually changed.
                VideoUtils.openInYouTubeMusic(songId);
                VideoUtils.runOnMainThreadDelayed(() -> isVideoLaunched = false, 3000);
            }, trigger == RedirectType.REDIRECT ? 1500 : 0);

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
                Runnable fallback = () -> original.onClick(v);
                if (!openMusic(RedirectType.ON_CLICK, fallback)) fallback.run();
            });
        }
        view.setOnLongClickListener(v -> openMusic(RedirectType.ON_LONG_CLICK, () -> {}));
        view.setOnTouchListener(new SwitchTouchListener(view,
                () -> isEnabled() && redirectType() == RedirectType.ON_LONG_CLICK));
    }

    // The draggable switch handles DOWN itself and calls performClick on UP (9.45).
    // Let it handle taps and drags, but consume the rest of a successful hold.
    static final class SwitchTouchListener implements View.OnTouchListener, Runnable {
        private final View view;
        private final BooleanSupplier enabled;
        private float startX, startY;
        private int slop;
        private boolean handled;

        SwitchTouchListener(View view, BooleanSupplier enabled) {
            this.enabled = enabled;
            this.view = view;
        }

        @Override
        public void run() {
            if (view.isEnabled() && view.isShown()) {
                view.cancelLongPress();
                handled = view.performLongClick();
            }
        }

        @Override
        public boolean onTouch(View v, MotionEvent event) {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                handled = false;
                view.removeCallbacks(this);
                if (enabled.getAsBoolean()) {
                    startX = event.getX();
                    startY = event.getY();
                    slop = ViewConfiguration.get(v.getContext()).getScaledTouchSlop();
                    view.postDelayed(this, ViewConfiguration.getLongPressTimeout());
                }
            } else if (action != MotionEvent.ACTION_MOVE
                    || Math.abs(event.getX() - startX) > slop
                    || Math.abs(event.getY() - startY) > slop) {
                view.removeCallbacks(this);
            }
            if (handled && (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL)) {
                view.setPressed(false);
            }
            return handled;
        }
    }

    /**
     * Injection point.
     */
    @Export
    public static boolean hideSnackBar() {
        return isEnabled() && isVideoLaunched;
    }

}
