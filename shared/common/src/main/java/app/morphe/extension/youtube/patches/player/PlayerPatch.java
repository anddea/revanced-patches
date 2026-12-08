/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 * https://github.com/MorpheApp/morphe-patches/pull/2282
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 * Compatibility adaptations from lavinhoque33; modified for Reseam, 2026-12-03.
 */

package app.morphe.extension.youtube.patches.player;

import static app.morphe.extension.shared.utils.Utils.hideViewBy0dpUnderCondition;
import static app.morphe.extension.shared.utils.Utils.hideViewByRemovingFromParentUnderCondition;
import static app.morphe.extension.shared.utils.Utils.hideViewUnderCondition;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.DrawableWrapper;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.support.v7.widget.RecyclerView;
import android.util.Base64;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.ViewStub;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.RelativeLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.coordinatorlayout.widget.CoordinatorLayout;

import com.google.android.libraries.youtube.innertube.model.media.VideoQuality;

import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.StringUtils;

import java.lang.ref.WeakReference;
import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

import app.morphe.extension.shared.settings.BaseAppSettings;
import app.morphe.extension.shared.settings.SeekBarRanges;
import app.morphe.extension.shared.settings.SettingValues;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.ResourceUtils;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.ambientlight.AmbientLightController;
import app.morphe.extension.youtube.innertube.NextResponseOuterClass.NewElement;
import app.morphe.extension.youtube.patches.utils.InitializationPatch;
import app.morphe.extension.youtube.patches.utils.PatchStatus;
import app.morphe.extension.youtube.patches.video.VideoQualityPatch.VideoQualityInterface;
import app.morphe.extension.youtube.settings.PlayerAmbientModeSettings;
import app.morphe.extension.youtube.settings.PlayerButtonsSettings;
import app.morphe.extension.youtube.settings.PlayerCommentsSettings;
import app.morphe.extension.youtube.settings.PlayerFlyoutMenuSettings;
import app.morphe.extension.youtube.settings.PlayerFullscreenSettings;
import app.morphe.extension.youtube.settings.PlayerHapticFeedbackSettings;
import app.morphe.extension.youtube.settings.PlayerSeekbarSettings;
import app.morphe.extension.youtube.settings.PlayerSettings;
import app.morphe.extension.youtube.settings.PlayerVideoDescriptionSettings;
import app.morphe.extension.youtube.settings.YouTubeActivityHook;
import app.morphe.extension.youtube.shared.EngagementPanel;
import app.morphe.extension.youtube.shared.PlayerType;
import app.morphe.extension.youtube.shared.RootView;
import app.morphe.extension.youtube.shared.VideoInformation;
import app.morphe.extension.youtube.utils.VideoUtils;
import app.reseam.runtime.Export;
import app.reseam.runtime.ToggleValue;

@SuppressWarnings({"unused", "deprecation"})
public class PlayerPatch {
    private static final int FULLSCREEN_HIDDEN_Y_OFFSET = 100000;

    private static final int CONTROL_BUTTONS_BACKGROUND_OPACITY =
            SeekBarRanges.clampToRange(PlayerButtonsSettings.playerControlButtonsBackgroundOpacity);

    /** At the app default the drawables are left untouched, so the stock look stays exact. */
    private static final boolean CONTROL_BUTTONS_BACKGROUND_OPACITY_CHANGED =
            CONTROL_BUTTONS_BACKGROUND_OPACITY
                    != SettingValues.intDefault(PlayerButtonsSettings.playerControlButtonsBackgroundOpacity);

    private static final int PLAYER_OVERLAY_OPACITY_LEVEL;
    private static final int QUICK_ACTIONS_MARGIN_TOP;
    private static final float SPEED_OVERLAY_VALUE;

    static {
        final int opacity = SettingValues.intValue(PlayerSettings.customPlayerOverlayOpacity);
        PLAYER_OVERLAY_OPACITY_LEVEL = (opacity * 255) / 100;

        SPEED_OVERLAY_VALUE = SettingValues.floatValue(PlayerSettings.speedOverlayValue);

        final int topMargin = SettingValues.intValue(PlayerFullscreenSettings.quickActionsTopMargin);

        QUICK_ACTIONS_MARGIN_TOP = Utils.dipToPixels(topMargin);
    }

    // region [Ambient mode control] patch

    /**
     * Constant found in: androidx.window.embedding.DividerAttributes
     */
    private static final int DIVIDER_ATTRIBUTES_COLOR_SYSTEM_DEFAULT = -16777216;

    @Export
    public static boolean bypassAmbientModeRestrictions(boolean original) {
        return !PlayerAmbientModeSettings.bypassAmbientModeRestrictions.getValue() && original;
    }

    /**
     * Disable Ambient mode.
     */
    @Export
    public static boolean disableAmbientMode(boolean original) {
        return !PlayerAmbientModeSettings.disableAmbientMode.getValue() && !AmbientLightController.replacesAmbientMode() && original;
    }

    /**
     * CinematicContainerRenderer field 3 (presentation style) DYNAMIC_BLURRED:
     * the background takes the colors of the video.
     */
    private static final int PRESENTATION_STYLE_DYNAMIC_BLURRED = 5;

    /**
     * CinematicContainerRenderer used when the /next response has none.
     * Serialized from a server response, with field 3 (presentation style) = 5 (DYNAMIC_BLURRED)
     * and field 4.11 (ambient mode on by default) = true.
     */
    private static final String DEFAULT_CINEMATIC_CONTAINER_RENDERER =
            "EgsQ94CqmwMdAAAAABIGEPeAqpsDEgsQgICAmAMdAACAPxgFIpEBCICAgPgPEICAgPgPGg0IkE4QiCcdAACAPyAUJQAAIEAoATUA"
                    + "AIA/PQAAgkNFmpmZP00AAMA/VQAAgD9YAWpSDQAAIEAVAAAgQB0AACBAJQAAIEAyPBIREPeAqpsDHQAAAAAI94CqmwMSERCA"
                    + "gICYAx0AAIA/CICAgJgDCAIdAAAAPyUAAAA/LQAAgD81AACAPw==";

    /**
     * Injection point. The /next response can have no CinematicContainerRenderer, a static color
     * style or ambient mode off by default, so the renderer of the server is overridden.
     *
     * @return The renderer the player uses, an empty one when ambient mode is disabled.
     */
    @Export
    public static Object forceAmbientModeRenderer(Object state, Object renderer) {
        if (!disableAmbientMode(true)) {
            // 21.43+ has no feature flags that turn ambient mode off.
            return AmbientModeRenderer.emptyRenderer();
        }
        if (AmbientModeRenderer.isWaiting(state)) {
            return renderer;
        }
        Object forced = AmbientModeRenderer.renderer(renderer);
        if (forced == null) {
            forced = AmbientModeRenderer.parseRenderer(Base64.decode(DEFAULT_CINEMATIC_CONTAINER_RENDERER, Base64.DEFAULT));
        }
        AmbientModeRenderer.setHasBits(forced, AmbientModeRenderer.hasBits(forced) | AmbientModeRenderer.presentationStyleHasBit());
        AmbientModeRenderer.setPresentationStyle(forced, PRESENTATION_STYLE_DYNAMIC_BLURRED);
        // Only the default: the flyout menu toggle is saved separately and still applies.
        Object config = AmbientModeRenderer.config(forced);
        if (config != null) {
            AmbientModeRenderer.setEnabledByDefault(config, true);
        }
        return AmbientModeRenderer.withRenderer(forced);
    }

