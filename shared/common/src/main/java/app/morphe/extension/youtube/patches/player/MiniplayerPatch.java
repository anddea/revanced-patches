/*
 * Portions of this file are ported from Morphe:
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 §7(b) and §7(c) terms that apply to this code.
 *
 * Modified by lavinhoque33.
 */

package app.morphe.extension.youtube.patches.player;

import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;
import app.morphe.extension.youtube.settings.PlayerMiniplayerSettings;
import app.morphe.extension.shared.settings.SettingValues;
import static app.morphe.extension.youtube.patches.player.MiniplayerPatch.MiniplayerType.DEFAULT;
import static app.morphe.extension.youtube.patches.player.MiniplayerPatch.MiniplayerType.DISABLED;
import static app.morphe.extension.youtube.patches.player.MiniplayerPatch.MiniplayerType.MINIMAL;
import static app.morphe.extension.youtube.patches.player.MiniplayerPatch.MiniplayerType.MINIMAL_BAR;
import static app.morphe.extension.youtube.patches.player.MiniplayerPatch.MiniplayerType.MINIMAL_BAR_2;
import static app.morphe.extension.youtube.patches.player.MiniplayerPatch.MiniplayerType.MODERN_1;
import static app.morphe.extension.youtube.patches.player.MiniplayerPatch.MiniplayerType.MODERN_2;
import static app.morphe.extension.youtube.patches.player.MiniplayerPatch.MiniplayerType.MODERN_3;
import static app.morphe.extension.youtube.patches.player.MiniplayerPatch.MiniplayerType.MODERN_4;
import static app.morphe.extension.youtube.utils.ExtendedUtils.IS_19_20_OR_GREATER;
import static app.morphe.extension.youtube.utils.ExtendedUtils.IS_19_21_OR_GREATER;
import static app.morphe.extension.youtube.utils.ExtendedUtils.IS_19_26_OR_GREATER;
import static app.morphe.extension.youtube.utils.ExtendedUtils.IS_19_29_OR_GREATER;
import static app.morphe.extension.youtube.utils.ExtendedUtils.IS_19_34_OR_GREATER;
import static app.morphe.extension.youtube.utils.ExtendedUtils.IS_21_17_OR_GREATER;
import static app.morphe.extension.youtube.utils.ExtendedUtils.IS_21_29_OR_GREATER;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.util.DisplayMetrics;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.accessibility.AccessibilityManager;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.Nullable;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.Objects;

import app.morphe.extension.shared.settings.SeekBarRanges;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.ResourceUtils;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.patches.originaltitles.RestoreOriginalTitlesPatch;
import app.morphe.extension.youtube.shared.PlayerType;
import app.morphe.extension.youtube.shared.VideoInformation;
import app.reseam.runtime.Export;

@SuppressWarnings({"SpellCheckingInspection", "unused"})
public final class MiniplayerPatch {

    /**
     * Mini player type. Null fields indicates to use the original un-patched value.
     */
    public enum MiniplayerType {
        /**
         * Disabled. When swiped down the miniplayer is immediately closed.
         * Only available with 19.43+
         */
        DISABLED(false, null),
        /**
         * Unmodified type, and same as un-patched.
         */
        DEFAULT(null, null),
        /**
         * Exactly the same as MINIMAL and only here for migration of user settings.
         * Eventually this should be deleted.
         */
        @Deprecated
        PHONE(false, null),
        MINIMAL(false, null),
        TABLET(true, null),
        MODERN_1(null, 1),
        MODERN_2(null, 2),
        MODERN_3(null, 3),
        /**
         * Works and is functional with 20.03+
         */
        MODERN_4(null, 4),
        /**
         * Half broken miniplayer, and in 20.02 and earlier is declared as type 4.
         */
        MODERN_5(null, 5),
        /**
         * Modern 4, reshaped into the classic minimal bar.
         *
         * @see MinimalMiniplayerPatch
         */
        MINIMAL_BAR(null, 4),
        /**
         * Same bar, but drawn on the video instead of beside it.
         *
         * @see MinimalMiniplayerPatch
         */
        MINIMAL_BAR_2(null, 4);

        /**
         * Legacy tablet hook value.
         */
        @Nullable
        final Boolean legacyTabletOverride;

