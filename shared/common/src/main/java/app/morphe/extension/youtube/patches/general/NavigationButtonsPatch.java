/*
 * Portions of this file are ported from Morphe:
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions of this file are modified by anddea:
 * Copyright (C) 2026 anddea
 * https://github.com/anddea/revanced-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 §7(b) and §7(c) terms that apply to Morphe contributions.
 *
 * Modified by lavinhoque33, 2026-10-21.
 */

package app.morphe.extension.youtube.patches.general;

import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;
import app.reseam.runtime.ChoiceValue;
import app.morphe.extension.youtube.settings.ShortsExperimentalFlagsSettings;
import app.morphe.extension.youtube.settings.GeneralToolbarSettings;
import app.morphe.extension.youtube.settings.GeneralSettings;
import app.morphe.extension.youtube.settings.GeneralOverrideButtonsSettings;
import app.morphe.extension.youtube.settings.GeneralNavigationBarSettings;
import app.morphe.extension.shared.settings.SettingValues;
import static app.morphe.extension.shared.utils.Utils.hideViewUnderCondition;
import static app.morphe.extension.youtube.shared.NavigationBar.NavigationButton;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.WindowInsets;
import androidx.annotation.ChecksSdkIntAtLeast;
import app.morphe.extension.shared.ui.Dim;
import app.morphe.extension.shared.utils.ResourceType;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.google.protobuf.MessageLite;

import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import app.morphe.extension.shared.patches.NavigationSwipe;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.ResourceUtils;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.innertube.GuideResponseOuterClass.Accessibility;
import app.morphe.extension.youtube.innertube.GuideResponseOuterClass.AccessibilityData;
import app.morphe.extension.youtube.innertube.GuideResponseOuterClass.ButtonRenderer;
import app.morphe.extension.youtube.innertube.GuideResponseOuterClass.ButtonRendererAccessibilityData;
import app.morphe.extension.youtube.innertube.GuideResponseOuterClass.ButtonSheetRenderer;
import app.morphe.extension.youtube.innertube.GuideResponseOuterClass.Buttons;
import app.morphe.extension.youtube.innertube.GuideResponseOuterClass.CreationEntrySheetEndpoint;
import app.morphe.extension.youtube.innertube.GuideResponseOuterClass.CreationMode;
import app.morphe.extension.youtube.innertube.GuideResponseOuterClass.CreationModesCommand;
import app.morphe.extension.youtube.innertube.GuideResponseOuterClass.CreationModesControlsRenderer;
import app.morphe.extension.youtube.innertube.GuideResponseOuterClass.CreationModesControlsRendererHolder;
import app.morphe.extension.youtube.innertube.GuideResponseOuterClass.CreationModesSwitcherRenderer;
import app.morphe.extension.youtube.innertube.GuideResponseOuterClass.CreationModesSwitcherRendererHolder;
import app.morphe.extension.youtube.innertube.GuideResponseOuterClass.BrowseEndpoint;
import app.morphe.extension.youtube.innertube.GuideResponseOuterClass.NavigationType;
import app.morphe.extension.youtube.innertube.GuideResponseOuterClass.PivotBarIconOnlyItemRendererBytes;
import app.morphe.extension.youtube.innertube.GuideResponseOuterClass.PivotBarItemBytes;
import app.morphe.extension.youtube.innertube.GuideResponseOuterClass.PivotBarItemRendererBytes;
import app.morphe.extension.youtube.innertube.GuideResponseOuterClass.Runs;
import app.morphe.extension.youtube.innertube.GuideResponseOuterClass.Title;
import app.morphe.extension.youtube.innertube.GuideResponseOuterClass.NavigationEndpoint;
import app.morphe.extension.youtube.innertube.GuideResponseOuterClass.PivotBarItemRenderer;
import app.morphe.extension.youtube.innertube.GuideResponseOuterClass.RendererAccessibilityData;
import app.morphe.extension.youtube.innertube.IconOuterClass.Icon;
import app.morphe.extension.youtube.innertube.IconOuterClass.YTIconType;
import app.morphe.extension.youtube.patches.general.offline.OfflineScreens;
import app.morphe.extension.youtube.patches.theme.ThemePatch.StatusBarTranslucency;
import app.morphe.extension.youtube.patches.FixPagePaddingPatch;
import app.morphe.extension.youtube.patches.theme.StatusBarPatch;
import app.morphe.extension.youtube.shared.NavigationBar;
import app.morphe.extension.youtube.shared.RootView;
import app.morphe.extension.youtube.utils.ExtendedUtils;
import app.reseam.runtime.Export;

@SuppressWarnings({"deprecation", "unused"})
public final class NavigationButtonsPatch {

    private static final boolean ENABLE_NARROW_NAVIGATION_BUTTONS
            = GeneralNavigationBarSettings.enableNarrowNavigationButtons.getValue();

    private static final StatusBarTranslucency STATUS_BAR_TRANSLUCENCY
            = SettingValues.enumValue(GeneralSettings.statusBarTranslucency, StatusBarTranslucency.class);

    public enum NavigationBarStyle {
        /**
         * The feature flags of the translucent navigation bar are left to the account,
         * and the fixes for what they break are off.
         */
        DEFAULT,
        TRANSLUCENT,
        /**
         * Translucent, without the blurred background.
         */
        TRANSPARENT,
        /**
         * Transparent, painted over with the app background.
         */
        OPAQUE
    }

    /**
     * The glass navigation bar floats over the pages, so with the default style it uses the translucent
     * style, which lays the pages out behind the navigation bar. Otherwise, for an account without the
     * translucent navigation bar, the pages end above the navigation bar, and the room around the capsule
     * and behind the system navigation buttons is an empty band.
     */
    private static final NavigationBarStyle NAVIGATION_BAR_STYLE =
            SettingValues.enumValue(GeneralNavigationBarSettings.navigationBarStyle, NavigationBarStyle.class) == NavigationBarStyle.DEFAULT
                    && GeneralNavigationBarSettings.navigationBarGlass.getValue() && !GeneralNavigationBarSettings.hideNavigationBar.getValue()
                    ? NavigationBarStyle.TRANSLUCENT
                    : SettingValues.enumValue(GeneralNavigationBarSettings.navigationBarStyle, NavigationBarStyle.class);

    /**
     * The glass navigation bar floats over the pages, so the pages are laid out behind it also where it does not
     * cover the system navigation buttons, such as before Android 12, where the window is not drawn behind them,
     * or without the edge to edge top bar before Android 15. Otherwise the room around the capsule is an empty band
     * (<a href="https://github.com/MorpheApp/morphe-patches/issues/4413">...</a>).
     * Only the pages are laid out behind it: the navigation bar still covers the system navigation buttons only
     * where the window is drawn behind them, see {@link #isNavigationBarBehindSystemButtons(boolean)}.
     */
    private static final boolean PAGES_BEHIND_GLASS_NAVIGATION_BAR = GeneralNavigationBarSettings.navigationBarGlass.getValue() && !GeneralNavigationBarSettings.hideNavigationBar.getValue()
            && NAVIGATION_BAR_STYLE != NavigationBarStyle.OPAQUE;

    private static final boolean HIDE_NAVIGATION_LABEL
            = GeneralNavigationBarSettings.hideNavigationLabel.getValue();

    private static final boolean HIDE_NAVIGATION_BAR
            = GeneralNavigationBarSettings.hideNavigationBar.getValue();

    private static final boolean HIDE_SHORTS_NAVIGATION_BAR = ShortsExperimentalFlagsSettings.hideShortsNavigationBar.getValue();

    /**
     * The view the Shorts player is in, inside the layout of the Shorts player fragment.
     */
    private static final int shortsPlayerContainerId = HIDE_SHORTS_NAVIGATION_BAR
            ? ResourceUtils.getIdentifier(ResourceType.ID, "fragment_container_view")
            : 0;

    /**
     * If the room below the Shorts player is set by {@link #setShortsPlayerBottomInset(View)}.
     * The system navigation buttons are read from the window insets, available from Android 11.
     */
    @ChecksSdkIntAtLeast(api = Build.VERSION_CODES.R)
    private static final boolean SETS_SHORTS_PLAYER_BOTTOM_ROOM = HIDE_SHORTS_NAVIGATION_BAR
            && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R;

    private static final boolean DISABLE_AUTO_HIDE_NAVIGATION_BAR
            = GeneralNavigationBarSettings.disableAutoHideNavigationBar.getValue();

    private static final boolean SWITCH_CREATE_WITH_NOTIFICATIONS_BUTTON
            = GeneralNavigationBarSettings.switchCreateWithNotificationsButton.getValue();

    private static Map<NavigationButton, Boolean> shouldHideMap;

    private static volatile WeakReference<TextView> searchQueryRef = new WeakReference<>(null);

    private static View.OnClickListener openSearchBar;