    /**
     * Injection point. A renderer counts as loaded once there is one.
     */
    @Export
    public static Object ambientModeRendererState(Object state, Object renderer) {
        return AmbientModeRenderer.renderer(renderer) != null ? AmbientModeRenderer.loadedState() : state;
    }

    public static boolean disableAmbientModeInFullscreen() {
        return !PlayerAmbientModeSettings.disableAmbientModeInFullscreen.getValue();
    }

    @Export
    public static int getFullScreenBackgroundColor(int originalColor) {
        if (PlayerAmbientModeSettings.disableAmbientModeInFullscreen.getValue() || AmbientLightController.replacesAmbientMode()) {
            return DIVIDER_ATTRIBUTES_COLOR_SYSTEM_DEFAULT;
        }

        return originalColor;
    }

    // endregion

    // region [Change player flyout menu toggles] patch

    @Export
    public static boolean changeSwitchToggle(boolean original) {
        return !PlayerFlyoutMenuSettings.changePlayerFlyoutMenuToggle.getValue() && original;
    }

    /**
     * @return The text of the cinematic lighting toggle, or null to keep the text of the app.
     */
    @Export
    public static String getCinematicLightingToggleString(Boolean enabled) {
        if (changeSwitchToggle(true)) {
            return null;
        }
        return getToggleString(enabled == Boolean.FALSE ? "stable_volume_off" : "stable_volume_on");
    }

    public static String getToggleString(String str) {
        return ResourceUtils.getString(str);
    }

    // endregion

    // region [Description components] patch

    // Base64 prefix for the player entity key containing AUTO_CHAPTERS.
    private static final String AUTO_CHAPTERS_ENTITY_KEY_PREFIX = "Eg1BVVRPX0NIQVBURVJT";

    @Export
    public static boolean hideAutoGeneratedChapters(@Nullable String markersKey) {
        return PlayerVideoDescriptionSettings.hideAutoGeneratedChapters.getValue()
                && markersKey != null
                && (markersKey.equals("AUTO_CHAPTERS")
                || markersKey.startsWith(AUTO_CHAPTERS_ENTITY_KEY_PREFIX));
    }

    @Export
    public static boolean disableRollingNumberAnimations() {
        return PlayerVideoDescriptionSettings.disableRollingNumberAnimations.getValue();
    }

    /**
     * view id R.id.content
     */
    private static final int contentId = ResourceUtils.getIdIdentifier("content");
    private static final boolean EXPAND_VIDEO_DESCRIPTION = PlayerVideoDescriptionSettings.expandVideoDescription.getValue();

    /**
     * The last time the clickDescriptionView method was called.
     */
    private static long lastTimeDescriptionViewInvoked;

    @Export
    public static void onVideoDescriptionCreate(RecyclerView recyclerView) {
        if (!EXPAND_VIDEO_DESCRIPTION)
            return;

        recyclerView.getViewTreeObserver().addOnDrawListener(() -> {
            try {
                // Video description panel is only open when the player is active.
                if (!RootView.isPlayerActive()) {
                    return;
                }
                // Video description's recyclerView is a child view of [contentId].
                if (!(recyclerView.getParent().getParent() instanceof View contentView)) {
                    return;
                }
                if (contentView.getId() != contentId) {
                    return;
                }
                // Check description panel opened.
                if (!EngagementPanel.isDescription()) {
                    return;
                }
                // The first view group contains information such as the video's title, like count, and number of views.
                if (!(recyclerView.getChildAt(0) instanceof ViewGroup primaryViewGroup)) {
                    return;
                }
                if (primaryViewGroup.getChildCount() < 2) {
                    return;
                }
                // Typically, descriptionView is placed as the second child of recyclerView.
                if (recyclerView.getChildAt(1) instanceof ViewGroup viewGroup) {
                    clickDescriptionView(viewGroup);
                }
                // In some videos, descriptionView is placed as the third child of recyclerView.
                if (recyclerView.getChildAt(2) instanceof ViewGroup viewGroup) {
                    clickDescriptionView(viewGroup);
                }
                // Even if both methods are performed, there is no major issue with the operation of the patch.
            } catch (Exception ex) {
                Logger.printException(() -> "onVideoDescriptionCreate failed.", ex);
            }
        });
    }

    private static void clickDescriptionView(@NonNull ViewGroup descriptionViewGroup) {
        final View descriptionView = descriptionViewGroup.getChildAt(0);
        if (descriptionView == null) {
            return;
        }
        // This method is sometimes used multiple times.
        // To prevent this, ignore method reuse within 1 second.
        final long now = System.currentTimeMillis();
        if (now - lastTimeDescriptionViewInvoked < 1000) {
            return;
        }
        lastTimeDescriptionViewInvoked = now;

        // The type of descriptionView can be either ViewGroup or TextView. (A/B tests)
        // If the type of descriptionView is TextView, longer delay is required.
        final long delayMillis = descriptionView instanceof TextView
                ? 750
                : 200;

        Utils.runOnMainThreadDelayed(() -> Utils.clickView(descriptionView), delayMillis);
    }

    /**
     * This method is invoked only when the view type of descriptionView is {@link TextView}. (A/B tests)
     *
     * @param textView descriptionView.
     * @param original Whether to apply {@link TextView#setTextIsSelectable}.
     *                 Patch replaces the {@link TextView#setTextIsSelectable} method invoke.
     */
    @Export
    public static void disableVideoDescriptionInteraction(TextView textView, boolean original) {
        if (textView != null) {
            textView.setTextIsSelectable(
                    !PlayerVideoDescriptionSettings.disableVideoDescriptionInteraction.getValue() && original
            );
        }
    }

    // endregion

    // region [Disable haptic feedback] patch

    @Export
    public static boolean disableChapterVibrate() {
        return PlayerHapticFeedbackSettings.disableHapticFeedbackChapters.getValue();
    }

    @Export
    public static boolean disablePreciseSeekingVibrate() {
        return PlayerHapticFeedbackSettings.disableHapticFeedbackPreciseSeeking.getValue();
    }

    @Export
    public static boolean disableSeekUndoVibrate() {
        return PlayerHapticFeedbackSettings.disableHapticFeedbackSeekUndo.getValue();
    }

    @Export
    public static Object disableTapAndHoldVibrate(Object vibrator) {
        return PlayerHapticFeedbackSettings.disableHapticFeedbackTapAndHold.getValue()
                ? null
                : vibrator;
    }

    @Export
    public static boolean disableZoomVibrate() {
        return PlayerHapticFeedbackSettings.disableHapticFeedbackZoom.getValue();
    }

    @Export(name = "vibrateEffect")
    public static void vibrate(Vibrator vibrator, VibrationEffect vibrationEffect) {
        if (disableVibrate()) return;
        vibrator.vibrate(vibrationEffect);
    }

    @Export(name = "vibrateMilliseconds")
    public static void vibrate(Vibrator vibrator, long milliseconds) {
        if (disableVibrate()) return;
        vibrator.vibrate(milliseconds);
    }