        /**
         * Modern player type used by YT.
         */
        @Nullable
        final Integer modernPlayerType;

        MiniplayerType(@Nullable Boolean legacyTabletOverride, @Nullable Integer modernPlayerType) {
            this.legacyTabletOverride = legacyTabletOverride;
            this.modernPlayerType = modernPlayerType;
        }

        public boolean isModern() {
            return modernPlayerType != null;
        }
    }

    private static int MINIPLAYER_SIZE = 0;
    private static boolean offScreenMiniplayerButtonPressed = false;
    private static int miniplayerOffscreenState = 0;
    private static final int horizontalPositionJump = 5;

    static {
        setMiniPlayerSize();
    }

    private static void setMiniPlayerSize() {
        try {
            Context context = Utils.getContext();
            if (context == null) {
                return;
            }
            Resources resources = context.getResources();
            if (resources == null) {
                return;
            }
            // YT appears to use the device screen dip width, plus an unknown fixed horizontal padding size.
            DisplayMetrics displayMetrics = resources.getDisplayMetrics();
            final int deviceDipWidth = (int) (displayMetrics.widthPixels / displayMetrics.density);

            // YT seems to use a minimum height to calculate the minimum miniplayer width based on the video.
            // 170 seems to be the smallest that can be used and using less makes no difference.
            final int WIDTH_DIP_MIN = 170; // Seems to be the smallest that works.
            final int WIDTH_DIP_MAX = getWidthDipMax(deviceDipWidth);
            Logger.printDebug(() -> "Screen dip width: " + deviceDipWidth + " maxWidth: " + WIDTH_DIP_MAX);

            int dipWidth = SettingValues.intValue(PlayerMiniplayerSettings.miniplayerWidthDip);

            if (dipWidth < WIDTH_DIP_MIN || dipWidth > WIDTH_DIP_MAX) {
                Utils.showToastShort(YouTubeSettingsStrings.INSTANCE.revancedMiniplayerWidthDipInvalidToast(String.valueOf(WIDTH_DIP_MIN), String.valueOf(WIDTH_DIP_MAX)));
                Utils.showToastShort(YouTubeSettingsStrings.INSTANCE.getRevancedResetToDefaultToast());

                // Instead of resetting, clamp the size at the bounds.
                dipWidth = Math.max(WIDTH_DIP_MIN, Math.min(dipWidth, WIDTH_DIP_MAX));
                SettingValues.save(PlayerMiniplayerSettings.miniplayerWidthDip, dipWidth);
            }

            MINIPLAYER_SIZE = dipWidth;
        } catch (Exception ex) {
            Logger.printException(() -> "setMiniPlayerSize failure", ex);
        }
    }

    private static int getWidthDipMax(int deviceDipWidth) {
        final int HORIZONTAL_PADDING_DIP = 15; // Estimated padding.
        // Round down to the nearest 5 pixels, to keep any error toasts easier to read.
        final int estimatedWidthDipMax = 5 * ((deviceDipWidth - HORIZONTAL_PADDING_DIP) / 5);
        // On some ultra high-end devices the pixel width and density are the same number,
        // which causes the estimate to always give a value of 1.
        // Fix this by using a fixed size of double the min width.
        return estimatedWidthDipMax <= 170
                ? 2 * 170
                : estimatedWidthDipMax;
    }

    /**
     * Modern subtitle overlay for {@link MiniplayerType#MODERN_2}.
     * Resource is not present in older targets, and this field will be zero.
     */
    private static final int MODERN_OVERLAY_SUBTITLE_TEXT
            = ResourceUtils.getIdIdentifier("modern_miniplayer_subtitle_text");


    private static final MiniplayerType SELECTED_TYPE = SettingValues.enumValue(PlayerMiniplayerSettings.miniplayerType, MiniplayerType.class);
    private static final boolean GLASS_MINIPLAYER_ENABLED = PlayerMiniplayerSettings.miniplayerGlass.getValue()
            && GlassMinimalMiniplayer.isAvailable(SELECTED_TYPE, GlassMinimalMiniplayer.isSupported(),
                    app.morphe.extension.youtube.patches.general.GlassNavigationBar.isEnabled());
    private static final MiniplayerType CURRENT_TYPE = GlassMinimalMiniplayer.resolveType(SELECTED_TYPE, GLASS_MINIPLAYER_ENABLED);