    private static final boolean SHOW_SETTINGS_BUTTON = GeneralNavigationBarSettings.showSettingsButton.getValue();
    private static final boolean SHOW_SETTINGS_BUTTON_TYPE = GeneralNavigationBarSettings.showSettingsButtonType.getValue();
    private static final boolean SHOW_WATCH_LATER_BUTTON = GeneralNavigationBarSettings.showWatchLaterButton.getValue();
    private static final String SEARCH_PIVOT_IDENTIFIER = "revanced_search";
    private static final String SETTINGS_PIVOT_IDENTIFIER = "revanced_settings";
    private static final String WATCH_LATER_PIVOT_IDENTIFIER = "revanced_watch_later";
    private static final String WATCH_LATER_BROWSE_ID = "VLWL";

    @Nullable
    private static Object pivotBarWatchLaterRenderer = null;

    private static final boolean SHOW_SEARCH_BUTTON = GeneralNavigationBarSettings.showSearchButton.getValue();

    private static final boolean SHOW_TOOLBAR_SETTINGS_BUTTON =
            GeneralToolbarSettings.showToolbarSettingsButton.getValue();
    private static final ChoiceValue SHOW_TOOLBAR_SETTINGS_BUTTON_INDEX =
            GeneralToolbarSettings.showToolbarSettingsButtonIndex;
    private static final boolean SHOW_TOOLBAR_SETTINGS_BUTTON_TYPE =
            GeneralToolbarSettings.showToolbarSettingsButtonType.getValue();
    private static final boolean SHOW_TOOLBAR_SETTINGS_BUTTON_TYPE_IN_YOU_TAB =
            GeneralToolbarSettings.showToolbarSettingsButtonTypeInYouTab.getValue();

    private static final String SETTINGS_BUTTON_ENUM_NAME = "SETTINGS_CAIRO";

    private static final String[] CREATE_BUTTON_ENUMS = {
            "CREATION_ENTRY", // Phone layout.
            "FAB_CAMERA" // Tablet layout.
    };

    private static final String[] NOTIFICATION_BUTTON_ENUMS = {
            "TAB_ACTIVITY_CAIRO", // New layout.
            "TAB_ACTIVITY" // Old layout.
    };

    private static final boolean HIDE_TOOLBAR_CREATE_BUTTON =
            GeneralToolbarSettings.hideToolbarCreateButton.getValue();
    private static final boolean HIDE_TOOLBAR_NOTIFICATION_BUTTON =
            GeneralToolbarSettings.hideToolbarNotificationButton.getValue();
    private static final boolean HIDE_TOOLBAR_SEARCH_BUTTON =
            GeneralToolbarSettings.hideToolbarSearchButton.getValue();

    private static Object pivotBarSettingsRenderer;
    private static Object pivotBarSearchRenderer;

    private static final View.OnClickListener openSearchBarOnClickListener = v -> {
        if (RootView.isSearchBarActive() && searchQueryRef.get() != null) {
            searchQueryRef.get().callOnClick();
        } else if (openSearchBar != null) {
            openSearchBar.onClick(v);
        } else {
            Context context = v.getContext();
            Intent intent = new Intent();
            intent.setAction("com.google.android.youtube.action.open.search");
            intent.setPackage(context.getPackageName());
            context.startActivity(intent);
        }
    };

    private static int libraryCairoId = -1;

    /**
     * Injection point.
     */
    @Export
    public static boolean enableNarrowNavigationButton(boolean original) {
        return (ENABLE_NARROW_NAVIGATION_BUTTONS && !GlassNavigationBar.isEnabled()) || original;
    }

    /**
     * Injection point.
     * <p>
     * With the translucent navigation bar turned on, the window is drawn behind the system
     * navigation buttons, the navigation bar makes room for them, and the pages end above
     * the navigation bar. With the navigation bar hidden in the Shorts player, nothing makes that
     * room, so the Shorts player is drawn behind the system navigation buttons
     * (<a href="https://github.com/MorpheApp/morphe-patches/issues/3908">...</a>). The Shorts player then makes
     * the room itself.
     * <p>
     * The room the Shorts player reserves for the navigation bar depends on how it's opened,
     * so with the navigation bar hidden that room is left out ({@link #getShortsPlayerBottomRoom(int)}),
     * and the Shorts player always ends a slight room above the system navigation buttons,
     * or the seekbar thumb at the bottom of the Shorts player overlaps them.
     *
     * @param shortsFragmentLayout The layout of the Shorts player fragment.
     */
    @Export
    public static void setShortsPlayerBottomInset(View shortsFragmentLayout) {
        if (!SETS_SHORTS_PLAYER_BOTTOM_ROOM) {
            return;
        }

        try {
            shortsFragmentLayout.addOnLayoutChangeListener((view, left, top, right, bottom,
                                                            oldLeft, oldTop, oldRight, oldBottom) -> {
                try {
                    WindowInsets insets = view.getRootWindowInsets();
                    View shortsPlayerContainer = view.findViewById(shortsPlayerContainerId);
                    if (insets == null || shortsPlayerContainer == null) return;

                    // The window can already end above the system navigation buttons, such as
                    // without the translucent navigation bar, so only the room still missing
                    // is added. The padding added here is left out, or the room would be counted twice.
                    final int navigationButtonsHeight = insets.getInsets(WindowInsets.Type.navigationBars()).bottom;
                    int[] location = new int[2];
                    shortsPlayerContainer.getLocationInWindow(location);
                    final int roomBelow = view.getRootView().getHeight()
                            - (location[1] + shortsPlayerContainer.getHeight())
                            - view.getPaddingBottom();
                    final int padding = Math.max(0, navigationButtonsHeight + Dim.dp12 - roomBelow);

                    if (view.getPaddingBottom() != padding) {
                        view.post(() -> view.setPadding(view.getPaddingLeft(), view.getPaddingTop(),
                                view.getPaddingRight(), padding));
                    }

                    // The room is drawn with the background of the layout, which follows the app theme.
                    // The system navigation buttons over the Shorts player are light in both themes,
                    // so with the light theme they cannot be seen. The room is black like the Shorts player.
                    if (!(view.getBackground() instanceof ColorDrawable background)
                            || background.getColor() != Color.BLACK) {
                        view.setBackgroundColor(Color.BLACK);
                    }
                } catch (Exception ex) {
                    Logger.printException(() -> "setShortsPlayerBottomInset layout failure", ex);
                }
            });
        } catch (Exception ex) {
            Logger.printException(() -> "setShortsPlayerBottomInset failure", ex);
        }
    }

    /**
     * Injection point.
     *
     * @param original The room the Shorts player reserves below itself for the navigation bar.
     */
    @Export
    public static int getShortsPlayerBottomRoom(int original) {
        return SETS_SHORTS_PLAYER_BOTTOM_ROOM ? 0 : original;
    }

    /**
     * Injection point.
     */
    @Export
    public static boolean useAnimatedNavigationButtons(boolean original) {
        return GeneralNavigationBarSettings.navigationBarAnimations.getValue();
    }

    /**
     * Injection point.
     */
    @Export
    public static boolean allowCollapsingToolbarLayout(boolean original) {
        if (STATUS_BAR_TRANSLUCENCY != StatusBarTranslucency.DEFAULT) return false;
        return original;
    }

    /**
     * Injection point.
     *
     * @param original The color the app theme gives the system navigation buttons.
     */
    @Export
    public static int getSystemNavigationBarColor(int original) {
        if (NAVIGATION_BAR_STYLE != NavigationBarStyle.OPAQUE) return original;

        try {
            return OpaqueSystemBars.systemNavigationBarColor(original);
        } catch (Exception ex) {
            Logger.printException(() -> "getSystemNavigationBarColor failure", ex);
            return original;
        }
    }

    /**
     * @deprecated Handled by {@link FixPagePaddingPatch#getKeyboardMargin(int)}.
     */
    @Deprecated
    public static int getKeyboardMargin(int original) {
        return FixPagePaddingPatch.getKeyboardMargin(original);
    }

    /**
     * Whether miniplayers need to compensate for the page keyboard margin hook.
     */
    public static boolean isKeyboardMarginRemoved() {
        return FixPagePaddingPatch.isKeyboardMarginRemoved();
    }

    /**
     * Injection point.
     *
     * @param bottomBarContainer The container of the navigation bar, which also covers the area
     *                           behind the system navigation buttons or gesture handle.
     */
    @Export
    public static void setNavigationBarOpaque(View bottomBarContainer) {
        if (NAVIGATION_BAR_STYLE != NavigationBarStyle.OPAQUE) return;

        try {
            OpaqueSystemBars.apply(bottomBarContainer);
        } catch (Exception ex) {
            Logger.printException(() -> "setNavigationBarOpaque failure", ex);
        }
    }

