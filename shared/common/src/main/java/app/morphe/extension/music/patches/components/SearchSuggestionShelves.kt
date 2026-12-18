@file:JvmName("SearchSuggestionShelves")

package app.morphe.extension.music.patches.components

import app.reseam.runtime.Export

/** The items of the shelf a search suggestions section holds, or null when it holds no shelf. */
@Export
external fun shelfItems(section: Any?): List<*>?

/** Whether a shelf item is a suggested search and not a search history entry. */
@Export
external fun isSuggestedSearch(item: Any?): Boolean

/** A mutable copy of a proto list, with room for [capacity] elements. */
@Export
external fun mutableCopy(list: List<*>?, capacity: Int): MutableList<Any?>

/** Replaces each contents list of a section list with [LayoutComponentsFilter.removeSuggestedSearchShelves] of it. */
@Export
external fun removeSuggestedSearchShelves(sectionList: Any?)
