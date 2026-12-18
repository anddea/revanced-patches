/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3433
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.youtube.patches;

import app.morphe.extension.shared.settings.BaseAppSettings;
import app.reseam.runtime.Export;

import app.morphe.extension.youtube.settings.GeneralNavigationBarSettings;
import app.morphe.extension.youtube.settings.FeedCategoryBarSettings;
import androidx.annotation.Nullable;

import com.google.protobuf.MessageLite;

import java.util.ArrayList;
import java.util.List;

import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.ResourceUtils;
import app.morphe.extension.youtube.innertube.BrowseResponseOuterClass.BrowseTab;
import app.morphe.extension.youtube.innertube.BrowseResponseOuterClass.TabRenderer;
import app.morphe.extension.youtube.innertube.GuideResponseOuterClass.FormattedString;
import app.morphe.extension.youtube.innertube.GuideResponseOuterClass.PivotBarIconOnlyItemRendererBytes;
import app.morphe.extension.youtube.innertube.GuideResponseOuterClass.PivotBarItemBytes;
import app.morphe.extension.youtube.innertube.GuideResponseOuterClass.PivotBarItemRenderer;
import app.morphe.extension.youtube.innertube.GuideResponseOuterClass.PivotBarItemRendererBytes;
import app.morphe.extension.youtube.innertube.GuideResponseOuterClass.TextRun;
import app.morphe.extension.youtube.innertube.IconOuterClass.YTIconType;

/**
 * Disables the A/B layout that moves Subscriptions from the navigation bar to a tab of the Home feed,
 * and the A/B layout with navigation buttons without labels.
 * The layout is set by the server, so the classic layout is restored from the server responses.
 * Responses are only read and never serialized again,
 * because the protos would be parsed without extensions and lose most of their content.
 */
@SuppressWarnings("unused")
public final class ClassicSubscriptionsLayoutPatch {

    /**
     * Interface to use obfuscated methods.
     */
    public interface PivotBarItemInterface {
        /**
         * Method is added during patching.
         *
         * @return The PivotBarItemRenderer proto, or null if the item is a different renderer.
         */
        @Nullable
        MessageLite patch_getPivotBarItemRenderer();
    }

    public static final String HOME_BROWSE_ID = "FEwhat_to_watch";
    private static final String SUBSCRIPTIONS_BROWSE_ID = "FEsubscriptions";
    private static final String SHORTS_BROWSE_ID = "FEshorts";
    private static final String LIBRARY_BROWSE_ID = "FElibrary";

    private static final boolean DISABLE_ICON_ONLY_NAVIGATION_BUTTONS =
            GeneralNavigationBarSettings.disableIconOnlyNavigationButtons.getValue();

    private static final boolean DISABLE_TOOLBAR_NAVIGATION_TABS =
            GeneralNavigationBarSettings.disableToolbarNavigationTabs.getValue();

    private static final boolean HIDE_FILTER_BAR_IN_FEED = FeedCategoryBarSettings.hideCategoryBarInFeed.getValue();

    /**
     * Icon of the Subscriptions navigation button, with the same style of the Home button.
     */
    private static volatile YTIconType subscriptionsIconType = YTIconType.PIVOT_SUBSCRIPTIONS;

