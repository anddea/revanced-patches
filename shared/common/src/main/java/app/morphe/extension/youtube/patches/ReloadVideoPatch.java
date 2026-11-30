/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 §7(b) and §7(c) terms that apply to Morphe contributions.
 */

package app.morphe.extension.youtube.patches;

import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;
import app.reseam.runtime.Export;


import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import androidx.annotation.NonNull;

import java.lang.ref.WeakReference;
import java.util.Objects;

import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.shared.VideoInformation;

@SuppressWarnings("unused")
public final class ReloadVideoPatch {

    private static WeakReference<Activity> activityRef = new WeakReference<>(null);
    private static WeakReference<Object> playerInterfaceRef = new WeakReference<>(null);

    /**
     * Injection point.
     */
    @Export
    public static void setMainActivity(Activity mainActivity) {
        activityRef = new WeakReference<>(mainActivity);
    }

    /**
     * Injection point.
     */
    @Export
    public static void initialize(@NonNull Object playerInterface) {
        playerInterfaceRef = new WeakReference<>(Objects.requireNonNull(playerInterface));
    }

    /**
     * If the player is not active, the layout may break.
     * Use it only when it is guaranteed to be used in situations where the player is active.
     */
    public static void reloadVideo() {
        try {
            Object playerInterface = playerInterfaceRef.get();
            if (playerInterface == null) {
                Utils.showToastShort(YouTubeSettingsStrings.INSTANCE.getRevancedDismissPlayerNotAvailableToast());
            } else {
                String videoId = VideoInformation.getStartingOrPlayingVideoId();
                String playlistId = VideoInformation.getPlaylistId();

                // Dismiss the player.
                ReloadVideoActions.dismissPlayer(playerInterface);

                // Reopens the video after 500ms.
                // If the video was opened from a playlist, the playlist ID is also used.
                Utils.runOnMainThreadDelayed(() -> openVideo(playlistId, videoId), 500);
            }
        } catch (Exception ex) {
            Logger.printException(() -> "Failed to reload video", ex);
        }
    }

    @SuppressWarnings("ExtractMethodRecommender")
    private static void openVideo(String playlistId, String videoId) {
        try {
            String parameterSeparator = "?";
            StringBuilder builder = new StringBuilder("https://youtu.be/");
            builder.append(videoId);
            if (!playlistId.isEmpty()) {
                builder.append(parameterSeparator);
                parameterSeparator = "&";
                builder.append("list=");
                builder.append(playlistId);
            }
            long currentVideoTimeInSeconds = VideoInformation.getVideoTime() / 1000;
            if (currentVideoTimeInSeconds > 0) {
                builder.append(parameterSeparator);
                builder.append("t=");
                builder.append(currentVideoTimeInSeconds);
            }
            Uri content = Uri.parse(builder.toString());

            // If possible, use the main activity as the context.
            // Otherwise, fall back on using the application context.
            Context context = activityRef.get();
            boolean isActivityContext = true;
            if (context == null) {
                // Utils context is the application context, and not an activity context.
                //
                // Edit: This check may no longer be needed since YT can now
                // only be launched from the main Activity (embedded usage in other apps no longer works).
                context = Utils.getContext();
                isActivityContext = false;
            }

            Intent intent = new Intent("android.intent.action.VIEW", content);
            intent.setPackage(context.getPackageName());
            if (!isActivityContext) {
                Logger.printDebug(() -> "Using new task intent");
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            }
            context.startActivity(intent);
        } catch (Exception e) {
            Logger.printException(() -> "Failed to open video", e);
        }
    }

}
