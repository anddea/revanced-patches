/*
 * Copyright (C) 2024-2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 * - inotia00 (https://github.com/inotia00)
 *
 * Licensed under the GNU General Public License v3.0.
 *
 * ------------------------------------------------------------------------
 * GPLv3 Section 7 – Additional Terms & Attribution Requirements
 * ------------------------------------------------------------------------
 *
 * This file contains substantial original work by the author(s) listed above.
 *
 * In accordance with Section 7 of the GNU General Public License v3.0,
 * the following additional terms apply to this file:
 *
 * 1. Source Credit Preservation (Section 7(b)): This specific copyright notice
 *    and the list of original authors above must be preserved in any copy
 *    or derivative work. You may add your own copyright notice below it,
 *    but you may not remove the original one.
 *
 * 2. Origin & Modification Marking (Section 7(c)): Modified versions must be
 *    clearly marked as such (e.g., by adding a "Modified by" line or a new
 *    copyright notice) and must not be misrepresented as the original work.
 *
 * 3. Version Control Attribution (Section 7(b)): Any ports or substantial
 *    modifications must retain historical authorship credit in version control
 *    systems (e.g., Git), listing original author(s) appropriately and
 *    modifiers as committers or co-authors.
 *
 * 4. User Interface Attribution (Section 7(b)): Any works containing or
 *    derived from this material must maintain a visible credit or
 *    acknowledgment to the original author(s) within the application's
 *    user interface (e.g., in an "About" or "Credits" section).
 */

package app.morphe.extension.youtube.patches.components;

import app.morphe.extension.youtube.settings.ReturnYouTubeDislikeSettings;
import app.morphe.extension.youtube.settings.PlayerActionButtonsSettings;
import static app.morphe.extension.youtube.utils.ExtendedUtils.IS_20_22_OR_GREATER;

import androidx.annotation.GuardedBy;
import androidx.annotation.NonNull;

import com.google.protobuf.MessageLite;

import java.lang.ref.WeakReference;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;

