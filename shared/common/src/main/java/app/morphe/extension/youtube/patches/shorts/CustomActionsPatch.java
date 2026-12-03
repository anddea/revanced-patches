/*
 * Copyright (C) 2024-2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 * - Francesco Marastoni (https://github.com/Francesco146)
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

package app.morphe.extension.youtube.patches.shorts;

import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;
import app.reseam.runtime.ToggleValue;
import app.morphe.extension.youtube.settings.ShortsPlayerComponentsCustomActionsSettings;
import app.morphe.extension.youtube.settings.GeminiSettings;
import app.reseam.runtime.Export;

import app.morphe.extension.youtube.settings.ShortsSettings;
import app.morphe.extension.youtube.settings.PlaylistsSettings;
import app.morphe.extension.shared.settings.SettingValues;
import static app.morphe.extension.youtube.patches.components.ShortsCustomActionsFilter.isShortsFlyoutMenuVisible;
import static app.morphe.extension.youtube.shared.RootView.isShortsActive;
import static app.morphe.extension.youtube.settings.YouTubeActivityHook.USE_BOLD_ICONS;
import static app.morphe.extension.youtube.utils.ExtendedUtils.isSpoofingToLessThan;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.support.v7.widget.RecyclerView;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.apache.commons.lang3.StringUtils;

import java.lang.ref.WeakReference;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.ResourceType;
import app.morphe.extension.shared.utils.ResourceUtils;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.patches.components.ShortsCustomActionsFilter;
import app.morphe.extension.youtube.patches.utils.PatchStatus;
import app.morphe.extension.youtube.patches.voiceovertranslation.VoiceOverTranslationPatch;
import app.morphe.extension.youtube.utils.ExtendedUtils;
import app.morphe.extension.youtube.utils.GeminiManager;
import app.morphe.extension.youtube.utils.VideoUtils;

@SuppressWarnings("unused")
public final class CustomActionsPatch {
    private static final boolean IS_SPOOFING_TO_YOUTUBE_2023 =
            isSpoofingToLessThan("19.00.00");
    private static final boolean SHORTS_CUSTOM_ACTIONS_FLYOUT_MENU_ENABLED =
            isFlyoutMenuEnabled();
    private static final boolean SHORTS_CUSTOM_ACTIONS_TOOLBAR_ENABLED =
            isToolbarEnabled();

    private static final int arrSize = CustomAction.values().length;
    private static final Map<CustomAction, Object> flyoutMenuMap = new LinkedHashMap<>(arrSize);
    private static WeakReference<Context> contextRef = new WeakReference<>(null);
    private static WeakReference<RecyclerView> recyclerViewRef = new WeakReference<>(null);

    /**
     * Injection point.
     */
    @Export
    public static void setToolbarMenu(String enumString, View toolbarView) {
        if (!SHORTS_CUSTOM_ACTIONS_TOOLBAR_ENABLED) {
            return;
        }
        if (!isShortsActive()) {
            return;
        }
        if (!isMoreButton(enumString)) {
            return;
        }
        setToolbarMenuOnLongClickListener((ViewGroup) toolbarView);
    }

    private static void setToolbarMenuOnLongClickListener(ViewGroup parentView) {
        ImageView imageView = Utils.getChildView(parentView, v -> v instanceof ImageView);
        if (imageView == null) {
            return;
        }
        Context context = imageView.getContext();
        contextRef = new WeakReference<>(context);

        // Overriding is possible only after OnClickListener is assigned to the more button.
        Utils.runOnMainThreadDelayed(() -> imageView.setOnLongClickListener(button -> {
            showMoreButtonDialog(context);
            return true;
        }), 0);
    }

    private static void showMoreButtonDialog(Context mContext) {
        LinearLayout mainLayout = ExtendedUtils.prepareMainLayout(mContext, false);
        Map<LinearLayout, Runnable> actionsMap = new LinkedHashMap<>(arrSize);

        for (CustomAction customAction : CustomAction.values()) {
            if (customAction.isAvailable()) {
                String title = customAction.getLabel();
                int iconId = customAction.getDrawableId();
                Runnable action = customAction.getOnClickAction();
                LinearLayout itemLayout = ExtendedUtils.createItemLayout(mContext, title, iconId);
                actionsMap.putIfAbsent(itemLayout, action);
                mainLayout.addView(itemLayout);
            }
        }

        ExtendedUtils.showBottomSheetDialog(mContext, mainLayout, actionsMap);
    }

    @SuppressWarnings("deprecation")
    private static boolean isMoreButton(String enumString) {
        return StringUtils.equalsAny(
                enumString,
                "MORE_VERT",
                "MORE_VERT_BOLD"
        );
    }

    /**
     * Injection point. Stores only a normal menu item as the template for custom actions.
     *
     * <p>The modern Shorts flyout renderer has a separate path for element-transformer items.
     * Such an item may look like the native Captions row, but it cannot be rebuilt with a custom
     * label and icon. A server-side menu change can make that item the first supported entry, so
     * it must not become the template for cloned custom-action rows.</p>
     */
    @Export
    public static void setFlyoutMenuObject(Object bottomSheetMenuObject,
                                           boolean isElementTransformer) {
        if (!SHORTS_CUSTOM_ACTIONS_FLYOUT_MENU_ENABLED) {
            return;
        }
        if (!isShortsActive()) {
            return;
        }
        if (isElementTransformer || bottomSheetMenuObject == null) {
            return;
        }
        for (CustomAction customAction : CustomAction.values()) {
            flyoutMenuMap.putIfAbsent(customAction, bottomSheetMenuObject);
        }
    }

    /**
     * Injection point.
     */
    @Export
    public static void addFlyoutMenu(Object bottomSheetMenuClass, Object bottomSheetMenuList) {
        if (!SHORTS_CUSTOM_ACTIONS_FLYOUT_MENU_ENABLED) {
            return;
        }
        if (!isShortsActive()) {
            return;
        }
        for (CustomAction customAction : CustomAction.values()) {
            if (customAction.isAvailable()) {
                addFlyoutMenu(bottomSheetMenuClass, bottomSheetMenuList, customAction);
            }
        }
    }

    private static void addFlyoutMenu(Object bottomSheetMenuClass, Object bottomSheetMenuList, CustomAction customAction) {
        Object bottomSheetMenuObject = flyoutMenuMap.get(customAction);
        // A menu may contain only element-transformer items, or no supported items at all.
        // YouTube's native builder dereferences the template before returning its Optional.
        if (bottomSheetMenuObject == null) {
            return;
        }
        CustomActionsActions.addFlyoutMenu(
                bottomSheetMenuClass,
                bottomSheetMenuList,
                bottomSheetMenuObject,
                customAction.getLabel(),
                customAction.getDrawable(),
                customAction.getOnClickActionWithFlyoutMenuDismiss()
        );
    }

    /**
     * Injection point.
     */
    @Export
    public static boolean onBottomSheetMenuItemClick(View view) {
        try {
            if (view instanceof ViewGroup viewGroup) {
                TextView textView = Utils.getChildView(viewGroup, v -> v instanceof TextView);
                if (textView != null) {
                    String menuTitle = textView.getText().toString();
                    for (CustomAction customAction : CustomAction.values()) {
                        if (customAction.getLabel().equals(menuTitle)) {
                            View.OnLongClickListener onLongClick = customAction.getOnLongClickListener();
                            if (onLongClick != null) {
                                view.setOnLongClickListener(onLongClick);
                            }
                            customAction.getOnClickActionWithFlyoutMenuDismiss().run();
                            return true;
                        }
                    }
                }
            }
        } catch (Exception ex) {
            Logger.printException(() -> "onBottomSheetMenuItemClick failed");
        }

        return false;
    }

    /**
     * Injection point.
     */
    @Export
    public static void onFlyoutMenuCreate(final RecyclerView recyclerView) {
        if (!SHORTS_CUSTOM_ACTIONS_FLYOUT_MENU_ENABLED) {
            return;
        }
        recyclerView.getViewTreeObserver().addOnDrawListener(() -> {
            try {
                if (!isShortsActive()) {
                    return;
                }
                contextRef = new WeakReference<>(recyclerView.getContext());
                if (!isShortsFlyoutMenuVisible) {
                    return;
                }
                recyclerViewRef = new WeakReference<>(recyclerView);
                int childCount = recyclerView.getChildCount();
                int enabledCustomActionsCount = getEnabledCustomActionsCount();
                if (childCount < enabledCustomActionsCount + 1) {
                    return;
                }
                for (int i = 0; i < enabledCustomActionsCount; i++) {
                    if (recyclerView.getChildAt(childCount - i - 1) instanceof ViewGroup parentViewGroup) {
                        childCount = recyclerView.getChildCount();
                        if (childCount > 3 && parentViewGroup.getChildAt(1) instanceof TextView textView) {
                            String menuTitle = textView.getText().toString();
                            for (CustomAction customAction : CustomAction.values()) {
                                if (customAction.getLabel().equals(menuTitle)) {
                                    View.OnClickListener onClick = customAction.getOnClickListener();
                                    View.OnLongClickListener onLongClick = customAction.getOnLongClickListener();
                                    recyclerViewRef = new WeakReference<>(recyclerView);
                                    parentViewGroup.setOnClickListener(onClick);
                                    if (onLongClick != null) {
                                        parentViewGroup.setOnLongClickListener(onLongClick);
                                    }
                                }
                            }
                        }
                    }
                }
                isShortsFlyoutMenuVisible = false;
            } catch (Exception ex) {
                Logger.printException(() -> "onFlyoutMenuCreate failure", ex);
            }
        });
    }

    /**
     * Injection point.
     */
    @Export
    public static void onLiveHeaderElementsContainerCreate(final View view) {
        if (!SHORTS_CUSTOM_ACTIONS_TOOLBAR_ENABLED) {
            return;
        }
        view.getViewTreeObserver().addOnDrawListener(() -> {
            try {
                if (view instanceof ViewGroup viewGroup) {
                    setToolbarMenuOnLongClickListener(viewGroup);
                }
            } catch (Exception ex) {
                Logger.printException(() -> "onFlyoutMenuCreate failure", ex);
            }
        });
    }

    private static int getEnabledCustomActionsCount() {
        int count = 0;
        for (CustomAction customAction : CustomAction.values()) {
            if (customAction.isAvailable()) {
                count++;
            }
        }
        return count;
    }

    /**
     * Custom action hooks must remain inactive when no action can be used. In particular, the
     * Shorts VOT action has its own setting but must also respect the global VOT setting.
     */
    public static boolean isFlyoutMenuEnabled() {
        return !IS_SPOOFING_TO_YOUTUBE_2023
                && PlaylistsSettings.enableShortsCustomActionsFlyoutMenu.getValue()
                && getEnabledCustomActionsCount() > 0;
    }

    /** @see #isFlyoutMenuEnabled() */
    public static boolean isToolbarEnabled() {
        return PlaylistsSettings.enableShortsCustomActionsToolbar.getValue()
                && getEnabledCustomActionsCount() > 0;
    }

    private static void hideFlyoutMenu() {
        if (!SHORTS_CUSTOM_ACTIONS_FLYOUT_MENU_ENABLED) {
            return;
        }
        RecyclerView recyclerView = recyclerViewRef.get();
        if (recyclerView == null) {
            return;
        }

        final int touchOutsideId = ResourceUtils.getIdentifier(
                "touch_outside",
                ResourceType.ID,
                recyclerView.getContext()
        );
        if (touchOutsideId != 0) {
            View touchOutsideView = recyclerView.getRootView().findViewById(touchOutsideId);
            if (touchOutsideView != null) {
                Utils.clickView(touchOutsideView);
                return;
            }
        }

        if (!(Utils.getParentView(recyclerView, 3) instanceof ViewGroup parentView3rd)) {
            return;
        }

        if (!(parentView3rd.getParent() instanceof ViewGroup parentView4th)) {
            return;
        }

        // Dismiss View [R.id.touch_outside] is the 1st ChildView of the 4th ParentView.
        // This only shows in phone layout.
        View dismissView = parentView4th.getChildAt(0);
        if (dismissView != null) {
            Utils.clickView(dismissView);
            return;
        }

        // In tablet layout there is no Dismiss View, instead we just hide all two parent views.
        parentView3rd.setVisibility(View.GONE);
        parentView4th.setVisibility(View.GONE);
    }

    public enum CustomAction {
        COPY_URL(
                ShortsPlayerComponentsCustomActionsSettings.shortsCustomActionsCopyVideoUrl,
                YouTubeSettingsStrings.INSTANCE::getRevancedShortsCustomActionsCopyVideoUrlLabel,
                "yt_outline_link_black_24",
                "yt_outline_experimental_link_vd_theme_24",
                () -> VideoUtils.copyUrl(
                        VideoUtils.getVideoUrl(
                                ShortsCustomActionsFilter.getShortsVideoId(),
                                false
                        ),
                        false
                ),
                () -> VideoUtils.copyUrl(
                        VideoUtils.getVideoUrl(
                                ShortsCustomActionsFilter.getShortsVideoId(),
                                true
                        ),
                        true
                )
        ),
        COPY_URL_WITH_TIMESTAMP(
                ShortsPlayerComponentsCustomActionsSettings.shortsCustomActionsCopyVideoUrlTimestamp,
                YouTubeSettingsStrings.INSTANCE::getRevancedShortsCustomActionsCopyVideoUrlTimestampLabel,
                "yt_outline_stopwatch_black_24",
                "yt_outline_experimental_stopwatch_black_24",
                () -> VideoUtils.copyUrl(
                        VideoUtils.getVideoUrl(
                                ShortsCustomActionsFilter.getShortsVideoId(),
                                true
                        ),
                        true
                ),
                () -> VideoUtils.copyUrl(
                        VideoUtils.getVideoUrl(
                                ShortsCustomActionsFilter.getShortsVideoId(),
                                false
                        ),
                        false
                )
        ),
        EXTERNAL_DOWNLOADER(
                ShortsPlayerComponentsCustomActionsSettings.shortsCustomActionsExternalDownloader,
                YouTubeSettingsStrings.INSTANCE::getRevancedShortsCustomActionsExternalDownloaderLabel,
                "yt_outline_download_black_24",
                "yt_outline_experimental_download_vd_theme_24",
                () -> VideoUtils.launchVideoExternalDownloader(
                        ShortsCustomActionsFilter.getShortsVideoId()
                )
        ),
        OPEN_VIDEO(
                ShortsPlayerComponentsCustomActionsSettings.shortsCustomActionsOpenVideo,
                YouTubeSettingsStrings.INSTANCE::getRevancedShortsCustomActionsOpenVideoLabel,
                "yt_outline_youtube_logo_icon_black_24",
                "yt_outline_experimental_youtube_black_24",
                () -> VideoUtils.openVideo(
                        ShortsCustomActionsFilter.getShortsVideoId(),
                        true
                )
        ),
        SPEED_DIALOG(
                ShortsPlayerComponentsCustomActionsSettings.shortsCustomActionsSpeedDialog,
                YouTubeSettingsStrings.INSTANCE::getRevancedShortsCustomActionsSpeedDialogLabel,
                "yt_outline_play_arrow_half_circle_black_24",
                "yt_outline_experimental_play_circle_half_dashed_black_24",
                () -> VideoUtils.showPlaybackSpeedDialog(contextRef.get(), PlaylistsSettings.shortsCustomActionsSpeedDialogType)
        ),
        REPEAT_STATE(
                ShortsPlayerComponentsCustomActionsSettings.shortsCustomActionsRepeatState,
                YouTubeSettingsStrings.INSTANCE::getRevancedShortsCustomActionsRepeatStateLabel,
                "yt_outline_arrow_repeat_1_black_24",
                "yt_outline_experimental_repeat1_vd_theme_24",
                () -> {
                    boolean enabled = !ShortsSettings.shortsAutoplay.getValue();
                    ShortsSettings.shortsAutoplay.setValue(enabled);
                    Utils.showToastShort((enabled ? YouTubeSettingsStrings.INSTANCE.getRevancedShortsAutoplayEnabledToast() : YouTubeSettingsStrings.INSTANCE.getRevancedShortsAutoplayDisabledToast()));
                }
        ),
        GEMINI(
                GeminiSettings.shortsCustomActionsGemini,
                YouTubeSettingsStrings.INSTANCE::getRevancedShortsCustomActionsGeminiLabel,
                "revanced_gemini_button",
                () -> {
                    Context context = contextRef.get();

                    String shortsVideoId = ShortsCustomActionsFilter.getShortsVideoId();
                    String videoUrl;
                    if (!TextUtils.isEmpty(shortsVideoId)) {
                        videoUrl = VideoUtils.getVideoUrl(shortsVideoId, false);
                    } else {
                        // Fallback to general video URL if shorts ID not found (might be less reliable in shorts)
                        videoUrl = VideoUtils.getVideoUrl(false);
                        Logger.printInfo(() -> "GEMINI CustomAction: Could not get Shorts specific Video ID, using general VideoUtils.");
                    }

                    if (TextUtils.isEmpty(videoUrl) || videoUrl.equals(VideoUtils.VIDEO_URL)) {
                        Utils.showToastShort(YouTubeSettingsStrings.INSTANCE.getRevancedGeminiErrorNoVideo());
                        return;
                    }

                    GeminiManager.getInstance().startSummarization(context, videoUrl);
                }
        ),
        VOICE_OVER_TRANSLATION(
                ShortsPlayerComponentsCustomActionsSettings.shortsCustomActionsVoiceOverTranslation,
                YouTubeSettingsStrings.INSTANCE::getRevancedShortsCustomActionsVoiceOverTranslationLabel,
                "revanced_vot_button_icon",
                "revanced_vot_bold_button_icon",
                () -> {
                    if (!PatchStatus.VoiceOverTranslation()) {
                        return;
                    }
                    Utils.runOnMainThreadDelayed(VoiceOverTranslationPatch::toggleTranslation, 300);
                },
                () -> {
                    if (!PatchStatus.VoiceOverTranslation()) {
                        return;
                    }
                    Context context = contextRef.get();
                    if (context != null) {
                        VideoUtils.showVotBottomSheetDialog(context);
                    }
                }
        );

        @NonNull
        private final ToggleValue settings;

        @Nullable
        private final Drawable drawable;

        private final int drawableId;

        @NonNull
        private final Supplier<String> label;

        @NonNull
        private final Runnable onClickAction;

        @Nullable
        private final Runnable onLongClickAction;

        CustomAction(@NonNull ToggleValue settings,
                     @NonNull Supplier<String> label,
                     @NonNull String icon,
                     @NonNull Runnable onClickAction
        ) {
            this(settings, label, icon, icon, onClickAction, null);
        }

        CustomAction(@NonNull ToggleValue settings,
                     @NonNull Supplier<String> label,
                     @NonNull String icon,
                     @NonNull Runnable onClickAction,
                     @Nullable Runnable onLongClickAction
        ) {
            this(settings, label, icon, icon, onClickAction, onLongClickAction);
        }

        CustomAction(@NonNull ToggleValue settings,
                     @NonNull Supplier<String> label,
                     @NonNull String icon,
                     @NonNull String boldIcon,
                     @NonNull Runnable onClickAction
        ) {
            this(settings, label, icon, boldIcon, onClickAction, null);
        }

        /**
         * Uses the icon style selected by YouTube's bold-icons feature flag and user override.
         */
        CustomAction(@NonNull ToggleValue settings,
                     @NonNull Supplier<String> label,
                     @NonNull String icon,
                     @NonNull String boldIcon,
                     @NonNull Runnable onClickAction,
                     @Nullable Runnable onLongClickAction
        ) {
            String selectedIcon = USE_BOLD_ICONS ? boldIcon : icon;
            Drawable drawable = ResourceUtils.getDrawable(selectedIcon);
            if (drawable == null && !selectedIcon.equals(icon)) {
                // Bold resource names differ between supported YouTube versions. Use the normal
                // icon when a version does not provide the selected bold variant.
                selectedIcon = icon;
                drawable = ResourceUtils.getDrawable(selectedIcon);
            }
            // Enum initialization also visits disabled actions. A missing resource must not
            // prevent Shorts from loading, even when that action will never be displayed.
            this.drawable = drawable;
            this.drawableId = ResourceUtils.getDrawableIdentifier(selectedIcon);
            this.label = label;
            this.settings = settings;
            this.onClickAction = onClickAction;
            this.onLongClickAction = onLongClickAction;
        }

        public boolean isAvailable() {
            if (drawable == null) {
                return false;
            }
            if (this == GEMINI) {
                return PatchStatus.Gemini() && settings.getValue();
            }
            if (this == VOICE_OVER_TRANSLATION) {
                return PatchStatus.VoiceOverTranslation() && settings.getValue();
            }
            return settings.getValue();
        }

        @Nullable
        public Drawable getDrawable() {
            return drawable;
        }

        public int getDrawableId() {
            return drawableId;
        }

        @NonNull
        public String getLabel() {
            return label.get();
        }

        @NonNull
        public Runnable getOnClickAction() {
            return onClickAction;
        }

        @NonNull
        public Runnable getOnClickActionWithFlyoutMenuDismiss() {
            return () -> {
                hideFlyoutMenu();
                onClickAction.run();
            };
        }

        @NonNull
        public View.OnClickListener getOnClickListener() {
            return v -> getOnClickActionWithFlyoutMenuDismiss().run();
        }

        @Nullable
        public View.OnLongClickListener getOnLongClickListener() {
            if (onLongClickAction == null) {
                return null;
            } else {
                return v -> {
                    hideFlyoutMenu();
                    onLongClickAction.run();
                    return true;
                };
            }
        }
    }

}