    private static boolean disableVibrate() {
        return PlayerHapticFeedbackSettings.disableHapticFeedbackChapters.getValue()
                && PlayerHapticFeedbackSettings.disableHapticFeedbackPreciseSeeking.getValue()
                && PlayerHapticFeedbackSettings.disableHapticFeedbackSeekUndo.getValue()
                && PlayerHapticFeedbackSettings.disableHapticFeedbackTapAndHold.getValue()
                && PlayerHapticFeedbackSettings.disableHapticFeedbackZoom.getValue();
    }

    // endregion

    // region [Fullscreen components] patch

    @Export
    public static void disableEngagementPanels(CoordinatorLayout coordinatorLayout) {
        if (!PlayerFullscreenSettings.disableEngagementPanel.getValue()) return;
        coordinatorLayout.setVisibility(View.GONE);
    }

    @Export
    public static void showVideoTitleSection(FrameLayout frameLayout, View view) {
        final boolean isEnabled = PlayerFullscreenSettings.showVideoTitleSection.getValue() || !PlayerFullscreenSettings.disableEngagementPanel.getValue();

        if (isEnabled) {
            frameLayout.addView(view);
        }
    }

    @Export
    public static boolean hideAutoPlayPreview() {
        return PlayerFullscreenSettings.hideAutoplayPreview.getValue();
    }

    @Export
    public static boolean hideRelatedVideoOverlay() {
        return PlayerFullscreenSettings.hideRelatedVideosOverlay.getValue();
    }

    @Export
    public static void hideQuickActions(View view) {
        final boolean isEnabled = PlayerFullscreenSettings.disableEngagementPanel.getValue() || PlayerFullscreenSettings.hideQuickActions.getValue();

        Utils.hideViewBy0dpUnderCondition(
                isEnabled,
                view
        );
    }

    @Export
    public static void setQuickActionMargin(View view) {
        int topMarginPx = getQuickActionsTopMargin();
        if (topMarginPx == 0) {
            return;
        }

        if (!(view.getLayoutParams() instanceof ViewGroup.MarginLayoutParams mlp))
            return;

        mlp.setMargins(
                mlp.leftMargin,
                topMarginPx,
                mlp.rightMargin,
                mlp.bottomMargin
        );
    }

    @Export
    public static boolean enableCompactControlsOverlay(boolean original) {
        return PlayerFullscreenSettings.enableCompactControlsOverlay.getValue() || original;
    }

    @Export
    public static boolean disableLandScapeMode(boolean original) {
        return PlayerFullscreenSettings.disableLandscapeMode.getValue() || original;
    }

    private static volatile boolean isScreenOn;

    @Export
    public static boolean keepFullscreen(boolean original) {
        if (!PlayerFullscreenSettings.keepLandscapeMode.getValue())
            return original;

        return isScreenOn;
    }

    @Export
    public static void setScreenOn() {
        if (!PlayerFullscreenSettings.keepLandscapeMode.getValue())
            return;

        isScreenOn = true;
        Utils.runOnMainThreadDelayed(() -> isScreenOn = false, SettingValues.longValue(PlayerFullscreenSettings.keepLandscapeModeTimeout));
    }

    // endregion

    // region [Hide comments component] patch

    @Export
    public static void changeEmojiPickerOpacity(ImageView imageView) {
        if (!PlayerCommentsSettings.hideCommentsEmojiAndTimestampButtons.getValue())
            return;

        imageView.setImageAlpha(0);
    }

    @Nullable
    @Export
    public static Object disableEmojiPickerOnClickListener(@Nullable Object object) {
        return PlayerCommentsSettings.hideCommentsEmojiAndTimestampButtons.getValue() ? null : object;
    }

    private static final String CHIP_BAR_PATH_PREFIX = "chip_bar.";

    @Export
    public static void sanitizeCommentsCategoryBar(@NonNull List<Object> list, @NonNull String identifier) {
        try {
            if (PlayerCommentsSettings.sanitizeCommentsCategoryBar.getValue() &&
                    identifier.startsWith(CHIP_BAR_PATH_PREFIX) &&
                    PlayerType.getCurrent().isMaximizedOrFullscreen()
            ) {
                int listSize = list.size();
                if (listSize > 2) {
                    list.subList(1, listSize - 1).clear();
                }
            }
        } catch (Exception ex) {
            Logger.printException(() -> "sanitizeCommentsCategoryBar failure", ex);
        }
    }

    // endregion

    // region [Hide player buttons] patch

    @Export
    public static boolean hideAutoPlayButton() {
        return PlayerButtonsSettings.hidePlayerAutoplayButton.getValue();
    }

    @Export(name = "hideCaptionsButtonFlag")
    public static boolean hideCaptionsButton(boolean original) {
        return !PlayerButtonsSettings.hidePlayerCaptionsButton.getValue() && original;
    }

    @Export(name = "hideCaptionsButtonView")
    public static void hideCaptionsButton(View view) {
        Utils.hideViewUnderCondition(PlayerButtonsSettings.hidePlayerCaptionsButton, view);
    }

    @Export
    public static void hideCollapseButton(ImageView imageView) {
        if (!PlayerButtonsSettings.hidePlayerCollapseButton.getValue())
            return;

        imageView.setImageResource(android.R.color.transparent);
        imageView.setImageAlpha(0);
        imageView.setEnabled(false);

        var layoutParams = imageView.getLayoutParams();
        if (layoutParams instanceof RelativeLayout.LayoutParams) {
            RelativeLayout.LayoutParams lp = new RelativeLayout.LayoutParams(0, 0);
            imageView.setLayoutParams(lp);
        } else {
            Logger.printDebug(() -> "Unknown collapse button layout params: " + layoutParams);
        }
    }

    @Export
    public static void setTitleAnchorStartMargin(View titleAnchorView) {
        if (!PlayerButtonsSettings.hidePlayerCollapseButton.getValue())
            return;

        var layoutParams = titleAnchorView.getLayoutParams();
        if (titleAnchorView.getLayoutParams() instanceof RelativeLayout.LayoutParams lp) {
            lp.setMarginStart(0);
        } else {
            Logger.printDebug(() -> "Unknown title anchor layout params: " + layoutParams);
        }
    }

    @Export
    public static ImageView hideFullscreenButton(ImageView imageView) {
        final boolean hideView = PlayerButtonsSettings.hidePlayerFullscreenButton.getValue();

        if (!hideView) {
            if (imageView != null) {
                Drawable background = imageView.getBackground();
                if (background != null) {
                    imageView.setBackground(applyControlButtonsBackgroundOpacity(background));
                }
            }
            return imageView;
        }

        if (imageView == null) {
            return null;
        }

        if (!YouTubeActivityHook.useBoldIcons(true)) {
            imageView.setVisibility(View.GONE);
            return null;
        }

        // Cannot remove the button because the bold overlay player buttons rely on draw updates
        // to control fade in/out. Move it offscreen instead.
        imageView.setY(imageView.getY() - FULLSCREEN_HIDDEN_Y_OFFSET);
        return imageView;
    }

    @Export
    public static boolean hidePreviousNextButton(boolean previousOrNextButtonVisible) {
        return !PlayerButtonsSettings.hidePlayerPreviousNextButton.getValue() && previousOrNextButtonVisible;
    }

    @Export
    public static void hidePreviousNextButtons(View parentView) {
        if (!PlayerButtonsSettings.hidePlayerPreviousNextButton.getValue()) {
            return;
        }

        hideView(parentView, "player_control_previous_button_touch_area");
        hideView(parentView, "player_control_next_button_touch_area");
    }

