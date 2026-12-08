/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 * - inotia00 (https://github.com/inotia00)
 *
 * Licensed under the GNU General Public License v3.0.
 *
 * ------------------------------------------------------------------------
 * GPLv3 Section 7 – Additional Terms & Attribution Requirements
 * ------------------------------------------------------------------------
 *
 * This file contains substantial original work by the author(s) listed above.
 *
 * In accordance with Section 7 of the GNU General Public License v3.0,
 * the following additional terms apply to this file:
 *
 * 1. Source Credit Preservation (Section 7(b)): This specific copyright notice
 *    and the list of original authors above must be preserved in any copy
 *    or derivative work. You may add your own copyright notice below it,
 *    but you may not remove the original one.
 *
 * 2. Origin & Modification Marking (Section 7(c)): Modified versions must be
 *    clearly marked as such (e.g., by adding a "Modified by" line or a new
 *    copyright notice) and must not be misrepresented as the original work.
 *
 * 3. Version Control Attribution (Section 7(b)): Any ports or substantial
 *    modifications must retain historical authorship credit in version control
 *    systems (e.g., Git), listing original author(s) appropriately and
 *    modifiers as committers or co-authors.
 *
 * 4. User Interface Attribution (Section 7(b)): Any works containing or
 *    derived from this material must maintain a visible credit or
 *    acknowledgment to the original author(s) within the application's
 *    user interface (e.g., in an "About" or "Credits" section).
 */

package app.morphe.extension.music.patches.player;

import app.reseam.runtime.ColorValue;
import app.reseam.runtime.TextValue;
import app.morphe.extension.shared.settings.BaseAppSettings;
import app.morphe.extension.shared.settings.SettingValues;
import app.morphe.extension.music.settings.PlayerSettings;
import app.reseam.runtime.Export;
import static app.morphe.extension.shared.utils.Utils.hideViewByRemovingFromParentUnderCondition;
import static app.morphe.extension.shared.utils.Utils.hideViewUnderCondition;
import static app.morphe.extension.shared.utils.Utils.isSDKAbove;
import static app.morphe.extension.shared.utils.Utils.runOnMainThreadDelayed;

import android.content.Context;
import android.graphics.Color;
import android.media.AudioManager;
import android.view.KeyEvent;
import android.view.View;
import android.os.SystemClock;

import androidx.annotation.Nullable;

import org.apache.commons.lang3.ArrayUtils;

import java.lang.ref.WeakReference;
import java.util.Arrays;

import app.morphe.extension.music.shared.VideoType;
import app.morphe.extension.music.utils.PlayerActions;
import app.morphe.extension.music.utils.VideoUtils;
import app.morphe.extension.shared.utils.BaseThemeUtils;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.ResourceType;
import app.morphe.extension.shared.utils.ResourceUtils;
import app.morphe.extension.shared.utils.Utils;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class PlayerPatch {

    /**
     * The old player layout needs the old player background, so turning it on turns that on too.
     */
    @Export
    public static void onRestoreOldPlayerLayoutChanged() {
        if (PlayerSettings.restoreOldPlayerLayout.getValue()) {
            PlayerSettings.restoreOldPlayerBackground.setValue(true);
        }
    }
    private static final boolean ADD_MINIPLAYER_NEXT_BUTTON =
            PlayerSettings.addMiniplayerNextButton.getValue();
    private static final boolean ADD_MINIPLAYER_PREVIOUS_BUTTON =
            PlayerSettings.addMiniplayerPreviousButton.getValue();
    private static final boolean CHANGE_PLAYER_BACKGROUND_COLOR =
            PlayerSettings.changePlayerBackgroundColor.getValue();
    private static final boolean CHANGE_SEEK_BAR_POSITION =
            PlayerSettings.changeSeekBarPosition.getValue();
    private static final boolean DISABLE_PLAYER_GESTURE =
            PlayerSettings.disablePlayerGesture.getValue();
    private static final boolean ENABLE_SMOOTH_TRANSITION_ANIMATION =
            PlayerSettings.enableSmoothTransitionAnimation.getValue();
    private static final boolean ENABLE_SWIPE_TO_DISMISS_MINIPLAYER =
            PlayerSettings.enableSwipeToDismissMiniplayer.getValue();
    private static final boolean ENABLE_THICK_SEEKBAR =
            PlayerSettings.enableThickSeekbar.getValue();
    private static final boolean ENABLE_ZEN_MODE =
            PlayerSettings.enableZenMode.getValue();
    private static final boolean ENABLE_ZEN_MODE_PODCAST =
            PlayerSettings.enableZenModePodcast.getValue();
    private static final boolean HIDE_DOUBLE_TAP_OVERLAY_FILTER =
            PlayerSettings.hideDoubleTapOverlayFilter.getValue();
    private static final boolean HIDE_FULLSCREEN_SHARE_BUTTON =
            PlayerSettings.hideFullscreenShareButton.getValue();
    private static final boolean HIDE_SONG_VIDEO_TOGGLE =
            PlayerSettings.hideSongVideoToggle.getValue();
    private static final boolean RESTORE_OLD_COMMENTS_POPUP_PANELS =
            PlayerSettings.restoreOldCommentsPopupPanels.getValue();
    private static final boolean SETTINGS_INITIALIZED =
            BaseAppSettings.settingsInitialized.getValue();

    private static final ColorValue CUSTOM_PLAYER_BACKGROUND_COLOR_PRIMARY =
            PlayerSettings.customPlayerBackgroundColorPrimary;
    private static final ColorValue CUSTOM_PLAYER_BACKGROUND_COLOR_SECONDARY =
            PlayerSettings.customPlayerBackgroundColorSecondary;

    private static final int ZEN_MODE_BACKGROUND_COLOR = 0xFF404040;
    private static final int MUSIC_VIDEO_BACKGROUND_COLOR = 0xFF030303;

    private static final int[] MUSIC_VIDEO_GRADIENT_COLORS = {MUSIC_VIDEO_BACKGROUND_COLOR, MUSIC_VIDEO_BACKGROUND_COLOR};
    private static final int[] ZEN_MODE_GRADIENT_COLORS = {ZEN_MODE_BACKGROUND_COLOR, ZEN_MODE_BACKGROUND_COLOR};
    private static final int[] customColorGradient = new int[2];
    private static boolean colorInitalized = false;

    private static WeakReference<View> previousButtonViewRef = new WeakReference<>(null);
    private static WeakReference<View> nextButtonViewRef = new WeakReference<>(null);
    private static int previousButtonId;
    private static int nextButtonId;
    private static Object previousButtonController;
    private static Object nextButtonController;

    static {
        if (CHANGE_PLAYER_BACKGROUND_COLOR)
            loadPlayerbackgroundColor();
    }

    private static void loadPlayerbackgroundColor() {
        customColorGradient[0] = CUSTOM_PLAYER_BACKGROUND_COLOR_PRIMARY.getValue();
        customColorGradient[1] = CUSTOM_PLAYER_BACKGROUND_COLOR_SECONDARY.getValue();
        colorInitalized = true;
    }

    @Export
    public static boolean addMiniPlayerNextButton(boolean original) {
        return !ADD_MINIPLAYER_NEXT_BUTTON && original;
    }

    /** Returns the selected app theme when dynamic miniplayer color matching is disabled. */
    @Export
    public static int getMiniPlayerThemeColor() {
        return BaseThemeUtils.getThemeDarkColor();
    }

    @Export
    public static int[] changePlayerBackgroundColor(int[] colors) {
        if (Arrays.equals(MUSIC_VIDEO_GRADIENT_COLORS, colors)) {
            final VideoType videoType = VideoType.getCurrent();
            final boolean isZenMode = ENABLE_ZEN_MODE &&
                    (videoType.isMusicVideo() || (videoType.isPodCast() && ENABLE_ZEN_MODE_PODCAST));
            if (isZenMode) {
                return ZEN_MODE_GRADIENT_COLORS;
            }
        }
        if (CHANGE_PLAYER_BACKGROUND_COLOR && colorInitalized) {
            return customColorGradient;
        }

        return colors;
    }

    @Export
    public static boolean changeSeekBarPosition(boolean original) {
        return SETTINGS_INITIALIZED
                ? CHANGE_SEEK_BAR_POSITION
                : original;
    }

    @Export
    public static boolean disableMiniPlayerGesture() {
        return PlayerSettings.disableMiniplayerGesture.getValue();
    }

    @Export
    public static boolean disablePlayerGesture() {
        return DISABLE_PLAYER_GESTURE;
    }

    @Export
    public static boolean enableForcedMiniPlayer(boolean original) {
        return PlayerSettings.enableForcedMiniplayer.getValue() || original;
    }

    @Export
    public static View[] getViewArray(View[] oldViewArray) {
        View previousButtonView = previousButtonViewRef.get();
        if (previousButtonView != null) {
            oldViewArray = ArrayUtils.add(oldViewArray, previousButtonView);
            View nextButtonView = nextButtonViewRef.get();
            if (nextButtonView != null) {
                oldViewArray = ArrayUtils.add(oldViewArray, nextButtonView);
            }
        }
        return oldViewArray;
    }

    @Export
    public static void setNextButtonView(View nextButtonView) {
        nextButtonViewRef = new WeakReference<>(nextButtonView);
    }

    @Export
    public static void setNextButtonOnClickListener(View nextButtonView) {
        if (nextButtonView != null) {
            hideViewUnderCondition(
                    !ADD_MINIPLAYER_NEXT_BUTTON,
                    nextButtonView
            );

            nextButtonView.setOnClickListener(v -> nextButtonClicked(nextButtonView));
        }
    }

    /**
     * Injection point: the app object whose method the next button of the media notification calls.
     */
    @Export
    public static void setNextButtonController(Object controller) {
        nextButtonController = controller;
    }

    private static void nextButtonClicked(View view) {
        if (nextButtonController != null) {
            PlayerActions.clickNextButton(nextButtonController);
        }
    }

    @Export
    public static void setPreviousButtonView(View previousButtonView) {
        previousButtonViewRef = new WeakReference<>(previousButtonView);
    }

    @Export
    public static void setPreviousButtonOnClickListener(View previousButtonView) {
        if (previousButtonView != null) {
            hideViewUnderCondition(
                    !ADD_MINIPLAYER_PREVIOUS_BUTTON,
                    previousButtonView
            );

            previousButtonView.setOnClickListener(v -> previousButtonClicked(previousButtonView));
        }
    }

    /**
     * Registers miniplayer button listeners on 8.51+, where the legacy pending-intent listener
     * fingerprints no longer exist. Media key events match the mechanism used by headsets.
     */
    @Export
    public static void setPreviousNextButtonOnClickListener(View view) {
        int previousButtonViewId = getPreviousButtonId();
        if (previousButtonViewId != 0) {
            View previousButtonView = view.findViewById(previousButtonViewId);
            hideViewUnderCondition(!ADD_MINIPLAYER_PREVIOUS_BUTTON, previousButtonView);
            previousButtonView.setOnClickListener(v ->
                    dispatchMediaKeyEvent(v.getContext(), KeyEvent.KEYCODE_MEDIA_PREVIOUS));
        }

        int nextButtonViewId = getNextButtonId();
        if (nextButtonViewId != 0) {
            View nextButtonView = view.findViewById(nextButtonViewId);
            hideViewUnderCondition(!ADD_MINIPLAYER_NEXT_BUTTON, nextButtonView);
            nextButtonView.setOnClickListener(v ->
                    dispatchMediaKeyEvent(v.getContext(), KeyEvent.KEYCODE_MEDIA_NEXT));
        }
    }

    /**
     * Extends the miniplayer's managed view array with the injected buttons on 8.51+.
     */
    @Export
    public static View[] setPreviousNextButton(View view, View[] original) {
        View previousButtonView = null;
        View nextButtonView = null;

        int previousButtonViewId = getPreviousButtonId();
        if (previousButtonViewId != 0) {
            previousButtonView = view.findViewById(previousButtonViewId);
        }
        int nextButtonViewId = getNextButtonId();
        if (nextButtonViewId != 0) {
            nextButtonView = view.findViewById(nextButtonViewId);
        }

        int extraCount = (nextButtonView != null ? 1 : 0) + (previousButtonView != null ? 1 : 0);
        if (extraCount == 0) return original;

        View[] newArray = new View[original.length + extraCount];
        System.arraycopy(original, 0, newArray, 0, original.length);

        int i = original.length;
        if (previousButtonView != null) newArray[i++] = previousButtonView;
        if (nextButtonView != null) newArray[i] = nextButtonView;

        return newArray;
    }

    private static void dispatchMediaKeyEvent(Context context, int keyCode) {
        if (context.getSystemService(Context.AUDIO_SERVICE) instanceof AudioManager audioManager) {
            try {
                long now = SystemClock.uptimeMillis();
                audioManager.dispatchMediaKeyEvent(
                        new KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0));
                audioManager.dispatchMediaKeyEvent(
                        new KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0));
            } catch (Exception ex) {
                Logger.printException(() -> "dispatchMediaKeyEvent failure", ex);
            }
        }
    }

    private static int getPreviousButtonId() {
        if (previousButtonId == 0) {
            previousButtonId = ResourceUtils.getIdentifier(
                    "mini_player_previous_button", ResourceType.ID);
        }
        return previousButtonId;
    }

    private static int getNextButtonId() {
        if (nextButtonId == 0) {
            nextButtonId = ResourceUtils.getIdentifier("mini_player_next_button", ResourceType.ID);
        }
        return nextButtonId;
    }

    /**
     * Injection point: the app object whose method the previous button of the media notification calls.
     */
    @Export
    public static void setPreviousButtonController(Object controller) {
        previousButtonController = controller;
    }

    private static void previousButtonClicked(View view) {
        if (previousButtonController != null) {
            PlayerActions.clickPreviousButton(previousButtonController);
        }
    }

    @Export
    public static boolean enableSmoothTransitionAnimation(boolean original) {
        return SETTINGS_INITIALIZED
                ? ENABLE_SMOOTH_TRANSITION_ANIMATION
                : original;
    }

    @Export
    public static boolean enableSmoothTransitionAnimationInverted(boolean original) {
        return SETTINGS_INITIALIZED
                ? !ENABLE_SMOOTH_TRANSITION_ANIMATION
                : original;
    }

    @Export(name = "enableSwipeToDismissMiniPlayer")
    public static boolean enableSwipeToDismissMiniPlayer() {
        return ENABLE_SWIPE_TO_DISMISS_MINIPLAYER;
    }

    @Export(name = "enableSwipeToDismissMiniPlayerFlag")
    public static boolean enableSwipeToDismissMiniPlayer(boolean original) {
        return !ENABLE_SWIPE_TO_DISMISS_MINIPLAYER && original;
    }

    @Export(name = "enableSwipeToDismissMiniPlayerText")
    public static Object enableSwipeToDismissMiniPlayer(Object object) {
        return ENABLE_SWIPE_TO_DISMISS_MINIPLAYER ? null : object;
    }

    @Export
    public static boolean enableThickSeekBar(boolean original) {
        return SETTINGS_INITIALIZED
                ? ENABLE_THICK_SEEKBAR
                : original;
    }

    @Export
    public static int enableZenMode(int originalColor) {
        if (ENABLE_ZEN_MODE && originalColor == MUSIC_VIDEO_BACKGROUND_COLOR) {
            final VideoType videoType = VideoType.getCurrent();
            if (videoType.isMusicVideo() || (videoType.isPodCast() && ENABLE_ZEN_MODE_PODCAST)) {
                return ZEN_MODE_BACKGROUND_COLOR;
            }
        }
        return originalColor;
    }

    @Export(name = "hideSongVideoToggleFlag")
    public static boolean hideSongVideoToggle(boolean original) {
        return HIDE_SONG_VIDEO_TOGGLE && original;
    }

    @Export(name = "hideSongVideoToggleVisibility")
    public static void hideSongVideoToggle(View view, int originalVisibility) {
        view.setVisibility(
                HIDE_SONG_VIDEO_TOGGLE
                        ? View.GONE
                        : originalVisibility
        );
    }

    @Export
    public static void hideDoubleTapOverlayFilter(View view) {
        hideViewByRemovingFromParentUnderCondition(HIDE_DOUBLE_TAP_OVERLAY_FILTER, view);
    }

    @Export
    public static int hideFullscreenShareButton(int original) {
        return HIDE_FULLSCREEN_SHARE_BUTTON ? 0 : original;
    }

    @Export
    public static void setShuffleState(Enum<?> shuffleState) {
        if (PlayerSettings.rememberShuffleSate.getValue()) {
            PlayerSettings.alwaysShuffle.setValue(shuffleState.ordinal() == 1);
        }
    }

    @Export
    public static void shuffleTracks() {
        shuffleTracks(false);
    }

    @Export
    public static void shuffleTracksWithDelay() {
        shuffleTracks(true);
    }

    private static void shuffleTracks(boolean needDelay) {
        if (!PlayerSettings.alwaysShuffle.getValue())
            return;

        if (needDelay) {
            runOnMainThreadDelayed(VideoUtils::shuffleTracks, 1000);
        } else {
            VideoUtils.shuffleTracks();
        }
    }

    @Export
    public static boolean rememberRepeatState(boolean original) {
        return PlayerSettings.rememberRepeatSate.getValue() || original;
    }

    public static boolean rememberShuffleState() {
        return PlayerSettings.rememberShuffleSate.getValue();
    }

    @Export(name = "restoreOldCommentsPopUpPanels")
    public static boolean restoreOldCommentsPopUpPanels() {
        return restoreOldCommentsPopUpPanels(true);
    }

    @Export(name = "restoreOldCommentsPopUpPanelsFlag")
    public static boolean restoreOldCommentsPopUpPanels(boolean original) {
        return SETTINGS_INITIALIZED
                ? !RESTORE_OLD_COMMENTS_POPUP_PANELS && original
                : original;
    }

    @Export
    public static boolean restoreOldPlayerBackground(boolean original) {
        if (!SETTINGS_INITIALIZED) {
            return original;
        }
        if (!isSDKAbove(23)) {
            // Disable this patch on Android 5.0 / 5.1 to fix a black play button.
            // Android 5.x have a different design for play button,
            // and if the new background is applied forcibly, the play button turns black.
            // 6.20.51 uses the old background from the beginning, so there is no impact.
            return original;
        }
        return !PlayerSettings.restoreOldPlayerBackground.getValue();
    }

    @Export
    public static boolean restoreOldPlayerLayout(boolean original) {
        if (!SETTINGS_INITIALIZED) {
            return original;
        }
        return !PlayerSettings.restoreOldPlayerLayout.getValue();
    }

}
