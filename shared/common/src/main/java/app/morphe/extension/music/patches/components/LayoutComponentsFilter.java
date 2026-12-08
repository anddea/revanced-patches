/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.music.patches.components;

import app.morphe.extension.music.settings.GeneralSettings;
import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

import app.reseam.runtime.Export;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.ResourceType;
import app.morphe.extension.shared.utils.ResourceUtils;
import app.morphe.extension.shared.patches.components.Filter;
import app.morphe.extension.shared.patches.components.StringFilterGroup;

@SuppressWarnings("unused")
public final class LayoutComponentsFilter extends Filter {

    /**
     * Resource id of the search box, resolved on first use.
     */
    private static int searchEditTextId;

    public LayoutComponentsFilter() {

        final StringFilterGroup buttonShelf = new StringFilterGroup(
                GeneralSettings.hideButtonShelf,
                "entry_point_button_shelf."
        );

        final StringFilterGroup carouselShelf = new StringFilterGroup(
                GeneralSettings.hideCarouselShelf,
                "music_grid_item_carousel."
        );

        final StringFilterGroup playlistCardShelf = new StringFilterGroup(
                GeneralSettings.hidePlaylistCardShelf,
                "music_container_card_shelf."
        );

        final StringFilterGroup sampleShelf = new StringFilterGroup(
                GeneralSettings.hideSampleShelf,
                "immersive_card_shelf."
        );

        final StringFilterGroup yourDownloadsShelf = new StringFilterGroup(
                GeneralSettings.hideYourDownloadsShelf,
                "music_downloads_shelf.e"
        );

        addPathCallbacks(yourDownloadsShelf);

        addIdentifierCallbacks(
                buttonShelf,
                carouselShelf,
                playlistCardShelf,
                sampleShelf
        );
    }
    /**
     * Injection point.
     * Called before the search suggestions response is shown.
     *
     * @param suggestionsList The search suggestions list.
     * @return If shelves that only hold suggested searches ('You may also like') should be removed.
     */
    public static boolean hideYouMayAlsoLikeSection(@Nullable View suggestionsList) {
        if (!GeneralSettings.hideYouMayAlsoLikeSection.getValue()) {
            return false;
        }

        try {
            // The section is only shown before a query is typed.
            // Suggestions for a typed query are never changed.
            if (suggestionsList != null) {
                if (searchEditTextId == 0) {
                    searchEditTextId = ResourceUtils.getIdentifier(ResourceType.ID, "search_edit_text");
                }

                View searchEditText = suggestionsList.getRootView().findViewById(searchEditTextId);
                if (searchEditText instanceof TextView textView) {
                    CharSequence query = textView.getText();
                    return TextUtils.isEmpty(textView.getText());
                }
            }
        } catch (Exception ex) {
            Logger.printException(() -> "hideYouMayAlsoLikeSection failure", ex);
        }

        return true;
    }

    /**
     * Injection point.
     * Removes the 'You may also like' shelves from the search suggestions section list, if enabled.
     */
    @Export
    public static void removeYouMayAlsoLikeSection(@Nullable View suggestionsList, Object sectionList) {
        if (hideYouMayAlsoLikeSection(suggestionsList)) {
            SearchSuggestionShelves.removeSuggestedSearchShelves(sectionList);
        }
    }

    /**
     * @return The sections without the shelves that only hold suggested searches,
     *         or the same list when there are none.
     */
    @Export
    public static List<?> removeSuggestedSearchShelves(List<?> sections) {
        List<Object> kept = new ArrayList<>(sections.size());
        for (Object section : sections) {
            if (!onlySuggestedSearches(SearchSuggestionShelves.shelfItems(section))) {
                kept.add(section);
            }
        }
        if (kept.size() == sections.size()) {
            return sections;
        }

        List<Object> copy = SearchSuggestionShelves.mutableCopy(sections, sections.size());
        copy.clear();
        copy.addAll(kept);
        return copy;
    }

    private static boolean onlySuggestedSearches(@Nullable List<?> shelfItems) {
        if (shelfItems == null || shelfItems.isEmpty()) {
            return false;
        }
        for (Object item : shelfItems) {
            if (!SearchSuggestionShelves.isSuggestedSearch(item)) {
                return false;
            }
        }
        return true;
    }
}
