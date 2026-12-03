/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2261
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.youtube.patches;

import app.reseam.runtime.Export;
import app.reseam.runtime.Settings;

import app.morphe.extension.youtube.settings.FeedSettings;
import app.morphe.extension.shared.settings.SettingValues;
import androidx.annotation.Nullable;

import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;

/**
 * Duplicate of the 'Playback in feeds' setting of YouTube, which is not shown
 * in the tablet layout and can also be remotely removed from the settings.
 */
@SuppressWarnings("unused")
public final class PlaybackInFeedsPatch {

    /** Videos in feeds never play automatically. */
    public static final int MODE_OFF = 0;

    /** Videos in feeds play automatically only on Wi-Fi. */
    public static final int MODE_WIFI_ONLY = 1;

    /** Videos in feeds always play automatically. */
    public static final int MODE_ALWAYS_ON = 2;

    @Nullable
    private static volatile Object controller;

    private static boolean listening;
    private static volatile int pendingMode = -1;
    private static final Settings.OnChangeListener SETTING_LISTENER = key -> {
        if (key == null || FeedSettings.playbackInFeeds.getKey().equals(key)) {
            applySelectedMode();
        }
    };

    /**
     * Injection point.
     */
    @Export
    public static synchronized void setController(Object instance) {
        controller = instance;
        initialize();

        // Refresh the copy on startup, otherwise exporting can save a stale mode
        // if the mode was changed using the settings of YouTube.
        // Must not run inline, since YouTube is still inside its own constructor.
        Utils.runOnMainThread(() -> {
            int mode = pendingMode;
            pendingMode = -1;
            if (isValidMode(mode)) {
                setMode(mode);
            } else {
                updateSettingFromApp();
            }
        });
    }

    /** Observe imports even if YouTube has not created its playback controller yet. */
    @Export
    public static synchronized void initialize() {
        // Imports write settings directly and do not invoke the settings row's onChange hook.
        if (!listening) {
            SettingValues.settings().addOnChangeListener(SETTING_LISTENER);
            listening = true;
        }
    }

    /**
     * @return The mode YouTube currently uses, or the last known mode if YouTube
     *         did not create its controller yet.
     */
    private static int getMode() {
        try {
            Object instance = controller;
            if (instance != null) {
                final int mode = PlaybackInFeedsControllerAccess.getMode(instance);
                if (isValidMode(mode)) {
                    return mode;
                }

                Logger.printException(() -> "Unknown playback in feeds mode: " + mode);
            }
        } catch (Exception ex) {
            Logger.printException(() -> "getMode failure", ex);
        }

        return SettingValues.intValue(FeedSettings.playbackInFeeds);
    }

    /** Apply the RVX choice to YouTube, which owns the playback mode. */
    @Export
    public static void applySelectedMode() {
        int mode = SettingValues.intValue(FeedSettings.playbackInFeeds);
        if (controller == null) {
            pendingMode = mode;
        } else {
            pendingMode = -1;
            setMode(mode);
        }
    }

    private static void setMode(int mode) {
        try {
            if (!isValidMode(mode)) {
                Logger.printException(() -> "Cannot set unknown playback in feeds mode: " + mode);
                return;
            }

            // Changing a preference also sets the value it already has,
            // and that must not overwrite the mode YouTube uses.
            if (mode == getMode()) {
                return;
            }

            Object instance = controller;
            if (instance == null) {
                Logger.printDebug(() -> "Cannot set mode, controller is not set: " + mode);
                return;
            }

            PlaybackInFeedsControllerAccess.setMode(instance, mode);
        } catch (Exception ex) {
            Logger.printException(() -> "setMode failure", ex);
        }
    }

    /**
     * Copies the mode YouTube currently uses to {@link FeedSettings#playbackInFeeds},
     * so the Morphe setting shows the same value as the native setting.
     */
    public static void updateSettingFromApp() {
        try {
            if (controller == null) {
                return;
            }

            SettingValues.save(FeedSettings.playbackInFeeds, getMode());
        } catch (Exception ex) {
            Logger.printException(() -> "updateSettingFromApp failure", ex);
        }
    }

    private static boolean isValidMode(int mode) {
        return mode >= MODE_OFF && mode <= MODE_ALWAYS_ON;
    }
}
