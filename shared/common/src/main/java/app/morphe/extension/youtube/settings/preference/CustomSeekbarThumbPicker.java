/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3579
 * https://github.com/MorpheApp/morphe-patches/pull/3673
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.youtube.settings.preference;

import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;

import android.app.Activity;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import androidx.annotation.Nullable;

import java.util.List;

import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.patches.CustomSeekbarThumbPatch;
import app.morphe.extension.youtube.settings.PlayerSeekbarSettings;
import app.reseam.runtime.Export;
import app.reseam.runtime.Reseam;

/**
 * Picks the image the custom seekbar thumb shows, and copies it into the app.
 */
public final class CustomSeekbarThumbPicker {

    @Export
    public static void pick(Activity activity) {
        Reseam.openFile(activity, List.of("image/*"), uri -> {
            String fileName = getFileName(activity, uri);
            if (fileName == null || !CustomSeekbarThumbPatch.importThumbFile(activity, uri)) {
                Utils.showToastLong(YouTubeSettingsStrings.INSTANCE.getRevancedCustomSeekbarThumbFileInvalid());
                return;
            }
            PlayerSeekbarSettings.customSeekbarThumbFile.setValue(fileName);
            CustomSeekbarThumbPatch.reloadThumb();
        });
    }

    /**
     * The picked file's name, as the row's summary.
     */
    @Export
    public static String summary() {
        String fileName = PlayerSeekbarSettings.customSeekbarThumbFile.getValue();
        return fileName.isEmpty() ? YouTubeSettingsStrings.INSTANCE.getRevancedCustomSeekbarThumbFileSummary() : fileName;
    }

    /** Uses Morphe's file-name query locally because this fork has no CustomFontFilePreference. */
    @Nullable
    private static String getFileName(Context context, Uri uri) {
        try (Cursor cursor = context.getContentResolver().query(
                uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                String name = cursor.getString(0);
                if (name != null && !name.isEmpty()) {
                    return name;
                }
            }
        } catch (Exception ex) {
            Logger.printDebug(() -> "Could not query file name: " + uri, ex);
        }

        return uri.getLastPathSegment();
    }
}
