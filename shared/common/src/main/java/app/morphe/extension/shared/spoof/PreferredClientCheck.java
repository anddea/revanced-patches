/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3659
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.shared.spoof;

import app.morphe.extension.shared.settings.SharedSettingsStrings;

import android.app.Activity;
import app.reseam.runtime.ChoiceValue;
import app.reseam.runtime.TextValue;
import app.morphe.extension.shared.settings.YouTubeSharedSettings;
import app.morphe.extension.shared.settings.SettingValues;
import app.morphe.extension.youtube.settings.LiveChatTranslationSettings;
import app.morphe.extension.music.settings.MiscellaneousSettings;
import static app.morphe.extension.shared.patches.AppCheckPatch.IS_YOUTUBE_MUSIC;

import androidx.annotation.GuardedBy;
import androidx.annotation.Nullable;

import java.util.HashSet;
import java.util.Set;

import app.morphe.extension.shared.ui.ReminderDialog;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;

/**
 * Offers to make another client the default one, when the default client keeps failing
 * and that client plays the videos instead.
 */
public final class PreferredClientCheck {
    /**
     * Distinct videos in a row, so a few videos that only some clients can play do not count.
     */
    private static final int FAILED_VIDEOS_THRESHOLD = 3;

    @GuardedBy("PreferredClientCheck.class")
    private static final Set<String> failedVideoIds = new HashSet<>();

    private PreferredClientCheck() {
    }

    /**
     * @param preferredWorked If the first client tried returned the streams.
     * @param workingClient   The client that returned the streams, or null if none did.
     */
    public static synchronized void onStreamsFetched(String videoId, boolean preferredWorked,
                                                     @Nullable ClientType workingClient) {
        if (preferredWorked) {
            failedVideoIds.clear();
            return;
        }
        if (workingClient == null) {
            return;
        }

        failedVideoIds.add(videoId);
        if (failedVideoIds.size() < FAILED_VIDEOS_THRESHOLD) {
            return;
        }
        failedVideoIds.clear();

        try {
            showDialogIfDue(workingClient);
        } catch (Exception ex) {
            Logger.printException(() -> "showDialogIfDue failure", ex);
        }
    }

    private static void showDialogIfDue(ClientType workingClient) {
        Logger.printDebug(() -> "Default client keeps failing, working client: " + workingClient);
        if (!YouTubeSharedSettings.spoofVideoStreamsClientFailingDialog.getValue()) {
            return;
        }
        TextValue lastShown = YouTubeSharedSettings.spoofVideoStreamsClientFailingDialogLastShown;
        Activity activity = Utils.getActivity();
        ChoiceValue setting = IS_YOUTUBE_MUSIC ? MiscellaneousSettings.spoofVideoStreamsClientType
                : LiveChatTranslationSettings.spoofVideoStreamsClientType;
        // Keep this list aligned with the clients exposed by each app's settings layout.
        Set<ClientType> selectable = IS_YOUTUBE_MUSIC
                ? Set.of(ClientType.ANDROID_MUSIC_NO_SDK, ClientType.ANDROID_MUSIC_REEL,
                        ClientType.ANDROID_VR_SABR, ClientType.ANDROID_VR_DASH, ClientType.ANDROID_VR_EXPERIMENTAL,
                        ClientType.MWEB, ClientType.TV_SABR, ClientType.TV_SIMPLY, ClientType.VISIONOS_1_02, ClientType.VISIONOS_1_06)
                : Set.of(ClientType.ANDROID_CREATOR, ClientType.ANDROID_VR_SABR, ClientType.ANDROID_VR_DASH,
                        ClientType.ANDROID_VR_EXPERIMENTAL, ClientType.MWEB, ClientType.TV_SABR,
                        ClientType.TV_SIMPLY, ClientType.VISIONOS_1_02, ClientType.VISIONOS_1_06);
        ClientType current = SettingValues.enumValue(setting, ClientType.class);
        if (activity == null || !ReminderDialog.isDue(lastShown) || !selectable.contains(current)
                || !selectable.contains(workingClient) || current == workingClient) return;
        ReminderDialog.show(
                activity,
                lastShown,
                SharedSettingsStrings.INSTANCE.getRevancedSpoofVideoStreamsClientFailingDialogTitle(),
                String.format(SharedSettingsStrings.INSTANCE.getRevancedSpoofVideoStreamsClientFailingDialogMessage(),
                        current.friendlyName, workingClient.friendlyName),
                SharedSettingsStrings.INSTANCE.getRevancedSpoofVideoStreamsClientFailingDialogSwitch(),
                () -> {
                    SettingValues.save(setting, workingClient);
                    Utils.restartApp(activity);
                }
        );
    }
}
