/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.extension.youtube.patches;

import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;

import android.text.TextUtils;

import app.morphe.extension.shared.innertube.utils.AuthUtils;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.patches.utils.requests.SaveToWatchLaterRequest;

@SuppressWarnings("unused")
public final class SaveToWatchLaterPatch {

    public static final String WATCH_LATER_PLAYLIST_ID = "WL";

    /**
     * If the player is not active, the layout may break.
     * Use it only when it is guaranteed to be used in situations where the player is active.
     */
    private static volatile SaveToWatchLaterRequest saveToWatchLaterRequest;

    public static void saveVideo(String videoId) {
        // Prevent a new request until the previous (if exists) is not done.
        if (saveToWatchLaterRequest != null && !saveToWatchLaterRequest.fetchIsDone()) {
            return;
        }
        if (AuthUtils.isNotLoggedIn()) {
            Utils.showToastShort(YouTubeSettingsStrings.INSTANCE.getRevancedQueueManagerNotLoggedIn());
            return;
        }
        if (TextUtils.isEmpty(videoId)) {
            Utils.showToastShort(YouTubeSettingsStrings.INSTANCE.getRevancedQueueManagerMissingVideoId());
            return;
        }
        try {
            Utils.runOnBackgroundThread(() -> {
                saveToWatchLaterRequest = SaveToWatchLaterRequest.fetchRequest(
                        videoId,
                        AuthUtils.getRequestHeader()
                );
                Boolean result = saveToWatchLaterRequest.getResult();
                if (result != null) {
                    Utils.showToastShort((result ? YouTubeSettingsStrings.INSTANCE.getRevancedSaveToWatchLaterSuccessToast() : YouTubeSettingsStrings.INSTANCE.getRevancedSaveToWatchLaterAlreadyExistsToast()));
                } else {
                    Logger.printDebug(() -> "Could not save video, save to Watch later results are null: " + videoId);
                }
            });
        } catch (Exception ex) {
            Logger.printDebug(() -> "Could not fetch save to Watch later request", ex);
            Utils.showToastShort(YouTubeSettingsStrings.INSTANCE.getRevancedSaveToWatchLaterErrorToast());
        }
    }
}