    static boolean isGlassMiniplayerEnabled() { return GLASS_MINIPLAYER_ENABLED; }

    /**
     * Current miniplayer type captured for this app process.
     *
     * @return the selected miniplayer type
     */
    public static MiniplayerType getCurrentMiniplayerType() {
        return CURRENT_TYPE;
    }

    /**
     * Cannot turn off double tap with modern 2 or 3 with later targets,
     * as forcing it off breakings tapping the miniplayer.
     */
    private static final boolean DOUBLE_TAP_ACTION_ENABLED =
            // 19.29+ is very broken if double tap is not enabled.
            IS_19_29_OR_GREATER ||
                    (CURRENT_TYPE.isModern() && PlayerMiniplayerSettings.miniplayerDoubleTapAction.getValue());

    /**
     * The minimal bar is docked and answers for its own gestures, so everything about dragging
     * the miniplayer is left at its untouched value no matter what the settings still hold.
     */
    private static final boolean MINIMAL_BAR_SELECTED =
            CURRENT_TYPE == MINIMAL_BAR || CURRENT_TYPE == MINIMAL_BAR_2;

    private static final boolean DRAG_AND_DROP_ENABLED = CURRENT_TYPE.isModern()
            && (MINIMAL_BAR_SELECTED || PlayerMiniplayerSettings.miniplayerDragAndDrop.getValue());

    private static final boolean HIDE_OVERLAY_BUTTONS_ENABLED =
            PlayerMiniplayerSettings.miniplayerHideOverlayButtons.getValue()
                    && isHideOverlayButtonsAvailable();

    private static final boolean HIDE_SUBTEXT_ENABLED =
            (CURRENT_TYPE == MODERN_1 || CURRENT_TYPE == MODERN_3 || CURRENT_TYPE == MODERN_4)
                    && PlayerMiniplayerSettings.miniplayerHideSubtext.getValue();

    // 19.25 is last version that has "forward"/"back" buttons for phones,
    // but buttons still show for tablets/foldable devices, and they don't work well so always hide.
    private static final boolean HIDE_REWIND_FORWARD_ENABLED = CURRENT_TYPE == MODERN_1
            && (IS_19_34_OR_GREATER || PlayerMiniplayerSettings.miniplayerHideRewindForward.getValue());

    private static final boolean MINIPLAYER_ROUNDED_CORNERS_ENABLED =
            CURRENT_TYPE.isModern() && PlayerMiniplayerSettings.miniplayerRoundedCorners.getValue();

    private static final boolean MINIPLAYER_HORIZONTAL_DRAG_ENABLED = DRAG_AND_DROP_ENABLED
            && (MINIMAL_BAR_SELECTED || PlayerMiniplayerSettings.miniplayerHorizontalDrag.getValue());

    /**
     * Keyed by the content description string name, as resolving the ids here can give 0 for
     * all of them on some installs, and duplicate keys make the map crash the app at launch.
     */
    private static final Map<String, String> MINIMAL_PLAYER_DRAWABLES = Map.of(
            "accessibility_pause", "yt_fill_pause_vd_theme_24",
            "accessibility_play", "yt_fill_play_arrow_vd_theme_24",
            "accessibility_replay", "yt_outline_replay_arrow_vd_theme_24"
    );

    /**
     * Remove a broken and always present subtitle text that is only
     * present with {@link MiniplayerType#MODERN_2}. Bug was fixed in 19.21.
     */
    private static final boolean HIDE_BROKEN_MODERN_2_SUBTITLE =
            CURRENT_TYPE == MODERN_2 && !IS_19_21_OR_GREATER;

    private static final int OPACITY_LEVEL = SeekBarRanges.clampToRange(PlayerMiniplayerSettings.miniplayerOpacity) * 255 / 100;

    /**
     * Everything about dragging the miniplayer around, which a docked bar does not do.
     */
    public static boolean isDraggableMiniplayer() {
        MiniplayerType type = SettingValues.enumValue(PlayerMiniplayerSettings.miniplayerType, MiniplayerType.class);

        return type.isModern() && type != MINIMAL_BAR && type != MINIMAL_BAR_2;
    }

