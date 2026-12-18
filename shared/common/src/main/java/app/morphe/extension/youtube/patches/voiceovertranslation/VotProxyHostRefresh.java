/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.extension.youtube.patches.voiceovertranslation;

import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;

import app.morphe.extension.shared.utils.Utils;
import app.reseam.runtime.Export;

/**
 * The explicit VOT proxy host refresh. The host is never fetched or changed while
 * processing a translation request.
 */
public final class VotProxyHostRefresh {

    @Export
    public static void run() {
        Utils.runOnBackgroundThread(() -> {
            String workerHost = VotApiClient.fetchLatestProxyWorkerHost();
            Utils.runOnMainThread(() -> {
                if (workerHost == null) {
                    Utils.showToastLong(YouTubeSettingsStrings.INSTANCE.getRevancedVotProxyUrlFetchFailed());
                    return;
                }
                VotApiClient.saveProxyWorkerHost(workerHost);
                Utils.showToastShort(YouTubeSettingsStrings.INSTANCE.revancedVotProxyUrlFetchSuccess(workerHost));
            });
        });
    }
}
