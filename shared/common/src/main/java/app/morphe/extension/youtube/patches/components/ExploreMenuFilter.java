/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.youtube.patches.components;

import app.morphe.extension.youtube.settings.GeneralToolbarSettings;
import app.morphe.extension.youtube.innertube.BrowseResponseOuterClass.BrowseTab;
import app.morphe.extension.youtube.innertube.BrowseResponseOuterClass.TabRenderer;
import app.morphe.extension.shared.utils.Logger;
import app.reseam.runtime.Export;
import app.reseam.runtime.ToggleValue;
import com.google.protobuf.MessageLite;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import app.morphe.extension.youtube.settings.ExploreMenuComponentsSettings;
import app.morphe.extension.shared.patches.components.ByteArrayFilterGroup;
import app.morphe.extension.shared.patches.components.ByteArrayFilterGroupList;
import app.morphe.extension.shared.patches.components.Filter;
import app.morphe.extension.shared.patches.components.StringFilterGroup;
import app.morphe.extension.youtube.patches.ClassicSubscriptionsLayoutPatch;
import app.morphe.extension.youtube.shared.RootView;

@SuppressWarnings("unused")
public final class ExploreMenuFilter extends Filter {

    @Override
    public boolean useScopedFlatBufferInLegacyBridge(String path) {
        return path.startsWith("more_drawer.e")
                || path.startsWith("list_item.e");
    }

    @Override
    public boolean useDirectBufferInLegacyBridge() {
        return true;
    }

    @Override
    public boolean useModernFilterDataInLegacyBridge() {
        return true;
    }

    // Ported from Morphe 92e6ea679: the Home tabs are Explore destinations too.
    private static final Map<String, ToggleValue> EXPLORE_TABS = Map.of(
            "ATTRIBUTE_FILTER_TYPE_MUSIC_BROAD", ExploreMenuComponentsSettings.hideMusicMenu,
            "ATTRIBUTE_FILTER_TYPE_BROWSE_FEED_LIVE", ExploreMenuComponentsSettings.hideLiveMenu,
            "ATTRIBUTE_FILTER_TYPE_BROWSE_FEED_PODCASTS", ExploreMenuComponentsSettings.hidePodcastsMenu,
            "ATTRIBUTE_FILTER_TYPE_BROWSE_FEED_POSTS", ExploreMenuComponentsSettings.hidePostsMenu,
            "ATTRIBUTE_FILTER_TYPE_BROWSE_FEED_MORE", ExploreMenuComponentsSettings.hideExploreButton);

    @Export
    public static List<Object> filterBrowseTabs(List<Object> tabs) {
        if (tabs == null || tabs.size() <= 1) return tabs;
        boolean hideExplore = ExploreMenuComponentsSettings.hideExploreButton.getValue();
        if (!hideExplore && EXPLORE_TABS.values().stream().noneMatch(ToggleValue::getValue)) return tabs;
        try {
            List<Object> filtered = new ArrayList<>(tabs.size());
            for (Object tab : tabs) {
                TabRenderer renderer = BrowseTab.parseFrom(((MessageLite) tab).toByteArray()).getTabRenderer();
                ToggleValue setting = EXPLORE_TABS.get(renderer.getTabIdentifier());
                if (setting != null && !renderer.getSelected() && (hideExplore || setting.getValue())) continue;
                filtered.add(tab);
            }
            return filtered;
        } catch (Exception ex) {
            Logger.printException(() -> "filterBrowseTabs failure", ex);
            return tabs;
        }
    }

    private record RowMatch(ByteArrayFilterGroup identity, ByteArrayFilterGroup setting) { }
    private final List<RowMatch> drawerRows = new ArrayList<>();

    private boolean isSelectedRow(byte[] buffer) {
        RowMatch found = null;
        for (RowMatch row : drawerRows) {
            if (!row.identity.check(buffer).isFiltered()) continue;
            // A parent/shared buffer identifies multiple menu entries. It cannot identify this row.
            if (found != null) return false;
            found = row;
        }
        return found != null && found.setting.isEnabled();
    }

