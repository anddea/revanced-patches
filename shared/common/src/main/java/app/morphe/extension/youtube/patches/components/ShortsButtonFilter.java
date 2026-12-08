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

import app.morphe.extension.youtube.settings.ShortsSettings;
import app.morphe.extension.youtube.settings.ShortsPlayerComponentsSuggestedActionsSettings;
import app.morphe.extension.youtube.settings.ShortsPlayerComponentsAnimationFeedbackSettings;
import app.morphe.extension.youtube.settings.ShortsPlayerComponentsActionButtonsSettings;
import app.reseam.runtime.Export;

import app.morphe.extension.youtube.settings.ShortsPlayerComponentsSettings;
import static app.morphe.extension.youtube.utils.ExtendedUtils.IS_20_22_OR_GREATER;

import org.apache.commons.lang3.StringUtils;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.protobuf.MessageLite;
import java.util.List;
import app.morphe.extension.youtube.patches.utils.ProtoNode;
import com.facebook.litho.ComponentHost;
import com.facebook.litho.TextContent;
import java.util.ArrayDeque;
import app.morphe.extension.shared.utils.Logger;

import app.morphe.extension.shared.patches.components.ByteArrayFilterGroup;
import app.morphe.extension.shared.patches.components.ByteArrayFilterGroupList;
import app.morphe.extension.shared.patches.components.Filter;
import app.morphe.extension.shared.patches.components.StringFilterGroup;
import app.morphe.extension.shared.patches.components.StringFilterGroupList;

@SuppressWarnings({"deprecation", "unused"})
public final class ShortsButtonFilter extends Filter {
    /**
     * If the Short whose page is created shows the bar below it, such as the comment bar.
     */
    private static volatile boolean shortShowsBottomActionBar;

    /**
     * Injection point.
     * Called with the configuration of a Shorts page right before its navigation bar mode is read.
     */
    @Export
    public static void setReelWatchConfig(@Nullable MessageLite config) {
        boolean showsBottomActionBar = false;
        if (ShortsPlayerComponentsSettings.hideShortsPreviewComment.getValue() && config != null) {
            try {
                List<ProtoNode> fields = ProtoNode.parse(config.toByteArray());
                if (fields != null) {
                    // Field 8 holds the bar below the Short, its field 1 turns the bar on.
                    ProtoNode enabled = ProtoNode.field(ProtoNode.message(fields, 8), 1);
                    showsBottomActionBar = enabled != null && Long.valueOf(1).equals(enabled.getVarint());
                }
            } catch (Exception ex) {
                Logger.printException(() -> "setReelWatchConfig failure", ex);
            }
        }
        shortShowsBottomActionBar = showsBottomActionBar;
    }

    /**
     * Injection point.
     * <p>
     * The Shorts opened from a channel show the comment bar below them instead of the navigation bar.
     * When the comment bar is hidden, the navigation bar is kept.
     *
     * @param original The navigation bar mode: 1 shows it, 2 hides it,
     *                 3 hides it if the Short fits the screen without it.
     */
    @Export
    public static int getNavigationBarMode(int original) {
        if (shortShowsBottomActionBar && (original == 2 || original == 3)) {
            return 1;
        }
        return original;
    }


