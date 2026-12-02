/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2214
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.youtube.patches;

import app.morphe.extension.shared.settings.BaseAppSettings;
import androidx.annotation.Nullable;

import java.util.Arrays;

import app.morphe.extension.shared.utils.Logger;
import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public class ChaptersHookPatch {
    @Nullable
    private static volatile Object[] chapterMarkers;
    private static boolean heatMapPeakPoint = false;

    @Nullable
    public static CharSequence getChapterTitleAtTime(long currentMillis) {
        Object[] markers = chapterMarkers;
        if (markers != null) {
            for (Object marker : markers) {
                if (currentMillis >= TimelineMarkerFields.startMillis(marker)
                        && currentMillis < TimelineMarkerFields.endMillis(marker)) {
                    CharSequence title = TimelineMarkerFields.title(marker);
                    return title != null && title.length() > 0
                            ? title
                            : null;
                }
            }
        }
        return null;
    }

    /**
     * Injection point.
     */
    @Export
    public static void newVideoLoaded(@Nullable String videoId) {
        chapterMarkers = null;
    }

    /**
     * Injection point.
     */
    @Export
    public static void setTimelineMarkers(Object[] markers) {
        if (markers.length > 0 && TimelineMarkerFields.title(markers[0]) == null) {
            // Chapters array can alternate between an array with
            // no titles and an identical array with titles.
            // Ignore the no title array as it's of no use here.
            return;
        }

        if (BaseAppSettings.debug.getValue() && !Arrays.equals(markers, chapterMarkers)) {
            Logger.printDebug(() -> "TimelineMarkers: " + Arrays.toString(markers));
        }
        chapterMarkers = markers;
    }

    /**
     * Injection point.
     */
    @Export
    public static void setHeatMapPeakPoint(boolean value) {
        heatMapPeakPoint = value;
    }

    public static boolean getHeatMapPeakPoint() {
        return heatMapPeakPoint;
    }
}
