package app.morphe.extension.youtube.patches.player;

import androidx.annotation.Nullable;

/** The ID and title from the same foreground player response on 21.13. */
final class NativeMinimalTitle {
    private final String videoId;
    private final String title;

    NativeMinimalTitle(String videoId, @Nullable String title) {
        this.videoId = videoId;
        this.title = title == null ? "" : title;
    }

    static final class Display {
        private String shownId = "";
        private String shownTitle = "";
        private String previousTitle = "";

        /** Returns null to leave native or restored text alone, or empty to clear stale text. */
        @Nullable
        String update(String id, @Nullable NativeMinimalTitle response, CharSequence text) {
            boolean switched = !id.equals(shownId);
            if (switched) {
                previousTitle = shownTitle;
                shownTitle = "";
                shownId = id;
            }
            boolean stale = !previousTitle.isEmpty() && previousTitle.contentEquals(text)
                    && !previousTitle.equals(shownTitle);
            if (!id.isEmpty() && response != null && id.equals(response.videoId)
                    && !response.title.isEmpty()) {
                if (stale || MinimalTitleText.needsWrite(response.title, id, shownTitle, shownId, text)) {
                    shownTitle = response.title;
                    return shownTitle;
                }
            } else if (stale || (switched && !previousTitle.isEmpty() && text.length() != 0)) {
                return "";
            }
            return null;
        }
    }
}