    private static void hideView(View parentView, String name) {
        int resourceId = ResourceUtils.getIdIdentifier(name);

        // Must use a deferred call to the main thread; hiding immediately crashes the layout.
        Utils.runOnMainThread(() -> {
            View targetView = parentView.findViewById(resourceId);
            if (targetView == null) {
                Logger.printException(() -> "Could not find player button: R.id." + name);
                return;
            }

            Utils.hideViewByRemovingFromParentUnderCondition(true, targetView);
        });
    }

    @Export
    public static boolean hideMusicButton() {
        return PlayerButtonsSettings.hidePlayerYoutubeMusicButton.getValue();
    }

    /**
     * Injection point.
     * Inflates the layout of the control buttons group and styles its backgrounds.
     */
    @Export
    public static View inflateControlButtonsGroupLayout(ViewStub viewStub) {
        View rootView = viewStub.inflate();
        hidePlayerControlButtonsBackground(rootView);
        return rootView;
    }

    /**
     * Injection point.
     */
    public static void hidePlayerControlButtonsBackground(View rootView) {
        styleControlButtonsBackground(rootView);
    }

    /**
     * Injection point.
     */
    public static void styleControlButtonsBackground(View rootView) {
        try {
            // Each button is an ImageView with a background set to another drawable.
            if (PlayerButtonsSettings.hidePlayerControlButtonsBackground.getValue()) {
                forEachImageViewRecursive(rootView, imageView -> imageView.setBackground(null));
                stylePillBackgrounds(rootView);
            } else if (CONTROL_BUTTONS_BACKGROUND_OPACITY_CHANGED) {
                forEachImageViewRecursive(rootView, imageView -> {
                    Drawable background = imageView.getBackground();
                    if (background != null) {
                        imageView.setBackground(applyControlButtonsBackgroundOpacity(background));
                    }
                });

                stylePillBackgrounds(rootView);
            }
        } catch (Exception ex) {
            Logger.printException(() -> "styleControlButtonsBackground failure", ex);
        }

    }

    /**
     * Bottom overlay views that carry the same background as the control buttons,
     * but drawn as a pill instead of a circle.
     */
    private static final String[] PILL_BACKGROUND_RESOURCE_NAMES = {
            "timestamps_container", // Current time and duration.
            "time_bar_chapter_title",
            "time_bar_timeline_title",
    };

    private static class PillBackground {
        private final int id;
        private WeakReference<View> viewRef = new WeakReference<>(null);
        /** ConstantState of the background the opacity was last applied to. */
        @Nullable
        private Drawable.ConstantState backgroundSnapshot;

        PillBackground(String resourceName) {
            id = ResourceUtils.getIdIdentifier(resourceName);
        }

        /**
         * The timestamps pill is a container nested inside the one carrying the id,
         * and older app targets leave that inner container unnamed.
         */
        private static View pillOf(View view) {
            if (view instanceof ViewGroup group && group.getChildCount() > 0) {
                View first = group.getChildAt(0);
                if (first instanceof ViewGroup inner) {
                    return inner;
                }
            }
            return view;
        }

        void update(View rootView) {
            if (id == 0) return;

            View pill = viewRef.get();
            if (pill == null || !pill.isAttachedToWindow()) {
                View container = rootView.findViewById(id);
                if (container == null) return;

                pill = pillOf(container);
                viewRef = new WeakReference<>(pill);
                backgroundSnapshot = null;
            }

            Drawable background = pill.getBackground();
            if (background == null) return;

            if (PlayerButtonsSettings.hidePlayerControlButtonsBackground.getValue()) {
                pill.setBackground(null);
                backgroundSnapshot = null;
                return;
            }

            // A null state cannot be tracked, so fall through and rely on mutate() being idempotent.
            Drawable.ConstantState state = background.getConstantState();
            if (state != null && state == backgroundSnapshot) return;

            Drawable styled = applyControlButtonsBackgroundOpacity(background);
            if (styled != background) {
                pill.setBackground(styled);
            }
            backgroundSnapshot = styled.getConstantState();
        }
    }

    /**
     * The pills live in the bottom overlay container, which is inflated from a stub of its own
     * and can appear after the control buttons, so they are resolved on a draw pass instead.
     */
    private static void stylePillBackgrounds(View controlsView) {
        // The buttons and the bottom overlay are inflated into the same controls layout,
        // so the pills are searched for from the shared parent and not from the buttons.
        if (!(controlsView.getParent() instanceof ViewGroup controlsLayout)) {
            Logger.printDebug(() -> "Unknown control buttons parent: " + controlsView.getParent());
            return;
        }

        PillBackground[] pills = new PillBackground[PILL_BACKGROUND_RESOURCE_NAMES.length];
        for (int i = 0, length = pills.length; i < length; i++) {
            pills[i] = new PillBackground(PILL_BACKGROUND_RESOURCE_NAMES[i]);
        }

        controlsView.getViewTreeObserver().addOnPreDrawListener(() -> {
            try {
                for (PillBackground pill : pills) {
                    pill.update(controlsLayout);
                }
            } catch (Exception ex) {
                Logger.printDebug(() -> "Could not style player overlay pill background", ex);
            }
            return true;
        });
    }

    /**
     * Also used for the bottom overlay buttons, which copy their background from the
     * fullscreen button instead of declaring one in a layout.
     *
     * @return the drawable to use, unchanged if the opacity is left at the app default.
     */
    public static Drawable applyControlButtonsBackgroundOpacity(Drawable background) {
        if (background != null
                && CONTROL_BUTTONS_BACKGROUND_OPACITY_CHANGED
                && !PlayerButtonsSettings.hidePlayerControlButtonsBackground.getValue()) {
            // Mutate so the color does not leak into the same drawable used elsewhere.
            background = background.mutate();
            setSolidColorOpacityRecursive(background);
        }

        return background;
    }

    /**
     * The circle's transparency is baked into its solid color, so the color is replaced.
     * setAlpha() only scales what is already there and can never exceed the app default.
     */
    private static void setSolidColorOpacityRecursive(Drawable drawable) {
        if (drawable instanceof GradientDrawable gradient) {
            ColorStateList color = gradient.getColor();
            if (color != null) {
                final int rgb = color.getDefaultColor();
                // Replacing the alpha rather than scaling it keeps this safe to apply twice.
                gradient.setColor(Color.argb(
                        CONTROL_BUTTONS_BACKGROUND_OPACITY * 255 / 100,
                        Color.red(rgb),
                        Color.green(rgb),
                        Color.blue(rgb)));
            }
        } else if (drawable instanceof LayerDrawable layers) {
            for (int i = 0, count = layers.getNumberOfLayers(); i < count; i++) {
                setSolidColorOpacityRecursive(layers.getDrawable(i));
            }
        } else if (drawable instanceof DrawableWrapper wrapper) {
            // The bottom buttons get the circle wrapped in an InsetDrawable, which is not a
            // LayerDrawable and would otherwise be skipped.
            setSolidColorOpacityRecursive(wrapper.getDrawable());
        }
    }

    private static void forEachImageViewRecursive(View currentView, Consumer<ImageView> action) {
        if (currentView instanceof ImageView imageView) {
            action.accept(imageView);
        }

        if (currentView instanceof ViewGroup viewGroup) {
            for (int i = 0; i < viewGroup.getChildCount(); i++) {
                forEachImageViewRecursive(viewGroup.getChildAt(i), action);
            }
        }
    }

