/*
 * AV1 blocking ported from Morphe (Copyright 2026 Morphe):
 * https://github.com/MorpheApp/morphe-patches/blob/92e14013c/extensions/youtube/src/main/java/app/morphe/extension/youtube/patches/DisableVideoCodecsPatch.java
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 * See NOTICE for GPLv3 Section 7 terms that apply to Morphe contributions.
 */
package app.morphe.extension.youtube.patches.video;

import android.media.MediaCodecInfo;
import android.media.MediaCodecList;
import android.os.Build;

import app.morphe.extension.youtube.settings.VideoCodecSettings;
import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public class VP9CodecPatch {

    @Export
    public static boolean disableVP9Codec() {
        // The VP9 selection takes precedence over the legacy Disable VP9 setting.
        return preferVP9() || !VideoCodecSettings.disableVp9Codec.getValue();
    }

    // Lazy holder avoids enumerating codecs until Automatic is actually used.
    private static final class HardwareSupport {
        static final boolean AV1 = hasHardwareAv1Decoder();
    }

    public static boolean preferVP9() {
        String codec = VideoCodecSettings.videoCodec.getValue();
        return "VP9".equals(codec) || ("AUTO".equals(codec) && !HardwareSupport.AV1);
    }

    /** Morphe's hardware-only AV1 detection. No device information leaves the process. */
    private static boolean hasHardwareAv1Decoder() {
        // Hardware AV1 devices ship with Android 10+, which can report hardware acceleration.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return false;
        }
        try {
            for (MediaCodecInfo info : new MediaCodecList(MediaCodecList.REGULAR_CODECS).getCodecInfos()) {
                if (info.isEncoder() || !info.isHardwareAccelerated()) {
                    continue;
                }
                for (String type : info.getSupportedTypes()) {
                    if ("video/av01".equalsIgnoreCase(type)) {
                        return true;
                    }
                }
            }
        } catch (Exception ignored) {
            // As in Morphe, failed detection falls back to VP9.
        }
        return false;
    }

    /** Reject AV1 in YouTube's codec support check, independently of stream spoofing. */
    @Export
    public static boolean allowCodec(String mimeType) {
        return !(preferVP9() && "video/av01".equals(mimeType));
    }
}
