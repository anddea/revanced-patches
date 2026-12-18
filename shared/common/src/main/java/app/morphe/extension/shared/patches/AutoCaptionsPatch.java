/*
 * Portions of this file are ported from Morphe:
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 §7(b) and §7(c) terms that apply to Morphe contributions.
 */

package app.morphe.extension.shared.patches;

import app.morphe.extension.youtube.settings.CaptionsSettings;
import app.morphe.extension.shared.settings.SettingValues;
import app.morphe.extension.shared.settings.BaseAppSettings;
import android.os.SystemClock;
import java.util.concurrent.atomic.AtomicLong;

import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public final class AutoCaptionsPatch {

    /**
     * Automatic-caption behavior available in YouTube 20.26 and later.
     */
    public enum AutoCaptionsStyle {
        BOTH_ENABLED,
        BOTH_DISABLED,
        WITH_VOLUME_ONLY,
        WITHOUT_VOLUME_ONLY
    }

    private static final AtomicLong captionGuardUntil = new AtomicLong(Long.MAX_VALUE);

    /**
     * Reason of a caption track selection, when YouTube selects the track itself
     * because the caption tracks of a video are loaded. The selections of the user have other reasons.
     */
    private static final int SELECTION_REASON_TRACKS_LOADED = 2;

    /**
     * Reason of the caption track selection that is being applied, set on the main thread
     * before {@link #disableAutoCaptions(boolean)} is called for it.
     */
    private static int captionSelectionReason;

    /**
     * Injection point.
     */
    @Export
    public static void setCaptionSelectionReason(int reason) {
        captionSelectionReason = reason;
    }

    /**
     * Injection point.
     */
    @Export(name = "disableAutoCaptionsOverride")
    public static boolean disableAutoCaptions(boolean original) {
        AutoCaptionsStyle style = SettingValues.enumValue(CaptionsSettings.autoCaptionsStyle, AutoCaptionsStyle.class);

        // 'Always show' overrides a manual caption-off, including after the guard window.
        if (style == AutoCaptionsStyle.BOTH_ENABLED) {
            return false;
        }

        // After the guard window (150ms), respect the user's manual CC button toggle.
        // The guard starts only when a player is created, and the Shorts reuse their player,
        // so the track that YouTube selects for every next Short is found by the reason of the selection.
        if (SystemClock.uptimeMillis() >= captionGuardUntil.get()
                && captionSelectionReason != SELECTION_REASON_TRACKS_LOADED) {
            return original;
        }

        // When a video loads, force captions on or off based on setting.
        boolean wantCaptions = style == AutoCaptionsStyle.WITH_VOLUME_ONLY;
        return !wantCaptions;
    }

    private static boolean captionsButtonStatus;

    @Export(name = "disableAutoCaptions")
    public static boolean disableAutoCaptions() {
        return BaseAppSettings.disableAutoCaptions.getValue() &&
                !captionsButtonStatus;
    }

    /**
     * Injection point for YouTube 20.26+ automatic captions while volume is enabled.
     *
     * @return whether automatic captions should be disabled
     */
    public static boolean disableAutoCaptionsByStyle() {
        AutoCaptionsStyle style = SettingValues.enumValue(CaptionsSettings.autoCaptionsStyle, AutoCaptionsStyle.class);
        boolean disableWithVolume = style == AutoCaptionsStyle.BOTH_DISABLED ||
                style == AutoCaptionsStyle.WITHOUT_VOLUME_ONLY;

        return disableWithVolume && !captionsButtonStatus;
    }

    /**
     * Injection point for YouTube's automatic captions while the device is muted.
     *
     * @return whether muted-volume automatic captions should remain enabled
     */
    @Export
    public static boolean disableMuteAutoCaptions() {
        AutoCaptionsStyle style = SettingValues.enumValue(CaptionsSettings.autoCaptionsStyle, AutoCaptionsStyle.class);
        return style == AutoCaptionsStyle.BOTH_ENABLED ||
                style == AutoCaptionsStyle.WITHOUT_VOLUME_ONLY;
    }

    /**
     * Injection point.
     * <p>
     * If no caption track is selected, YouTube still shows the caption track that the video marks as forced.
     *
     * @param hasForcedTrack If the audio track of the video has a forced caption track.
     * @return If the forced caption track is shown.
     */
    @Export
    public static boolean showForcedCaptions(boolean hasForcedTrack) {
        return hasForcedTrack && SettingValues.enumValue(CaptionsSettings.autoCaptionsStyle, AutoCaptionsStyle.class) != AutoCaptionsStyle.BOTH_DISABLED;
    }

    /**
     * Injection point.
     * Called before {@link #disableAutoCaptions(boolean)}.
     */
    @Export
    public static void newVideoStarted() {
        captionGuardUntil.set(Long.MAX_VALUE);
    }

    /**
     * Injection point.
     * Called after {@link #disableAutoCaptions(boolean)}.
     */
    @Export
    public static void videoInformationLoaded() {
        // Repeated loaded events must not re-lock a video after its initial guard expired.
        captionGuardUntil.compareAndSet(Long.MAX_VALUE, SystemClock.uptimeMillis() + 150);
    }

    @Export
    public static void setCaptionsButtonStatus(boolean status) {
        captionsButtonStatus = status;
    }
}
