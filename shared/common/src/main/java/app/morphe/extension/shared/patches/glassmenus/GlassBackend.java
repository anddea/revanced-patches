/*
 * Copyright (C) 2026 lavinhoque33
 * Licensed under the GNU General Public License v3.0.
 * Written by lavinhoque33, 2026-12-05.
 */

package app.morphe.extension.shared.patches.glassmenus;

/**
 * What blurs the picture behind a glass panel. The choice is made for each panel when it is shown, and again
 * whenever the system state changes (the window blur setting, the battery saver), so a panel that is open
 * follows the device.
 */
enum GlassBackend {
    /**
     * The public window background blur of a translucent window whose panel fills the whole window. The
     * compositor blurs everything behind the window, in real time.
     */
    WINDOW,
    /**
     * The compositor's background blur drawable ({@link LiveBlur}), within the bounds of the panel only. It blurs
     * every layer behind the panel's window in real time, the playing video included, without any copy of it.
     */
    LIVE,
    /**
     * A blur that the app draws itself from a snapshot of the window and of the player's video
     * ({@link BlurRegion}). It follows a video at the rate of the video update rate setting.
     */
    SNAPSHOT,
    /**
     * No blur, because the battery saver is on: the plain glass tint, made opaque enough to carry the text on its
     * own, and no copy of the window.
     */
    FLAT_TINT;

    /**
     * @param powerSaver        the OS battery saver is on
     * @param systemBlur        Android reports that windows may be blurred (it is supported and not turned off)
     * @param samsungWindowBlur a Samsung device whose own window blur works behind the drawable, although Android
     *                          reports the cross-window blur as off
     * @param windowBlurFits    the panel fills its translucent window, so the public window blur covers it exactly
     * @param liveBlurReady     the platform's background blur drawable exists on this device
     * @param inSourceWindow    the panel is drawn in the same window as the content behind it, such as a snack bar:
     *                          the compositor only blurs what lies behind a window, never inside it
     */
    static GlassBackend select(boolean powerSaver, boolean systemBlur, boolean samsungWindowBlur,
                               boolean windowBlurFits, boolean liveBlurReady, boolean inSourceWindow) {
        if (powerSaver) return FLAT_TINT;
        if (systemBlur && windowBlurFits) return WINDOW;
        if ((systemBlur || samsungWindowBlur) && liveBlurReady && !inSourceWindow) return LIVE;
        return SNAPSHOT;
    }
}