    /**
     * Injection point.
     * <p>
     * When the navigation bar covers the system navigation buttons, the bottom window inset is
     * added to its height and bottom padding. With the keyboard open, that inset also holds
     * the keyboard, so the bar grows as tall as the keyboard and covers the page
     * (<a href="https://github.com/MorpheApp/morphe-patches/issues/3909">...</a>). The page above then ends
     * the height of the system bars below the top of the keyboard, so only that much room is left.
     * Only with the feature flags turned on by {@link #useTranslucentNavigationBar(boolean)}.
     */
    @Export
    public static int getNavigationBarBottomPadding(View navigationBar, int original) {
        int padding = original;
        try {
            if (navigationBarCoversSystemButtons && original != 0
                    && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                WindowInsets insets = navigationBar.getRootWindowInsets();
                if (insets != null && insets.isVisible(WindowInsets.Type.ime())) {
                    padding = Math.min(original, insets.getInsets(WindowInsets.Type.systemBars()).bottom);
                }
            }

            padding = setSlimStatusBarRoom(navigationBar, padding);
            padding = GlassNavigationBar.getFloatingRoom(navigationBar, padding);
            // The value is also stored as the room the bar adds to its height.
            GlassNavigationBar.setAppRoom(padding);
        } catch (Exception ex) {
            Logger.printException(() -> "getNavigationBarBottomPadding failure", ex);
        }
        return padding;
    }

    /**
     * The bar shown below the navigation bar when the connection is lost or comes back
     * ("No connection", "Back online"), and in incognito mode.
     */
    private static final int LIVE_CHAT_SCROLL_BUTTON_CONTAINER = NAVIGATION_BAR_STYLE != NavigationBarStyle.DEFAULT
            ? ResourceUtils.getIdIdentifier("more_comments_icon_container")
            : 0;

    @Export
    public static void clipLiveChatScrollButton(@Nullable View button) {
        if (navigationBarCoversSystemButtons && LIVE_CHAT_SCROLL_BUTTON_CONTAINER != 0 && button != null
                && button.getParent() instanceof View container
                && container.getId() == LIVE_CHAT_SCROLL_BUTTON_CONTAINER) {
            // The chat hides the button by moving it below this container.
            container.setOutlineProvider(ViewOutlineProvider.BOUNDS);
            container.setClipToOutline(true);
        }
    }

    static final int SLIM_STATUS_BAR = ResourceUtils.getIdentifier(
            ResourceType.ID, "slim_status_bar");

    static final int PIVOT_BAR = ResourceUtils.getIdentifier(
            ResourceType.ID, "pivot_bar");

    /**
     * The navigation bar, with a method added during patching.
     */
    public interface PivotBarAccess {
        /**
         * Sets the room the navigation bar leaves below itself for the system navigation buttons,
         * which is added to its height.
         */
        void patch_setSystemButtonsRoom(int room);

        /**
         * @return The room the navigation bar leaves below itself for the system navigation buttons,
         *         which is added to its height.
         */
        int patch_getSystemButtonsRoom();
    }

    /**
     * If the slim status bar is shown below the navigation bar.
     */
    private static volatile boolean slimStatusBarShown;

    /**
     * The room for the system navigation buttons the app last gave the navigation bar.
     */
    private static volatile int systemButtonsRoom;

    /**
     * When the navigation bar covers the system navigation buttons, the slim status bar is laid out
     * below it, behind the buttons, which cover it. While the slim status bar is shown, the room for
     * the buttons is left below the slim status bar instead of below the navigation bar.
     * Only with the feature flags turned on by {@link #useTranslucentNavigationBar(boolean)}.
     *
     * @return The room the navigation bar leaves for the system navigation buttons.
     */
    private static int setSlimStatusBarRoom(View navigationBar, int room) {
        if (!navigationBarCoversSystemButtons || !(navigationBar instanceof PivotBarAccess)) {
            return room;
        }

        systemButtonsRoom = room;
        View slimStatusBar = navigationBar.getParent() instanceof ViewGroup container
                ? container.findViewById(SLIM_STATUS_BAR)
                : null;
        final boolean moveRoom = slimStatusBarShown && slimStatusBar != null && room > 0;
        if (slimStatusBar != null) {
            // The top padding is the padding of the slim status bar itself.
            final int bottomPadding = slimStatusBar.getPaddingTop() + (moveRoom ? room : 0);
            if (slimStatusBar.getPaddingBottom() != bottomPadding) {
                slimStatusBar.setPadding(slimStatusBar.getPaddingLeft(), slimStatusBar.getPaddingTop(),
                        slimStatusBar.getPaddingRight(), bottomPadding);
            }
        }
        return moveRoom ? 0 : room;
    }

    /**
     * Injection point.
     * <p>
     * The window insets are not sent again when the slim status bar is shown or hidden,
     * so the room for the system navigation buttons is moved whenever that happens.
     *
     * @param bottomBarContainer The container of the navigation bar and the slim status bar.
     */
    @Export
    public static void watchSlimStatusBar(View bottomBarContainer) {
        if (SLIM_STATUS_BAR == 0 || PIVOT_BAR == 0) return;

        try {
            bottomBarContainer.addOnLayoutChangeListener((view, left, top, right, bottom,
                                                          oldLeft, oldTop, oldRight, oldBottom) -> {
                try {
                    View slimStatusBar = view.findViewById(SLIM_STATUS_BAR);
                    final boolean shown = slimStatusBar != null && slimStatusBar.getVisibility() == View.VISIBLE;

                    // The capsule of the glass navigation bar follows the slim status bar, see GlassDrawable.draw(),
                    // which moves without changing the navigation bar.
                    View navigationBar = view.findViewById(PIVOT_BAR);
                    if (GlassNavigationBar.isEnabled() && navigationBar != null) {
                        navigationBar.invalidate();
                    }

                    if (shown == slimStatusBarShown) return;
                    slimStatusBarShown = shown;

                    if (navigationBarCoversSystemButtons && navigationBar instanceof PivotBarAccess access) {
                        final int room = systemButtonsRoom;
                        view.post(() -> {
                            final int slimStatusBarRoom = setSlimStatusBarRoom(navigationBar, room);
                            // Without room for the system navigation buttons, such as with the gesture handle
                            // hidden, no room is moved. The room the app gives the bar is then kept as it is,
                            // or the floating room of the glass navigation bar would be taken as room the app
                            // added to the height, and the bar would lose it for as long as the app runs
                            // (https://github.com/MorpheApp/morphe-patches/issues/4907).
                            if (room <= 0) return;

                            final int navigationBarRoom = GlassNavigationBar.getFloatingRoom(
                                    navigationBar, slimStatusBarRoom);
                            access.patch_setSystemButtonsRoom(navigationBarRoom);
                            GlassNavigationBar.setAppRoom(navigationBarRoom);
                            navigationBar.setPadding(navigationBar.getPaddingLeft(), navigationBar.getPaddingTop(),
                                    navigationBar.getPaddingRight(), navigationBarRoom);
                        });
                    }
                } catch (Exception ex) {
                    Logger.printException(() -> "watchSlimStatusBar layout failure", ex);
                }
            });
        } catch (Exception ex) {
            Logger.printException(() -> "watchSlimStatusBar failure", ex);
        }
    }

    /**
     * Injection point.
     * <p>
     * Called whenever the navigation bar is measured.
     */
    @Export
    public static int getNavigationBarHeightMeasureSpec(View navigationBar, int heightMeasureSpec) {
        return GlassNavigationBar.getHeightMeasureSpec(navigationBar, heightMeasureSpec);
    }

    /**
     * Injection point.
     * <p>
     * Called whenever the vertical translation of the navigation bar is set.
     */
    @Export
    public static float getNavigationBarTranslationY(View navigationBar, float translationY) {
        return GlassNavigationBar.getTranslationY(navigationBar, translationY);
    }

    /**
     * Injection point.
     * <p>
     * Called whenever the padding of the navigation bar is set.
     *
     * @param bottom The bottom padding, the room below the buttons.
     */
    @Export
    public static int getNavigationBarPadding(View navigationBar, int bottom) {
        return GlassNavigationBar.getFloatingRoom(navigationBar, bottom);
    }

    /**
     * Injection point.
     * <p>
     * Called when the app makes the tint paint drawn over the blurred background of the navigation bar.
     */
    @Export
    public static void setNavigationBarBlurTint(Paint tint) {
        GlassNavigationBar.lightenBlurTint(tint);
    }

    /**
     * Injection point.
     *
     * @param bottomBarContainer The container of the navigation bar.
     */
    @Export
    public static void setNavigationBarGlass(View bottomBarContainer) {
        if (!GlassNavigationBar.isEnabled()) return;

        try {
            GlassNavigationBar.apply(bottomBarContainer);
        } catch (Exception ex) {
            Logger.printException(() -> "setNavigationBarGlass failure", ex);
        }
    }

    /**
     * Value of the navigation bar covering the system navigation buttons flag first read by the app,
     * or null if not read yet.
     */
    @Nullable
    private static volatile Boolean accountCoversSystemButtons;

    /**
     * Value of the feed behind the navigation bar flag first read by the app, or null if not read yet.
     */
    @Nullable
    private static volatile Boolean accountFeedBehindNavigationBar;