    // endregion

    // region [Player components] patch

    @Export
    public static void changeOpacity(ImageView scrimOverlay) {
        scrimOverlay.setImageAlpha(PLAYER_OVERLAY_OPACITY_LEVEL);

        // The top and bottom gradient scrims are siblings of the full screen scrim.
        if (scrimOverlay.getParent() instanceof View parent) {
            applyGradientScrimOpacity(parent, "top_gradient_scrim_overlay");
            applyGradientScrimOpacity(parent, "bottom_gradient_scrim_overlay");
        }
    }

    private static void applyGradientScrimOpacity(View parent, String resourceName) {
        int resourceId = ResourceUtils.getIdIdentifier(resourceName);
        if (resourceId == 0) return;

        View gradient = parent.findViewById(resourceId);
        if (gradient == null) {
            Logger.printDebug(() -> "Could not find player scrim: R.id." + resourceName);
            return;
        }

        // The gradients are set as a background rather than an image, so setImageAlpha
        // does nothing for them.
        Drawable background = gradient.getBackground();
        if (background != null) {
            // Mutate so the alpha does not leak into the same drawable used elsewhere.
            background.mutate().setAlpha(PLAYER_OVERLAY_OPACITY_LEVEL);
        }
    }

    /**
     * Used in YouTube 18.29.38 ~ 20.04.46.
     */
    private static boolean isAutoPopupPanel;

    /**
     * Used in YouTube 18.29.38 ~ 20.04.46.
     */
    public static boolean disableAutoPlayerPopupPanels(boolean isLiveChatOrPlaylistPanel) {
        if (!PlayerSettings.disableAutoPlayerPopupPanels.getValue()) {
            return false;
        }
        if (isLiveChatOrPlaylistPanel) {
            return true;
        }
        return isAutoPopupPanel && !RootView.isShortsActive();
    }

    /**
     * Used in YouTube 18.29.38 ~ 20.04.46.
     */
    public static void setInitVideoPanel(boolean initVideoPanel) {
        isAutoPopupPanel = initVideoPanel;
    }

    /**
     * Used in YouTube 20.05.46+.
     */
    @NonNull
    private static final AtomicBoolean newVideoStarted = new AtomicBoolean(false);

    /**
     * Used in YouTube 20.05.46+.
     */
    @Export(name = "disableAutoPlayerPopupPanel")
    public static boolean disableAutoPlayerPopupPanels(boolean isLiveChatOrPlaylistPanel, String panelId) {
        if (PlayerSettings.disableAutoPlayerPopupPanels.getValue()) {
            return isLiveChatOrPlaylistPanel || (panelId.equals("PAproduct_list") && newVideoStarted.get());
        }
        return false;
    }

    /**
     * Used in YouTube 20.05.46+.
     */
    @Export(name = "disableAutoPlayerPopupPanels")
    public static void disableAutoPlayerPopupPanels(@NonNull String newlyLoadedChannelId, @NonNull String newlyLoadedChannelName,
                                                    @NonNull String newlyLoadedVideoId, @NonNull String newlyLoadedVideoTitle,
                                                    final long newlyLoadedVideoLength, boolean newlyLoadedLiveStreamValue) {
        if (PlayerSettings.disableAutoPlayerPopupPanels.getValue() && newVideoStarted.compareAndSet(false, true)) {
            Utils.runOnMainThreadDelayed(() -> newVideoStarted.compareAndSet(true, false), 3000L);
        }
    }

    @NonNull
    public static String videoId = "";

    @Export
    public static void disableAutoSwitchMixPlaylists(@NonNull String newlyLoadedChannelId, @NonNull String newlyLoadedChannelName,
                                                     @NonNull String newlyLoadedVideoId, @NonNull String newlyLoadedVideoTitle,
                                                     final long newlyLoadedVideoLength, boolean newlyLoadedLiveStreamValue) {
        if (!PlayerSettings.disableAutoSwitchMixPlaylists.getValue()) {
            return;
        }
        if (PlayerType.getCurrent() == PlayerType.INLINE_MINIMAL) {
            return;
        }
        if (Objects.equals(newlyLoadedVideoId, videoId)) {
            return;
        }
        videoId = newlyLoadedVideoId;

        if (!VideoInformation.lastPlayerResponseIsAutoGeneratedMixPlaylist()) {
            return;
        }
        VideoUtils.pauseMedia();
        VideoUtils.openVideo(newlyLoadedVideoId);
    }

    @Export
    public static boolean disableDoubleTapChapters(boolean original) {
        return !PlayerSettings.disableChapterSkipDoubleTap.getValue() && original;
    }

    /**
     * Injection point.
     * Server config value that turns on the two-finger double tap chapter skip.
     * Some accounts get it turned off, so the gesture seeks by the double tap length
     * like a one-finger double tap, even when the chapter skip is not disabled.
     *
     * @return If the chapter skip is turned on.
     */
    @Export
    public static boolean enableDoubleTapChaptersConfig(boolean original) {
        return original || !PlayerSettings.disableChapterSkipDoubleTap.getValue();
    }

    /**
     * Injection point.
     * A/B flag that turns off the two-finger double tap chapter skip,
     * so the gesture seeks by the double tap length like a one-finger double tap.
     *
     * @return If the chapter skip is turned off.
     */
    @Export
    public static boolean disableDoubleTapChaptersFeatureFlag(boolean original) {
        return PlayerSettings.disableChapterSkipDoubleTap.getValue();
    }

    @Export(name = "disableSpeedOverlay")
    public static boolean disableSpeedOverlay() {
        return disableSpeedOverlay(true);
    }

    public static boolean disableSpeedOverlay(boolean original) {
        return !PlayerSettings.disableSpeedOverlay.getValue() && original;
    }

    @Export
    public static CharSequence onCharSequenceLoaded(@NonNull Object conversionContext,
                                                    @NonNull CharSequence charSequence) {
        try {
            if (PlayerSettings.disableSpeedOverlay.getValue() || SPEED_OVERLAY_VALUE == 2.0f) {
                return charSequence;
            }
            final String conversionContextString = conversionContext.toString();
            if (!conversionContextString.contains("identifierProperty=seek_edu_overlay_v2.")) {
                return charSequence;
            }
            if (!conversionContextString.contains("elementId=0,0,0,0,")) {
                return charSequence;
            }
            return VideoUtils.formatSpeedStringX(SPEED_OVERLAY_VALUE, 2) + ' ';
        } catch (Exception ex) {
            Logger.printException(() -> "onCharSequenceLoaded failed", ex);
        }
        return charSequence;
    }

    /**
     * Injection point.
     *
     * @param original The text shown above the Shorts player while a Short is held, such as "2x".
     */
    @Export
    public static String getShortsTapAndHoldText(String original) {
        if (SPEED_OVERLAY_VALUE == SettingValues.floatDefault(PlayerSettings.speedOverlayValue)) {
            return original;
        }
        return VideoUtils.formatSpeedStringX(SPEED_OVERLAY_VALUE, 0);
    }

    public static double speedOverlayValue() {
        return speedOverlayValue(2.0f);
    }

    @Export
    public static float speedOverlayValue(float original) {
        return SPEED_OVERLAY_VALUE;
    }

    @Export
    public static float speedOverlayRelativeValue(float original) {
        return PlayerSettings.disableSpeedOverlay.getValue() ? original : 0f;
    }