    /** Patch-time capability gate for the stock controls. */
    @Export
    public static boolean supportsDefaultOverlayButtons() {
        // Enabled by the patch only when the native controls and touch observer are hooked.
        return false;
    }

    private static boolean isDefaultMiniplayerType(MiniplayerType type) {
        return type == DEFAULT || (IS_21_29_OR_GREATER && type == MODERN_4);
    }

    /** The miniplayer types whose overlay buttons can be hidden. */
    public static boolean isHideOverlayButtonsAvailable() {
        MiniplayerType type = SettingValues.enumValue(PlayerMiniplayerSettings.miniplayerType, MiniplayerType.class);
        if (isDefaultMiniplayerType(type)) {
            return supportsDefaultOverlayButtons();
        }
        return type == MODERN_4
                || (!IS_19_20_OR_GREATER && (type == MODERN_1 || type == MODERN_3))
                || (!IS_19_26_OR_GREATER && type == MODERN_1
                && !PlayerMiniplayerSettings.miniplayerDoubleTapAction.getValue() && !PlayerMiniplayerSettings.miniplayerDragAndDrop.getValue())
                || (IS_19_29_OR_GREATER && type == MODERN_3);
    }

    private static volatile NativeMinimalTitle nativeTitle;
    private static volatile WeakReference<TextView> nativeTitleView = new WeakReference<>(null);

    @Export
    public static void setMinimalTitle(String videoId, @Nullable String title) {
        if (CURRENT_TYPE != MINIMAL) return;
        nativeTitle = new NativeMinimalTitle(videoId, title);
        TextView view = nativeTitleView.get();
        if (view != null) view.postInvalidateOnAnimation();
    }

    @Export
    public static void bindMinimalTitle(ViewGroup controls) {
        if (CURRENT_TYPE != MINIMAL) return;
        TextView view = Utils.getChildViewByResourceName(controls, "floaty_title");
        if (view == null || view == nativeTitleView.get()) return;
        nativeTitleView = new WeakReference<>(view);

        // A native update may empty the view after metadata arrives. Repair it before
        // drawing, without keeping the activity's observer alive after detachment.
        var listener = new View.OnAttachStateChangeListener() {
            private final NativeMinimalTitle.Display display = new NativeMinimalTitle.Display();
            private final ViewTreeObserver.OnPreDrawListener refresh = () -> {
                if (PlayerType.getCurrent() != PlayerType.WATCH_WHILE_MINIMIZED) return true;
                String id = VideoInformation.getVideoId();
                String title = display.update(id, nativeTitle, view.getText());
                if (title != null) {
                    if (title.isEmpty()) view.setText("");
                    else RestoreOriginalTitlesPatch.setTitleOfVideo(view, id, title);
                }
                return true;
            };

            @Override
            public void onViewAttachedToWindow(View v) {
                v.getViewTreeObserver().addOnPreDrawListener(refresh);
            }

            @Override
            public void onViewDetachedFromWindow(View v) {
                v.getViewTreeObserver().removeOnPreDrawListener(refresh);
            }
        };
        view.addOnAttachStateChangeListener(listener);
        if (view.isAttachedToWindow()) listener.onViewAttachedToWindow(view);
    }

    /**
     * Injection point.
     */
    @Export
    public static boolean disableResumingStartupMiniPlayer() {
        return PlayerMiniplayerSettings.disableResumingMiniplayer.getValue();
    }

    /**
     * Injection point.
     * <p>
     * Enables a handler that immediately closes the miniplayer when the video is minimized,
     * effectively disabling the miniplayer.
     */
    @Export
    public static boolean getMiniplayerOnCloseHandler(boolean original) {
        return CURRENT_TYPE == DEFAULT
                ? original
                : CURRENT_TYPE == DISABLED;
    }

    /**
     * Injection point.
     */
    @Export
    public static boolean getLegacyTabletMiniplayerOverride(boolean original) {
        Boolean isTablet = CURRENT_TYPE.legacyTabletOverride;
        return isTablet == null
                ? original
                : isTablet;
    }

    /**
     * Injection point.
     */
    @Export
    public static boolean getModernMiniplayerOverride(boolean original) {
        return CURRENT_TYPE == DEFAULT
                ? original
                : CURRENT_TYPE.isModern();
    }