    /**
     * The translucent navigation bar comes from feature flags that not every account gets, so they
     * are turned on to make the bar look the same on every account. With the navigation bar covering
     * the system navigation buttons and the feed laid out behind it, the navigation bar and the pages
     * make room for the system navigation buttons, which is only right when the window is drawn behind
     * them. That comes from the edge to edge top bar feature flag, so without it the room is added twice:
     * the navigation bar is raised and an empty bar is left at the bottom
     * (<a href="https://github.com/MorpheApp/morphe-patches/issues/3825">...</a>), or the pages and
     * the Shorts player end the height of the navigation bar above it
     * (<a href="https://github.com/MorpheApp/morphe-patches/issues/4159">...</a>,
     * <a href="https://github.com/MorpheApp/morphe-patches/issues/4173">...</a>).
     * <p>
     * The app draws the window behind the system navigation buttons only on Android 12 and later,
     * so on older versions the flags are always turned off, or the room is added twice
     * (<a href="https://github.com/MorpheApp/morphe-patches/issues/3864">...</a>).
     * <p>
     * Android 15 and later always draw the window of the app behind the system navigation buttons,
     * as the app targets Android 15 or later, so there the flags do not need the edge to edge top bar.
     * The Hide status bar patch turns that flag off, and the pages then ended above the navigation bar,
     * with an empty band behind the translucent navigation bar and the system navigation buttons.
     * <p>
     * With {@link NavigationBarStyle#DEFAULT} the flags are left to the account, but they are still
     * turned off if the window is not drawn behind the system navigation buttons.
     *
     * @param original The value the account first got, so all the classes that read the flag
     *                 use the same value even if the account value changes while the app starts,
     *                 the same as the edge to edge top bar flag.
     */
    private static boolean isNavigationBarBehindSystemButtons(boolean original) {
        try {
            // Some devices keep the window above the system navigation buttons also with the edge
            // to edge layout, as found at a previous app start by the Hide status bar patch.
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || StatusBarPatch.isWindowAboveNavigationBar()) {
                return false;
            }

            final boolean windowBehindSystemButtons;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                windowBehindSystemButtons = true;
            } else {
                Boolean edgeToEdge = StatusBarPatch.isEdgeToEdgeTopBar();
                // Null if not known yet, or the Hide status bar patch is not included.
                // The edge to edge layout is then the one of the account, which the flags of the account follow.
                if (edgeToEdge == null) {
                    return original;
                }
                windowBehindSystemButtons = edgeToEdge;
            }

