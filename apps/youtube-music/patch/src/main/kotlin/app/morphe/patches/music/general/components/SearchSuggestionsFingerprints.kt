/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.music.general.components

import app.morphe.patches.shared.paramsLike
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.method
import app.reseam.patch.point

private const val LOADING_FRAME_LAYOUT =
    "Lcom/google/android/apps/youtube/music/ui/components/loading/LoadingFrameLayout;"

/**
 * Renders the search suggestions response of the search page. Before a query is typed, the
 * response holds the search history shelves, the entry point buttons and the 'You may also like'
 * shelf. Matches the section list being passed to the list controller, right before the loading
 * spinner is updated.
 */
internal val SearchSuggestionsRenderFingerprint = method("SearchSuggestionsRenderFingerprint") {
    returns("V")
    paramsLike("L")
    strings(
        "renderSuggestions",
        "Search Suggestions Response has Section List but also more than one renderer."
    )
    opcodeSequence(Opcode.NEW_INSTANCE, Opcode.INVOKE_DIRECT, Opcode.INVOKE_VIRTUAL, Opcode.IGET_OBJECT)
    calls { name("<init>"); paramCount(1) }
    calls { returns("V"); paramCount(1) }
    accesses { type(LOADING_FRAME_LAYOUT) }
}

internal val SearchSuggestionsRenderFingerprintMatch3 = SearchSuggestionsRenderFingerprint.point {
    opcode(Opcode.NEW_INSTANCE)
    then {
        invoke(Opcode.INVOKE_DIRECT) { name("<init>"); paramCount(1) }
        where { methodRef?.parameterTypes?.singleOrNull()?.startsWith("L") == true }
    }
    then {
        invoke(Opcode.INVOKE_VIRTUAL) { returns("V"); paramCount(1) }
        where { methodRef?.parameterTypes?.singleOrNull()?.startsWith("L") == true }
    }
    then {
        opcode(Opcode.IGET_OBJECT)
        field { type(LOADING_FRAME_LAYOUT) }
    }
}

internal val SearchSuggestionsRenderFingerprintMatch1 = SearchSuggestionsRenderFingerprintMatch3
    .previous { invoke(Opcode.INVOKE_VIRTUAL) { returns("V"); paramCount(1) } }
    .previous { invoke(Opcode.INVOKE_DIRECT) { name("<init>"); paramCount(1) } }

internal val SearchSuggestionsRenderFingerprintMatch0 = SearchSuggestionsRenderFingerprintMatch1
    .previous { opcode(Opcode.NEW_INSTANCE) }

/**
 * A bit of the music shelf item bit field set when the item is a search history entry.
 */
private const val MUSIC_SHELF_ITEM_SEARCH_HISTORY_BIT = 0x8000000L

/**
 * A bit of the music shelf item bit field set when the item is a suggested search.
 */
private const val MUSIC_SHELF_ITEM_SUGGESTED_SEARCH_BIT = 0x4000000L

/**
 * Returns the renderers of a music shelf. Each shelf item holds one renderer,
 * selected by a bit of the item bit field.
 */
internal val MusicShelfItemsFingerprint = method("MusicShelfItemsFingerprint") {
    returns("Ljava/util/List;")
    paramsLike("L")
    opcode(Opcode.IGET_OBJECT)
    literals(MUSIC_SHELF_ITEM_SEARCH_HISTORY_BIT, MUSIC_SHELF_ITEM_SUGGESTED_SEARCH_BIT)
}

internal val MusicShelfItemsFingerprintMatch0 = MusicShelfItemsFingerprint.point { opcode(Opcode.IGET_OBJECT) }

internal val MusicShelfItemsFingerprintMatch2 = MusicShelfItemsFingerprintMatch0.next {
    literal(MUSIC_SHELF_ITEM_SEARCH_HISTORY_BIT)
    then(within = 7) { opcode(Opcode.IGET_OBJECT) }
}

internal val MusicShelfItemsFingerprintMatch4 = MusicShelfItemsFingerprintMatch2.next {
    literal(MUSIC_SHELF_ITEM_SUGGESTED_SEARCH_BIT)
    then(within = 7) { opcode(Opcode.IGET_OBJECT) }
}
