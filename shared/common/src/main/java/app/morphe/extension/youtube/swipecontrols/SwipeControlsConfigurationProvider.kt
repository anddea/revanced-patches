package app.morphe.extension.youtube.swipecontrols

import app.morphe.extension.youtube.settings.SwipeControlsSettings
import app.morphe.extension.shared.settings.SettingValues
import android.graphics.Color
import app.morphe.extension.shared.settings.SeekBarRanges
import app.morphe.extension.youtube.shared.LockModeState
import app.morphe.extension.youtube.shared.PlayerType
import app.morphe.extension.youtube.swipecontrols.controller.gesture.core.SwipeDetector.SwipeDirection

/**
 * Provides configuration settings for edge-assigned swipe controls in the YouTube player.
 * Manages action assignments, enabling/disabling gestures, overlay appearance, and behavior
 * preferences.
 */
class SwipeControlsConfigurationProvider {
    internal fun hasAssignedZones(): Boolean =
        leftZoneAction != SwipeZoneAction.OFF || rightZoneAction != SwipeZoneAction.OFF ||
            topZoneAction != SwipeZoneAction.OFF || bottomZoneAction != SwipeZoneAction.OFF
    // RVX currently assigns these gestures to fullscreen or the standalone offline viewport.
    val usesInlineGestures: Boolean get() = false
    val overlayBackgroundColor: Int get() = overlayBackgroundOpacity
    val overlayForegroundColor: Int get() = Color.WHITE
    // RVX has one feedback style for both gesture directions.
    fun overlayStyle(@Suppress("UNUSED_PARAMETER") direction: SwipeDirection) = overlayStyle

    /** Action assigned to one of the four swipe zones. */
    enum class SwipeZoneAction {
        OFF,
        VOLUME,
        BRIGHTNESS,
        SPEED,
        SEEK,
    }

    // region swipe enable

    /**
     * Indicates whether swipe controls are enabled globally.
     * Returns true if either volume or brightness controls are enabled and the video is in fullscreen mode.
     */
    val enableSwipeControls: Boolean
        get() = (enableVolumeControls || enableBrightnessControl || enableSpeedControl || enableSeekControl) &&
                isFullscreenVideo

    /**
     * The action assigned to the left swipe zone.
     */
    val leftZoneAction: SwipeZoneAction
        get() = SettingValues.enumValue(SwipeControlsSettings.swipeLeftZone, SwipeZoneAction::class.java)

    /**
     * The action assigned to the right swipe zone.
     */
    val rightZoneAction: SwipeZoneAction
        get() = SettingValues.enumValue(SwipeControlsSettings.swipeRightZone, SwipeZoneAction::class.java)

    /**
     * The action assigned to the top swipe zone.
     */
    val topZoneAction: SwipeZoneAction
        get() = SettingValues.enumValue(SwipeControlsSettings.swipeTopZone, SwipeZoneAction::class.java)

    /**
     * The action assigned to the bottom swipe zone.
     */
    val bottomZoneAction: SwipeZoneAction
        get() = SettingValues.enumValue(SwipeControlsSettings.swipeBottomZone, SwipeZoneAction::class.java)

    /**
     * Indicates whether swipe controls for adjusting volume are enabled.
     */
    val enableVolumeControls: Boolean
        get() = isActionAssigned(SwipeZoneAction.VOLUME)

    /**
     * Indicates whether swipe controls for adjusting brightness are enabled.
     */
    val enableBrightnessControl: Boolean
        get() = isActionAssigned(SwipeZoneAction.BRIGHTNESS)

    /**
     * Indicates whether swipe controls for adjusting playback speed are enabled.
     */
    val enableSpeedControl: Boolean
        get() = isActionAssigned(SwipeZoneAction.SPEED)

    /**
     * Indicates whether swipe controls for seeking are enabled.
     */
    val enableSeekControl: Boolean
        get() = isActionAssigned(SwipeZoneAction.SEEK)

    private fun isActionAssigned(action: SwipeZoneAction) =
        leftZoneAction == action ||
            rightZoneAction == action ||
            topZoneAction == action ||
            bottomZoneAction == action

    /**
     * Fix https://github.com/inotia00/ReVanced_Extended/issues/3052.
     */
    val fixTapAndHoldSpeed = SwipeControlsSettings.fixSwipeTapAndHoldSpeed.value