    @Export
    public static boolean hideChannelWatermark(boolean original) {
        return !PlayerSettings.hideChannelWatermark.getValue() && original;
    }

    @Export
    public static void hideCrowdfundingBox(View view) {
        hideViewBy0dpUnderCondition(PlayerSettings.hideCrowdfundingBox.getValue(), view);
    }

    @Export
    public static void hideDoubleTapOverlayFilter(View view) {
        hideViewByRemovingFromParentUnderCondition(PlayerSettings.hideDoubleTapOverlayFilter, view);
    }

    @Export(name = "shouldHideEndScreenCards")
    public static boolean hideEndScreenCards() {
        return PlayerSettings.hideEndScreenCards.getValue();
    }

    @Export(name = "hideEndScreenCards")
    public static void hideEndScreenCards(View view) {
        if (PlayerSettings.hideEndScreenCards.getValue()) {
            view.setVisibility(View.GONE);
        }
    }

    @Export
    public static boolean hideEndScreenSuggestedVideo() {
        return PlayerSettings.hideEndScreenSuggestedVideo.getValue();
    }

    @Export
    public static void skipAutoPlayCountdown(View view) {
        if (!hideEndScreenSuggestedVideo())
            return;
        if (!PlayerSettings.skipAutoplayCountdown.getValue())
            return;

        Utils.clickView(view);
    }

    @Export(name = "hideFilmstripOverlay")
    public static boolean hideFilmstripOverlay() {
        return PlayerSettings.hideFilmstripOverlay.getValue();
    }

    @Export(name = "hideFilmstripOverlayOverride")
    public static boolean hideFilmstripOverlay(boolean original) {
        return !PlayerSettings.hideFilmstripOverlay.getValue() && original;
    }

    @Export
    public static boolean hideInfoCard(boolean original) {
        return !PlayerSettings.hideInfoCards.getValue() && original;
    }

    public static boolean hideSeekMessage() {
        return PlayerSettings.hideSeekMessage.getValue();
    }

    @Nullable
    @Export(name = "hideSeekMessage")
    public static ViewStub hideSeekMessage(ViewStub viewStub) {
        return PlayerSettings.hideSeekMessage.getValue()
                ? null
                : viewStub;
    }

    public static boolean hideSeekUndoMessage() {
        return PlayerSettings.hideSeekUndoMessage.getValue();
    }

    @Export
    public static void hideSuggestedActions(View view) {
        hideViewUnderCondition(PlayerSettings.hideSuggestedAction.getValue(), view);
    }

    @Export
    public static boolean hideZoomOverlay() {
        return PlayerSettings.hideZoomOverlay.getValue();
    }

    // endregion

    // region [Hide player flyout menu] patch

    /**
     * Advanced video quality bottom sheet body.
     */
    private static final String ADVANCED_VIDEO_QUALITY_BODY_PATH = "advanced_quality_sheet_content.e";
    /**
     * Advanced video quality bottom sheet header.
     */
    private static final String ADVANCED_VIDEO_QUALITY_HEADER_PATH = "quality_sheet_header.e";
    /**
     * Base video quality bottom sheet header.
     */
    private static final String BASE_VIDEO_QUALITY_HEADER_PATH = "quick_quality_sheet_content.e";
    /**
     * Captions bottom sheet body.
     */
    private static final String CAPTIONS_BODY_PATH = "captions_sheet_content.e";

    private static final String ELEMENT_IDENTIFIER_COMPONENT = "ComponentType";
    private static final String ELEMENT_IDENTIFIER_CONTAINER = "Container";

    private static final String[] PLAYER_FLYOUT_QUALITY_HEADER_IDENTIFIERS = new String[]{
            ADVANCED_VIDEO_QUALITY_HEADER_PATH,
            BASE_VIDEO_QUALITY_HEADER_PATH,
    };

    private static final byte[] EMPTY_BYTE_ARRAY = new byte[0];

    @Export(name = "hidePlayerFlyoutMenuEnhancedBitrateLegacy")
    public static VideoQuality[] hidePlayerFlyoutMenuEnhancedBitrate(VideoQuality[] videoQualities) {
        if (PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuEnhancedBitrate.getValue() &&
                ArrayUtils.isNotEmpty(videoQualities)) {
            try {
                return Arrays.stream(videoQualities)
                        .filter(quality -> !StringUtils.contains(quality.patch_getQualityName(), "Premium"))
                        .toArray(VideoQuality[]::new);
            } catch (Exception ex) {
                Logger.printException(() -> "hidePlayerFlyoutMenuEnhancedBitrate failure", ex);
            }
        }

        return videoQualities;
    }

    /**
     * Injection point for modern YouTube (21.04+).
     */
    @Export(name = "hidePlayerFlyoutMenuEnhancedBitrate")
    public static Object[] hidePlayerFlyoutMenuEnhancedBitrate(VideoQualityInterface[] videoQualities) {
        if (PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuEnhancedBitrate.getValue() &&
                ArrayUtils.isNotEmpty(videoQualities)) {
            try {
                List<VideoQualityInterface> filtered = new ArrayList<>();
                for (VideoQualityInterface quality : videoQualities) {
                    if (quality != null && !StringUtils.contains(quality.patch_getQualityName(), "Premium")) {
                        filtered.add(quality);
                    }
                }
                Object[] result = (Object[]) Array.newInstance(Objects.requireNonNull(videoQualities.getClass().getComponentType()), filtered.size());
                return filtered.toArray(result);
            } catch (Exception ex) {
                Logger.printException(() -> "hidePlayerFlyoutMenuEnhancedBitrate failure", ex);
            }
        }

        return videoQualities;
    }

    /**
     * Injection point.
     */
    @Export
    public static void hideNativeBottomSheetFooter(String path, List<Object> treeNodeResultList) {
        boolean hideCaptionsFooter = PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuCaptionsFooter.getValue();
        boolean hideQualityFooter = PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuQualityFooter.getValue();
        if (!hideCaptionsFooter && !hideQualityFooter) {
            return;
        }

        try {
            int size = treeNodeResultList.size();
            if (size <= 2) {
                return;
            }

            if (path.startsWith(CAPTIONS_BODY_PATH) && hideCaptionsFooter) {
                int i = 0;
                for (Object object : treeNodeResultList) {
                    if (!ELEMENT_IDENTIFIER_COMPONENT.equals(object.toString())) {
                        if (i == size - 1 && ELEMENT_IDENTIFIER_CONTAINER.equals(object.toString())) {
                            continue;
                        }
                        return;
                    }
                    i++;
                }

                treeNodeResultList.remove(size - 1);
            } else if (path.startsWith(ADVANCED_VIDEO_QUALITY_BODY_PATH) && hideQualityFooter) {
                for (Object object : treeNodeResultList) {
                    if (!ELEMENT_IDENTIFIER_COMPONENT.equals(object.toString())) {
                        return;
                    }
                }

                treeNodeResultList.remove(size - 1);
                treeNodeResultList.remove(size - 2);
            }
        } catch (Exception ex) {
            Logger.printException(() -> "hideNativeBottomSheetFooter failure", ex);
        }
    }

