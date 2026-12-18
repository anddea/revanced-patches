package app.morphe.extension.youtube.patches;

import app.morphe.extension.shared.settings.YouTubeSharedSettings;
import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public class LivestreamDVRPatch {

    private static final int SEVEN_DAYS_IN_SECONDS = 7 * 24 * 60 * 60;

    /**
     * Injection point.
     */
    @Export
    public static double overrideMaxDVRDurationSeconds(double originalDurationSeconds) {
        if (!YouTubeSharedSettings.expandLivestreamDvrDuration.getValue()) return originalDurationSeconds;
        if (originalDurationSeconds <= 0) return originalDurationSeconds;
        return SEVEN_DAYS_IN_SECONDS;
    }

    /**
     * Injection point.
     */
    @Export
    public static boolean enableLivestreamDVR(boolean original) {
        return original || YouTubeSharedSettings.livestreamDvr.getValue();
    }

}