    /**
     * Checks if the video player is currently in fullscreen mode.
     */
    private val isFullscreenVideo: Boolean
        get() = if (fixTapAndHoldSpeed)
            PlayerType.current.isFullScreenOrSlidingFullScreen()
        else
            PlayerType.current == PlayerType.WATCH_WHILE_FULLSCREEN

    /**
     * is the video player currently in lock mode?
     */
    val isScreenLocked: Boolean
        get() = LockModeState.current.isLocked()

    val enableSwipeControlsLockMode: Boolean
        get() = SwipeControlsSettings.swipeLockMode.value

    // endregion

    // region keys enable

    /**
     * Indicates whether volume key controls should be overridden by swipe controls.
     * Returns true if volume controls are enabled and the video is in fullscreen mode.
     */
    val overwriteVolumeKeyControls: Boolean
        get() = enableVolumeControls && isFullscreenVideo

    // endregion

    // region gesture adjustments

    /**
     * Indicates whether press-to-swipe mode is enabled, requiring a press before swiping to activate controls.
     */
    val shouldEnablePressToSwipe = SwipeControlsSettings.swipePressToEngage.value

    /**
     * The threshold for detecting swipe gestures, in pixels.
     * Loaded once to ensure consistent behavior during rapid scroll events.
     */
    val swipeMagnitudeThreshold = SettingValues.intValue(SwipeControlsSettings.swipeMagnitudeThreshold)

    /**
     * The sensitivity of volume swipe gestures, determining how much volume changes per swipe.
     * Resets to default if set to 0, as it would disable swiping.
     */
    val volumeSwipeSensitivity: Int by lazy {
        SettingValues.intValue(SwipeControlsSettings.swipeVolumesSensitivity)
    }

    /**
     * The distance of volume swipe gestures.
     */
    val volumeDistance: Float by lazy {
        SettingValues.floatValue(SwipeControlsSettings.swipeVolumeDistance).toFloat() / 100 * 10 // 10f
    }

    /**
     * The distance of brightness swipe gestures.
     */
    val brightnessDistance: Float by lazy {
        SettingValues.floatValue(SwipeControlsSettings.swipeBrightnessDistance).toFloat() / 100 // 1f
    }

    /**
     * The distance of speed swipe gestures.
     */
    val speedDistance: Float by lazy {
        SettingValues.floatValue(SwipeControlsSettings.swipeSpeedDistance).toFloat() / 100 * 10 // 10f
    }

    /**
     * The distance of seek swipe gestures.
     */
    val seekDistance: Float by lazy {
        SettingValues.floatValue(SwipeControlsSettings.swipeSeekDistance).toFloat() / 100 * 10 // 10f
    }

    // endregion

    // region overlay adjustments

    /**
     * Indicates whether haptic feedback should be enabled for swipe control interactions.
     */
    val shouldEnableHapticFeedback = SwipeControlsSettings.swipeHapticFeedback.value

    /**
     * The duration in milliseconds that the overlay should remain visible after a change.
     */
    val overlayShowTimeoutMillis = SettingValues.longValue(SwipeControlsSettings.swipeOverlayTimeout)

    /**
     * The background opacity of the overlay, converted from a percentage (0-100) to an alpha value (0-255).
     */
    val overlayBackgroundOpacity: Int by lazy {
        val opacity = SeekBarRanges.clampToRange(SwipeControlsSettings.swipeOverlayOpacity) * 255 / 100
        Color.argb(opacity, 0, 0, 0)
    }

    /**
     * The color of the progress bar in the overlay for brightness.
     * Resets to default and shows a toast if the color string is invalid or empty.
     */
    val overlayBrightnessProgressColor: Int by lazy {
        // Use lazy to avoid repeat parsing. Changing color requires app restart.
        SwipeControlsSettings.swipeOverlayBrightnessColor.value
    }

    /**
     * The color of the progress bar in the overlay for volume.
     * Resets to default and shows a toast if the color string is invalid or empty.
     */
    val overlayVolumeProgressColor: Int by lazy {
        SwipeControlsSettings.swipeOverlayVolumeColor.value
    }

    /**
     * The color of the progress bar in the overlay for speed.
     * Resets to default and shows a toast if the color string is invalid or empty.
     */
    val overlaySpeedProgressColor: Int by lazy {
        SwipeControlsSettings.swipeOverlaySpeedColor.value
    }