    private final StringFilterGroup divider;
    private final StringFilterGroup exploreMenu;
    private final StringFilterGroup moreTabItem;
    private final ByteArrayFilterGroupList exploreMenuGroupList = new ByteArrayFilterGroupList();
    private final StringFilterGroup incognitoExploreButton;
    private final ByteArrayFilterGroup incognitoExploreButtonBuffer;
    private final StringFilterGroup searchBarMicrophoneButton;
    private final ByteArrayFilterGroup searchBarMicrophoneButtonBuffer;

    public ExploreMenuFilter() {
        divider = new StringFilterGroup(
                null,
                "|divider.e"
        );

        exploreMenu = new StringFilterGroup(
                null,
                "|ContainerType|CollectionType|CellType|"
        );

        exploreMenuGroupList.addAll(
                new ByteArrayFilterGroup(
                        ExploreMenuComponentsSettings.hideCoursesMenu,
                        "yt_outline_creator_academy",
                        "yt_outline_experimental_graduation_cap"
                ),
                new ByteArrayFilterGroup(
                        ExploreMenuComponentsSettings.hideFashionMenu,
                        "yt_outline_fashion",
                        "yt_outline_experimental_fashion"
                ),
                new ByteArrayFilterGroup(
                        ExploreMenuComponentsSettings.hideGamingMenu,
                        "yt_outline_gaming",
                        "yt_outline_experimental_gaming"
                ),
                new ByteArrayFilterGroup(
                        ExploreMenuComponentsSettings.hideHypeMenu,
                        "yt_outline_star_shooting",
                        "yt_outline_experimental_hype",
                        // "Charts" of the "More" tab of Home, which has no icon name.
                        "FEhype_leaderboard"
                ),
                new ByteArrayFilterGroup(
                        ExploreMenuComponentsSettings.hideLearningMenu,
                        "yt_outline_lightbulb",
                        "yt_outline_experimental_lightbulb"
                ),
                new ByteArrayFilterGroup(
                        ExploreMenuComponentsSettings.hideLiveMenu,
                        "yt_outline_radar_live",
                        "yt_outline_experimental_live"
                ),
                new ByteArrayFilterGroup(
                        ExploreMenuComponentsSettings.hideMembershipsMenu,
                        "yt_fill_memberships",
                        "yt_fill_experimental_star_circle"
                ),
                new ByteArrayFilterGroup(
                        ExploreMenuComponentsSettings.hideMoviesMenu,
                        "yt_outline_clapperboard",
                        "yt_outline_experimental_clapperboard"
                ),
                new ByteArrayFilterGroup(
                        ExploreMenuComponentsSettings.hideMusicMenu,
                        "yt_outline_audio",
                        "yt_outline_experimental_audio"
                ),
                new ByteArrayFilterGroup(
                        ExploreMenuComponentsSettings.hideNewsMenu,
                        "yt_outline_news",
                        "yt_outline_experimental_news"
                ),
                new ByteArrayFilterGroup(
                        ExploreMenuComponentsSettings.hidePlayablesMenu,
                        "yt_outline_tic_tac_toe",
                        "yt_outline_experimental_playables"
                ),
                new ByteArrayFilterGroup(
                        ExploreMenuComponentsSettings.hidePodcastsMenu,
                        "yt_outline_podcast",
                        "yt_outline_experimental_podcast"
                ),
                new ByteArrayFilterGroup(
                        ExploreMenuComponentsSettings.hideShoppingMenu,
                        "yt_outline_bag",
                        "yt_outline_experimental_bag"
                ),
                new ByteArrayFilterGroup(
                        ExploreMenuComponentsSettings.hideSportsMenu,
                        "yt_outline_trophy",
                        "yt_outline_experimental_trophy"
                ),
                new ByteArrayFilterGroup(
                        ExploreMenuComponentsSettings.hideYoutubeCreateMenu,
                        "product_logo_youtube_create"
                ),
                new ByteArrayFilterGroup(
                        ExploreMenuComponentsSettings.hideYoutubeKidsMenu,
                        "product_logo_youtube_kids"
                ),
                new ByteArrayFilterGroup(
                        ExploreMenuComponentsSettings.hideYoutubeMusicMenu,
                        "product_logo_youtube_music"
                ),
                new ByteArrayFilterGroup(
                        ExploreMenuComponentsSettings.hideYoutubePremiumMenu,
                        // Not the logos of the other apps, such as product_logo_youtube_studio_color_24.
                        "product_logo_youtube_2024",
                        "product_logo_youtube_color"
                ),
                new ByteArrayFilterGroup(
                        ExploreMenuComponentsSettings.hideYoutubeStudioMenu,
                        "product_logo_youtube_studio"
                ),
                new ByteArrayFilterGroup(
                        ExploreMenuComponentsSettings.hideYoutubeWorksMenu,
                        "yt_outline_info_circle",
                        "yt_outline_experimental_info_circle"
                )
        );

        for (ByteArrayFilterGroup group : exploreMenuGroupList) {
            drawerRows.add(new RowMatch(new ByteArrayFilterGroup(null, group.filters), group));
        }

        // The A/B layout with tabs at the top of Home has the items of the explore menu in its "More" tab.
        // Each item is an element of its own, with the icon and the destination of the item.
        moreTabItem = new StringFilterGroup(
                null,
                "list_item.e"
        );

        incognitoExploreButton = new StringFilterGroup(
                ExploreMenuComponentsSettings.hideExploreButton,
                "|CellType|ContainerType|ContainerType|ContainerType|"
        );

        // Match the drawer action in incognito mode, where compass icon names can differ.
        incognitoExploreButtonBuffer = new ByteArrayFilterGroup(
                null,
                "more_drawer"
        );

        // Search bar at the top of the Home feed in incognito mode and for some accounts.
        searchBarMicrophoneButton = new StringFilterGroup(
                GeneralToolbarSettings.hideVoiceSearchButton,
                "|CellType|ContainerType|ContainerType|ContainerType|"
        );

        // The voice search button runs a search endpoint (field 48687709) with field 11 set.
        // The search box runs the same endpoint without it. The label is localized and the icon
        // is not always a name in the buffer, so the button is found by its command.
        searchBarMicrophoneButtonBuffer = new ByteArrayFilterGroup(
                null,
                new byte[]{(byte) 0xEA, (byte) 0xA5, (byte) 0xDD, (byte) 0xB9, 0x01, 0x02, 0x58, 0x01}
        );

        final var moreDrawerButton = new StringFilterGroup(
                ExploreMenuComponentsSettings.hideExploreButton,
                "more_drawer_button.e"
        );

        final var legalDisclosureAndPrivacyToS = new StringFilterGroup(
                ExploreMenuComponentsSettings.hidePrivacyTosFooter,
                "legal_disclosure.e",
                "privacy_tos.e"
        );

        addPathCallbacks(
                divider,
                exploreMenu,
                moreTabItem,
                legalDisclosureAndPrivacyToS,
                incognitoExploreButton,
                searchBarMicrophoneButton,
                moreDrawerButton
        );
    }

    @Override
    public boolean isFiltered(String path, String identifier, String allValue, byte[] buffer,
                              StringFilterGroup matchedGroup, FilterContentType contentType, int contentIndex) {

        if (matchedGroup == divider) {
            return path.contains("more_drawer.e");
        }

        if (matchedGroup == exploreMenu) {
            return path.startsWith("more_drawer.e")
                    && isSelectedRow(buffer);
        }

        if (matchedGroup == moreTabItem) {
            return path.startsWith("list_item.e")
                    && ClassicSubscriptionsLayoutPatch.HOME_BROWSE_ID.equals(RootView.getBrowseId())
                    && isSelectedRow(buffer);
        }

        if (matchedGroup == incognitoExploreButton) {
            return path.startsWith("search_bar_entry_point.e") && incognitoExploreButtonBuffer.check(buffer).isFiltered();
        }

        if (matchedGroup == searchBarMicrophoneButton) {
            return path.startsWith("search_bar_entry_point.e") && searchBarMicrophoneButtonBuffer.check(buffer).isFiltered();
        }

        return true;
    }
}