    /**
     * Injection point.
     */
    @Export
    public static int getModernMiniplayerOverrideType(int original) {
        if (CURRENT_TYPE == MINIMAL) {
            // In newer app targets the minimal player can show the wrong icon if modern 4 is allowed.
            // Forcing to modern 1 seems to work.
            return Objects.requireNonNull(MODERN_1.modernPlayerType);
        }

        Integer modernValue = CURRENT_TYPE.modernPlayerType;
        return modernValue == null
                ? original
                : modernValue;
    }

    /**
     * Injection point.
     */
    @Export
    public static void adjustMiniplayerOpacity(View view) {
        if (CURRENT_TYPE == MODERN_1) {
            if (view instanceof ImageView imageView) {
                imageView.setImageAlpha(OPACITY_LEVEL);
            } else {
                Logger.printException(() -> "Unknown miniplayer overlay view. viewType: " + view.getClass().getName());
            }
        }
    }

    /**
     * Injection point.
     */
    @Export
    public static boolean getModernFeatureFlagsActiveOverride(boolean original) {
        if (CURRENT_TYPE == DEFAULT) {
            return original;
        }

        return CURRENT_TYPE.isModern();
    }

    /**
     * Injection point.
     */
    @Export
    public static boolean getMiniplayerDoubleTapAction(boolean original) {
        if (CURRENT_TYPE == DEFAULT) {
            return original;
        }

        return DOUBLE_TAP_ACTION_ENABLED;
    }

    /**
     * Injection point.
     */
    @Export
    public static boolean getMiniplayerDragAndDrop(boolean original) {
        if (CURRENT_TYPE == DEFAULT) {
            return original;
        }

        return DRAG_AND_DROP_ENABLED;
    }

    /**
     * Injection point.
     */
    @Export(name = "getRoundedCornersOverride")
    public static boolean getRoundedCorners(boolean original) {
        if (CURRENT_TYPE == DEFAULT) {
            return original;
        }

        return roundedCornersEnabled();
    }

    /**
     * Injection point.
     */
    @Export(name = "getRoundedCorners")
    public static boolean getRoundedCorners() {
        return !roundedCornersEnabled();
    }

    /**
     * The glass minimal bar rounds the bar and the video itself, to the corners of the glass.
     */
    private static boolean roundedCornersEnabled() {
        return MINIPLAYER_ROUNDED_CORNERS_ENABLED
                && !GLASS_MINIPLAYER_ENABLED;
    }

    /**
     * Injection point.
     */
    @Export(name = "getHorizontalDrag")
    public static boolean getHorizontalDrag() {
        return !MINIPLAYER_HORIZONTAL_DRAG_ENABLED;
    }

    /**
     * Injection point.
     */
    @Export(name = "getHorizontalDragOverride")
    public static boolean getHorizontalDrag(boolean original) {
        if (CURRENT_TYPE == DEFAULT) {
            return original;
        }

        return MINIPLAYER_HORIZONTAL_DRAG_ENABLED;
    }

    /**
     * Injection point.
     */
    @Export
    public static boolean pausePlaybackWithHorizontalDrag() {
        return MINIPLAYER_HORIZONTAL_DRAG_ENABLED && !PlayerMiniplayerSettings.miniplayerDisableHorizontalDragPlayback.getValue();
    }

    /**
     * Injection point.
     * Check if the button to show the miniplayer from offscreen is pressed and skip
     * the code to change the miniplayer param offsets to prevent repositioning.
     */
    @Export
    public static void enableOffScreenMiniplayerButtonPressed(MotionEvent motionEvent) {
        if (!PlayerMiniplayerSettings.miniplayerDisableHorizontalReposition.getValue()) {
            return;
        }

        if (miniplayerOffscreenState > 0 &&
                motionEvent.getAction() == MotionEvent.ACTION_UP &&
                motionEvent.getEventTime() - motionEvent.getDownTime() < 200) {
            offScreenMiniplayerButtonPressed = true;

            Utils.runOnMainThreadDelayed(
                    () -> offScreenMiniplayerButtonPressed = false,
                    1000
            );
        }
    }