import app.morphe.extension.shared.patches.components.ByteArrayFilterGroup;
import app.morphe.extension.shared.patches.components.ByteArrayFilterGroupList;
import app.morphe.extension.shared.patches.components.Filter;
import app.morphe.extension.shared.patches.components.StringFilterGroup;
import app.morphe.extension.shared.patches.components.StringFilterGroupList;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.innertube.NextResponseOuterClass.ActionButtons;
import app.morphe.extension.youtube.innertube.NextResponseOuterClass.NewElement;
import app.morphe.extension.youtube.innertube.NextResponseOuterClass.SecondaryContents;
import app.morphe.extension.youtube.innertube.NextResponseOuterClass.SingleColumnWatchNextResults;
import app.morphe.extension.youtube.patches.components.VideoActionBarButtons.ActionButton;
import app.morphe.extension.youtube.shared.VideoInformation;
import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public final class ActionButtonsFilter extends Filter {
    /**
     * The last watch next responses that were read, compared by identity. The app parses a response it
     * keeps again, after 'Hide related videos' and the 'Classic Two-Rows' action bar changed it in place.
     * The serialized size of the response saved by the first read is then wrong, so it cannot be serialized.
     * Synchronized on itself.
     */
    private static final WeakReference<?>[] readWatchNextResponses = new WeakReference<?>[8];
    private static int readWatchNextResponseIndex;

    private static final EnumSet<ActionButton> hiddenButtons = EnumSet.noneOf(ActionButton.class);

    static {
        if (!PlayerActionButtonsSettings.hideActionButtonIndex.getValue()) {
            if (PlayerActionButtonsSettings.hideAskButton.getValue()) hiddenButtons.add(ActionButton.ASK);
            if (PlayerActionButtonsSettings.hideClipButton.getValue()) hiddenButtons.add(ActionButton.CLIP);
            if (PlayerActionButtonsSettings.hideCommentsButton.getValue()) hiddenButtons.add(ActionButton.COMMENTS);
            if (PlayerActionButtonsSettings.hideConnectButton.getValue()) hiddenButtons.add(ActionButton.CONNECT);
            if (PlayerActionButtonsSettings.hideDislikeButton.getValue()) hiddenButtons.add(ActionButton.DISLIKE);
            if (PlayerActionButtonsSettings.hideDownloadButton.getValue()) hiddenButtons.add(ActionButton.DOWNLOAD);
            if (PlayerActionButtonsSettings.hideHypeButton.getValue()) hiddenButtons.add(ActionButton.HYPE);
            if (PlayerActionButtonsSettings.hideLikeButton.getValue()) hiddenButtons.add(ActionButton.LIKE);
            if (PlayerActionButtonsSettings.hideLikeDislikeButton.getValue()) hiddenButtons.add(ActionButton.LIKE_DISLIKE);
            if (PlayerActionButtonsSettings.hideMoreButton.getValue()) hiddenButtons.add(ActionButton.MORE);
            if (PlayerActionButtonsSettings.hidePlaylistButton.getValue()) hiddenButtons.add(ActionButton.PLAYLIST);
            if (PlayerActionButtonsSettings.hidePromoteButton.getValue()) hiddenButtons.add(ActionButton.PROMOTE);
            if (PlayerActionButtonsSettings.hideRemixButton.getValue()) hiddenButtons.add(ActionButton.REMIX);
            if (PlayerActionButtonsSettings.hideReportButton.getValue()) hiddenButtons.add(ActionButton.REPORT);
            if (PlayerActionButtonsSettings.hideRewardsButton.getValue()) hiddenButtons.add(ActionButton.REWARDS);
            if (PlayerActionButtonsSettings.hideShareButton.getValue()) hiddenButtons.add(ActionButton.SHARE);
            if (PlayerActionButtonsSettings.hideShopButton.getValue()) hiddenButtons.add(ActionButton.SHOP);
            if (PlayerActionButtonsSettings.hideStopAdsButton.getValue()) hiddenButtons.add(ActionButton.STOP_ADS);
            if (PlayerActionButtonsSettings.hideThanksButton.getValue()) hiddenButtons.add(ActionButton.THANKS);
        }
    }

    @GuardedBy("itself")
    private static final Map<String, Boolean> segmentedButtonLookup = Utils.createSizeRestrictedMap(10);

    private static final String COMPACT_CHANNEL_BAR_PREFIX = "compact_channel_bar.";
    private static final String COMPACTIFY_VIDEO_ACTION_BAR_PREFIX = "compactify_video_action_bar.";
    private static final String SEGMENTED_LIKE_DISLIKE_BUTTON_PREFIX = "segmented_like_dislike_button.";
    private static final String VIDEO_ACTION_BAR_PREFIX = "video_action_bar.";
    private static final String ELEMENT_BUTTON_ID = "id.elements.button";
    private static final String MORE_BUTTON_PATH = "overflow_menu_button.e";

    private final StringFilterGroup actionBarGroup;
    private final StringFilterGroup likeSubscribeGlow;
    private final StringFilterGroup moreButton;
    private final StringFilterGroup shareTarget = new StringFilterGroup(
            PlayerActionButtonsSettings.hideRemixButton, "share_sheet_first_party_share_target.e"
    );
    private final ByteArrayFilterGroup remixAction = new ByteArrayFilterGroup(
            null, "\005REMIX", "/remix_delhi_"
    );
    private final StringFilterGroupList accessibilityGroupList = new StringFilterGroupList();
    private final ByteArrayFilterGroupList bufferGroupList = new ByteArrayFilterGroupList();

    public ActionButtonsFilter() {
        actionBarGroup = new StringFilterGroup(
                null,
                IS_20_22_OR_GREATER
                        ? new String[]{VIDEO_ACTION_BAR_PREFIX}
                        : new String[]{VIDEO_ACTION_BAR_PREFIX, COMPACTIFY_VIDEO_ACTION_BAR_PREFIX}
        );
        addIdentifierCallbacks(actionBarGroup);

        likeSubscribeGlow = new StringFilterGroup(
                PlayerActionButtonsSettings.disableLikeDislikeGlow,
                "animated_button_border."
        );
        moreButton = new StringFilterGroup(
                PlayerActionButtonsSettings.hideMoreButton,
                MORE_BUTTON_PATH
        );
        addPathCallbacks(likeSubscribeGlow, moreButton, shareTarget);

        accessibilityGroupList.addAll(
                new StringFilterGroup(
                        PlayerActionButtonsSettings.hideDislikeButton,
                        "id.video.dislike"
                ),
                new StringFilterGroup(
                        PlayerActionButtonsSettings.hideLikeButton,
                        "id.video.like"
                ),
                new StringFilterGroup(
                        PlayerActionButtonsSettings.hideShareButton,
                        "id.video.share"
                ),
                new StringFilterGroup(
                        PlayerActionButtonsSettings.hidePlaylistButton,
                        "id.video.add_to.button"
                )
        );
        bufferGroupList.addAll(
                new ByteArrayFilterGroup(
                        PlayerActionButtonsSettings.hideAskButton,
                        "PAyouchat"
                ),
                new ByteArrayFilterGroup(
                        PlayerActionButtonsSettings.hideHypeButton,
                        "yt_outline_experimental_hype",
                        "yt_outline_star_shooting"
                )
        );
    }

    private static boolean isVideoActionBar(@NonNull String identifier) {
        return identifier.startsWith(COMPACTIFY_VIDEO_ACTION_BAR_PREFIX) || identifier.startsWith(VIDEO_ACTION_BAR_PREFIX);
    }

    @Export
    public static byte[] hideActionButtons(byte[] bytes) {
        try {
            return VideoActionBarButtons.hide(bytes, hiddenButtons);
        } catch (Exception ex) {
            Logger.printException(() -> "hideActionButtons failure", ex);
            return bytes;
        }
    }

    @Override
    public boolean isFiltered(String path, String identifier, String allValue, byte[] buffer,
                              StringFilterGroup matchedGroup, FilterContentType contentType, int contentIndex) {
        if (matchedGroup == likeSubscribeGlow) {
            return path.startsWith(COMPACT_CHANNEL_BAR_PREFIX)
                    || path.startsWith(COMPACTIFY_VIDEO_ACTION_BAR_PREFIX)
                    || path.startsWith(VIDEO_ACTION_BAR_PREFIX);
        }
        if (matchedGroup == shareTarget) {
            // Match the length-prefixed action or its asset on the target. The parent
            // contains data for several targets and the image alone is not a button.
            return path.startsWith("share_sheet_container.")
                    && path.endsWith("|ContainerType|")
                    && remixAction.check(buffer).isFiltered();
        }
        if (matchedGroup == moreButton) {
            return true;
        }
        if (matchedGroup == actionBarGroup) {
            if (PlayerActionButtonsSettings.hideActionBar.getValue()) {
                return true;
            }
            if (PlayerActionButtonsSettings.hideActionButtonIndex.getValue()) {
                return false;
            }

            String accessibility = allValue == null ? "" : allValue;
            if (!path.contains(SEGMENTED_LIKE_DISLIKE_BUTTON_PREFIX)
                    && accessibilityGroupList.check(accessibility).isFiltered()) {
                return true;
            }
            // More menu entries and shared icon names are serialized into one component buffer.
            // Filtering that buffer would hide the entire More button instead of one menu entry.
            return !path.contains(MORE_BUTTON_PATH)
                    && accessibility.startsWith(ELEMENT_BUTTON_ID)
                    && bufferGroupList.check(buffer).isFiltered();
        }

        return true;
    }

    @Override
    public boolean isFiltered(Object contextSource, String identifier, String accessibility, String path, byte[] buffer,
                              StringFilterGroup matchedGroup, FilterContentType contentType, int contentIndex) {
        return isFiltered(path, identifier, accessibility, buffer, matchedGroup, contentType, contentIndex);
    }

    /**
     * v20.21 needs accessibility and the direct component buffer for buttons not represented by
     * the legacy action-button model.
     */
    @Override
    public boolean useModernFilterDataInLegacyBridge() {
        return true;
    }

    // Return YouTube Dislike needs the original layout even when the button is hidden.
    public static boolean hasSegmentedLikeDislikeButton() {
        synchronized (segmentedButtonLookup) {
            return Boolean.TRUE.equals(segmentedButtonLookup.get(VideoInformation.getVideoId()));
        }
    }

    /**
     * Injection point.
     * Invoke as soon as the endpoint response is received.
     */
    @Export
    public static void onSingleColumnWatchNextResultsLoaded(@NonNull MessageLite messageLite) {
        if (!ReturnYouTubeDislikeSettings.rydEnabled.getValue()) {
            return;
        }

        synchronized (readWatchNextResponses) {
            for (WeakReference<?> reference : readWatchNextResponses) {
                if (reference != null && reference.get() == messageLite) {
                    return;
                }
            }
            readWatchNextResponses[readWatchNextResponseIndex] = new WeakReference<>(messageLite);
            readWatchNextResponseIndex = (readWatchNextResponseIndex + 1) % readWatchNextResponses.length;
        }

        byte[] bytes;
        try {
            bytes = messageLite.toByteArray();
        } catch (RuntimeException ex) {
            // A response read before, which is no longer in the array of read responses.
            Logger.printDebug(() -> "Watch next response was changed in place and cannot be serialized", ex);
            return;
        }

        synchronized (segmentedButtonLookup) {
            try {
                var singleColumnWatchNextResults = SingleColumnWatchNextResults.parseFrom(bytes);
                var primaryResults = singleColumnWatchNextResults.getPrimaryResults();
                var secondaryResults = primaryResults.getSecondaryResults();

                SecondaryContents finalSecondaryContents = null;
                for (var secondaryContents : secondaryResults.getSecondaryContentsList()) {
                    if (secondaryContents.hasSlimVideoMetadataSectionRenderer()) {
                        finalSecondaryContents = secondaryContents;
                        break;
                    }
                }
                if (finalSecondaryContents == null) {
                    return;
                }

                var slimVideoMetadataSectionRenderer = finalSecondaryContents.getSlimVideoMetadataSectionRenderer();
                String videoId = slimVideoMetadataSectionRenderer.getVideoId();
                if (segmentedButtonLookup.containsKey(videoId)) {
                    return;
                }

                NewElement finalNewElement = null;
                for (var tertiaryContents : slimVideoMetadataSectionRenderer.getTertiaryContentsList()) {
                    var newElement = tertiaryContents.getElementRenderer().getNewElement();
                    String identifier = newElement.getProperties().getIdentifierProperties().getIdentifier();
                    if (isVideoActionBar(identifier)) {
                        finalNewElement = newElement;
                        break;
                    }
                }
                if (finalNewElement == null) {
                    return;
                }

                var model = finalNewElement.getType().getComponentType().getModel();
                List<ActionButtons> finalActionButtons = null;

                if (model.hasYoutubeModel()) {
                    finalActionButtons = model.getYoutubeModel()
                            .getViewModel()
                            .getCompactifyVideoActionBarViewModel()
                            .getActionButtonsList();
                } else if (model.hasVideoActionBarModel()) {
                    finalActionButtons = model.getVideoActionBarModel()
                            .getVideoActionBarData()
                            .getActionButtonsList();
                } else {
                    Logger.printDebug(() -> "Unknown model: " + model + ", videoId: " + videoId);
                }
                if (finalActionButtons == null || finalActionButtons.isEmpty()) {
                    return;
                }

                boolean segmented = false;
                for (var buttons : finalActionButtons) {
                    if (buttons.getPrimaryButtonViewModel().hasSegmentedLikeDislikeButtonViewModel()) {
                        segmented = true;
                        break;
                    }
                }
                segmentedButtonLookup.put(videoId, segmented);
            } catch (Exception ex) {
                Logger.printException(() -> "Failed to parse SingleColumnWatchNextResults", ex);
            }
        }
    }
}
