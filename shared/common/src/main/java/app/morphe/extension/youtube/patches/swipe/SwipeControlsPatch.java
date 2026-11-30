/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.extension.youtube.patches.swipe;

import app.morphe.extension.youtube.settings.SwipeControlsSettings;
import app.morphe.extension.shared.settings.SettingValues;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewConfiguration;


import app.morphe.extension.shared.utils.Logger;
import app.reseam.runtime.Export;
import app.morphe.extension.youtube.swipecontrols.SwipeControlsConfigurationProvider.SwipeZoneAction;

@SuppressWarnings({"unused", "deprecation"})
public class SwipeControlsPatch {
    private static boolean isActionAssigned(SwipeZoneAction action) {
        return SettingValues.enumValue(SwipeControlsSettings.swipeLeftZone, SwipeZoneAction.class) == action
                || SettingValues.enumValue(SwipeControlsSettings.swipeRightZone, SwipeZoneAction.class) == action
                || SettingValues.enumValue(SwipeControlsSettings.swipeTopZone, SwipeZoneAction.class) == action
                || SettingValues.enumValue(SwipeControlsSettings.swipeBottomZone, SwipeZoneAction.class) == action;
    }

    /**
     * Injection point.
     */
    @Export
    public static boolean disableHDRAutoBrightness() {
        return SwipeControlsSettings.disableHdrAutoBrightness.getValue();
    }

    /**
     * Injection point.
     */
    @Export
    public static boolean disableSwipeToEnterFullscreenModeBelowThePlayer() {
        return !SwipeControlsSettings.disableSwipeToEnterFullscreenModeBelowThePlayer.getValue();
    }

    /**
     * Injection point.
     */
    @Export(name = "disableSwipeToEnterFullscreenModeBelowThePlayerGesture")
    public static boolean disableSwipeToEnterFullscreenModeBelowThePlayer(String nextGestureType) {
        Logger.printDebug(() -> "The next player gesture will be: " + nextGestureType);
        return ("MAXIMIZED_TO_FULLSCREEN_SLIDING".equals(nextGestureType) &&
                SwipeControlsSettings.disableSwipeToEnterFullscreenModeBelowThePlayer.getValue()) ||
                ("MAXIMIZED_PULLED_UP".equals(nextGestureType) &&
                SwipeControlsSettings.disableSwipeToEnterFullscreenModeInThePlayer.getValue()) ||
                ("FULLSCREEN_DRAGGED_DOWN".equals(nextGestureType) &&
                SwipeControlsSettings.disableSwipeToExitFullscreenMode.getValue());
    }

    /**
     * Injection point.
     */
    @Export
    public static boolean disableSwipeToEnterFullscreenModeInThePlayer(boolean original) {
        return !SwipeControlsSettings.disableSwipeToEnterFullscreenModeInThePlayer.getValue() && original;
    }

    /**
     * Injection point.
     */
    @Export
    public static boolean disableSwipeToExitFullscreenMode(boolean original) {
        return !SwipeControlsSettings.disableSwipeToExitFullscreenMode.getValue() && original;
    }

    private static boolean disableZoomGesture() {
        return SwipeControlsSettings.disableFullscreenZoomGesture.getValue();
    }

    /**
     * Position of the first finger of the touch on the player.
     */
    private static float zoomTouchDownX, zoomTouchDownY;
    /**
     * If the first finger moved, so the touch is not a tap.
     */
    private static boolean zoomFirstPointerMoved;
    /**
     * Time when the second finger touched the player, or zero.
     */
    private static long zoomSecondPointerDownTime;

    /**
     * Injection point. Touch events of the player pinch-to-zoom gesture.
     */
    @Export
    public static void onZoomTouchEvent(View view, MotionEvent event) {
        try {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    zoomTouchDownX = event.getRawX();
                    zoomTouchDownY = event.getRawY();
                    zoomFirstPointerMoved = false;
                    zoomSecondPointerDownTime = 0;
                    break;
                case MotionEvent.ACTION_POINTER_DOWN:
                    if (event.getPointerCount() == 2) {
                        zoomSecondPointerDownTime = event.getEventTime();
                    }
                    break;
                case MotionEvent.ACTION_MOVE:
                    if (!zoomFirstPointerMoved) {
                        final float touchSlop = ViewConfiguration.get(view.getContext()).getScaledTouchSlop();
                        zoomFirstPointerMoved = Math.abs(event.getRawX() - zoomTouchDownX) > touchSlop
                                || Math.abs(event.getRawY() - zoomTouchDownY) > touchSlop;
                    }
                    break;
            }
        } catch (Exception ex) {
            Logger.printException(() -> "onZoomTouchEvent failure", ex);
        }
    }

    /**
     * Injection point. {@code onScaleBegin} of the player pinch-to-zoom gesture.
     * <p>
     * A tap with two fingers (the double tap that skips chapters) is a tap while the first finger
     * stays where it touched, and the zoom takes the touch from the tap as soon as it begins.
     * The fingers of a tap can move apart a little, so while the touch can still be a tap
     * the zoom does not begin, and it begins with a later move of the fingers.
     *
     * @return If the zoom must not begin.
     */
    @Export
    public static boolean disableZoomGestureBegin(ScaleGestureDetector detector) {
        if (disableZoomGesture()) {
            return true;
        }

        if (!zoomFirstPointerMoved && zoomSecondPointerDownTime != 0
                && detector.getEventTime() - zoomSecondPointerDownTime < ViewConfiguration.getDoubleTapTimeout()) {
            Logger.printDebug(() -> "Zoom does not begin, the touch can be a two finger tap");
            return true;
        }
        return false;
    }

    /**
     * Injection point.
     */
    @Export
    public static boolean enableSwipeToSwitchVideo() {
        return SwipeControlsSettings.enableSwipeToSwitchVideo.getValue();
    }

}