    /**
     * The color of the progress bar in the overlay for seeking.
     * Resets to default and shows a toast if the color string is invalid or empty.
     */
    val overlaySeekProgressColor: Int by lazy {
        SwipeControlsSettings.swipeOverlaySeekColor.value
    }

    /**
     * The background color used for the filled portion of the progress bar in the overlay.
     */
    val overlayFillBackgroundPaint = 0x80D3D3D3.toInt()

    /**
     * The color used for text and icons in the overlay.
     */
    val overlayTextColor = Color.WHITE

    /**
     * The text size in the overlay, in density-independent pixels (dp).
     */
    val overlayTextSize: Int
        get() = SeekBarRanges.clampToRange(SwipeControlsSettings.swipeOverlayTextSize)

    /**
     * Percentage of the effective player width reserved at both sides for vertical swipes.
     */
    val verticalSwipeZoneSize: Int by lazy {
        SettingValues.intValue(SwipeControlsSettings.swipeVerticalZone)
    }

    /**
     * Percentage of the effective player height reserved at the top and bottom for horizontal swipes.
     */
    val horizontalSwipeZoneSize: Int by lazy {
        SettingValues.intValue(SwipeControlsSettings.swipeHorizontalZone)
    }

    /**
     * Defines the style of the swipe controls overlay, determining its layout and appearance.
     *
     * @property isMinimal Indicates whether the style is minimalistic, omitting detailed progress indicators.
     * @property isHorizontalMinimalCenter Indicates whether the style is a minimal horizontal bar centered vertically.
     * @property isCircular Indicates whether the style uses a circular progress bar.
     * @property isVertical Indicates whether the style uses a vertical progress bar.
     */
    @Suppress("unused")
    enum class SwipeOverlayStyle(
        val isLegacy: Boolean = false,
        val isMinimal: Boolean = false,
        val isHorizontalCenter: Boolean = false,
        val isCircular: Boolean = false,
        val isVertical: Boolean = false
    ) {
        /**
         * Legacy style used until 2024.
         */
        LEGACY(isLegacy = true),

        /**
         * A full horizontal progress bar with detailed indicators.
         */
        HORIZONTAL,

        /**
         * A minimal horizontal progress bar positioned at the top.
         */
        HORIZONTAL_MINIMAL_TOP(isMinimal = true),

        /**
         * A minimal horizontal progress bar centered vertically.
         */
        HORIZONTAL_MINIMAL_CENTER(isMinimal = true, isHorizontalCenter = true),

        /**
         * A full circular progress bar with detailed indicators.
         */
        CIRCULAR(isCircular = true),

        /**
         * A minimal circular progress bar.
         */
        CIRCULAR_MINIMAL(isMinimal = true, isCircular = true),

        /**
         * A full vertical progress bar with detailed indicators.
         */
        VERTICAL(isVertical = true),

        /**
         * A minimal vertical progress bar.
         */
        VERTICAL_MINIMAL(isMinimal = true, isVertical = true);
        val isHorizontalMinimalCenter: Boolean get() = isHorizontalCenter
    }

    /**
     * The current style of the overlay, determining its layout and appearance.
     */
    val overlayStyle = SettingValues.enumValue(SwipeControlsSettings.swipeOverlayStyle, SwipeControlsConfigurationProvider.SwipeOverlayStyle::class.java)

    // endregion

    // region behaviour

    /**
     * Indicates whether the brightness level should be saved and restored when entering or exiting fullscreen mode.
     */
    val shouldSaveAndRestoreBrightness = SwipeControlsSettings.swipeSaveAndRestoreBrightness.value

    /**
     * Indicates whether auto-brightness should be enabled when the brightness gesture reaches its lowest value.
     */
    val shouldLowestValueEnableAutoBrightness =
        SwipeControlsSettings.swipeLowestValueEnableAutoBrightness.value

    /**
     * The saved brightness value for the swipe gesture, used to restore brightness in fullscreen mode.
     */
    var savedScreenBrightnessValue: Float
        get() = SettingValues.floatValue(SwipeControlsSettings.swipeBrightnessValue)
        set(value) = SettingValues.save(SwipeControlsSettings.swipeBrightnessValue, value)

    // endregion

}
