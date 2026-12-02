/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.youtube.settings.preference;

import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;

import android.content.Context;

import app.morphe.extension.shared.ui.CustomListDialog;
import app.morphe.extension.youtube.patches.video.CustomPlaybackAudioPitchPatch;
import app.morphe.extension.youtube.patches.video.CustomPlaybackSpeedPatch;
import app.morphe.extension.youtube.settings.VideoPlaybackSpeedSettings;
import app.reseam.runtime.Export;
import app.reseam.runtime.TextValue;

/**
 * The default playback speed, Shorts speed and audio pitch rows: a list of the speeds or pitches
 * in use, which follow the custom presets, with Auto first, as RVX's list preferences built it.
 */
public final class PlaybackListDialog {

    private static final int SPEED = 0;
    private static final int SHORTS_SPEED = 1;
    private static final int PITCH = 2;

    private PlaybackListDialog() {
    }

    private static TextValue setting(int list) {
        return switch (list) {
            case SPEED -> VideoPlaybackSpeedSettings.defaultPlaybackSpeed;
            case SHORTS_SPEED -> VideoPlaybackSpeedSettings.defaultPlaybackSpeedShorts;
            default -> VideoPlaybackSpeedSettings.defaultPlaybackAudioPitch;
        };
    }

    private static String[] entries(int list) {
        return list == PITCH ? CustomPlaybackAudioPitchPatch.getEntries() : CustomPlaybackSpeedPatch.getEntries();
    }

    private static String[] values(int list) {
        return list == PITCH ? CustomPlaybackAudioPitchPatch.getEntryValues() : CustomPlaybackSpeedPatch.getEntryValues();
    }

    /** The entry of the stored value, or the stored value itself when the list no longer has it. */
    @Export
    public static String summary(int list) {
        final String value = setting(list).getValue();
        final String[] values = values(list);
        for (int i = 0; i < values.length; i++) {
            if (Float.parseFloat(values[i]) == Float.parseFloat(value)) return entries(list)[i];
        }
        return value;
    }

    @Export
    public static void show(Context context, int list) {
        final String[] values = values(list);
        final String title = switch (list) {
            case SPEED -> YouTubeSettingsStrings.INSTANCE.getRevancedDefaultPlaybackSpeedTitle();
            case SHORTS_SPEED -> YouTubeSettingsStrings.INSTANCE.getRevancedDefaultPlaybackSpeedShortsTitle();
            default -> YouTubeSettingsStrings.INSTANCE.getRevancedDefaultPlaybackAudioPitchTitle();
        };
        String selected = setting(list).getValue();
        for (String value : values) {
            if (Float.parseFloat(value) == Float.parseFloat(selected)) selected = value;
        }
        CustomListDialog.createListDialog(context, title, entries(list), values, selected,
                index -> setting(list).setValue(values[index])).show();
    }
}
