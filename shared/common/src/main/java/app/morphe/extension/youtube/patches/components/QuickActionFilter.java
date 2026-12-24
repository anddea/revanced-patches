package app.morphe.extension.youtube.patches.components;

import app.morphe.extension.youtube.settings.PlayerFullscreenSettings;
import app.morphe.extension.youtube.settings.PlayerActionButtonsSettings;
import app.morphe.extension.shared.patches.components.ByteArrayFilterGroup;
import app.morphe.extension.shared.patches.components.ByteArrayFilterGroupList;
import app.morphe.extension.shared.patches.components.Filter;
import app.morphe.extension.shared.patches.components.StringFilterGroup;
import app.morphe.extension.shared.utils.StringTrieSearch;

@SuppressWarnings("unused")
public final class QuickActionFilter extends Filter {
    private static final String QUICK_ACTION_PATH = "quick_actions.e";
    private final StringTrieSearch bufferFilterPathExceptions = new StringTrieSearch();
    private final StringFilterGroup quickActionRule;

    private final StringFilterGroup bufferFilterPathRule;
    private final ByteArrayFilterGroupList bufferButtonsGroupList = new ByteArrayFilterGroupList();

    private final StringFilterGroup liveChatReplay;

    public QuickActionFilter() {
        quickActionRule = new StringFilterGroup(
                PlayerFullscreenSettings.hideQuickActions,
                QUICK_ACTION_PATH
        );
        addIdentifierCallbacks(quickActionRule);
        bufferFilterPathRule = new StringFilterGroup(
                null,
                "|ContainerType|button.e",
                "|fullscreen_video_action_button.e"
        );

        liveChatReplay = new StringFilterGroup(
                PlayerFullscreenSettings.hideLiveChatReplayButton,
                "live_chat_ep_entrypoint."
        );

        addIdentifierCallbacks(liveChatReplay);

        bufferFilterPathExceptions.addPatterns(
                "|like_button",
                "|dislike_button",
                "|comments_entry_point_button",
                "|save_to_playlist_button",
                "|overflow_menu_button",
                "|fullscreen_related_videos"
        );

        addPathCallbacks(
                new StringFilterGroup(
                        PlayerFullscreenSettings.hideQuickActionsLikeButton,
                        "|like_button"
                ),
                new StringFilterGroup(
                        PlayerFullscreenSettings.hideQuickActionsDislikeButton,
                        "|dislike_button"
                ),
                new StringFilterGroup(
                        PlayerFullscreenSettings.hideQuickActionsCommentButton,
                        "|comments_entry_point_button"
                ),
                new StringFilterGroup(
                        PlayerFullscreenSettings.hideQuickActionsSaveToPlaylistButton,
                        "|save_to_playlist_button"
                ),
                new StringFilterGroup(
                        PlayerFullscreenSettings.hideQuickActionsMoreButton,
                        "|overflow_menu_button"
                ),
                new StringFilterGroup(
                        PlayerFullscreenSettings.hideRelatedVideosOverlay,
                        "|fullscreen_related_videos"
                ),
                bufferFilterPathRule
        );

        bufferButtonsGroupList.addAll(
                new ByteArrayFilterGroup(
                        PlayerActionButtonsSettings.hideAskButton,
                        "yt_fill_experimental_spark",
                        "yt_fill_spark",
                        // Some fullscreen Ask buttons have no icon name.
                        "PAyouchat"
                ),
                new ByteArrayFilterGroup(
                        PlayerFullscreenSettings.hideQuickActionsCommentButton,
                        "yt_outline_experimental_text_bubble",
                        "yt_outline_message_bubble"
                ),
                new ByteArrayFilterGroup(
                        PlayerFullscreenSettings.hideQuickActionsLiveChatButton,
                        "yt_outline_experimental_bubble_stack",
                        "yt_outline_message_bubble_overlap"
                ),
                new ByteArrayFilterGroup(
                        PlayerFullscreenSettings.hideQuickActionsOpenMixPlaylistButton,
                        "yt_outline_experimental_mix",
                        "yt_outline_youtube_mix"
                ),
                new ByteArrayFilterGroup(
                        PlayerFullscreenSettings.hideQuickActionsOpenPlaylistButton,
                        "yt_outline_experimental_playlist",
                        "yt_outline_list_play_arrow"
                ),
                new ByteArrayFilterGroup(
                        PlayerFullscreenSettings.hideQuickActionsShareButton,
                        "yt_outline_experimental_share",
                        "yt_outline_share"
                )
        );
    }

    @Override
    public boolean isFiltered(String path, String identifier, String allValue, byte[] buffer,
                              StringFilterGroup matchedGroup, FilterContentType contentType, int contentIndex) {
        if (matchedGroup == liveChatReplay) {
            return true;
        }
        if (!path.startsWith(QUICK_ACTION_PATH)) {
            return false;
        }
        if (matchedGroup == quickActionRule) {
            return true;
        }
        if (matchedGroup == bufferFilterPathRule) {
            if (bufferFilterPathExceptions.matches(path)) {
                return false;
            }
            return bufferButtonsGroupList.check(buffer).isFiltered();
        }

        return true;
    }

    /**
     * v20.21 needs the direct component buffer to distinguish individual fullscreen quick actions.
     */
    @Override
    public boolean useModernFilterDataInLegacyBridge() {
        return true;
    }
}