    /**
     * Injection point.
     */
    @Export
    public static byte[] hideNativeBottomSheetHeader(byte[] bytes) {
        if (!PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuQualityHeader.getValue()) {
            return bytes;
        }

        try {
            var newElement = NewElement.parseFrom(bytes).toBuilder();
            var identifier = newElement.getProperties().getIdentifierProperties().getIdentifier();

            if (Utils.containsAny(identifier, PLAYER_FLYOUT_QUALITY_HEADER_IDENTIFIERS)) {
                var type = newElement.getType().toBuilder();
                var componentType = type.getComponentType().toBuilder();
                var model = componentType.getModel().toBuilder();
                if (model.hasYoutubeModel()) {
                    var youtubeModel = model.getYoutubeModel().toBuilder();
                    var viewModel = youtubeModel.getViewModel().toBuilder();

                    if (viewModel.hasQuickQualitySheetContentViewModel()) {
                        var quickQualitySheetContentViewModel = viewModel
                                .getQuickQualitySheetContentViewModel().toBuilder();

                        quickQualitySheetContentViewModel.clearQualityHeader();

                        var newQuickQualitySheetContentViewModel = quickQualitySheetContentViewModel.build();
                        viewModel.clearQuickQualitySheetContentViewModel();
                        viewModel.setQuickQualitySheetContentViewModel(newQuickQualitySheetContentViewModel);

                        var newViewModel = viewModel.build();
                        youtubeModel.clearViewModel();
                        youtubeModel.setViewModel(newViewModel);

                        var newYoutubeModel = youtubeModel.build();
                        model.clearYoutubeModel();
                        model.setYoutubeModel(newYoutubeModel);

                        var newModel = model.build();
                        componentType.clearModel();
                        componentType.setModel(newModel);

                        var newComponentType = componentType.build();
                        type.clearComponentType();
                        type.setComponentType(newComponentType);

                        var newType = type.build();
                        newElement.clearType();
                        newElement.setType(newType);

                        return newElement.build().toByteArray();
                    } else if (viewModel.hasQualitySheetHeaderViewModel()) {
                        return EMPTY_BYTE_ARRAY;
                    }
                }
            }
        } catch (Exception ex) {
            Logger.printException(() -> "hideNativeBottomSheetHeader failure", ex);
        }

        return bytes;
    }

    public static void hidePlayerFlyoutMenuCaptionsFooter(View view) {
        Utils.hideViewUnderCondition(
                PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuCaptionsFooter.getValue(),
                view
        );
    }

    @Export(name = "hidePlayerFlyoutMenuCaptionsFooter")
    public static void hidePlayerFlyoutMenuCaptionsFooter(ListView listView, View view, Object object, boolean bool) {
        if (PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuCaptionsFooter.getValue()) {
            view = new View(listView.getContext());
        }

        listView.addFooterView(view, object, bool);
    }

    public static void hidePlayerFlyoutMenuQualityFooter(View view) {
        Utils.hideViewUnderCondition(
                PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuQualityFooter.getValue(),
                view
        );
    }

    @Export(name = "hidePlayerFlyoutMenuQualityFooter")
    public static void hidePlayerFlyoutMenuQualityFooter(ListView listView, View view, Object object, boolean bool) {
        if (PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuQualityFooter.getValue()) {
            view = new View(listView.getContext());
        }

        listView.addFooterView(view, object, bool);
    }

    public static View hidePlayerFlyoutMenuQualityHeader(View view) {
        return PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuQualityHeader.getValue()
                ? new View(view.getContext()) // empty view
                : view;
    }

    @Export(name = "hidePlayerFlyoutMenuQualityHeader")
    public static void hidePlayerFlyoutMenuQualityHeader(ListView listView, View view, Object object, boolean bool) {
        if (PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuQualityHeader.getValue()) {
            view = new View(listView.getContext());
        }

        listView.addHeaderView(view, object, bool);
    }

    /**
     * Overriding this values is possible only after the litho component has been loaded.
     * Otherwise, crash will occur.
     * See {@link InitializationPatch#onGlobalConfigUpdated()}.
     *
     * @param original original value.
     * @return whether to enable PiP Mode in the player flyout menu.
     */
    @Export
    public static boolean hidePiPModeMenu(boolean original) {
        if (!BaseAppSettings.settingsInitialized.getValue()) {
            return original;
        }

        return !PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuPip.getValue();
    }

    /**
     * Overriding this values is possible only after the litho component has been loaded.
     * Otherwise, crash will occur.
     * See {@link InitializationPatch#onGlobalConfigUpdated()}.
     *
     * @param original original value.
     * @return whether to enable Sleep timer Mode in the player flyout menu.
     */
    public static boolean hideDeprecatedSleepTimerMenu(boolean original) {
        if (!BaseAppSettings.settingsInitialized.getValue()) {
            return original;
        }

        return !PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuSleepTimer.getValue();
    }

    // endregion

    // region [Seekbar components] patch

    @Export
    public static String appendTimeStampInformation(String original) {
        if (!PlayerSeekbarSettings.appendTimeStampInformation.getValue()) return original;

        String appendString = PlayerSeekbarSettings.appendTimeStampInformationType.getValue()
                ? VideoUtils.getFormattedQualityString(null)
                : VideoUtils.getFormattedSpeedString(null);

        // Encapsulate the entire appendString with bidi control characters
        appendString = "\u2066" + appendString + "\u2069";

        // Format the original string with the appended timestamp information
        return String.format(
                "%s\u2009•\u2009%s", // Add the separator and the appended information
                original, appendString
        );
    }

    /**
     * Retains YouTube's remaining-time action before the timestamp menu replaces it.
     * Hooked at the native listener assignment, avoiding reflection into Android views.
     */
    @Export
    public static void setTimestampClickListener(View view, View.OnClickListener original) {
        TimestampClickListener.bind(view, original, PlayerSeekbarSettings.appendTimeStampInformation.getValue()
                && PlayerSeekbarSettings.replaceTimeStampAction.getValue());
    }

    @Export
    public static void onSeekbarTouch(MotionEvent event) {
        TimestampClickListener.onSeekbarTouch(event.getActionMasked(), event.getRawY());
    }

    @Export
    public static boolean performSeekbarClick(View view) {
        return TimestampClickListener.performSeekbarClick(view);
    }

    @Export
    public static void setContainerClickListener(View view) {
        if (!PlayerSeekbarSettings.appendTimeStampInformation.getValue())
            return;

        if (!(view.getParent() instanceof View containerView))
            return;

        final ToggleValue appendTypeSetting = PlayerSeekbarSettings.appendTimeStampInformationType;
        containerView.setOnLongClickListener(timeStampContainerView -> {
                    appendTypeSetting.setValue(!appendTypeSetting.getValue());
                    return true;
                }
        );

        if (PlayerSeekbarSettings.replaceTimeStampAction.getValue()) {
            // Some player layouts nest timestamps_inner_container inside the native
            // timestamps_container. Bind the tapped parent to the ancestor's action.
            View nativeContainer = containerView;
            TimestampClickListener listener;
            while ((listener = TimestampClickListener.find(nativeContainer)) == null) {
                if (!(nativeContainer.getParent() instanceof View parent)) return;
                nativeContainer = parent;
            }

            listener.setMenuText(view);
            nativeContainer.setOnTouchListener(listener);
            containerView.setOnTouchListener(listener);
            containerView.setOnClickListener(listener);
        }
    }