    /**
     * Injection point.
     * Forcefully set the current params of miniplayer rect to the device offscreen offsets, only when the miniplayer is set
     * offscreen, in order to prevent miniplayer from being shown itself during the user's navigation across the app.
     */
    @Export
    public static Rect blockOffscreenMiniplayerHorizontalReposition(Rect currentRect, Rect previousRect) {
        if (MINIMAL_BAR_SELECTED || !PlayerMiniplayerSettings.miniplayerDisableHorizontalReposition.getValue()) {
            miniplayerOffscreenState = 0;
            return currentRect;
        }

        // Retrieve `displayMetrics` at runtime to ensure correct calculations for foldable devices.
        DisplayMetrics displayMetrics = Utils.getContext().getResources().getDisplayMetrics();
        int screenWidth = displayMetrics.widthPixels;

        if (!offScreenMiniplayerButtonPressed) {
            int previousRectTop = previousRect.top;
            int previousRectLeft = previousRect.left;
            int originalWidth = currentRect.width();

            if (previousRectLeft >= 0 && previousRect.right <= screenWidth) {
                miniplayerOffscreenState = 0;
            }
            if (previousRectLeft != screenWidth || currentRect.left >= screenWidth) {
                // Keep the left edge hidden.
                if (previousRectLeft < 0 && previousRect.right == 0 && currentRect.right > 0) {
                    currentRect.left = -originalWidth;
                    currentRect.right = 0;
                    miniplayerOffscreenState = 1;
                }
            } else {
                // Keep the right edge hidden.
                currentRect.left = screenWidth;
                currentRect.right = screenWidth + originalWidth;
                miniplayerOffscreenState = 2;
            }

            // Offscreen params is forcefully set to preserve the vertical position.
            if (miniplayerOffscreenState > 0 && currentRect.top != previousRectTop) {
                currentRect.top = previousRectTop;
                currentRect.bottom = previousRect.bottom;
            }
        } else {
            if (miniplayerOffscreenState > 0) {
                // Button to show the miniplayer from its offscreen position is pressed.
                // Inset the outer edge on either side. Restoring the left edge at the
                // right inset would leave only a narrow strip available for touches.
                int originalWidth = currentRect.width();
                int travel = Math.max(0, screenWidth - originalWidth);
                int inset = Math.min(horizontalPositionJump, travel);
                currentRect.left = miniplayerOffscreenState == 1 ? inset : travel - inset;
                currentRect.right = currentRect.left + originalWidth;

                miniplayerOffscreenState = 0;
            }
        }

        return currentRect;
    }

    /**
     * Injection point.
     */
    @Export
    public static boolean getMaximizeAnimation(boolean original) {
        // This must be forced on if horizontal drag is enabled,
        // otherwise the UI has visual glitches when maximizing the miniplayer.
        if (MINIPLAYER_HORIZONTAL_DRAG_ENABLED) {
            return true;
        }

        return original;
    }

    /**
     * Injection point.
     */
    @Export
    public static int getMiniplayerDefaultSize(int original) {
        if (CURRENT_TYPE.isModern()) {
            if (MINIPLAYER_SIZE == 0) {
                setMiniPlayerSize();
            }
            if (MINIPLAYER_SIZE != 0) {
                return MINIPLAYER_SIZE;
            }
        }

        return original;
    }

    /**
     * Injection point.
     */
    @Export
    public static void hideMiniplayerExpandButton(View view) {
        hideModernOverlayButton(view, true, false);
    }

    /**
     * Injection point.
     */
    @Export
    public static void hideMiniplayerCloseButton(View view) {
        hideModernOverlayButton(view, true, true);
    }

    /**
     * Injection point.
     */
    @Export
    public static void hideMiniplayerActionButton(View view) {
        hideModernOverlayButton(view, CURRENT_TYPE == MODERN_4, false);
    }

    private static void hideModernOverlayButton(View view, boolean hideInExplicitMode, boolean closeButton) {
        MinimalMiniplayerPatch.setModernOverlayButton(view);

        boolean defaultType = isDefaultMiniplayerType(CURRENT_TYPE);
        boolean hide = defaultType
                ? view != null && shouldHideDefaultOverlayButton(view.getContext())
                : hideInExplicitMode && HIDE_OVERLAY_BUTTONS_ENABLED;
        if (defaultType && hide && closeButton) {
            DefaultMiniplayerDismissGesture.setModernClose(view);
        }

        Utils.hideViewByRemovingFromParentUnderCondition(hide, view);
    }

