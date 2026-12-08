/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2763
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.youtube.patches.utils;

import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;
import app.morphe.extension.youtube.settings.AisListSettings;

import android.app.Activity;
import android.app.Dialog;
import android.util.Pair;
import android.widget.LinearLayout;

import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.shared.ui.BulletPoints;
import app.morphe.extension.shared.ui.CustomDialog;
import app.morphe.extension.youtube.patches.components.AiSListFilter;
import app.morphe.extension.youtube.patches.utils.requests.AiSListRequester;
import app.morphe.extension.youtube.patches.utils.requests.AiSListSubmitRequest;

/**
 * Confirms and sends an AiSList submission for the channel that published a video.
 */
public final class AiSListSubmitDialog {

    private AiSListSubmitDialog() {
    }

    /**
     * Resolves the channel of the video, then asks for confirmation before submitting.
     */
    public static void show(String videoId) {
        try {
            String username = AisListSettings.aislistSubmitUsername.getValue().trim();
            if (username.isEmpty()) {
                // The name appears on the public submitter leaderboard, so it is never
                // filled in silently and the user sets it in the settings instead.
                Utils.showToastLong(YouTubeSettingsStrings.INSTANCE.getRevancedAislistSubmitNoUsername());
                return;
            }

            Utils.showToastShort(YouTubeSettingsStrings.INSTANCE.getRevancedAislistSubmitResolving());

            Utils.runOnBackgroundThread(() -> {
                String handle = AiSListSubmitRequest.fetchChannelHandle(videoId);
                if (handle == null) {
                    Utils.showToastShort(YouTubeSettingsStrings.INSTANCE.getRevancedAislistSubmitFailedChannel());
                    return;
                }

                AiSListRequester.fetchIfStale();
                AiSListFilter.ListedIn listedIn = AiSListFilter.listContainingHandle(handle);
                if (listedIn != null) {
                    // Each list names itself in a whole sentence, because a language that
                    // inflects the list name cannot build one from a substituted noun.
                    Utils.showToastShort((listedIn == AiSListFilter.ListedIn.BLOCKLIST ? YouTubeSettingsStrings.INSTANCE.getRevancedAislistSubmitAlreadyBlocklisted() : YouTubeSettingsStrings.INSTANCE.getRevancedAislistSubmitAlreadyWarnlisted()));
                    return;
                }

                Utils.runOnMainThread(() -> showConfirmDialog(videoId, handle, username));
            });
        } catch (Exception ex) {
            Logger.printException(() -> "show failure", ex);
        }
    }

    private static void showConfirmDialog(String videoId, String handle, String username) {
        Activity activity = Utils.getActivity();
        if (activity == null) {
            return;
        }

        Pair<Dialog, LinearLayout> dialogPair = CustomDialog.create(
                activity,
                YouTubeSettingsStrings.INSTANCE.getRevancedAislistSubmitTitle(),
                BulletPoints.format(
                        YouTubeSettingsStrings.INSTANCE.revancedAislistSubmitDialogMessage(handle)),
                null,                                    // No EditText.
                YouTubeSettingsStrings.INSTANCE.getRevancedAislistSubmitDialogConfirm(), // OK button text.
                () -> submit(videoId, handle, username),         // OK button action.
                () -> {},                                        // Cancel button action (dismiss only).
                null,                                            // No Neutral button text.
                null,                                            // No Neutral button action.
                false                                            // Do not dismiss dialog when onNeutralClick.
        );

        Utils.showDialog(activity, dialogPair.first, false, null);
    }

    private static void submit(String videoId, String handle, String username) {
        Utils.runOnBackgroundThread(() -> {
            String message = AiSListSubmitRequest.submit(
                    handle, "https://youtu.be/" + videoId, username);

            Utils.showToastShort(message);
        });
    }
}