            return windowBehindSystemButtons && (original || NAVIGATION_BAR_STYLE != NavigationBarStyle.DEFAULT);
        } catch (Exception ex) {
            Logger.printException(() -> "isNavigationBarBehindSystemButtons failure", ex);
            return original;
        }
    }

    /**
     * Injection point.
     * <p>
     * The navigation bar covers the system navigation buttons, see
     * {@link #isNavigationBarBehindSystemButtons(boolean)}.
     */
    @Export
    public static boolean useTranslucentNavigationBar(boolean original) {
        Boolean accountValue = accountCoversSystemButtons;
        final boolean firstRead = accountValue == null;
        if (firstRead) {
            accountValue = original;
            accountCoversSystemButtons = accountValue;
        }

        final boolean translucent = isNavigationBarBehindSystemButtons(accountValue);
        if (firstRead) {
            Logger.printDebug(() -> "Navigation bar covers system buttons: " + translucent + " (account: " + original
                    + ", edge to edge: " + StatusBarPatch.isEdgeToEdgeTopBar()
                    + ", window above navigation bar: " + StatusBarPatch.isWindowAboveNavigationBar()
                    + ", style: " + NAVIGATION_BAR_STYLE + ")");
        }
        navigationBarCoversSystemButtons = translucent;
        return translucent;
    }

    /**
     * If the app was last told the navigation bar covers the system navigation buttons,
     * with any navigation bar style.
     */
    private static volatile boolean navigationBarCoversSystemButtons;

    public static boolean isNavigationBarCoveringSystemButtons() {
        return navigationBarCoversSystemButtons;
    }

    /**
     * Injection point.
     * <p>
     * The feed is laid out behind the navigation bar. It follows the navigation bar covering
     * the system navigation buttons: some pages add the navigation bar height below their content
     * when the navigation bar covers the system navigation buttons, as they are expected to be
     * laid out behind it, and the list padding for the navigation bar is only set with the edge
     * to edge layout. See {@link #isNavigationBarBehindSystemButtons(boolean)}.
     * The pages are always laid out behind the glass navigation bar, see {@link #PAGES_BEHIND_GLASS_NAVIGATION_BAR}.
     */
    @Export
    public static boolean useFeedBehindNavigationBar(boolean original) {
        Boolean accountValue = accountFeedBehindNavigationBar;
        final boolean firstRead = accountValue == null;
        if (firstRead) {
            accountValue = original;
            accountFeedBehindNavigationBar = accountValue;
        }

        final boolean feedBehind = PAGES_BEHIND_GLASS_NAVIGATION_BAR || isNavigationBarBehindSystemButtons(accountValue);
        if (firstRead) {
            Logger.printDebug(() -> "Feed behind navigation bar: " + feedBehind + " (account: " + original + ")");
        }
        return feedBehind;
    }

    /**
     * Injection point.
     * <p>
     * The blurred, translucent background of the navigation bar only changes how the bar looks,
     * not the room left for the system navigation buttons, so it is turned on from Android 12 also
     * when the window is not drawn edge to edge. With {@link NavigationBarStyle#OPAQUE}, it follows
     * {@link #isNavigationBarBehindSystemButtons(boolean)} instead. With {@link NavigationBarStyle#DEFAULT}
     * it is left to the account.
     */
    @Export
    public static boolean useTranslucentNavigationBarBackground(boolean original) {
        if (NAVIGATION_BAR_STYLE == NavigationBarStyle.DEFAULT) {
            return original;
        }

        final boolean translucent;
        if (NAVIGATION_BAR_STYLE != NavigationBarStyle.OPAQUE && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            translucent = true;
        } else {
            // Before Android 12, the pages are laid out behind the navigation bar only with its translucent background.
            translucent = PAGES_BEHIND_GLASS_NAVIGATION_BAR || isNavigationBarBehindSystemButtons(original);
        }

        translucentNavigationBarBackgroundForced = translucent;
        return translucent;
    }

    /**
     * Injection point.
     * <p>
     * Before Android 12, the navigation bar tells the pages that they can be seen through it, so they are
     * laid out behind it, only with this flag and its translucent background, see
     * {@link #PAGES_BEHIND_GLASS_NAVIGATION_BAR}. From Android 12 its blurred background tells it instead,
     * and this flag would replace the blurred background with a translucent color, so it is left to the account.
     */
    @Export
    public static boolean useTranslucentNavigationBarStyle(boolean original) {
        return original || (PAGES_BEHIND_GLASS_NAVIGATION_BAR && Build.VERSION.SDK_INT < Build.VERSION_CODES.S);
    }

    /**
     * If {@link #useTranslucentNavigationBarBackground(boolean)} turned the translucent background
     * of the navigation bar on. The fixes for what the blur and the feed behind the navigation bar
     * break are only needed then.
     */
    private static volatile boolean translucentNavigationBarBackgroundForced;

    /**
     * Injection point.
     * <p>
     * The blurred background of the navigation bar draws a copy of the watch layout, so the player
     * surface is drawn twice in every frame, at two positions. Android 12 and 13 send the two
     * positions to the surface from two threads at the same time, and the app crashes while
     * the player moves, such as when it is slowly dragged down to the miniplayer
     * (<a href="https://github.com/MorpheApp/morphe-patches/pull/3684#issuecomment-6322984709">...</a>).
     * With {@link NavigationBarStyle#TRANSPARENT} and {@link NavigationBarStyle#OPAQUE} the copy
     * is not drawn either, so the bar keeps its translucent color, without the blur.
     *
     * @param hardwareAccelerated If the canvas is hardware accelerated, which the blur is drawn for.
     */
    @Export
    public static boolean useNavigationBarBlur(boolean hardwareAccelerated) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            return false;
        }

        return hardwareAccelerated && !(translucentNavigationBarBackgroundForced
                && (NAVIGATION_BAR_STYLE == NavigationBarStyle.TRANSPARENT
                || NAVIGATION_BAR_STYLE == NavigationBarStyle.OPAQUE));
    }

    /**
     * Injection point.
     *
     * @noinspection ALL
     */
    @Export
    public static void setCairoNotificationFilledIcon(EnumMap enumMap, Enum tabActivityCairo) {
        final int fillBellCairoBlack = ResourceUtils.getDrawableIdentifier("yt_fill_bell_cairo_black_24");
        if (fillBellCairoBlack != 0) {
            // It's very unlikely, but Google might fix this issue someday.
            // If so, [fillBellCairoBlack] might already be in enumMap.
            // That's why 'EnumMap.putIfAbsent()' is used instead of 'EnumMap.put()'.
            enumMap.putIfAbsent(tabActivityCairo, Integer.valueOf(fillBellCairoBlack));
        }
    }

    /**
     * Injection point.
     */
    @Export
    public static View getContentCountId(View view, int original) {
        return view.findViewById(original);
    }

    /**
     * Injection point.
     */
    @Export
    public static View getContentDotId(View view, int original) {
        return view.findViewById(original);
    }

    private static int getLibraryCairoId() {
        if (libraryCairoId == -1) {
            libraryCairoId = ResourceUtils.getIdIdentifier("yt_outline_library_cairo_black_24");
        }
        return libraryCairoId;
    }

    /**
     * Injection point.
     */
    @Export
    public static int getLibraryDrawableId(int original) {
        if (ExtendedUtils.IS_19_26_OR_GREATER &&
                !ExtendedUtils.isSpoofingToLessThan("19.27.00")) {
            int libraryCairoId = getLibraryCairoId();
            if (libraryCairoId != 0) {
                return libraryCairoId;
            }
        }
        return original;
    }

    /**
     * Toolbar buttons (including the YouTube logo) and navigation bar buttons depend on the
     * '<a href="https://www.youtube.com/youtubei/v1/guide">'/guide' endpoint</a>' requests.
     * <p>
     * Therefore, the patch works if the 'osName' value is spoofed only in '/guide' endpoint requests.
     *
     * @return osName.
     */
    @Export
    public static String getOSName() {
        return SWITCH_CREATE_WITH_NOTIFICATIONS_BUTTON
                ? "Android Automotive"
                // If the setting is off, it should return the original osName (override).
                // Otherwise, there may be interference with the 'Hide ads' patch.
                : ExtendedUtils.getOSName();
    }

    /**
     * Injection point.
     */
    @Export
    public static void setSearchBarOnClickListener(MessageLite messageLite, View.OnClickListener listener) {
        if (SHOW_SEARCH_BUTTON) {
            try {
                var buttonRenderer = ButtonRenderer.parseFrom(messageLite.toByteArray());
                if (buttonRenderer.hasIcon()) {
                    var iconName = buttonRenderer.getIcon().getYtIconType().name();

                    if (NavigationButton.SEARCH.ytEnumNames.contains(iconName)) {
                        openSearchBar = listener;
                    }
                }
            } catch (Exception ex) {
                Logger.printException(() -> "Failed to set search bar OnClickListener", ex);
            }
        }
    }

    /**
     * Clones the Home tab renderer while preserving YouTube's unknown proto fields and layout
     * metadata. The returned renderer is used for the requested additional navigation button.
     */
    @Nullable
    private static byte[] parseAdditionalPivotBarItemRenderer(
            MessageLite messageLite, YTIconType iconType, String label) {
        try {
            var builder = PivotBarItemRenderer.parseFrom(messageLite.toByteArray()).toBuilder();
            int originalIconType = builder.getIcon().getYtIconTypeValue();
            String iconName = builder.getIcon().getYtIconType().name();
            boolean isHome = NavigationButton.HOME.ytEnumNames.contains(iconName)
                    || originalIconType == 65
                    || originalIconType == 406
                    || originalIconType == 1154;
            if (isHome) {
                var accessibilityData = AccessibilityData.newBuilder()
                        .setLabel(ResourceUtils.getString(label))
                        .build();
                var accessibility = Accessibility.newBuilder()
                        .setAccessibilityData(accessibilityData)
                        .build();
                var icon = Icon.newBuilder().setYtIconType(iconType).build();

                builder.clearAccessibility();
                builder.setAccessibility(accessibility);
                builder.clearIcon();
                builder.setIcon(icon);
                return builder.build().toByteArray();
            }
        } catch (Exception ex) {
            Logger.printException(() -> "Failed to parse additional PivotBarItemRenderer", ex);
        }
        return null;
    }

    /** Creates the additional Settings renderer from YouTube's Home renderer. */
    @Nullable
    @Export
    public static byte[] parseSettingsPivotBarItemRenderer(MessageLite messageLite) {
        return SHOW_SETTINGS_BUTTON
                ? parseAdditionalPivotBarItemRenderer(messageLite, YTIconType.SETTINGS_CAIRO, "menu_settings")
                : null;
    }

    /** Creates the additional Search renderer from YouTube's Home renderer. */
    @Nullable
    @Export
    public static byte[] parseSearchPivotBarItemRenderer(MessageLite messageLite) {
        return SHOW_SEARCH_BUTTON
                ? parseAdditionalPivotBarItemRenderer(messageLite, YTIconType.SEARCH_CAIRO, "menu_search")
                : null;
    }

    /**
     * Injection point. Stores the cloned Settings renderer until YouTube builds the pivot-bar list.
     */
    @Export
    public static void setPivotBarSettingsRenderer(Object renderer) {
        if (SHOW_SETTINGS_BUTTON) {
            pivotBarSettingsRenderer = renderer;
        }
    }

    /** Injection point. Stores the cloned Search renderer until YouTube builds the pivot-bar list. */
    @Export
    public static void setPivotBarSearchRenderer(Object renderer) {
        if (SHOW_SEARCH_BUTTON) {
            pivotBarSearchRenderer = renderer;
        }
    }

    /**
     * Injection point. Adds optional renderers without mutating YouTube's immutable proto list.
     */
    @Export
    public static List<Object> getPivotBarRendererList(List<Object> list) {
        if (list == null || list.isEmpty()) {
            return list;
        }

        List<Object> newList = new ArrayList<>(list);
        if (SHOW_SETTINGS_BUTTON && pivotBarSettingsRenderer != null) {
            newList.add(pivotBarSettingsRenderer);
        }
        if (SHOW_SEARCH_BUTTON && pivotBarSearchRenderer != null) {
            newList.add(pivotBarSearchRenderer);
        }

        if (SHOW_WATCH_LATER_BUTTON && pivotBarWatchLaterRenderer != null) {
            newList.add(pivotBarWatchLaterRenderer);
        }

        return reorderPivotBarRendererList(newList);
    }

    /**
     * Injection point.
     * Creates the Watch later button from the home button.
     *
     * @param messageLite MessageLite class of PivotBarItemRenderer.
     */
    @Export
    public static void setPivotBarWatchLaterRenderer(MessageLite messageLite) {
        if (!SHOW_WATCH_LATER_BUTTON) return;

        try {
            var renderer = PivotBarItemRenderer.parseFrom(messageLite.toByteArray());
            var iconName = renderer.getIcon().getYtIconType().name();
            if (!NavigationBar.NavigationButton.HOME.ytEnumNames.contains(iconName)) return;

            String label = YouTubeSettingsStrings.INSTANCE.getRevancedChangeStartPageEntryWatchLater();
            byte[] watchLaterRenderer = renderer.toBuilder()
                    .setPivotIdentifier(WATCH_LATER_PIVOT_IDENTIFIER)
                    .setNavigationEndpoint(NavigationEndpoint.newBuilder()
                            .setBrowseEndpoint(BrowseEndpoint.newBuilder().setBrowseId(WATCH_LATER_BROWSE_ID)))
                    .setAccessibility(Accessibility.newBuilder()
                            .setAccessibilityData(AccessibilityData.newBuilder().setLabel(label)))
                    .setTitle(Title.newBuilder().setRuns(Runs.newBuilder().setText(label)))
                    // The Cairo icon has no drawable in some app versions.
                    .setIcon(Icon.newBuilder().setYtIconType(YTIconType.WATCH_LATER))
                    .clearTargetId()
                    .build().toByteArray();

            // The tracking params and thumbnail belong to the home button.
            var watchLaterRendererBytes = PivotBarItemRendererBytes.parseFrom(watchLaterRenderer).toBuilder()
                    .clearTrackingParams()
                    .clearThumbnail()
                    .setNavigationType(NavigationType.PIVOT_BAR_NAVIGATION_TYPE_SELECT_TAB_VALUE)
                    .build().toByteString();

            pivotBarWatchLaterRenderer = NavigationBridge.buildPivotBarItem(PivotBarItemBytes.newBuilder()
                    .setPivotBarItemRenderer(watchLaterRendererBytes)
                    .build().toByteArray());
        } catch (Exception ex) {
            Logger.printException(() -> "setPivotBarWatchLaterRenderer failure", ex);
        }
    }

    /**
     * Injection point.
     * Creates the Search, Settings and Watch later buttons from the home button of the A/B layout without labels,
     * if its buttons are not converted to buttons with labels, so the buttons have no label either.
     *
     * @param messageLite MessageLite class of PivotBarIconOnlyItemRenderer.
     */
    @Export
    public static void createIconOnlyPivotBarItems(MessageLite messageLite) {
        if (!SHOW_SEARCH_BUTTON && !SHOW_SETTINGS_BUTTON && !SHOW_WATCH_LATER_BUTTON) return;

        try {
            var renderer = PivotBarIconOnlyItemRendererBytes.parseFrom(messageLite.toByteArray());
            var iconName = Icon.parseFrom(renderer.getIcon()).getYtIconType().name();
            if (!NavigationBar.NavigationButton.HOME.ytEnumNames.contains(iconName)) return;

            if (SHOW_SEARCH_BUTTON) {
                pivotBarSearchRenderer = NavigationBridge.buildPivotBarItem(PivotBarItemBytes.newBuilder()
                        .setPivotBarIconOnlyItemRenderer(renderer.toBuilder()
                                .setPivotIdentifier(SEARCH_PIVOT_IDENTIFIER)
                                .setAccessibility(Title.newBuilder()
                                        .setRuns(Runs.newBuilder().setText(ResourceUtils.getString("menu_search"))))
                                .setIcon(Icon.newBuilder().setYtIconType(Utils.appIsUsingBoldIcons()
                                        ? YTIconType.SEARCH_BOLD
                                        : YTIconType.SEARCH_CAIRO).build().toByteString())
                                .build().toByteString())
                        .build().toByteArray());
            }

            if (SHOW_SETTINGS_BUTTON) {
                pivotBarSettingsRenderer = NavigationBridge.buildPivotBarItem(PivotBarItemBytes.newBuilder()
                        .setPivotBarIconOnlyItemRenderer(renderer.toBuilder()
                                .setPivotIdentifier(SETTINGS_PIVOT_IDENTIFIER)
                                .setAccessibility(Title.newBuilder()
                                        .setRuns(Runs.newBuilder().setText(ResourceUtils.getString("menu_settings"))))
                                .setIcon(Icon.newBuilder().setYtIconType(YTIconType.SETTINGS_CAIRO)
                                        .build().toByteString())
                                .build().toByteString())
                        .build().toByteArray());
            }

            if (SHOW_WATCH_LATER_BUTTON) {
                // The tracking params and thumbnail belong to the home button.
                pivotBarWatchLaterRenderer = NavigationBridge.buildPivotBarItem(PivotBarItemBytes.newBuilder()
                        .setPivotBarIconOnlyItemRenderer(renderer.toBuilder()
                                .setPivotIdentifier(WATCH_LATER_PIVOT_IDENTIFIER)
                                .setNavigationEndpoint(NavigationEndpoint.newBuilder()
                                        .setBrowseEndpoint(BrowseEndpoint.newBuilder().setBrowseId(WATCH_LATER_BROWSE_ID))
                                        .build().toByteString())
                                .setAccessibility(Title.newBuilder()
                                        .setRuns(Runs.newBuilder().setText(YouTubeSettingsStrings.INSTANCE.getRevancedChangeStartPageEntryWatchLater())))
                                // The Cairo icon has no drawable in some app versions.
                                .setIcon(Icon.newBuilder().setYtIconType(YTIconType.WATCH_LATER)
                                        .build().toByteString())
                                .clearTargetId()
                                .clearTrackingParams()
                                .clearThumbnail()
                                .setNavigationType(NavigationType.PIVOT_BAR_NAVIGATION_TYPE_SELECT_TAB_VALUE)
                                .build().toByteString())
                        .build().toByteArray());
            }
        } catch (Exception ex) {
            Logger.printException(() -> "createIconOnlyPivotBarItems failure", ex);
        }
    }

    /** Preserve the immutable-map contract of the newer icon table. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    @Export
    public static java.util.Map withWatchLaterSelectedIcon(java.util.Map icons, Enum watchLaterIcon) {
        if (!SHOW_WATCH_LATER_BUTTON) return icons;
        java.util.Map copy = new java.util.HashMap(icons);
        copy.put(watchLaterIcon, ResourceUtils.getIdentifier(
                ResourceType.DRAWABLE, "revanced_watch_later_selected"));
        return copy;
    }

    /**
     * Injection point.
     * The app has no selected icon for the Watch later icon, so the outline icon is shown
     * when the Watch later button is selected.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    @Export
    public static void setWatchLaterSelectedIcon(EnumMap icons, Enum watchLaterIcon) {
        if (SHOW_WATCH_LATER_BUTTON) {
            icons.put(watchLaterIcon, ResourceUtils.getIdentifier(
                    ResourceType.DRAWABLE, "revanced_watch_later_selected"));
        }
    }

    /**
     * Reorders the renderers while leaving YouTube's original order untouched until the user
     * saves an order. Unknown renderer types and optional buttons remain in their original slots.
     */
    private static List<Object> reorderPivotBarRendererList(List<Object> list) {
        List<NavigationButton> configuredOrder = getConfiguredNavigationButtonOrder();
        if (configuredOrder.isEmpty()) {
            return list;
        }

        EnumMap<NavigationButton, Object> rendererByButton = new EnumMap<>(NavigationButton.class);
        List<NavigationButton> originalButtons = new ArrayList<>();
        for (Object renderer : list) {
            NavigationButton button = getNavigationButton(renderer);
            if (button != null) {
                // A guide response should contain one renderer per navigation button. If that
                // changes, leave the response alone rather than risk replacing the wrong slot.
                if (rendererByButton.putIfAbsent(button, renderer) != null) {
                    return list;
                }
                originalButtons.add(button);
            }
        }

        if (rendererByButton.isEmpty()) {
            return list;
        }

        List<Object> orderedRenderers = new ArrayList<>(rendererByButton.size());
        Set<NavigationButton> placedButtons = new HashSet<>();
        for (NavigationButton button : configuredOrder) {
            Object renderer = rendererByButton.get(button);
            if (renderer != null && placedButtons.add(button)) {
                orderedRenderers.add(renderer);
            }
        }
        for (NavigationButton button : originalButtons) {
            if (placedButtons.add(button)) {
                orderedRenderers.add(rendererByButton.get(button));
            }
        }

        List<Object> reorderedList = new ArrayList<>(list);
        int orderedIndex = 0;
        for (int i = 0; i < list.size(); i++) {
            if (getNavigationButton(list.get(i)) != null) {
                reorderedList.set(i, orderedRenderers.get(orderedIndex++));
            }
        }
        return reorderedList;
    }

    /**
     * Reads the exported order format and ignores invalid or duplicate entries so a malformed
     * imported setting cannot prevent the navigation bar from being built.
     */
    private static List<NavigationButton> getConfiguredNavigationButtonOrder() {
        String serializedOrder = GeneralNavigationBarSettings.navigationBarOrder.getValue();
        if (serializedOrder.trim().isEmpty()) {
            return Collections.emptyList();
        }

        List<NavigationButton> order = new ArrayList<>();
        Set<NavigationButton> seenButtons = new HashSet<>();
        for (String value : serializedOrder.split(",")) {
            try {
                NavigationButton button = NavigationButton.valueOf(value.trim().toUpperCase(Locale.ROOT));
                if (seenButtons.add(button)) {
                    order.add(button);
                }
            } catch (IllegalArgumentException ignored) {
                // Ignore unknown values so future YouTube buttons remain usable.
            }
        }
        return order;
    }

    /**
     * Identifies a pivot-bar renderer by its raw icon enum value. The YouTube extension proto
     * intentionally contains only a small icon subset, so raw values also support newer icons.
     */
    @Nullable
    private static NavigationButton getNavigationButton(Object renderer) {
        if (renderer == pivotBarWatchLaterRenderer) {
            return NavigationButton.WATCH_LATER;
        }
        if (renderer == pivotBarSettingsRenderer) {
            return NavigationButton.SETTINGS;
        }
        if (renderer == pivotBarSearchRenderer) {
            return NavigationButton.SEARCH;
        }

        MessageLite messageLite = getRendererMessage(renderer);
        if (messageLite == null) {
            return null;
        }

        NavigationButton buttonById = getNavigationButtonByRendererId(messageLite);
        if (buttonById != null) {
            return buttonById;
        }

        try {
            int iconType = PivotBarItemRenderer.parseFrom(messageLite.toByteArray())
                    .getIcon()
                    .getYtIconTypeValue();
            return switch (iconType) {
                case 60, 1045, 1160 -> NavigationButton.SEARCH;
                case 65, 406, 1154 -> NavigationButton.HOME;
                case 66, 408, 1155 -> NavigationButton.SUBSCRIPTIONS;
                case 292, 777 -> NavigationButton.EXPLORE;
                case 355, 1156 -> NavigationButton.NOTIFICATIONS;
                case 405, 650, 670, 730, 734, 1161 -> NavigationButton.CREATE;
                case 68, 239, 410, 483, 504 -> NavigationButton.LIBRARY;
                case 44, 1162 -> NavigationButton.SETTINGS;
                case 776, 785, 1157 -> NavigationButton.SHORTS;
                default -> null;
            };
        } catch (Exception ignored) {
            return null;
        }
    }

    @Nullable
    private static MessageLite getRendererMessage(Object renderer) {
        if (renderer instanceof MessageLite directMessage) {
            return directMessage;
        }

        try {
            Object wrappedMessage = renderer.getClass().getField("a").get(renderer);
            return wrappedMessage instanceof MessageLite messageLite ? messageLite : null;
        } catch (Exception ignored) {
            return null;
        }
    }

    /** Identifies current guide renderers by their stable FE* navigation identifier. */
    @Nullable
    private static NavigationButton getNavigationButtonByRendererId(MessageLite renderer) {
        try {
            Object rendererId = renderer.getClass().getField("e").get(renderer);
            if (!(rendererId instanceof String id)) {
                return null;
            }

            return switch (id) {
                case "FEwhat_to_watch" -> NavigationButton.HOME;
                case "FEshorts" -> NavigationButton.SHORTS;
                case "FEsubscriptions" -> NavigationButton.SUBSCRIPTIONS;
                case "FElibrary" -> NavigationButton.LIBRARY;
                case "FEactivity", "FEnotifications" -> NavigationButton.NOTIFICATIONS;
                case "FEexplore" -> NavigationButton.EXPLORE;
                case "FEsearch" -> NavigationButton.SEARCH;
                case "FEsettings" -> NavigationButton.SETTINGS;
                case WATCH_LATER_PIVOT_IDENTIFIER, WATCH_LATER_BROWSE_ID -> NavigationButton.WATCH_LATER;
                default -> null;
            };
        } catch (Exception ignored) {
            return null;
        }
    }

    /**
     * Injection point.
     * Called when a toolbar button is created, on any page, also on the pages whose toolbar comes
     * from their own response, such as the channel pages and the You tab.
     * <p>
     * The toolbar create button of the Android Automotive layout, which swaps the create button with the
     * notifications button, opens a bottom sheet whose video button uses the upload endpoint, which the app
     * handles only in the creation modes. The upload endpoint is opened in the creation modes instead,
     * as the create button of the phone layout does.
     *
     * @param buttonRenderer The renderer of the button.
     * @return The renderer the button is created with.
     */
    @Export
    public static MessageLite getToolbarButtonRenderer(MessageLite buttonRenderer) {
        if (buttonRenderer == null || HIDE_TOOLBAR_CREATE_BUTTON) {
            return buttonRenderer;
        }

        try {
            ButtonRenderer renderer = ButtonRenderer.parseFrom(buttonRenderer.toByteArray());
            String iconName = renderer.getIcon().getYtIconType().name();

            if (StringUtils.equalsAny(iconName, CREATE_BUTTON_ENUMS)) {
                NavigationEndpoint endpoint = renderer.getNavigationEndpoint();
                if (!HIDE_TOOLBAR_CREATE_BUTTON && endpoint.hasCreationEntrySheetEndpoint()) {
                    CreationEntrySheetEndpoint sheetEndpoint = endpoint.getCreationEntrySheetEndpoint();
                    ButtonSheetRenderer sheet = sheetEndpoint.getButtonSheetSupportedRenderers().getButtonSheetRenderer();
                    ButtonSheetRenderer.Builder sheetBuilder = sheet.toBuilder();
                    boolean replaced = false;

                    for (int i = 0, count = sheet.getButtonsCount(); i < count; i++) {
                        Buttons button = sheet.getButtons(i);
                        ButtonRenderer buttonRendererOfSheet = button.getButtonRenderer();
                        NavigationEndpoint uploadEndpoint = buttonRendererOfSheet.getNavigationEndpoint();
                        if (!button.hasButtonRenderer() || !uploadEndpoint.hasShortsCreationEndpoint()) {
                            continue;
                        }

                        // The only mode button of the creation modes opens the upload endpoint.
                        ButtonRenderer modeButton = buttonRendererOfSheet.toBuilder()
                                .clearNavigationEndpoint()
                                .setCommand(uploadEndpoint)
                                .build();
                        CreationModesSwitcherRenderer switcher = CreationModesSwitcherRenderer.newBuilder()
                                .addModeButtons(Buttons.newBuilder().setButtonRenderer(modeButton))
                                .addModes(CreationMode.CREATION_MODE_UPLOADS)
                                .setDefaultMode(CreationMode.CREATION_MODE_UPLOADS)
                                .build();
                        CreationModesCommand creationModesCommand = CreationModesCommand.newBuilder()
                                .setCreationModesControlsRenderer(CreationModesControlsRendererHolder.newBuilder()
                                        .setCreationModesControlsRenderer(CreationModesControlsRenderer.newBuilder()
                                                .setCreationModesSwitcherRenderer(CreationModesSwitcherRendererHolder.newBuilder()
                                                        .setCreationModesSwitcherRenderer(switcher))))
                                .build();

                        NavigationEndpoint creationModesEndpoint = uploadEndpoint.toBuilder()
                                .clearShortsCreationEndpoint()
                                .setCreationModesCommand(creationModesCommand)
                                .build();
                        sheetBuilder.setButtons(i, button.toBuilder().setButtonRenderer(
                                buttonRendererOfSheet.toBuilder().setNavigationEndpoint(creationModesEndpoint)));
                        replaced = true;
                    }

                    // Nothing is changed if the create button has no upload button.
                    if (replaced) {
                        CreationEntrySheetEndpoint creationModesSheetEndpoint = sheetEndpoint.toBuilder()
                                .setButtonSheetSupportedRenderers(sheetEndpoint.getButtonSheetSupportedRenderers().toBuilder()
                                        .setButtonSheetRenderer(sheetBuilder))
                                .build();
                        MessageLite fixedButtonRenderer = NavigationBridge.parseWithRegistry(buttonRenderer, renderer.toBuilder()
                                        .setNavigationEndpoint(endpoint.toBuilder().setCreationEntrySheetEndpoint(creationModesSheetEndpoint))
                                        .build().toByteArray(),
                                NavigationBridge.generatedRegistry());
                        // This fork leaves the parser optional on older targets; keep their original renderer.
                        if (fixedButtonRenderer != null) {
                            buttonRenderer = fixedButtonRenderer;
                            Logger.printDebug(() -> "Toolbar create button opens the upload in the creation modes");
                        }
                    }
                }
            }
        } catch (Exception ex) {
            Logger.printException(() -> "getToolbarButtonRenderer failure", ex);
        }
        return buttonRenderer;
    }

    /**
     * Injection point. Removes toolbar buttons hidden by the user before YouTube lays them out.
     */
    public static void modifyToolbarButtons(List<MessageLite> rawButtonList) {
        if (rawButtonList == null || rawButtonList.isEmpty()) return;

        try {
            for (int i = rawButtonList.size() - 1; i >= 0; i--) {
                MessageLite msg = rawButtonList.get(i);
                Buttons buttons = Buttons.parseFrom(msg.toByteArray());

                if (buttons.hasButtonRenderer() && buttons.getButtonRenderer().hasIcon()) {
                    String iconName = buttons.getButtonRenderer().getIcon().getYtIconType().name();

                    boolean isCreate = StringUtils.equalsAny(iconName, CREATE_BUTTON_ENUMS);
                    boolean isNotification = StringUtils.equalsAny(iconName, NOTIFICATION_BUTTON_ENUMS);
                    boolean isSearch = NavigationButton.SEARCH.ytEnumNames.contains(iconName);

                    if ((HIDE_TOOLBAR_CREATE_BUTTON && isCreate) ||
                            (HIDE_TOOLBAR_NOTIFICATION_BUTTON && isNotification) ||
                            (HIDE_TOOLBAR_SEARCH_BUTTON && isSearch)) {
                        rawButtonList.remove(i);
                    }
                }
            }
        } catch (Exception ex) {
            Logger.printException(() -> "Failed to modify toolbar buttons", ex);
        }
    }

    /**
     * Clones a native toolbar button and changes only its icon and accessibility metadata.
     * Unknown proto fields are retained so the button remains compatible across versions.
     */
    @Nullable
    public static byte[] createToolbarSettingsButton(List<MessageLite> rawButtonList) {
        if (!SHOW_TOOLBAR_SETTINGS_BUTTON || rawButtonList == null || rawButtonList.isEmpty()) {
            return null;
        }

        try {
            for (MessageLite message : rawButtonList) {
                Buttons buttons = Buttons.parseFrom(message.toByteArray());
                if (buttons.hasButtonRenderer() && buttons.getButtonRenderer().hasIcon()) {
                    ButtonRenderer.Builder renderer = buttons.getButtonRenderer().toBuilder();

                    // Replace the accessibility label of the copied button.
                    ButtonRendererAccessibilityData accessibilityData = ButtonRendererAccessibilityData
                            .newBuilder()
                            .setLabel(YouTubeSettingsStrings.INSTANCE.getRevancedChangeStartPageEntrySettings())
                            .build();
                    renderer.setButtonRendererAccessibilityData(accessibilityData);
                    renderer.setRendererAccessibilityData(RendererAccessibilityData.newBuilder()
                            .setButtonRendererAccessibilityData(accessibilityData)
                            .build());

                    renderer.clearIcon();
                    renderer.setIcon(
                            Icon.newBuilder()
                                    .setYtIconType(YTIconType.SETTINGS_CAIRO)
                                    .build()
                    );

                    return buttons.toBuilder()
                            .setButtonRenderer(renderer.build())
                            .build()
                            .toByteArray();
                }
            }
        } catch (Exception ex) {
            Logger.printException(() -> "Failed to create toolbar Settings button", ex);
        }

        return null;
    }

    // Downloads button of the offline library in the "You" tab.
    private static final boolean SHOW_TOOLBAR_DOWNLOADS_BUTTON =
            GeneralOverrideButtonsSettings.inAppDownloader.getValue() && GeneralOverrideButtonsSettings.showOfflineLibraryButton.getValue();

    private static final ThreadLocal<byte[]> pendingToolbarDownloadsButton = new ThreadLocal<>();

    /**
     * Injection point. Called for every button of a page toolbar, such as the one of the "You" tab,
     * before YouTube creates its menu item.
     * If it is YouTube's own Settings button, a copy with the download icon is kept for
     * {@link #takeToolbarDownloadsButton()}, which adds it after the Settings button.
     *
     * @param buttonRenderer The button renderer YouTube is about to show.
     */
    @Export
    public static void prepareToolbarDownloadsButton(Object buttonRenderer) {
        pendingToolbarDownloadsButton.set(createToolbarDownloadsButton(buttonRenderer));
    }

    /**
     * Injection point. Called after YouTube added the menu item of {@link #prepareToolbarDownloadsButton(Object)}.
     *
     * @return The Downloads button to add, or null.
     */
    @Nullable
    @Export
    public static byte[] takeToolbarDownloadsButton() {
        byte[] button = pendingToolbarDownloadsButton.get();
        pendingToolbarDownloadsButton.remove();
        return button;
    }

    @Nullable
    private static byte[] createToolbarDownloadsButton(Object buttonRenderer) {
        if (!SHOW_TOOLBAR_DOWNLOADS_BUTTON || !(buttonRenderer instanceof MessageLite message)) {
            return null;
        }

        try {
            ButtonRenderer settings = ButtonRenderer.parseFrom(message.toByteArray());
            if (!settings.hasIcon() || settings.getIcon().getYtIconType() != YTIconType.SETTINGS_CAIRO) {
                return null;
            }

            ButtonRendererAccessibilityData accessibilityData = ButtonRendererAccessibilityData
                    .newBuilder()
                    .setLabel(YouTubeSettingsStrings.INSTANCE.getRevancedOfflineLibraryTitle())
                    .build();
            // The native command of the copy is replaced by the click listener of setToolbarDownloadsOnClickListener.
            return settings.toBuilder()
                    .setButtonRendererAccessibilityData(accessibilityData)
                    .setRendererAccessibilityData(RendererAccessibilityData.newBuilder()
                            .setButtonRendererAccessibilityData(accessibilityData)
                            .build())
                    .setIcon(Icon.newBuilder().setYtIconType(YTIconType.OFFLINE_DOWNLOAD).build())
                    .build()
                    .toByteArray();
        } catch (Exception ex) {
            Logger.printException(() -> "Failed to create toolbar Downloads button", ex);
            return null;
        }
    }

    /**
     * Injection point. Replaces the copied native listener after YouTube finishes binding the toolbar button.
     */
    @Export
    public static void setToolbarDownloadsOnClickListener(String enumName, View toolbarView) {
        if (!SHOW_TOOLBAR_DOWNLOADS_BUTTON || !YTIconType.OFFLINE_DOWNLOAD.name().equals(enumName)
                || !(toolbarView instanceof ViewGroup viewGroup)) {
            return;
        }

        ImageView imageView = Utils.getChildView(viewGroup, view -> view instanceof ImageView);
        if (imageView == null) {
            return;
        }

        Utils.runOnMainThreadDelayed(() -> {
            imageView.setClickable(true);
            imageView.setOnClickListener(button -> OfflineScreens.openLibrary(button.getContext()));
            imageView.setOnLongClickListener(null);
        }, 100);
    }

    /**
     * Injection point. Removes toolbar buttons hidden by the user and adds the Settings button,
     * before YouTube lays them out.
     *
     * @param rawButtonList A mutable copy of the toolbar buttons.
     */
    @Export
    public static void updateToolbarButtons(List<MessageLite> rawButtonList) {
        byte[] settingsButton = createToolbarSettingsButton(rawButtonList);
        modifyToolbarButtons(rawButtonList);
        if (settingsButton == null) return;

        rawButtonList.add(NavigationBridge.parseToolbarButton(settingsButton));
        applyToolbarSettingsButtonIndex(rawButtonList);
    }

    /**
     * Moves the newly appended Settings button to the configured one-based toolbar index.
     */
    public static void applyToolbarSettingsButtonIndex(List<MessageLite> rawButtonList) {
        if (!SHOW_TOOLBAR_SETTINGS_BUTTON || rawButtonList == null || rawButtonList.isEmpty()) {
            return;
        }

        int targetIndex = SettingValues.intValue(SHOW_TOOLBAR_SETTINGS_BUTTON_INDEX) - 1;
        targetIndex = Math.max(0, Math.min(targetIndex, rawButtonList.size() - 1));

        MessageLite settingsButton = rawButtonList.remove(rawButtonList.size() - 1);
        rawButtonList.add(targetIndex, settingsButton);
    }

    /**
     * Replaces the cloned native listener after YouTube finishes binding the toolbar button.
     */
    @Export
    public static void setToolbarSettingsOnClickListener(String enumName, View toolbarView) {
        if (!SHOW_TOOLBAR_SETTINGS_BUTTON || !SETTINGS_BUTTON_ENUM_NAME.equals(enumName)
                || !(toolbarView instanceof ViewGroup viewGroup)) {
            return;
        }

        // The hook also sees YouTube's native Settings button in the "You" tab. Keep its original
        // behavior when the toolbar action override is not meant to apply there.
        if (!SHOW_TOOLBAR_SETTINGS_BUTTON_TYPE_IN_YOU_TAB
                && NavigationButton.getSelectedNavigationButton() == NavigationButton.LIBRARY) {
            return;
        }

        ImageView imageView = Utils.getChildView(viewGroup, view -> view instanceof ImageView);
        if (imageView == null) {
            return;
        }

        Utils.runOnMainThreadDelayed(() -> {
            imageView.setClickable(true);
            if (SHOW_TOOLBAR_SETTINGS_BUTTON_TYPE) {
                imageView.setOnClickListener(GeneralPatch::openRVXSettings);
                imageView.setOnLongClickListener(button -> {
                    GeneralPatch.openYouTubeSettings(button);
                    return true;
                });
            } else {
                imageView.setOnClickListener(GeneralPatch::openYouTubeSettings);
                imageView.setOnLongClickListener(button -> {
                    GeneralPatch.openRVXSettings(button);
                    return true;
                });
            }
        }, 100);
    }

    /**
     * Injection point.
     */
    @Export
    public static void searchQueryViewLoaded(TextView searchQuery) {
        if (SHOW_SEARCH_BUTTON) {
            searchQueryRef = new WeakReference<>(searchQuery);
        }
    }

    private static Map<NavigationButton, Boolean> getHideMap() {
        if (shouldHideMap == null || shouldHideMap.isEmpty()) {
            shouldHideMap = new EnumMap<>(NavigationButton.class) {
                {
                    put(NavigationButton.EXPLORE, GeneralNavigationBarSettings.hideNavigationExploreButton.getValue());
                    put(NavigationButton.HOME, GeneralNavigationBarSettings.hideNavigationHomeButton.getValue());
                    put(NavigationButton.SHORTS, GeneralNavigationBarSettings.hideNavigationShortsButton.getValue());
                    put(NavigationButton.SUBSCRIPTIONS, GeneralNavigationBarSettings.hideNavigationSubscriptionsButton.getValue());
                    put(NavigationButton.CREATE, GeneralNavigationBarSettings.hideNavigationCreateButton.getValue());
                    put(NavigationButton.NOTIFICATIONS, GeneralNavigationBarSettings.hideNavigationNotificationsButton.getValue());
                    put(NavigationButton.LIBRARY, GeneralNavigationBarSettings.hideNavigationLibraryButton.getValue());
                }
            };
        }
        return shouldHideMap;
    }

    /**
     * Injection point.
     */
    @Export
    public static void navigationTabCreated(NavigationButton button, View tabView) {
        if (GeneralNavigationBarSettings.swipeNavigation.getValue()) {
            NavigationSwipe.register(tabView);
        }
        GlassNavigationBar.navigationTabCreated(button, tabView);

        if (SHOW_SETTINGS_BUTTON && button == NavigationButton.SETTINGS) {
            Utils.runOnMainThread(() -> tabView.setOnClickListener(v -> {
                if (SHOW_SETTINGS_BUTTON_TYPE) {
                    GeneralPatch.openRVXSettings(v);
                } else {
                    GeneralPatch.openYouTubeSettings(v);
                }
            }));
            return;
        }

        if (SHOW_SEARCH_BUTTON && button == NavigationButton.SEARCH) {
            tabView.setOnClickListener(openSearchBarOnClickListener);
            Utils.runOnMainThread(() -> tabView.setOnClickListener(openSearchBarOnClickListener));

            return;
        }

        if (BooleanUtils.isTrue(getHideMap().get(button))) {
            tabView.setVisibility(View.GONE);
        }
    }

    /**
     * Injection point.
     */
    @Export
    public static void hideNavigationLabel(TextView view) {
        hideViewUnderCondition(HIDE_NAVIGATION_LABEL, view);
    }

    /**
     * Injection point.
     */
    @Export
    public static void hideNavigationBar(View view) {
        hideViewUnderCondition(HIDE_NAVIGATION_BAR, view);
    }

    /**
     * Injection point.
     */
    @Export
    public static boolean disableAutoHidingNavigationBar() {
        return DISABLE_AUTO_HIDE_NAVIGATION_BAR;
    }

}