    static boolean shouldHideDefaultOverlayButton(Context context) {
        if (!HIDE_OVERLAY_BUTTONS_ENABLED || !isDefaultMiniplayerType(CURRENT_TYPE)) {
            return false;
        }

        // Screen readers need a reachable button; background automation services do not.
        AccessibilityManager accessibility = context.getSystemService(AccessibilityManager.class);
        return accessibility == null || !accessibility.isTouchExplorationEnabled();
    }

    /**
     * Observes the native watch layout's touch dispatch without intercepting it.
     */
    @Export
    public static void onDefaultMiniplayerTouch(View watchLayout, MotionEvent event) {
        if (HIDE_OVERLAY_BUTTONS_ENABLED && isDefaultMiniplayerType(CURRENT_TYPE)) {
            DefaultMiniplayerDismissGesture.observe(watchLayout, event);
        }
    }

    /**
     * Injection point.
     */
    public static void hideMiniplayerRewindForward(View view) {
        Utils.hideViewByRemovingFromParentUnderCondition(HIDE_REWIND_FORWARD_ENABLED, view);
    }

    /**
     * Injection point.
     */
    @Export
    public static void hideMiniplayerSubTexts(View view) {
        try {
            // Different subviews are passed in, but only TextView is of interest here.
            if (HIDE_SUBTEXT_ENABLED && view instanceof TextView) {
                Logger.printDebug(() -> "Hiding subtext view");
                Utils.hideViewByRemovingFromParentUnderCondition(true, view);
            }
        } catch (Exception ex) {
            Logger.printException(() -> "hideMiniplayerSubTexts failure", ex);
        }
    }

    /**
     * Injection point.
     */
    public static void playerOverlayGroupCreated(View group) {
        try {
            if (HIDE_BROKEN_MODERN_2_SUBTITLE && MODERN_OVERLAY_SUBTITLE_TEXT != 0) {
                if (group instanceof ViewGroup viewGroup) {
                    View subtitleText = Utils.getChildView(viewGroup, true,
                            view -> view.getId() == MODERN_OVERLAY_SUBTITLE_TEXT);

                    if (subtitleText != null) {
                        subtitleText.setVisibility(View.GONE);
                        Logger.printDebug(() -> "Modern overlay subtitle view set to hidden");
                    }
                }
            }
        } catch (Exception ex) {
            Logger.printException(() -> "playerOverlayGroupCreated failure", ex);
        }
    }

    /**
     * Injection point.
     */
    @Export
    public static boolean allowBoldIcons(boolean original) {
        if (CURRENT_TYPE == MINIMAL) {
            // Minimal player does not have the correct pause/play icon (it's too large).
            // Use the non-bold icons instead.
            return false;
        }

        return original;
    }

    /**
     * Injection point.
     * <p>
     * Fixes the fullscreen button tint when the minimal miniplayer type is selected.
     * The minimal type applies a theme where {@code ytOverlayButtonPrimary} resolves to gray
     * instead of white, making the fullscreen button appear gray.
     */
    public static void fixMinimalMiniplayerFullscreenButtonTint(View view) {
        if (CURRENT_TYPE != MINIMAL) return;

        if (view instanceof ImageView imageView) {
            imageView.setImageTintList(ColorStateList.valueOf(0xFFFFFFFF));
        }
    }

    /**
     * Injection point.
     */
    public static void overrideMiniplayerActionButtonDrawable(ImageView view, int contentDescriptionId) {
        if (!IS_21_17_OR_GREATER || CURRENT_TYPE != MINIMAL) {
            return;
        }

        try {
            String drawableName = MINIMAL_PLAYER_DRAWABLES.get(
                    view.getResources().getResourceEntryName(contentDescriptionId));
            if (drawableName != null) {
                Drawable drawable = ResourceUtils.getDrawable(drawableName);
                if (drawable != null) {
                    view.setImageDrawable(drawable);
                }
            }
        } catch (Resources.NotFoundException ex) {
            Logger.printDebug(() -> "overrideMiniplayerActionButtonDrawable failure", ex);
        }
    }
}
