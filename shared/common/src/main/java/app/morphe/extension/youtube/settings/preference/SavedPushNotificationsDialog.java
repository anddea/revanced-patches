/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/4844
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.youtube.settings.preference;

import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;

import android.app.Activity;

import java.util.List;

import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.TextFileExport;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.shared.ui.CustomDialog;
import app.morphe.extension.youtube.patches.SavePushNotificationsPatch;
import app.reseam.runtime.Export;

/**
 * Exports or clears the push notifications saved by {@link SavePushNotificationsPatch}.
 */
public final class SavedPushNotificationsDialog {

    @Export
    public static void show(Activity activity) {
        try {
            String notifications = SavePushNotificationsPatch.getSavedPushNotifications();
            if (notifications.isEmpty()) {
                Utils.showToastShort(YouTubeSettingsStrings.INSTANCE.getRevancedDebugSavedPushNotificationsNoneFound());
                return;
            }

            // Each line is one notification.
            long count = notifications.chars().filter(c -> c == '\n').count();

            CustomDialog.create(
                    activity,
                    YouTubeSettingsStrings.INSTANCE.getRevancedDebugSavedPushNotificationsTitle(),
                    YouTubeSettingsStrings.INSTANCE.revancedDebugSavedPushNotificationsCount(String.valueOf(count)),
                    null,
                    YouTubeSettingsStrings.INSTANCE.getRevancedSettingsExportTitle(),
                    () -> export(activity, notifications),
                    () -> {},
                    YouTubeSettingsStrings.INSTANCE.getRevancedDebugLogsClearBufferTitle(),
                    SavedPushNotificationsDialog::clear,
                    true
            ).first.show();
        } catch (Exception ex) {
            Logger.printException(() -> "showDialog failure", ex);
        }
    }

    private static void export(Activity activity, String notifications) {
        TextFileExport.save(activity, "Push_notifications.txt", List.of(notifications),
                error -> Utils.showToastShort((error == null ? YouTubeSettingsStrings.INSTANCE.getRevancedDebugSavedPushNotificationsExportSuccess() : YouTubeSettingsStrings.INSTANCE.getRevancedDebugSavedPushNotificationsExportFailed())));
    }

    private static void clear() {
        try {
            SavePushNotificationsPatch.clearSavedPushNotifications();
            Utils.showToastShort(YouTubeSettingsStrings.INSTANCE.getRevancedDebugSavedPushNotificationsCleared());
        } catch (Exception ex) {
            Logger.printException(() -> "clear failure", ex);
        }
    }
}
