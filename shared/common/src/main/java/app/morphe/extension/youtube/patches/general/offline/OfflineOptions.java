/*
 * Copyright (C) 2026 lavinhoque33
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Licensed under the GNU General Public License v3.0.
 * Written by lavinhoque33, 2026-10-24.
 * Modified by lavinhoque33, 2026-11-30.
 */

package app.morphe.extension.youtube.patches.general.offline;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import app.reseam.runtime.NumberValue;
import app.reseam.runtime.TextValue;
import app.morphe.extension.youtube.settings.*;

/**
 * The built-in downloader settings: which codecs and qualities are offered, and where files go.
 * The picker and playlist downloads both read them from here, so they always agree.
 */
final class OfflineOptions {
    static final int LOWEST_HEIGHT = 144;
    static final int HIGHEST_HEIGHT = 4320;

    private static final Pattern UNSAFE_FOLDER_CHARACTERS = Pattern.compile("[:*?\"<>|\\p{Cntrl}]");

    private OfflineOptions() {
    }

    // region formats

    static boolean showFormatIds() {
        return OfflineDownloadsSettings.offlineShowFormatIds.getValue();
    }

    /**
     * Turning off every video codec would leave nothing to download, so then every codec is offered
     * and the picker says why.
     */
    static boolean allVideoCodecsOff() {
        return !OfflineDownloadsSettings.offlineCodecH264.getValue()
                && !OfflineDownloadsSettings.offlineCodecVp9.getValue()
                && !OfflineDownloadsSettings.offlineCodecAv1.getValue();
    }

    static boolean isVideoCodecEnabled(String codec) {
        if (allVideoCodecsOff()) return true;
        return switch (codec) {
            case OfflineFormats.CODEC_H264 -> OfflineDownloadsSettings.offlineCodecH264.getValue();
            case OfflineFormats.CODEC_VP9 -> OfflineDownloadsSettings.offlineCodecVp9.getValue();
            case OfflineFormats.CODEC_AV1 -> OfflineDownloadsSettings.offlineCodecAv1.getValue();
            default -> true;
        };
    }

    static boolean isAudioCodecEnabled(String codec) {
        return switch (codec) {
            case OfflineFormats.CODEC_OPUS -> OfflineDownloadsSettings.offlineAudioOpus.getValue();
            case OfflineFormats.CODEC_AAC -> OfflineDownloadsSettings.offlineAudioAac.getValue();
            default -> true;
        };
    }

    /** Smallest video height to offer. A minimum above the maximum counts as the two swapped. */
    static int minHeight() {
        return Math.min(settingHeight(OfflineDownloadsSettings.offlineMinHeight), settingHeight(OfflineDownloadsSettings.offlineMaxHeight));
    }

    /** Largest video height to offer. */
    static int maxHeight() {
        return Math.max(settingHeight(OfflineDownloadsSettings.offlineMinHeight), settingHeight(OfflineDownloadsSettings.offlineMaxHeight));
    }

    static boolean isRangeNarrowed() {
        return minHeight() > LOWEST_HEIGHT || maxHeight() < HIGHEST_HEIGHT;
    }

    private static int settingHeight(NumberValue setting) {
        return Math.max(LOWEST_HEIGHT, Math.min(HIGHEST_HEIGHT, setting.getValue().intValue()));
    }

    /** The videos whose codec is turned on and whose height is within the quality range. */
    static List<OfflineFormats.Stream> filterVideos(List<OfflineFormats.Stream> videos) {
        final int min = minHeight();
        final int max = maxHeight();
        List<OfflineFormats.Stream> offered = new ArrayList<>(videos.size());
        for (OfflineFormats.Stream video : videos) {
            if (video.height() < min || video.height() > max) continue;
            if (isVideoCodecEnabled(video.codec())) offered.add(video);
        }
        return offered;
    }

    /** The audio-only streams whose codec is turned on. */
    static List<OfflineFormats.Stream> filterAudio(List<OfflineFormats.Stream> audio) {
        List<OfflineFormats.Stream> offered = new ArrayList<>(audio.size());
        for (OfflineFormats.Stream stream : audio) {
            if (isAudioCodecEnabled(stream.codec())) offered.add(stream);
        }
        return offered;
    }

    // endregion

    // region files

    static boolean includeVideoIdInFileNames() {
        return OfflineDownloadsSettings.offlineFileNameVideoId.getValue();
    }

    static boolean saveThumbnailWithDownloads() {
        return OfflineDownloadsSettings.offlineSaveThumbnail.getValue();
    }

    /** Below {@code Movies}. */
    static String videoFolder() {
        return folder(OfflineDownloadsSettings.offlineVideoFolder);
    }

    /** Below {@code Music}. */
    static String audioFolder() {
        return folder(OfflineDownloadsSettings.offlineAudioFolder);
    }

    /** Below {@code Pictures}. */
    static String thumbnailFolder() {
        return folder(OfflineDownloadsSettings.offlineThumbnailFolder);
    }

    private static String folder(TextValue setting) {
        String folder = sanitizeFolder(setting.getValue());
        return folder.isEmpty() ? sanitizeFolder(setting.getDefault()) : folder;
    }

    /**
     * Turns what the user typed into a relative folder path MediaStore accepts: no leading or
     * doubled slashes, no {@code .} or {@code ..} segments and no characters file systems reject.
     *
     * @return The sanitized path, or an empty string if nothing usable is left or the path tries to
     * leave its collection with {@code ..}.
     */
    static String sanitizeFolder(String folder) {
        StringBuilder clean = new StringBuilder();
        for (String segment : folder.replace('\\', '/').split("/")) {
            String name = UNSAFE_FOLDER_CHARACTERS.matcher(segment).replaceAll("_").trim();
            if (name.equals("..")) return "";
            if (name.isEmpty() || name.equals(".")) continue;
            if (clean.length() > 0) clean.append('/');
            clean.append(name);
        }
        return clean.toString();
    }

    // endregion
}
