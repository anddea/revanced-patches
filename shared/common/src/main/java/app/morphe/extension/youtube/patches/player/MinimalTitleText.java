/*
 * Copyright (C) 2026 lavinhoque33
 * Licensed under the GNU General Public License v3.0.
 * Written by lavinhoque33, 2026-12-10.
 */

package app.morphe.extension.youtube.patches.player;

import android.view.View;

import androidx.annotation.Nullable;

import app.morphe.extension.youtube.shared.LoadedVideoMetadata;

/**
 * Decides what the title view of the Minimal bar has to be given, so the bar keeps showing the title of the
 * current video while YouTube writes to the same view.
 * <p>
 * The title view is also written by YouTube's own pipeline and, when titles are replaced, by
 * {@code RestoreOriginalTitlesPatch}, so it can legitimately hold another text than the title of the video.
 * A text that is there is therefore left alone, and a new title is written once. Only a view that was emptied
 * after the title was written, which is what YouTube does while it switches videos, is written again, and so is
 * a title whose video was not known when it was written.
 */
final class MinimalTitleText {
    private MinimalTitleText() {
    }

    /**
     * @param title        The title of the current video.
     * @param videoId      The id of the current video, or empty if not known.
     * @param shownTitle   The title last written to the view, or null if none was.
     * @param shownVideoId The id of the video the shown title was written for, or null if none was.
     * @param viewText     What the view shows now.
     */
    static boolean needsWrite(String title, String videoId, @Nullable String shownTitle,
                              @Nullable String shownVideoId, @Nullable CharSequence viewText) {
        // Older players supply their own title and have no title metadata hook.
        if (title.isEmpty()) return false;
        if (!title.equals(shownTitle)) return true;

        // The title is written again for the video it belongs to, as the title replacing it is the one of that video.
        final boolean videoChanged = !videoId.isEmpty() && !videoId.equals(shownVideoId);

        return videoChanged || viewText == null || viewText.length() == 0;
    }

    /**
     * The player loads the response of videos that do not play yet, such as the video that follows by itself, and
     * Shorts overwrite the title of the video that keeps playing in the bar, so the title and the channel that
     * were loaded last can be of any video. The bar takes the ones of the video that plays, and nothing while
     * a Short is open or while the video that plays is a Short, whose title is not the one of the bar.
     *
     * @param shortsOpen     If the Shorts player is open.
     * @param playingVideoId The id of the video that plays, or empty if not known.
     * @param loaded         The title and the channel of the videos that were loaded.
     * @return What the response of the video that plays says about it, or null if the bar keeps what it shows.
     */
    @Nullable
    static LoadedVideoMetadata.Entry metadataOfBarVideo(boolean shortsOpen, String playingVideoId,
                                                        LoadedVideoMetadata loaded) {
        if (shortsOpen || playingVideoId.isEmpty() || loaded.isShort(playingVideoId)) return null;

        return loaded.get(playingVideoId);
    }

    /**
     * @param hidden  If the title is hidden by the settings, which also keeps YouTube from showing it again.
     * @param title   The title of the current video.
     * @param current The visibility of the view now.
     * @return The visibility the view has to have. A title that is not known does not change it.
     */
    static int visibilityFor(boolean hidden, String title, int current) {
        if (hidden) return View.GONE;

        return title.isEmpty() ? current : View.VISIBLE;
    }
}
