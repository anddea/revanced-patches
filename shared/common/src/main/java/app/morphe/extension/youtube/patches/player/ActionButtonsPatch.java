/*
 * Copyright (C) 2025-2026 anddea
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

package app.morphe.extension.youtube.patches.player;

import app.reseam.runtime.ToggleValue;
import app.morphe.extension.youtube.settings.PlayerActionButtonsSettings;
import app.morphe.extension.shared.settings.SettingValues;
import static app.morphe.extension.youtube.patches.player.ActionButtonsPatch.ActionButton.REMIX;
import static app.morphe.extension.youtube.utils.ExtendedUtils.IS_19_26_OR_GREATER;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.apache.commons.lang3.ArrayUtils;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import app.morphe.extension.shared.innertube.utils.AuthUtils;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.youtube.patches.player.requests.ActionButtonRequest;
import app.morphe.extension.youtube.shared.VideoInformation;
import app.reseam.runtime.Export;

@SuppressWarnings({"unused", "deprecation"})
public class ActionButtonsPatch {

    public enum ActionButton {
        UNKNOWN(
                null,
                null
        ),
        CLIP(
                "clipButtonViewModel",
                PlayerActionButtonsSettings.hideClipButton
        ),
        COMMENTS(
                "yt_outline_message_bubble",
                PlayerActionButtonsSettings.hideCommentsButton
        ),
        DOWNLOAD(
                "downloadButtonViewModel",
                PlayerActionButtonsSettings.hideDownloadButton
        ),
        // 1. YouTube 19.25.39 can be used without the 'Disable update screen' patch.
        //    This means that even if you use an unpatched YouTube 19.25.39, the 'Update your app' pop-up will not appear.
        // 2. Due to a server-side change, the Hype button is now available on YouTube 19.25.39 and earlier.
        // 3. Google did not add the Hype icon (R.drawable.yt_outline_star_shooting_black_24) to YouTube 19.25.39 or earlier,
        //    So no icon appears on the Hype button when using YouTube 19.25.39.
        // 4. For the same reason, the 'buttonViewModel.iconName' value in the '/next' endpoint response from YouTube 19.25.39 is also empty.
        // 5. Therefore, in YouTube 19.25.39 or earlier versions, you cannot hide the Hype button with the keyword 'yt_outline_star_shooting',
        //    but you can hide it with the keyword 'Hype'.
        HYPE(
                IS_19_26_OR_GREATER
                        ? "yt_outline_star_shooting"
                        : "\"Hype\"",
                PlayerActionButtonsSettings.hideHypeButton
        ),
        LIKE_DISLIKE(
                "segmentedLikeDislikeButtonViewModel",
                PlayerActionButtonsSettings.hideLikeDislikeButton,
                "likeButtonViewModel",
                "dislikeButtonViewModel"
        ),
        PLAYLIST(
                "addToPlaylistButtonViewModel",
                PlayerActionButtonsSettings.hidePlaylistButton
        ),
        REMIX(
                "yt_outline_youtube_shorts_plus",
                PlayerActionButtonsSettings.hideRemixButton
        ),
        REPORT(
                "yt_outline_flag",
                PlayerActionButtonsSettings.hideReportButton
        ),
        REWARDS(
                "yt_outline_account_link",
                PlayerActionButtonsSettings.hideRewardsButton
        ),
        SHARE(
                "yt_outline_share",
                PlayerActionButtonsSettings.hideShareButton
        ),
        SHOP(
                "yt_outline_bag",
                PlayerActionButtonsSettings.hideShopButton
        ),
        THANKS(
                "yt_outline_dollar_sign_heart",
                PlayerActionButtonsSettings.hideThanksButton
        );

        @NonNull
        public final List<String> identifiers;
        @Nullable
        public final ToggleValue setting;

        ActionButton(@Nullable String identifier, @Nullable ToggleValue setting, @NonNull String... additionalIdentifiers) {
            this.identifiers = identifier == null
                    ? Collections.emptyList()
                    : Arrays.asList(ArrayUtils.add(additionalIdentifiers, 0, identifier));
            this.setting = setting;
        }
    }

    private static final String VIDEO_ACTION_BAR_PATH_PREFIX = "video_action_bar.";
    private static final boolean HIDE_ACTION_BUTTON_INDEX = PlayerActionButtonsSettings.hideActionButtonIndex.getValue();
    private static final int REMIX_INDEX = SettingValues.intValue(PlayerActionButtonsSettings.remixButtonIndex) - 1;

    /**
     * Injection point.
     */
    @Export
    public static void fetchRequest(@NonNull String videoId, boolean isShortAndOpeningOrPlaying) {
        if (HIDE_ACTION_BUTTON_INDEX) {
            try {
                final boolean videoIdIsShort = VideoInformation.lastPlayerResponseIsShort();
                // Shorts shelf in home and subscription feed causes player response hook to be called,
                // and the 'is opening/playing' parameter will be false.
                // This hook will be called again when the Short is actually opened.
                if (videoIdIsShort && !isShortAndOpeningOrPlaying) {
                    return;
                }

                if (AuthUtils.isNotLoggedIn()) {
                    return;
                }

                ActionButtonRequest.fetchRequestIfNeeded(
                        videoId,
                        AuthUtils.getRequestHeader()
                );
            } catch (Exception ex) {
                Logger.printException(() -> "fetchRequest failure", ex);
            }
        }
    }

    /**
     * Injection point.
     *
     * @param list       Type list of litho components
     * @param identifier Identifier of litho components
     */
    @Export
    public static void hideActionButtonByIndex(@NonNull List<Object> list, @NonNull String identifier) {
        try {
            if (HIDE_ACTION_BUTTON_INDEX &&
                    identifier.startsWith(VIDEO_ACTION_BAR_PATH_PREFIX)
            ) {
                final int listSize = list.size();
                final String videoId = VideoInformation.getVideoId();
                ActionButtonRequest request = ActionButtonRequest.getRequestForVideoId(videoId);
                if (request == null) {
                    return;
                }
                ActionButton[] actionButtons = request.getArray();
                final int actionButtonsLength = actionButtons.length;
                // The response is always included with the [LIKE_DISLIKE] button and the [SHARE] button.
                // The minimum size of the action button array is 3.
                if (actionButtonsLength < 3) {
                    return;
                }
                // For some reason, the response does not contain the [REMIX] button.
                // Add the [REMIX] button manually.
                if (listSize - actionButtonsLength == 1) {
                    actionButtons = ArrayUtils.add(actionButtons, REMIX_INDEX, REMIX);
                }
                ActionButton[] finalActionButtons = actionButtons;
                Logger.printDebug(() -> "videoId: " + videoId + ", buttons: " + Arrays.toString(finalActionButtons));
                for (int i = actionButtons.length - 1; i > -1; i--) {
                    ActionButton actionButton = actionButtons[i];
                    if (actionButton.setting != null &&
                            actionButton.setting.getValue() &&
                            i < listSize) {
                        list.remove(i);
                    }
                }
            }
        } catch (Exception ex) {
            Logger.printException(() -> "hideActionButtonByIndex failure", ex);
        }
    }

}
