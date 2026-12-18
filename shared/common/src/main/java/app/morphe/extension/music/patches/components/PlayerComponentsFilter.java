package app.morphe.extension.music.patches.components;

import app.morphe.extension.music.settings.PlayerSettings;
import app.morphe.extension.shared.patches.components.Filter;
import app.morphe.extension.shared.patches.components.StringFilterGroup;

@SuppressWarnings({"FieldCanBeLocal", "unused"})
public final class PlayerComponentsFilter extends Filter {
    private final String COMMENT_COMPOSER_PATH = "comment_composer";
    private final String LYRICS_SHARE_BUTTON_PATH = "|CellType|ContainerType|button.";
    private final StringFilterGroup emojiPickerAndTimestamp;
    private final StringFilterGroup lyricsShare;

    public PlayerComponentsFilter() {
        final StringFilterGroup channelGuidelines = new StringFilterGroup(
                PlayerSettings.hideCommentChannelGuidelines,
                "channel_guidelines_entry_banner.",
                "community_guidelines."
        );
        lyricsShare = new StringFilterGroup(
                PlayerSettings.hideLyricsShareButton,
                "timed_lyrics."
        );

        addIdentifierCallbacks(channelGuidelines, lyricsShare);

        emojiPickerAndTimestamp = new StringFilterGroup(
                PlayerSettings.hideCommentTimestampAndEmojiButtons,
                "|CellType|ContainerType|ContainerType|ContainerType|ContainerType|ContainerType|"
        );

        addPathCallbacks(emojiPickerAndTimestamp);
    }

    @Override
    public boolean isFiltered(String path, String identifier, String allValue, byte[] buffer,
                              StringFilterGroup matchedGroup, FilterContentType contentType, int contentIndex) {
        if (matchedGroup == emojiPickerAndTimestamp && !path.startsWith(COMMENT_COMPOSER_PATH)) {
            return false;
        } else if (matchedGroup == lyricsShare && !path.contains(LYRICS_SHARE_BUTTON_PATH)) {
            return false;
        }

        return true;
    }
}
