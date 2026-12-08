package app.morphe.extension.youtube.patches.video;

import app.morphe.extension.youtube.settings.VideoQualitySettings;
import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public class SpoofDeviceDimensionsPatch {
    private static final boolean SPOOF = VideoQualitySettings.spoofDeviceDimensions.getValue();

    @Export
    public static int getMinHeightOrWidth(int minHeightOrWidth) {
        return SPOOF ? Math.max(128, minHeightOrWidth) : minHeightOrWidth;
    }

    @Export
    public static int getMaxHeightOrWidth(int maxHeightOrWidth) {
        return SPOOF ? Math.max(8192, maxHeightOrWidth) : maxHeightOrWidth;
    }
}