    /**
     * Injection point.
     * <p>
     * The A/B layout with Subscriptions as a tab of Home shows tabs at the top of Home, such as
     * "Home, Subscriptions, Music, Live, More". The other tabs replace the filter bar of Home,
     * so only the Subscriptions tab is removed, which is a navigation button again, and the other tabs
     * are removed if the filter bar of the feeds is hidden. The Subscriptions feed opened by its navigation
     * button has the same tabs, with its own tab selected, and shows only its tab.
     *
     * @param tabs Tab protos of the browse response.
     * @return The tabs that are shown.
     */
    @Export
    public static List<Object> filterBrowseTabs(List<Object> tabs) {
        if ((!DISABLE_TOOLBAR_NAVIGATION_TABS && !HIDE_FILTER_BAR_IN_FEED) || tabs == null || tabs.size() <= 1) {
            return tabs;
        }

        try {
            final int size = tabs.size();
            int selectedIndex = -1;
            int subscriptionsIndex = -1;
            boolean[] isFeedTab = new boolean[size];
            boolean isFeed = false;
            for (int i = 0; i < size; i++) {
                TabRenderer tabRenderer = BrowseTab.parseFrom(
                        ((MessageLite) tabs.get(i)).toByteArray()
                ).getTabRenderer();

                String tabIdentifier = tabRenderer.getTabIdentifier();
                String browseId = tabRenderer.getEndpoint().getBrowseEndpoint().getBrowseId();
                if (browseId.isEmpty()) {
                    browseId = tabIdentifier;
                }
                if (SUBSCRIPTIONS_BROWSE_ID.equals(browseId)) {
                    subscriptionsIndex = i;
                }
                // The category tabs of Home also open the Home feed, but their tab identifier is the category,
                // such as ATTRIBUTE_FILTER_TYPE_MUSIC_BROAD.
                isFeedTab[i] = SUBSCRIPTIONS_BROWSE_ID.equals(browseId)
                        || HOME_BROWSE_ID.equals(tabIdentifier.isEmpty() ? browseId : tabIdentifier);
                isFeed |= isFeedTab[i];
                if (tabRenderer.getSelected()) {
                    selectedIndex = i;
                }
            }
            // Channels and other pages also use tabs.
            if (!isFeed) return tabs;

            List<Object> filtered = new ArrayList<>(size);
            if (DISABLE_TOOLBAR_NAVIGATION_TABS && subscriptionsIndex >= 0 && subscriptionsIndex == selectedIndex) {
                filtered.add(tabs.get(subscriptionsIndex));
                return filtered;
            }
            for (int i = 0; i < size; i++) {
                if (DISABLE_TOOLBAR_NAVIGATION_TABS && i == subscriptionsIndex) {
                    continue;
                }
                if (HIDE_FILTER_BAR_IN_FEED && !isFeedTab[i] && i != selectedIndex) {
                    continue;
                }
                filtered.add(tabs.get(i));
            }
            return filtered;
        } catch (Exception ex) {
            Logger.printException(() -> "filterBrowseTabs failure", ex);
        }

        return tabs;
    }

    /**
     * Injection point.
     * The A/B layout without labels uses icon only navigation buttons, that are created with
     * a different method and are ignored by the other navigation bar patches.
     *
     * @param pivotBarItem Navigation bar item proto.
     * @return The item converted to a button with a label, or null if the item is not icon only.
     */
    @Nullable
    @Export
    public static byte[] convertIconOnlyPivotBarItem(MessageLite pivotBarItem) {
        if (!DISABLE_ICON_ONLY_NAVIGATION_BUTTONS) return null;

        try {
            PivotBarItemBytes item = PivotBarItemBytes.parseFrom(pivotBarItem.toByteArray());
            if (!item.hasPivotBarIconOnlyItemRenderer()) return null;

            PivotBarIconOnlyItemRendererBytes iconOnly =
                    PivotBarIconOnlyItemRendererBytes.parseFrom(item.getPivotBarIconOnlyItemRenderer());
            // The label of icon only buttons is only the accessibility label.
            String label = iconOnly.getAccessibility().getRuns().getText();

            PivotBarItemRendererBytes renderer = PivotBarItemRendererBytes.newBuilder()
                    .setPivotIdentifier(iconOnly.getPivotIdentifier())
                    .setNavigationEndpoint(iconOnly.getNavigationEndpoint())
                    .setTitle(FormattedString.newBuilder().addRuns(TextRun.newBuilder().setText(label)))
                    .setIcon(iconOnly.getIcon())
                    .setTrackingParams(iconOnly.getTrackingParams())
                    .setTargetId(iconOnly.getTargetId())
                    .setNavigationType(iconOnly.getNavigationType())
                    .setThumbnail(iconOnly.getThumbnail())
                    .build();

            Logger.printDebug(() -> "Converting icon only navigation button: " + iconOnly.getPivotIdentifier());
            return PivotBarItemBytes.newBuilder()
                    .setPivotBarItemRenderer(renderer.toByteString())
                    .build()
                    .toByteArray();
        } catch (Exception ex) {
            Logger.printException(() -> "convertIconOnlyPivotBarItem failure", ex);
        }

        return null;
    }