    /**
     * Injection point.
     * <p>
     * The container of the bar below a Short keeps its height when the bar is hidden,
     * such as the comment bar hidden by "Hide preview comment", so the Short is shown above an empty bar.
     * The container is hidden while it shows nothing.
     */
    @Export
    public static void hideEmptyBottomActionBar(View container) {
        try {
            if (!ShortsPlayerComponentsSettings.hideShortsPreviewComment.getValue() || container == null) {
                return;
            }
            ViewTreeObserver.OnPreDrawListener listener = () -> {
                try {
                    if (container.getVisibility() != View.VISIBLE) {
                        return true;
                    }
                    // A text or a view other than an empty Litho host, such as the bar of another feature.
                    // A Litho host without children or texts is what is left of a hidden bar.
                    ArrayDeque<View> views = new ArrayDeque<>();
                    views.add(container);
                    while (!views.isEmpty()) {
                        View view = views.poll();
                        if (view.getVisibility() != View.VISIBLE) {
                            continue;
                        }
                        if (view instanceof ComponentHost host) {
                            TextContent textContent = host.getTextContent();
                            if (textContent != null && !textContent.getTextItems().isEmpty()) {
                                return true;
                            }
                        } else if (!(view instanceof ViewGroup)) {
                            return true;
                        }
                        if (view instanceof ViewGroup group) {
                            for (int i = 0, count = group.getChildCount(); i < count; i++) {
                                views.add(group.getChildAt(i));
                            }
                        }
                    }
                    container.setVisibility(View.GONE);
                    // Not drawn with the empty bar.
                    return false;
                } catch (Exception ex) {
                    Logger.printException(() -> "Bottom action bar check failure", ex);
                }
                return true;
            };
            container.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override
                public void onViewAttachedToWindow(@NonNull View view) {
                    view.getViewTreeObserver().addOnPreDrawListener(listener);
                }

                @Override
                public void onViewDetachedFromWindow(@NonNull View view) {
                    view.getViewTreeObserver().removeOnPreDrawListener(listener);
                }
            });
            if (container.isAttachedToWindow()) {
                container.getViewTreeObserver().addOnPreDrawListener(listener);
            }
        } catch (Exception ex) {
            Logger.printException(() -> "hideEmptyBottomActionBar failure", ex);
        }
    }


    private static final String REEL_CHANNEL_BAR_PATH = "reel_channel_bar.";
    private static final String REEL_LIVE_HEADER_PATH = "immersive_live_header.";
    /**
     * For paid promotion label and subscribe button that appears in the channel bar.
     */
    private static final String REEL_METAPANEL_PATH = "reel_metapanel.e";
    private static final String REEL_PLAYER_OVERLAY_PATH = "reel_player_overlay.e";

    private static final String SHORTS_PAUSED_STATE_BUTTON_PATH = "|ScrollableContainerType|ContainerType|button.e";

    private final StringFilterGroup autoDubbedLabel;
    private final StringFilterGroup subscribeButton;
    private final StringFilterGroup joinButton;
    private final StringFilterGroup pausedOverlayButtons;
    private final StringFilterGroup lensPausedState;
    private final ByteArrayFilterGroup pausedStateButtonElement = new ByteArrayFilterGroup(null, "button.e");
    private static final String SHORTS_PAUSED_STATE_CAROUSEL_PATH = "|reel_carousel.";
    private static final String SHORTS_PAUSED_STATE_SCROLLER_PATH_END = "|ScrollableContainerType|";
    private final StringFilterGroup metaPanelButton;
    private final ByteArrayFilterGroupList pausedOverlayButtonsGroupList = new ByteArrayFilterGroupList();

    private final StringFilterGroup suggestedAction;
    private final ByteArrayFilterGroupList suggestedActionsGroupList = new ByteArrayFilterGroupList();

    private final StringFilterGroup actionButton;
    private final ByteArrayFilterGroupList videoActionButtonGroupList = new ByteArrayFilterGroupList();
    private final StringFilterGroup shortsActionBar;
    private final StringFilterGroup shortsActionButton;
    private final StringFilterGroupList shortsActionButtonGroupList = new StringFilterGroupList();

    private final ByteArrayFilterGroup useThisSoundButton = new ByteArrayFilterGroup(
            ShortsPlayerComponentsSuggestedActionsSettings.hideShortsUseThisSoundButton,
            "yt_outline_experimental_camera_",
            "yt_outline_camera"
    );

    public ShortsButtonFilter() {
        StringFilterGroup floatingButton = new StringFilterGroup(
                ShortsSettings.hideShortsFloatingButton,
                "floating_action_button"
        );

        addIdentifierCallbacks(floatingButton);

        pausedOverlayButtons = new StringFilterGroup(
                null,
                "shorts_paused_state"
        );

        // Ported from Lavin: the standalone Lens pill has no child button path.
        lensPausedState = new StringFilterGroup(null, "lens_paused_state");

        StringFilterGroup channelBar = new StringFilterGroup(
                ShortsPlayerComponentsSettings.hideShortsChannelBar,
                REEL_CHANNEL_BAR_PATH
        );

        StringFilterGroup videoLinkLabel = new StringFilterGroup(
                ShortsPlayerComponentsSettings.hideShortsVideoLinkLabel,
                "reel_multi_format_link"
        );

        StringFilterGroup videoTitle = new StringFilterGroup(
                ShortsPlayerComponentsSettings.hideShortsVideoTitle,
                "shorts_video_title_item"
        );

        StringFilterGroup reelSoundMetadata = new StringFilterGroup(
                ShortsPlayerComponentsSettings.hideShortsSoundMetadataLabel,
                "reel_sound_metadata"
        );

        StringFilterGroup soundButton = new StringFilterGroup(
                ShortsPlayerComponentsActionButtonsSettings.hideShortsSoundButton,
                "reel_pivot_button"
        );

        StringFilterGroup infoPanel = new StringFilterGroup(
                ShortsPlayerComponentsSettings.hideShortsInfoPanel,
                "shorts_info_panel_overview"
        );

        StringFilterGroup stickers = new StringFilterGroup(
                ShortsPlayerComponentsSettings.hideShortsStickers,
                "stickers_layer.",
                "product_sticker."
        );

        StringFilterGroup liveHeader = new StringFilterGroup(
                ShortsPlayerComponentsSettings.hideShortsLiveHeader,
                "immersive_live_header"
        );

        StringFilterGroup livePreview = new StringFilterGroup(
                ShortsPlayerComponentsSettings.hideShortsLivePreview,
                // Can be removed in the future if a way to disable live Shorts is found.
                "live_preview_page_vm."
        );

        StringFilterGroup previewComment = new StringFilterGroup(
                ShortsPlayerComponentsSettings.hideShortsPreviewComment,
                // Comment box preview that appears on Shorts.
                "participation_bar."
        );

        StringFilterGroup shortsCommentsPanel = new StringFilterGroup(
                ShortsPlayerComponentsSettings.hideShortsCommentsPanel,
                "participation_composer"
        );

        StringFilterGroup likeButton = new StringFilterGroup(
                ShortsPlayerComponentsActionButtonsSettings.hideShortsLikeButton,
                "shorts_like_button.",
                "reel_like_button.",
                "reel_like_toggled_button."
        );

        StringFilterGroup saveButton = new StringFilterGroup(
                ShortsPlayerComponentsActionButtonsSettings.hideShortsSaveButton,
                "reel_save_button.e"
        );

        autoDubbedLabel = new StringFilterGroup(
                ShortsPlayerComponentsSettings.hideShortsAutoDubbedLabel,
                "badge."
        );

        metaPanelButton = new StringFilterGroup(
                null,
                "|ContainerType|button."
        );

        joinButton = new StringFilterGroup(
                ShortsPlayerComponentsSettings.hideShortsJoinButton,
                "sponsor_button"
        );

        subscribeButton = new StringFilterGroup(
                ShortsPlayerComponentsSettings.hideShortsSubscribeButton,
                "subscribe_button"
        );

        actionButton = new StringFilterGroup(
                null,
                "reel_action_button.",
                "shorts_video_action_button."
        );

        StringFilterGroup likeFountain = new StringFilterGroup(
                ShortsPlayerComponentsAnimationFeedbackSettings.disableShortsLikeButtonFountainAnimation,
                "like_fountain."
        );

        shortsActionBar = new StringFilterGroup(
                null,
                "shorts_action_bar.",
                "reel_action_bar."
        );

        shortsActionButton = new StringFilterGroup(
                null,
                // Can be any of:
                // button.eml
                // shorts_video_action_button.eml
                // reel_action_button.eml
                // reel_pivot_button.eml
                "button.",
                "shorts_video_action_button.",
                "reel_action_button.",
                "reel_pivot_button."
        );

        suggestedAction = new StringFilterGroup(
                null,
                "suggested_action.e",
                "suggested_action_inner."
        );

        if (IS_20_22_OR_GREATER) {
            addPathCallbacks(
                    suggestedAction, joinButton, subscribeButton, metaPanelButton,
                    pausedOverlayButtons, lensPausedState, autoDubbedLabel, channelBar, videoLinkLabel,
                    videoTitle, reelSoundMetadata, infoPanel, liveHeader, livePreview,
                    previewComment, soundButton, stickers, likeButton, saveButton, shortsCommentsPanel,
                    likeFountain, shortsActionBar
            );
        } else {
            addPathCallbacks(
                    suggestedAction, actionButton, joinButton, subscribeButton, metaPanelButton,
                    pausedOverlayButtons, lensPausedState, autoDubbedLabel, channelBar, videoLinkLabel,
                    videoTitle, reelSoundMetadata, infoPanel, liveHeader, livePreview,
                    previewComment, soundButton, stickers, likeButton, saveButton, shortsCommentsPanel,
                    likeFountain, shortsActionBar
            );
        }

        //
        // Action buttons
        //
        if (!IS_20_22_OR_GREATER) {
            videoActionButtonGroupList.addAll(
                    new ByteArrayFilterGroup(
                            ShortsPlayerComponentsActionButtonsSettings.hideShortsCommentsButton,
                            "ic_right_comment",
                            "reel_comment_button",
                            "youtube_shorts_comment_outline"
                    ),
                    new ByteArrayFilterGroup(
                            ShortsPlayerComponentsActionButtonsSettings.hideShortsShareButton,
                            "ic_right_share",
                            "reel_share_button",
                            "youtube_shorts_share_outline"
                    ),
                    new ByteArrayFilterGroup(
                            ShortsPlayerComponentsActionButtonsSettings.hideShortsRemixButton,
                            "ic_remix_filled",
                            "reel_remix_button",
                            "youtube_shorts_remix_outline"
                    ),
                    new ByteArrayFilterGroup(
                            ShortsPlayerComponentsAnimationFeedbackSettings.disableShortsLikeButtonFountainAnimation,
                            "shorts_like_fountain"
                    )
            );
        }

        shortsActionButtonGroupList.addAll(
                new StringFilterGroup(
                        ShortsPlayerComponentsActionButtonsSettings.hideShortsCommentsButton,
                        "id.reel_comment_button"
                ),
                new StringFilterGroup(
                        ShortsPlayerComponentsActionButtonsSettings.hideShortsShareButton,
                        "id.reel_share_button"
                ),
                new StringFilterGroup(
                        ShortsPlayerComponentsActionButtonsSettings.hideShortsRemixButton,
                        "id.reel_remix_button"
                )
        );

        //
        // Paused overlay buttons.
        //
        pausedOverlayButtonsGroupList.addAll(
                new ByteArrayFilterGroup(
                        ShortsPlayerComponentsSettings.hideShortsLensButton,
                        "id.ui.shorts_paused_state.lens_button",
                        "yt_outline_google_lens_",
                        "yt_outline_experimental_google_lens_",
                        "yt_outline_lens_"
                ),
                new ByteArrayFilterGroup(
                        ShortsPlayerComponentsSettings.hideShortsTrendsButton,
                        "id.ui.shorts_paused_state.trends_button",
                        "yt_outline_experimental_trending_",
                        "yt_outline_fire_"
                ),
                new ByteArrayFilterGroup(
                        ShortsPlayerComponentsSettings.hideShortsShoppingButton,
                        "yt_outline_experimental_bag_",
                        "yt_outline_bag_"
                )
        );

        //
        // Suggested actions.
        //
        suggestedActionsGroupList.addAll(
                new ByteArrayFilterGroup(
                        ShortsPlayerComponentsSuggestedActionsSettings.hideShortsTaggedProducts,
                        // Product buttons show pictures of the products, and does not have any unique icons to identify.
                        // Instead, use a unique identifier found in the buffer.
                        "PAproduct_listZ"
                ),
                new ByteArrayFilterGroup(
                        ShortsPlayerComponentsSettings.hideShortsPreviewComment,
                        // Preview comment that can popup while a Short is playing.
                        // Uses no bundled icons, and instead the users profile photo is shown.
                        "shorts-comments-panel"
                ),
                new ByteArrayFilterGroup(
                        ShortsPlayerComponentsSuggestedActionsSettings.hideShortsShopButton,
                        "yt_outline_experimental_bag_",
                        "yt_outline_bag_"
                ),
                new ByteArrayFilterGroup(
                        ShortsPlayerComponentsSuggestedActionsSettings.hideShortsLocationButton,
                        "yt_outline_experimental_location_point_",
                        "yt_outline_location_point_"
                ),
                new ByteArrayFilterGroup(
                        ShortsPlayerComponentsSuggestedActionsSettings.hideShortsSaveMusicButton,
                        "yt_outline_experimental_list_add_",
                        "yt_outline_list_add_",
                        "yt_outline_bookmark_"
                ),
                new ByteArrayFilterGroup(
                        ShortsPlayerComponentsSuggestedActionsSettings.hideShortsSearchSuggestionsButton,
                        "yt_outline_experimental_search_",
                        "yt_outline_search_"
                ),
                new ByteArrayFilterGroup(
                        ShortsPlayerComponentsSuggestedActionsSettings.hideShortsBuySuperThanksButton,
                        "yt_outline_experimental_dollar_sign_heart_",
                        "yt_outline_dollar_sign_heart_"
                ),
                new ByteArrayFilterGroup(
                        ShortsPlayerComponentsSuggestedActionsSettings.hideShortsUseThisTemplateButton,
                        "yt_outline_experimental_template_add",
                        "yt_outline_template_add"
                ),
                new ByteArrayFilterGroup(
                        ShortsPlayerComponentsSuggestedActionsSettings.hideShortsGreenScreenButton,
                        "greenscreen_temp",
                        "shorts_green_screen"
                ),
                new ByteArrayFilterGroup(
                        ShortsPlayerComponentsSuggestedActionsSettings.hideShortsHashtagButton,
                        "yt_outline_experimental_hashtag_",
                        "yt_outline_hashtag"
                ),
                new ByteArrayFilterGroup(
                        ShortsPlayerComponentsSuggestedActionsSettings.hideShortsNewPostsButton,
                        "yt_outline_experimental_box_pencil",
                        "yt_outline_box_pencil"
                ),
                useThisSoundButton
        );
    }

    private boolean isEverySuggestedActionFilterEnabled() {
        for (ByteArrayFilterGroup group : suggestedActionsGroupList)
            if (!group.isEnabled()) return false;

        return true;
    }

    private boolean isActionBarButtonFiltered(String path, String buttonIdentity) {
        return shortsActionButton.check(path).isFiltered()
                && shortsActionButtonGroupList.check(buttonIdentity).isFiltered();
    }

    // Adapted from lavinhoque33 (Lavin), 2026: retain neighboring paused overlay buttons.
    private static boolean isPausedStateScrollerPath(String path) {
        return StringUtils.contains(path, SHORTS_PAUSED_STATE_CAROUSEL_PATH)
                && StringUtils.endsWith(path, SHORTS_PAUSED_STATE_SCROLLER_PATH_END);
    }

    /**
     * One element of the scroller holds the buffer of every button, and filtering it hides the whole row.
     * Only the buffer of a single button, which has one button element, is searched.
     */
    private boolean holdsOnePausedStateButton(byte[] bytes) {
        int first = pausedStateButtonElement.check(bytes).getMatchedIndex();

        return first >= 0 && pausedStateButtonElement.check(bytes, first + 1).getMatchedIndex() < 0;
    }

    private boolean isPausedStateFiltered(String path, byte[] buffer) {
        if (ShortsPlayerComponentsSettings.hideShortsPausedOverlayButtons.getValue()) {
            return true;
        }

        if (StringUtils.contains(path, SHORTS_PAUSED_STATE_BUTTON_PATH)) {
            return pausedOverlayButtonsGroupList.check(buffer).isFiltered();
        }

        // The elements inside a button are already covered by the button.
        if (!isPausedStateScrollerPath(path)) {
            return false;
        }

        byte[] bytes = buffer;

        return holdsOnePausedStateButton(bytes) && pausedOverlayButtonsGroupList.check(bytes).isFiltered();
    }

    @Override
    public boolean isFiltered(String path, String identifier, String allValue, byte[] buffer,
                              StringFilterGroup matchedGroup, FilterContentType contentType, int contentIndex) {
        if (matchedGroup == subscribeButton || matchedGroup == joinButton || matchedGroup == autoDubbedLabel) {
            // Selectively filter to avoid false positive filtering of other subscribe/join buttons.
            return StringUtils.startsWithAny(
                    path,
                    REEL_CHANNEL_BAR_PATH,
                    REEL_LIVE_HEADER_PATH,
                    REEL_METAPANEL_PATH,
                    REEL_PLAYER_OVERLAY_PATH
            );
        }

        if (matchedGroup == metaPanelButton) {
            return StringUtils.startsWithAny(path, REEL_METAPANEL_PATH, REEL_PLAYER_OVERLAY_PATH)
                    && useThisSoundButton.check(buffer).isFiltered();
        }

        // Video action buttons (like, dislike, comment, share, remix) have the same path.
        if (matchedGroup == actionButton) {
            return videoActionButtonGroupList.check(buffer).isFiltered();
        }

        if (matchedGroup == shortsActionBar) {
            return isActionBarButtonFiltered(path, identifier);
        }

        if (matchedGroup == suggestedAction) {
            if (isEverySuggestedActionFilterEnabled()) {
                return true;
            }
            // Suggested actions can be at the start or in the middle of a path.
            return suggestedActionsGroupList.check(buffer).isFiltered();
        }

        if (matchedGroup == lensPausedState) {
            return ShortsPlayerComponentsSettings.hideShortsLensButton.getValue()
                    || ShortsPlayerComponentsSettings.hideShortsPausedOverlayButtons.getValue();
        }

        if (matchedGroup == pausedOverlayButtons) {
            return isPausedStateFiltered(path, buffer);
        }

        return true;
    }

    @Override
    public boolean isFiltered(Object contextSource, String identifier, String accessibility, String path, byte[] buffer,
                              StringFilterGroup matchedGroup, FilterContentType contentType, int contentIndex) {
        if (matchedGroup == subscribeButton || matchedGroup == joinButton || matchedGroup == autoDubbedLabel) {
            // Selectively filter to avoid false positive filtering of other subscribe/join buttons.
            return StringUtils.startsWithAny(
                    path,
                    REEL_CHANNEL_BAR_PATH,
                    REEL_LIVE_HEADER_PATH,
                    REEL_METAPANEL_PATH,
                    REEL_PLAYER_OVERLAY_PATH
            );
        }

        if (matchedGroup == metaPanelButton) {
            return StringUtils.startsWithAny(path, REEL_METAPANEL_PATH, REEL_PLAYER_OVERLAY_PATH)
                    && useThisSoundButton.check(buffer).isFiltered();
        }

        if (matchedGroup == shortsActionBar) {
            return isActionBarButtonFiltered(path, accessibility);
        }

        if (matchedGroup == suggestedAction) {
            if (isEverySuggestedActionFilterEnabled()) {
                return true;
            }
            // Suggested actions can be at the start or in the middle of a path.
            return suggestedActionsGroupList.check(buffer).isFiltered();
        }

        if (matchedGroup == lensPausedState) {
            return ShortsPlayerComponentsSettings.hideShortsLensButton.getValue()
                    || ShortsPlayerComponentsSettings.hideShortsPausedOverlayButtons.getValue();
        }

        if (matchedGroup == pausedOverlayButtons) {
            return isPausedStateFiltered(path, buffer);
        }

        return true;
    }
}
