/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.extension.youtube.patches.components;

import app.morphe.extension.youtube.settings.PlayerCommentsSettings;
import app.morphe.extension.youtube.settings.FeedCategoryBarSettings;
import android.view.View;
import android.view.ViewGroup;

import java.util.regex.Pattern;

import app.morphe.extension.shared.patches.components.ByteArrayFilterGroup;
import app.morphe.extension.shared.patches.components.ByteArrayFilterGroupList;
import app.morphe.extension.shared.patches.components.Filter;
import app.morphe.extension.shared.patches.components.StringFilterGroup;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.StringTrieSearch;
import app.morphe.extension.youtube.innertube.NextResponseOuterClass.ChannelGuidelinesStateEntityPayload;
import app.morphe.extension.youtube.innertube.NextResponseOuterClass.NewElement;
import app.morphe.extension.youtube.shared.PlayerType;
import app.morphe.extension.youtube.utils.ExtendedUtils;
import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public final class CommentsFilter extends Filter {
    /**
     * Type of the entity that tells if the channel guidelines must be acknowledged before commenting.
     */
    private static final int CHANNEL_GUIDELINES_STATE_ENTITY_TYPE = 263;
    private static final String CHIP_BAR_PATH_PREFIX = "chip_bar.e";
    private static final String COMMENT_PATH = "|comment.e";
    private static final String COMMENT_COMPOSER_PATH = "comment_composer.e";
    private static final String COMMENT_ENTRY_POINT_TEASER_PATH = "comments_entry_point_teaser";
    private static final Pattern COMMENT_PREVIEW_TEXT_PATTERN = Pattern.compile("comments_entry_point_teaser.+ContainerType");
    private static final String FEED_VIDEO_PATH = "video_lockup_with_attachment";
    private static final String VIDEO_METADATA_CAROUSEL_PATH = "video_metadata_carousel.";
    private static final ByteArrayFilterGroup COMMENTS_CAROUSEL =
            new ByteArrayFilterGroup(null, VIDEO_METADATA_CAROUSEL_PATH);

    private final StringFilterGroup chipBar;
    private final StringFilterGroup commentsFilterBar;
    private final ByteArrayFilterGroup aiCommentsSummary;
    private final StringFilterGroup comments;
    private final StringFilterGroup commentComposer;
    private final StringFilterGroup commentComposerButtons;
    private final ByteArrayFilterGroupList commentComposerButtonsGroupList = new ByteArrayFilterGroupList();
    private final StringFilterGroup commentsPreviewDots;
    private final StringFilterGroup emojiButton;
    private final StringFilterGroup gifsAndImages;
    private final StringFilterGroup previewCommentText;
    private final StringFilterGroup timestampButton;
    private final StringTrieSearch exceptions = new StringTrieSearch();

    private static StringFilterGroup previewGroup(boolean preserveSize, String... paths) {
        return new StringFilterGroup(PlayerCommentsSettings.hidePreviewComment, paths) {
            @Override
            public boolean isEnabled() {
                return super.isEnabled() && PlayerCommentsSettings.hidePreviewCommentType.getValue() == preserveSize;
            }
        };
    }

    public CommentsFilter() {
        exceptions.addPatterns("macro_markers_list_item");

        final StringFilterGroup aiChatSummary = new StringFilterGroup(
                PlayerCommentsSettings.hideAiChatSummary,
                "live_chat_summary_banner"
        );

        chipBar = new StringFilterGroup(
                PlayerCommentsSettings.hideAiCommentsSummary,
                "chip_bar."
        );

        commentsFilterBar = new StringFilterGroup(
                FeedCategoryBarSettings.hideCategoryBarInComments,
                CHIP_BAR_PATH_PREFIX
        );

        aiCommentsSummary = new ByteArrayFilterGroup(
                null,
                "yt_fill_spark"
        );

        final StringFilterGroup channelGuidelines = new StringFilterGroup(
                PlayerCommentsSettings.hideChannelGuidelines,
                "channel_guidelines_entry_banner",
                "community_guidelines",
                "sponsorships_comments_upsell",
                "viewer_engagement_message"
        );

        comments = new StringFilterGroup(
                null,
                VIDEO_METADATA_CAROUSEL_PATH,
                "_comments",
                "teaser_carousel_with_controller"
        );

        final StringFilterGroup commentsByMembers = new StringFilterGroup(
                PlayerCommentsSettings.hideCommentsByMembers,
                "sponsorships_comments_header.",
                "sponsorships_comments_footer."
        );

        commentComposer = new StringFilterGroup(
                null,
                COMMENT_COMPOSER_PATH
        );

        commentComposerButtons = new StringFilterGroup(
                null,
                "|ContainerType|ContainerType|ContainerType|ContainerType|",
                "composer_main_action_button.e"
        );

        commentComposerButtonsGroupList.addAll(
                new ByteArrayFilterGroup(
                        PlayerCommentsSettings.hideCommentsCreateAShortButton,
                        "composer_short_creation_button.e"
                ),
                new ByteArrayFilterGroup(
                        PlayerCommentsSettings.hideCommentsThanksButton,
                        "super_thanks_button.e"
                )
        );

        var createAShortButton = new StringFilterGroup(
                PlayerCommentsSettings.hideCommentsCreateAShortButton,
                "composer_short_creation_button.e"
        );

        gifsAndImages = new StringFilterGroup(
                PlayerCommentsSettings.hideCommentsGifsAndImages,
                "comment_image_attachment.e"
        );

        emojiButton = new StringFilterGroup(
                PlayerCommentsSettings.hideCommentsEmojiAndTimestampButtons,
                "id.comment.quick_emoji.button"
        );

        timestampButton = new StringFilterGroup(
                PlayerCommentsSettings.hideCommentsEmojiAndTimestampButtons,
                "composer_timestamp_button"
        );

        final StringFilterGroup liveChatMessages = new StringFilterGroup(
                PlayerCommentsSettings.hideLiveChatMessages,
                "live_chat_text_message",
                "viewer_engagement_message" // message about poll, not poll itself
        );

        final StringFilterGroup previewComment = previewGroup(false,
                COMMENT_ENTRY_POINT_TEASER_PATH,
                "comments_entry_point_simplebox"
        );

        commentsPreviewDots = previewGroup(false,
                VIDEO_METADATA_CAROUSEL_PATH
        );

        previewCommentText = previewGroup(true,
                COMMENT_ENTRY_POINT_TEASER_PATH
        );

        var thanksButton = new StringFilterGroup(
                PlayerCommentsSettings.hideCommentsThanksButton,
                "super_thanks_button.e"
        );

        addIdentifierCallbacks(channelGuidelines);

        addPathCallbacks(
                aiChatSummary,
                chipBar,
                commentsFilterBar,
                comments,
                commentsByMembers,
                commentComposer,
                commentComposerButtons,
                commentsPreviewDots,
                createAShortButton,
                emojiButton,
                gifsAndImages,
                liveChatMessages,
                previewComment,
                previewCommentText,
                thanksButton,
                timestampButton
        );
    }

    @Override
    public boolean isFiltered(String path, String identifier, String allValue, byte[] buffer,
                              StringFilterGroup matchedGroup, FilterContentType contentType, int contentIndex) {
        if (exceptions.matches(path))
            return false;

        if (matchedGroup == commentComposer) {
            return emojiButton.check(allValue).isFiltered();
        }

        if (matchedGroup == commentComposerButtons) {
            if (!ExtendedUtils.IS_20_31_OR_GREATER) {
                return false;
            }
            return commentComposerButtonsGroupList.check(buffer).isFiltered();
        }

        if (matchedGroup == gifsAndImages) {
            // Only posted comments and replies, not the attachment preview in the composer.
            return path.contains(COMMENT_PATH);
        }

        if (matchedGroup == timestampButton) {
            return path.startsWith(COMMENT_COMPOSER_PATH);
        } else if (matchedGroup == chipBar) {
            // Playlist sort button uses same components and must only filter if the player is opened.
            return PlayerType.getCurrent().isMaximizedOrFullscreen()
                    && aiCommentsSummary.check(buffer).isFiltered();
        } else if (matchedGroup == commentsFilterBar) {
            return FeedCategoryBarSettings.hideCategoryBarInComments.getValue()
                    && PlayerType.getCurrent().isMaximizedOrFullscreen();
        } else if (matchedGroup == comments) {
            if (path.startsWith(FEED_VIDEO_PATH)) {
                return PlayerCommentsSettings.hideCommentsSectionInHomeFeed.getValue();
            } else return PlayerCommentsSettings.hideCommentsSection.getValue();
        } else if (matchedGroup == commentsPreviewDots) {
            return path.contains("carousel_header") &&
                            // Old action buttons layout.
                            (path.endsWith("|ContainerType|ContainerType|ContainerType|")
                            // New action buttons layout.
                            || path.contains("|dot_indicator.e"));
        } else if (matchedGroup == previewCommentText) {
            return COMMENT_PREVIEW_TEXT_PATTERN.matcher(path).find();
        }

        return true;
    }

    /**
     * Injection point.
     */
    @Export
    public static void hideInComments(View view) {
        if (view == null || !FeedCategoryBarSettings.hideCategoryBarInComments.getValue()) {
            return;
        }

        if (PlayerType.getCurrent().isMaximizedOrFullscreen()) {
            ViewGroup.LayoutParams lp = view.getLayoutParams();
            if (lp != null) {
                lp.height = 0;
                view.setLayoutParams(lp);
            }
            view.setVisibility(View.GONE);
        }
    }

    /**
     * Injection point.
     * <p>
     * The channel guidelines and the Community Guidelines are shown in a sheet that must be
     * acknowledged before the comment composer opens, as long as the state entity of the channel
     * requires it. The state is changed as if they are acknowledged already, so the composer and
     * the reply buttons open at once.
     *
     * @param tag Wire tag of the payload in its mutation. Its field number is the type of the entity.
     */
    @Export
    public static byte[] hideGuidelinesSheet(int tag, byte[] payload) {
        if (tag >>> 3 != CHANNEL_GUIDELINES_STATE_ENTITY_TYPE
                || !PlayerCommentsSettings.hideChannelGuidelines.getValue()) {
            return payload;
        }

        try {
            var state = ChannelGuidelinesStateEntityPayload.parseFrom(payload);
            if (state.getShouldRequireViewerAck()) {
                Logger.printDebug(() -> "Hiding guidelines sheet of: " + state.getKey());
                return state.toBuilder().setShouldRequireViewerAck(false).build().toByteArray();
            }
        } catch (Exception ex) {
            Logger.printException(() -> "hideGuidelinesSheet failure", ex);
        }

        return payload;
    }

    /**
     * Injection point.
     * Matches carousel titles exactly or by substring, like the account and feed flyout filters.
     * Substring matching remains the default so existing filter lists keep their behavior.
     */
    @Export
    public static byte[] onCommentsLoaded(byte[] bytes) {
        if (!PlayerCommentsSettings.hideCommentsCarousel.getValue()) {
            return bytes;
        }

        String rawFilterText = PlayerCommentsSettings.hideCommentsCarouselFilterStrings.getValue();
        if (rawFilterText.isBlank()) {
            return bytes;
        }

        // This hook receives every element, including payloads outside our partial schema.
        // Only attempt to decode elements that can contain the comments' carousel.
        if (bytes == null || !COMMENTS_CAROUSEL.check(bytes).isFiltered()) {
            return bytes;
        }

        String[] commentsCarouselFilterStrings = rawFilterText.split("\\n");
        boolean matchContains = PlayerCommentsSettings.hideCommentsCarouselFilterType.getValue();

        try {
            var newElement = NewElement.parseFrom(bytes).toBuilder();
            var identifier = newElement.getProperties().getIdentifierProperties().getIdentifier();
            if (!identifier.contains(VIDEO_METADATA_CAROUSEL_PATH)) {
                return bytes;
            }

            var type = newElement.getType().toBuilder();
            var componentType = type.getComponentType().toBuilder();
            var model = componentType.getModel().toBuilder();
            var videoMetadataCarouselModel = model.getVideoMetadataCarouselModel().toBuilder();
            var data = videoMetadataCarouselModel.getData().toBuilder();
            var carouselTitleDatasList = data.getCarouselTitleDatasList();
            if (carouselTitleDatasList.size() != data.getCarouselItemDatasCount()) {
                Logger.printDebug(() -> "Skipping comments carousel with mismatched titles and items");
                return bytes;
            }
            boolean modified = false;

            for (int i = carouselTitleDatasList.size() - 1; i > -1; i--) {
                String title = carouselTitleDatasList.get(i).getTitle();
                Logger.printDebug(() -> "comments title: " + title);

                for (String filter : commentsCarouselFilterStrings) {
                    if (!filter.isEmpty() && (matchContains ? title.contains(filter) : title.equals(filter))) {
                        data.removeCarouselItemDatas(i);
                        data.removeCarouselTitleDatas(i);
                        modified = true;
                        break;
                    }
                }
            }

            if (modified) {
                videoMetadataCarouselModel.clearData();
                videoMetadataCarouselModel.setData(data.build());

                model.clearVideoMetadataCarouselModel();
                model.setVideoMetadataCarouselModel(videoMetadataCarouselModel.build());

                componentType.clearModel();
                componentType.setModel(model.build());

                type.clearComponentType();
                type.setComponentType(componentType.build());

                newElement.clearType();
                newElement.setType(type.build());

                return newElement.build().toByteArray();
            }
        } catch (Exception ex) {
            Logger.printException(() -> "Failed to parse newElement", ex);
        }

        return bytes;
    }
}