    @Nullable
    private static PivotBarItemRenderer getPivotBarItemRenderer(Object pivotBarItem) {
        try {
            if (!(pivotBarItem instanceof PivotBarItemInterface renderInterface)) {
                if (BaseAppSettings.debug.getValue()) {
                    Logger.printException(() -> "Debug: Unknown pivot bar class: " + pivotBarItem.getClass());
                }
            } else {
                MessageLite messageLite = renderInterface.patch_getPivotBarItemRenderer();
                if (messageLite != null) {
                    return PivotBarItemRenderer.parseFrom(messageLite.toByteArray());
                }
            }
        } catch (Exception ex) {
            Logger.printException(() -> "Failed to parse PivotBarItemRenderer", ex);
        }
        return null;
    }

    @Nullable
    private static String getPivotIdentifier(Object pivotBarItem) {
        PivotBarItemRenderer renderer = getPivotBarItemRenderer(pivotBarItem);
        return renderer == null ? null : renderer.getPivotIdentifier();
    }

    /**
     * Injection point.
     *
     * @param list Navigation bar items.
     * @return If the Subscriptions button is missing.
     */
    @Export
    public static boolean needsSubscriptionsPivotBarItem(List<Object> list) {
        if (!DISABLE_TOOLBAR_NAVIGATION_TABS || list == null || list.isEmpty()) return false;

        PivotBarItemRenderer homeRenderer = null;
        for (Object item : list) {
            String pivotIdentifier = getPivotIdentifier(item);
            if (SUBSCRIPTIONS_BROWSE_ID.equals(pivotIdentifier)) {
                return false;
            }
            if (homeRenderer == null && HOME_BROWSE_ID.equals(pivotIdentifier)) {
                homeRenderer = getPivotBarItemRenderer(item);
            }
        }
        if (homeRenderer == null) return false;

        subscriptionsIconType = homeRenderer.getIcon().getYtIconType() == YTIconType.TAB_HOME_CAIRO
                ? YTIconType.TAB_SUBSCRIPTIONS_CAIRO
                : YTIconType.PIVOT_SUBSCRIPTIONS;
        return true;
    }

    /**
     * Injection point.
     * Called after {@link #needsSubscriptionsPivotBarItem(List)}.
     *
     * @return Icon type value of the Subscriptions navigation button.
     */
    @Export
    public static int getSubscriptionsIconType() {
        return subscriptionsIconType.getNumber();
    }

    /**
     * Injection point.
     */
    @Export
    public static String getSubscriptionsLabel() {
        return ResourceUtils.getString("subscriptions");
    }

    /**
     * Injection point.
     *
     * @param subscriptionsItem Subscriptions navigation bar item, or null.
     */
    @Export
    public static List<Object> addSubscriptionsPivotBarItem(List<Object> list, @Nullable Object subscriptionsItem) {
        if (subscriptionsItem == null) return list;

        // Classic layout: Subscriptions is after Shorts, or before You if Shorts is missing.
        int index = list.size();
        for (int i = 0, size = list.size(); i < size; i++) {
            String pivotIdentifier = getPivotIdentifier(list.get(i));
            if (SHORTS_BROWSE_ID.equals(pivotIdentifier)) {
                index = i + 1;
                break;
            }
            if (LIBRARY_BROWSE_ID.equals(pivotIdentifier)) {
                index = i;
            }
        }

        List<Object> newList = new ArrayList<>(list);
        newList.add(index, subscriptionsItem);
        return newList;
    }

    /**
     * Injection point.
     * Navigation bar used before the guide response is loaded.
     */
    @Export
    public static boolean hideOfflineSubscriptionsButton(boolean original) {
        return !DISABLE_TOOLBAR_NAVIGATION_TABS && original;
    }
}
