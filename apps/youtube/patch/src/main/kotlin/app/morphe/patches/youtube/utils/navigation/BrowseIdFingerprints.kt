/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.utils.navigation

import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.method
import app.reseam.patch.point

/**
 * Every browse page is shown by this one fragment, and the endpoint it is handed names the page.
 * The browse request cannot be used instead, because a page served from cache makes no request.
 */
internal val BrowseFragmentOnCreateViewFingerprint = method("BrowseFragmentOnCreateViewFingerprint") {
    returns("Landroid/view/View;")
    params(
        "Landroid/view/LayoutInflater;",
        "Landroid/view/ViewGroup;",
        "Landroid/os/Bundle;"
    )
    strings("Browse Fragment was given a navigation endpoint without browse data.")
    custom {
        val stringIndex = indexOfFirstString("Browse Fragment was given a navigation endpoint without browse data.")!!
        (0 until stringIndex).any {
            instructions[it].opcode == Opcode.IGET_OBJECT && instructions[it].fieldRef?.definingClass == owner
        }
    }
}

// The endpoint of the page is read before it is checked for browse data.
internal val BrowseFragmentOnCreateViewFingerprintMatch1 = BrowseFragmentOnCreateViewFingerprint.point {
    string("Browse Fragment was given a navigation endpoint without browse data.")
}.previous {
    opcode(Opcode.IGET_OBJECT)
    field { owner(BrowseFragmentOnCreateViewFingerprint.owner) }
}

/**
 * The search feed is its own fragment, so it does not go through the browse fragment when
 * the user returns to it from a channel.
 */
internal val SearchResultsFragmentOnCreateViewFingerprint = method("SearchResultsFragmentOnCreateViewFingerprint") {
    returns("Landroid/view/View;")
    params(
        "Landroid/view/LayoutInflater;",
        "Landroid/view/ViewGroup;",
        "Landroid/os/Bundle;"
    )
    strings("search_cache_key")
}
