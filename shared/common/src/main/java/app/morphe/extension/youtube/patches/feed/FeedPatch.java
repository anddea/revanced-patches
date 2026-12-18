/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.extension.youtube.patches.feed;

import app.morphe.extension.youtube.settings.FeedSettings;
import app.morphe.extension.youtube.settings.FeedFlyoutMenuSettings;
import app.morphe.extension.youtube.settings.FeedChannelPageSettings;
import app.morphe.extension.youtube.settings.FeedCategoryBarSettings;
import app.morphe.extension.youtube.settings.FeedCarouselShelfSettings;
import static app.morphe.extension.shared.utils.Utils.hideViewBy0dpUnderCondition;
import static app.morphe.extension.shared.utils.Utils.hideViewUnderCondition;
import static app.morphe.extension.youtube.utils.ExtendedUtils.IS_20_10_OR_GREATER;

import android.view.View;
import android.view.Menu;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public class FeedPatch {

    // region [Hide feed components] patch

    @Export
    public static int hideCategoryBarInFeed(final int height) {
        return FeedCategoryBarSettings.hideCategoryBarInFeed.getValue() ? 0 : height;
    }

    public static boolean hideCategoryBarInRelatedVideos() {
        return FeedCategoryBarSettings.hideCategoryBarInRelatedVideos.getValue();
    }

    /**
     * Whether to enforce a minimum height for subviews of the category bar.
     * This experimental flag was added in YouTube 20.10+ and must be true to hide the category bar without leaving any gaps.
     * Even if the experimental flag is removed in the future, this value will remain true.
     */
    @Export(name = "hideCategoryBarInRelatedVideosFlag")
    public static boolean hideCategoryBarInRelatedVideos(boolean original) {
        return hideCategoryBarInRelatedVideos() || original;
    }

    @Export(name = "hideCategoryBarInRelatedVideos")
    public static void hideCategoryBarInRelatedVideos(final View chipView) {
        if (hideCategoryBarInRelatedVideos()) {
            // If the minimum height is 0, we can hide the view with setVisibility instead of changing LayoutParams.
            // Minimum height is only available in YouTube 20.10+.
            // In earlier versions, hide the view using LayoutParams.
            if (IS_20_10_OR_GREATER) {
                chipView.setVisibility(View.GONE);

                // If you want to hide a View with LayoutParams, use the code enclosed in comments.

                /*
                chipView.getViewTreeObserver().addOnGlobalLayoutListener(() -> {
                    try {
                        if (chipView instanceof ViewGroup viewGroup &&
                                viewGroup.getParent() instanceof ViewGroup parentView) {
                            if (parentView.getId() == ResourceUtils.getIdIdentifier("fullscreen_watch_next_chips") &&
                                    viewGroup.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
                                Utils.hideViewGroupByMarginLayoutParams(viewGroup);
                            } else {
                                viewGroup.setVisibility(View.GONE);
                            }
                        }
                    } catch (Exception ex) {
                        Logger.printException(() -> "hideCategoryBarInRelatedVideos failed.", ex);
                    }
                });
                 */

            } else {
                Utils.hideViewByLayoutParams(chipView);
            }
        }
    }

    /**
     * The minimum height to apply to subviews in the category bar.
     * This method is only available in YouTube 20.10+.
     */
    @Export(name = "hideCategoryBarInRelatedVideosHeight")
    public static int hideCategoryBarInRelatedVideos(final int height) {
        return hideCategoryBarInRelatedVideos() ? 0 : height;
    }

    @Export
    public static int hideCategoryBarInSearch(final int height) {
        return FeedCategoryBarSettings.hideCategoryBarInSearch.getValue() ? 0 : height;
    }

    /**
     * Rather than simply hiding the channel tab view, completely removes channel tab from list.
     * If a channel tab is removed from the list, users will not be able to open it by swiping.
     *
     * @param channelTabText Text to be assigned to channel tab, such as 'Shorts', 'Playlists', 'Community', 'Store'.
     *                       This text is hardcoded, so it follows the user's language.
     * @return Whether to remove the channel tab from the list.
     */
    public static boolean hideChannelTab(String channelTabText) {
        if (!FeedChannelPageSettings.hideChannelTab.getValue()) {
            return false;
        }
        if (channelTabText == null || channelTabText.isEmpty()) {
            return false;
        }

        String[] blockList = FeedChannelPageSettings.hideChannelTabFilterStrings.getValue().split("\\n");

        for (String filter : blockList) {
            if (!filter.isEmpty() && channelTabText.equals(filter)) {
                return true;
            }
        }

        return false;
    }

    /**
     * Injection point.
     * <p>
     * Called after the channel tabs are copied into the tab list.
     *
     * @param tabs Tab list that the hidden channel tabs are removed from.
     */
    @Export
    public static void hideChannelTabs(List<?> tabs) {
        tabs.removeIf(tab -> hideChannelTab(ChannelTabs.channelTabName(tab)));
    }

    @Nullable
    private static List<?> channelTabs;
    @Nullable
    private static List<?> originalChannelTabs;

    /**
     * Injection point.
     * <p>
     * Called before the channel tabs are copied into the tab list.
     *
     * @param tabs         Tab list that hidden channel tabs are removed from.
     * @param originalTabs All channel tabs, including tabs that are later hidden.
     */
    @Export
    public static void setChannelTabs(List<?> tabs, List<?> originalTabs) {
        channelTabs = tabs;
        originalChannelTabs = new ArrayList<>(originalTabs);
    }

    /**
     * Injection point.
     * <p>
     * Removing channel tabs shifts the remaining tabs, so the index of the tab to select
     * (such as the Videos tab opened from a video description) must be remapped.
     * If the tab to select is hidden, the next visible tab is selected instead.
     *
     * @param selectedIndex Index of the tab to select, relative to all channel tabs.
     * @return Index of the tab to select, relative to the visible channel tabs.
     */
    @Export
    public static int getChannelTabSelectedIndex(int selectedIndex) {
        List<?> tabs = channelTabs;
        List<?> originalTabs = originalChannelTabs;
        channelTabs = null;
        originalChannelTabs = null;

        try {
            if (tabs == null || originalTabs == null || tabs.isEmpty()
                    || tabs.size() == originalTabs.size()
                    || selectedIndex < 0 || selectedIndex >= originalTabs.size()) {
                return selectedIndex;
            }

            int visibleIndex = 0;
            for (int i = 0; i < selectedIndex; i++) {
                if (tabs.contains(originalTabs.get(i))) {
                    visibleIndex++;
                }
            }

            return Math.min(visibleIndex, tabs.size() - 1);
        } catch (Exception ex) {
            Logger.printException(() -> "getChannelTabSelectedIndex failure", ex);
            return selectedIndex;
        }
    }

    @Export
    public static void hideBreakingNewsShelf(View view) {
        hideViewBy0dpUnderCondition(
                FeedCarouselShelfSettings.hideCarouselShelfHome.getValue(),
                view
        );
    }

    @Export
    public static View hideCaptionsButton(View view) {
        return FeedSettings.hideFeedCaptionsButton.getValue() ? null : view;
    }

    @Export
    public static void hideCaptionsButtonContainer(View view) {
        hideViewUnderCondition(
                FeedSettings.hideFeedCaptionsButton,
                view
        );
    }

    @Export
    public static String hideFloatingButton(String fab) {
        return FeedSettings.hideFloatingButton.getValue() ? null : fab;
    }

    @Export
    public static void hideLatestVideosButton(View view) {
        hideViewUnderCondition(FeedSettings.hideLatestVideosButton.getValue(), view);
    }

    @Export(name = "hideSubscriptionsChannelSection")
    public static boolean hideSubscriptionsChannelSection() {
        return FeedSettings.hideSubscribedChannelsBar.getValue();
    }

    @Export(name = "hideSubscriptionsChannelSectionView")
    public static void hideSubscriptionsChannelSection(View view) {
        hideViewBy0dpUnderCondition(FeedSettings.hideSubscribedChannelsBar, view);
    }

    private static FrameLayout.LayoutParams layoutParams;
    private static int minimumHeight = -1;
    private static int paddingLeft = 12;
    private static int paddingTop = 0;
    private static int paddingRight = 12;
    private static int paddingBottom = 0;

    /**
     * expandButtonContainer is used in channel profiles as well as search results.
     * We need to hide expandButtonContainer only in search results, not in channel profile.
     * <p>
     * If we hide expandButtonContainer with setVisibility, the empty space occupied by expandButtonContainer will still be left.
     * Therefore, we need to dynamically resize the View with LayoutParams.
     * <p>
     * Unlike other Views, expandButtonContainer cannot make a View invisible using the normal {@link Utils#hideViewByLayoutParams} method.
     * We should set the parent view's padding and MinimumHeight to 0 to completely hide the expandButtonContainer.
     *
     * @param parentView Parent view of expandButtonContainer.
     */
    @Export
    public static void hideShowMoreButton(View parentView) {
        if (!FeedSettings.hideShowMoreButton.getValue())
            return;

        if (!(parentView instanceof ViewGroup viewGroup))
            return;

        if (!(viewGroup.getChildAt(0) instanceof ViewGroup expandButtonContainer))
            return;

        if (layoutParams == null) {
            // We need to get the original LayoutParams and paddings applied to expandButtonContainer.
            // Theses are used to make the expandButtonContainer visible again.
            if (expandButtonContainer.getLayoutParams() instanceof FrameLayout.LayoutParams lp) {
                layoutParams = lp;
                paddingLeft = parentView.getPaddingLeft();
                paddingTop = parentView.getPaddingTop();
                paddingRight = parentView.getPaddingRight();
                paddingBottom = parentView.getPaddingBottom();
            }
        }

        // I'm not sure if 'Utils.runOnMainThreadDelayed' is absolutely necessary.
        Utils.runOnMainThreadDelayed(() -> {
                    // MinimumHeight is also needed to make expandButtonContainer visible again.
                    // Get original MinimumHeight.
                    if (minimumHeight == -1) {
                        minimumHeight = parentView.getMinimumHeight();
                    }

                    // In the search results, the child view structure of expandButtonContainer is as follows:
                    // expandButtonContainer
                    //   L TextView (first child view is SHOWN, 'Show more' text)
                    //   L ImageView (second child view is shown, dropdown arrow icon)

                    // In the channel profiles, the child view structure of expandButtonContainer is as follows:
                    // expandButtonContainer
                    //   L TextView (first child view is HIDDEN, 'Show more' text)
                    //   L ImageView (second child view is shown, dropdown arrow icon)

                    if (expandButtonContainer.getChildAt(0).getVisibility() != View.VISIBLE && layoutParams != null) {
                        // If the first child view (TextView) is HIDDEN, the channel profile is open.
                        // Restore parent view's padding and MinimumHeight to make them visible.
                        parentView.setMinimumHeight(minimumHeight);
                        parentView.setPadding(paddingLeft, paddingTop, paddingRight, paddingBottom);
                        expandButtonContainer.setLayoutParams(layoutParams);
                    } else {
                        // If the first child view (TextView) is SHOWN, the search results is open.
                        // Set the parent view's padding and MinimumHeight to 0 to completely hide the expandButtonContainer.
                        parentView.setMinimumHeight(0);
                        parentView.setPadding(0, 0, 0, 0);
                        expandButtonContainer.setLayoutParams(new FrameLayout.LayoutParams(0, 0));
                    }
                }, 0
        );
    }

    // endregion

    // region [Hide feed flyout menu] patch

    /**
     * hide feed flyout menu for phone
     *
     * @param menuTitleCharSequence menu title
     */
    @Nullable
    @Export(name = "hideFlyoutMenu")
    public static CharSequence hideFlyoutMenu(@Nullable CharSequence menuTitleCharSequence) {
        if (menuTitleCharSequence != null && FeedFlyoutMenuSettings.hideFeedFlyoutMenu.getValue()) {
            String[] blockList = FeedFlyoutMenuSettings.hideFeedFlyoutMenuFilterStrings.getValue().split("\\n");
            String menuTitleString = menuTitleCharSequence.toString();

            for (String filter : blockList) {
                if (!filter.isEmpty()) {
                    if (FeedFlyoutMenuSettings.hideFeedFlyoutMenuFilterType.getValue()) {
                        if (menuTitleString.contains(filter))
                            return null;
                    } else {
                        if (menuTitleString.equals(filter))
                            return null;
                    }
                }
            }
        }

        return menuTitleCharSequence;
    }

    /**
     * hide feed flyout panel for tablet
     *
     * @param menuTextView          flyout text view
     * @param menuTitleCharSequence raw text
     */
    @Export(name = "hideFlyoutMenuTextView")
    public static void hideFlyoutMenu(TextView menuTextView, CharSequence menuTitleCharSequence) {
        if (menuTitleCharSequence == null || !FeedFlyoutMenuSettings.hideFeedFlyoutMenu.getValue())
            return;

        if (!(menuTextView.getParent() instanceof View parentView))
            return;

        String[] blockList = FeedFlyoutMenuSettings.hideFeedFlyoutMenuFilterStrings.getValue().split("\\n");
        String menuTitleString = menuTitleCharSequence.toString();

        for (String filter : blockList) {
            if (menuTitleString.equals(filter) && !filter.isEmpty())
                Utils.hideViewByLayoutParams(parentView);
        }
    }

    /**
     * Item of a menu, such as the items of the popup menus.
     */
    @Export
    public interface FlyoutMenuItem {
        @Nullable
        CharSequence patch_getFlyoutMenuItemTitle();
    }

    /**
     * Injection point.
     * <p>
     * Leaves the filtered items out of the items of a popup menu, as the list popup menu
     * ignores the zero height of a hidden item and only keeps its text hidden.
     *
     * @param menuItems resolved items of one item of the menu
     */
    @Export
    public static Iterable<?> hideFlyoutMenuItems(Iterable<?> menuItems) {
        if (!FeedFlyoutMenuSettings.hideFeedFlyoutMenu.getValue() || FeedFlyoutMenuSettings.hideFeedFlyoutMenuFilterStrings.getValue().isEmpty()) {
            return menuItems;
        }

        List<Object> shownMenuItems = new ArrayList<>();
        for (Object menuItem : menuItems) {
            if (menuItem instanceof FlyoutMenuItem flyoutMenuItem) {
                CharSequence menuTitleCharSequence = flyoutMenuItem.patch_getFlyoutMenuItemTitle();
                if (menuTitleCharSequence != null) {
                    String menuTitleString = menuTitleCharSequence.toString();
                    if (hideFlyoutMenu(menuTitleCharSequence) == null) {
                        Logger.printDebug(() -> "Hiding popup menu item: " + menuTitleString);
                        continue;
                    }
                }
            }
            shownMenuItems.add(menuItem);
        }

        return shownMenuItems;
    }

    /**
     * Injection point.
     * <p>
     * Hide the items of the toolbar menu, such as the overflow menu of a playlist page.
     *
     * @param menu                  toolbar menu
     * @param menuItemId            id of the item just added to the menu
     * @param menuTitleCharSequence title of the item
     */
    @Export(name = "hideFlyoutMenuActionBar")
    public static void hideFlyoutMenu(Menu menu, int menuItemId, @Nullable CharSequence menuTitleCharSequence) {
        if (menuTitleCharSequence == null || !FeedFlyoutMenuSettings.hideFeedFlyoutMenu.getValue()
                || FeedFlyoutMenuSettings.hideFeedFlyoutMenuFilterStrings.getValue().isEmpty()) {
            return;
        }

        String menuTitleString = menuTitleCharSequence.toString();

        if (hideFlyoutMenu(menuTitleCharSequence) == null) {
            Logger.printDebug(() -> "Hiding toolbar menu item: " + menuTitleString);
            menu.removeItem(menuItemId);
        }
    }

    // endregion

}
