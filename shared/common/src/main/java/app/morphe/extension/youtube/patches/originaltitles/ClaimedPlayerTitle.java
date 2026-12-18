/*
 * Copyright (C) 2026 lavinhoque33
 * Licensed under the GNU General Public License v3.0.
 * Written by lavinhoque33, 2026-12-10.
 */

package app.morphe.extension.youtube.patches.originaltitles;

import androidx.annotation.Nullable;

/**
 * A title that was written to a player title view by code that knows which video it is the title of, such as
 * the Minimal miniplayer, which writes it while the video is starting.
 * <p>
 * The player title views are watched by {@link RestoreOriginalTitlesPatch}, which has to guess the video of a
 * text it did not write itself and takes the last opened video, and that is still the video that ended while a
 * video starts on its own. A claimed title is replaced by the title of the video that claimed it instead.
 */
final class ClaimedPlayerTitle {
    final String videoId;
    private final String title;

    ClaimedPlayerTitle(String videoId, String title) {
        this.videoId = videoId;
        this.title = title;
    }

    /**
     * @return The video of the text if it is the claimed title, or if YouTube emptied the view that shows it,
     *         which is where the claimed title is shown again. Null if the text is of another video.
     */
    @Nullable
    String videoIdOf(CharSequence text) {
        return text.length() == 0 || title.contentEquals(text) ? videoId : null;
    }
}