    /**
     * Delays the menu until a single tap is confirmed. A second tap cancels the menu
     * and invokes YouTube's original action to toggle elapsed and remaining time.
     * The listener survives timestamp refreshes so they cannot reset a pending tap.
     */
    static final class TimestampClickListener implements View.OnClickListener, View.OnTouchListener {
        // Main-thread callbacks only. Weak values avoid retaining the native listener's view graph.
        private static final Map<View, WeakReference<TimestampClickListener>> listeners = new WeakHashMap<>();
        private static float seekbarDownY = Float.NaN;
        private static float seekbarY = Float.NaN;

        static void onSeekbarTouch(int action, float screenY) {
            if (action == MotionEvent.ACTION_DOWN) seekbarDownY = screenY;
            seekbarY = screenY;
            if (action == MotionEvent.ACTION_CANCEL) seekbarDownY = Float.NaN;
        }

        static boolean performSeekbarClick(View view) {
            TimestampClickListener listener = find(view);
            View text = listener == null || listener.menuText == null ? null : listener.menuText.get();
            if (text != null) {
                // YouTube forwards taps from the time bar with performClick(), bypassing
                // OnTouchListener. Its hit area includes padding over the progress line.
                Rect bounds = new Rect();
                if (!text.getGlobalVisibleRect(bounds, null)) return false;
                // Global visible bounds use root coordinates; the motion event uses screen coordinates.
                int[] rootLocation = new int[2];
                text.getRootView().getLocationOnScreen(rootLocation);
                int top = bounds.top + rootLocation[1];
                int bottom = bounds.bottom + rootLocation[1];
                if (!(top <= seekbarDownY && seekbarDownY < bottom
                        && top <= seekbarY && seekbarY < bottom)) {
                    return false;
                }
            }
            return view.performClick();
        }

        static void bind(View view, View.OnClickListener original, boolean enabled) {
            if (original == null || !enabled) {
                listeners.remove(view);
                view.setOnClickListener(original);
                return;
            }
            TimestampClickListener listener = new TimestampClickListener(view, original);
            listeners.put(view, new WeakReference<>(listener));
            view.setOnClickListener(listener);
        }

        @Nullable
        static TimestampClickListener find(View view) {
            WeakReference<TimestampClickListener> listener = listeners.get(view);
            return listener == null ? null : listener.get();
        }

        private final View.OnClickListener original;
        private final WeakReference<View> nativeView;
        private Runnable pendingClick;
        private WeakReference<View> menuText;
        private boolean ignoreTouch;

        private TimestampClickListener(View view, View.OnClickListener original) {
            this.original = original;
            nativeView = new WeakReference<>(view);
        }

        void setMenuText(View text) {
            menuText = new WeakReference<>(text);
        }

        private void invokeOriginal() {
            View view = nativeView.get();
            if (view != null) original.onClick(view);
        }

        @Override
        public boolean onTouch(View view, MotionEvent event) {
            View text = menuText == null ? null : menuText.get();
            if (text == null) return false;
            int[] location = new int[2];
            text.getLocationOnScreen(location);
            return consumeTouch(event.getActionMasked(), event.getRawY(),
                    location[1], location[1] + text.getHeight());
        }

        boolean consumeTouch(int action, float screenY, int textTop, int textBottom) {
            if (action == MotionEvent.ACTION_DOWN) {
                // The timestamp container's padding overlaps the progress line.
                // A disabled seekbar lets those touches reach this container.
                ignoreTouch = screenY < textTop || screenY >= textBottom;
            }
            boolean consumed = ignoreTouch;
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                ignoreTouch = false;
            }
            return consumed;
        }

        @Override
        public void onClick(View view) {
            if (menuText == null || menuText.get() == null) {
                invokeOriginal();
                return;
            }

            if (pendingClick != null) {
                view.removeCallbacks(pendingClick);
                pendingClick = null;
                invokeOriginal();
                return;
            }

            pendingClick = () -> {
                pendingClick = null;
                showTimestampMenu(view);
            };

            view.postDelayed(pendingClick, ViewConfiguration.getDoubleTapTimeout());
        }
    }

    private static void showTimestampMenu(View v) {
        Context context = v.getContext();
        if (PlayerSeekbarSettings.appendTimeStampInformationType.getValue()) {
            if (PlayerSeekbarSettings.appendTimeStampInformationVideoQualityMenuType.getValue()) {
                VideoUtils.showCustomVideoQualityFlyoutMenu(context);
            } else {
                VideoUtils.showYouTubeLegacyVideoQualityFlyoutMenu();
            }
        } else {
            switch (SettingValues.enumValue(PlayerSeekbarSettings.appendTimeStampInformationPlaybackSpeedMenuType, app.morphe.extension.youtube.patches.video.CustomPlaybackSpeedPatch.PlaybackSpeedMenuType.class)) {
                case YOUTUBE_LEGACY ->
                        VideoUtils.showYouTubeLegacyPlaybackSpeedFlyoutMenu();
                case CUSTOM_NO_THEME ->
                        VideoUtils.showCustomNoThemePlaybackSpeedDialog(context);
                case CUSTOM_LEGACY ->
                        VideoUtils.showCustomLegacyPlaybackSpeedDialog(context);
                case CUSTOM_MODERN ->
                        VideoUtils.showCustomModernPlaybackSpeedDialog(context);
            }
        }
    }

    /**
     * Injection point.
     *
     * @return If the touch event ends a gesture that the time bar ignores because it is disabled,
     *         so the scrub opened by the tap must be completed.
     */
    @Export
    public static boolean shouldCompleteScrub(View timeBar, MotionEvent event) {
        if (!PlayerSeekbarSettings.enableSeekbarTapping.getValue() || timeBar.isEnabled()) {
            return false;
        }

        final int action = event.getActionMasked();
        return action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL;
    }

    @Export
    public static boolean enableSeekbarTapping() {
        return PlayerSeekbarSettings.enableSeekbarTapping.getValue();
    }

    private static final int timeBarChapterViewId =
            ResourceUtils.getIdIdentifier("time_bar_chapter_title");

    @Export
    public static boolean hideSeekbar() {
        return PlayerSeekbarSettings.hideSeekbar.getValue();
    }

    /**
     * Injection point for the fullscreen large seekbar feature flag.
     */
    @Export
    public static boolean useFullscreenLargeSeekbar(boolean original) {
        return PlayerSeekbarSettings.fullscreenLargeSeekbar.getValue();
    }

    /**
     * Injection point for the large-seekbar state of YouTube 21.39+, where the feature flag is gone
     * and {@code original} is true only in the fullscreen player.
     */
    @Export
    public static boolean useFullscreenLargeSeekbarState(boolean original) {
        return original && PlayerSeekbarSettings.fullscreenLargeSeekbar.getValue();
    }

    @Export
    public static boolean disableSeekbarChapters() {
        return PlayerSeekbarSettings.disableSeekbarChapters.getValue();
    }

    @Export
    public static boolean hideSeekbarChapterLabel(View view) {
        return PlayerSeekbarSettings.hideSeekbarChapterLabel.getValue() && view.getId() == timeBarChapterViewId;
    }

    @Export
    public static boolean hideTimeStamp() {
        return PlayerSeekbarSettings.hideTimeStamp.getValue();
    }

    // endregion

    public static int getQuickActionsTopMargin() {
        if (!PatchStatus.QuickActions()) {
            return 0;
        }
        return QUICK_ACTIONS_MARGIN_TOP;
    }

}
