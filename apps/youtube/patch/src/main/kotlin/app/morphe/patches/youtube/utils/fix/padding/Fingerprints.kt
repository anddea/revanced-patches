/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.utils.fix.padding

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.descriptor
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points

/**
 * Changes how the height of the navigation bar and the miniplayer is given to the pages,
 * which leaves wrong padding in some pages, such as the incognito search.
 * 21.29 and older read it with a single accessor method.
 */
internal val IncognitoSearchPaddingFeatureFlagFingerprint = methods("IncognitoSearchPaddingFeatureFlagFingerprint") {
    literals(45724388L)
}

internal val IncognitoSearchPaddingFeatureFlagFingerprintMatch0 = IncognitoSearchPaddingFeatureFlagFingerprint.points {
    literal(45724388L)
}

/**
 * Read together with [IncognitoSearchPaddingFeatureFlagFingerprint] wherever the app reads that flag,
 * and does the same: the navigation bar is hidden while the keyboard is open, and the pages leave out
 * the height of the navigation bar meanwhile, which leaves wrong padding in some pages, such as the search.
 */
internal val KeyboardHidesNavigationBarFeatureFlagFingerprint = methods("KeyboardHidesNavigationBarFeatureFlagFingerprint") {
    literals(45794752L)
}

internal val KeyboardHidesNavigationBarFeatureFlagFingerprintMatch0 = KeyboardHidesNavigationBarFeatureFlagFingerprint.points {
    literal(45794752L)
}

/**
 * Sets the bottom margin of the layout that holds the page and the navigation bar.
 * With the keyboard open and a text field focused, the margin is the keyboard height,
 * otherwise the bottom of the window insets.
 */
internal val PageBottomMarginFingerprint = method("PageBottomMarginFingerprint") {
    returns("V")
    // YouTube 21.51 adds a trailing boolean parameter for flag 45886095.
    custom {
        parameterTypes == listOf("Landroid/graphics/Rect;") ||
            parameterTypes == listOf("Landroid/graphics/Rect;", "Z")
    }
    calls { owner("Landroid/view/View;"); name("findFocus"); params(); returns("Landroid/view/View;") }
    calls { owner("Landroid/view/View;"); name("onCheckIsTextEditor"); params(); returns("Z") }
    accesses { owner("Landroid/graphics/Rect;"); name("bottom") }
    opcode(Opcode.IGET)
}

internal val PageBottomMarginFingerprintMatch2 = PageBottomMarginFingerprint.point {
    where { methodRef?.descriptor == "Landroid/view/View;->findFocus()Landroid/view/View;" }
    then(within = 5) { where { methodRef?.descriptor == "Landroid/view/View;->onCheckIsTextEditor()Z" } }
    then(within = ANYWHERE) {
        opcode(Opcode.IGET)
        field { owner("Landroid/graphics/Rect;"); name("bottom") }
    }
}

/**
 * Sets the padding of a feed list. When the feed is laid out behind the navigation bar,
 * the bottom padding holds the navigation bar height and the bottom window inset.
 */
internal val FeedListPaddingFingerprint = method("FeedListPaddingFingerprint") {
    returns("V")
    params()
    calls { owner("Landroid/support/v7/widget/RecyclerView;"); name("setClipToPadding") }
    calls { owner("Landroid/support/v7/widget/RecyclerView;"); name("setPadding") }
    custom {
        (0 until instructions.size - 1).any { index ->
            instructions[index].methodRef?.let {
                it.definingClass == "Landroid/support/v7/widget/RecyclerView;" && it.name == "setClipToPadding"
            } == true && instructions[index + 1].methodRef?.let {
                it.definingClass == "Landroid/support/v7/widget/RecyclerView;" && it.name == "setPadding"
            } == true
        }
    }
}

/**
 * Sets the bottom padding of the list of a browse page laid out behind the navigation bar,
 * to the navigation bar height plus the bottom window inset, once the window insets are known.
 */
internal val BrowseListBottomPaddingFingerprint = methods("BrowseListBottomPaddingFingerprint") {
    returns("V")
    params("Ljava/lang/Object;")
    calls { owner("Landroid/support/v7/widget/RecyclerView;"); name("getPaddingRight") }
    calls { owner("Landroid/support/v7/widget/RecyclerView;"); name("setPadding") }
    accesses { owner("Landroid/graphics/Rect;"); name("bottom") }
    opcode(Opcode.IGET)
}

internal val BrowseListBottomPaddingFingerprintMatch2 = BrowseListBottomPaddingFingerprint.single().point {
    where { methodRef?.let { it.definingClass == "Landroid/support/v7/widget/RecyclerView;" && it.name == "getPaddingRight" } == true }
    then(within = 6) {
        opcode(Opcode.IGET)
        field { owner("Landroid/graphics/Rect;"); name("bottom") }
    }
    then(within = 6) {
        where { methodRef?.let { it.definingClass == "Landroid/support/v7/widget/RecyclerView;" && it.name == "setPadding" } == true }
    }
}

/**
 * YouTube 21.51+ extracts the browse list bottom padding update into a static helper
 * `(RecyclerView, int)V` called by both the inset consumer and the fragment layout setup.
 */
internal val BrowseListBottomPaddingHelperFingerprint = method("BrowseListBottomPaddingHelperFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    returns("V")
    params("Landroid/support/v7/widget/RecyclerView;", "I")
    calls { owner("Landroid/support/v7/widget/RecyclerView;"); name("getPaddingLeft"); params(); returns("I") }
    calls { owner("Landroid/support/v7/widget/RecyclerView;"); name("getPaddingTop"); params(); returns("I") }
    calls { owner("Landroid/support/v7/widget/RecyclerView;"); name("getPaddingRight"); params(); returns("I") }
    calls { owner("Landroid/support/v7/widget/RecyclerView;"); name("setPadding"); params("I", "I", "I", "I"); returns("V") }
}

// Match setPadding directly so FixPagePaddingPatch's before-hook cannot invalidate the point
// when NavigationBarComponentsPatch resolves this same target afterward.
internal val BrowseListBottomPaddingHelperFingerprintMatch3 = BrowseListBottomPaddingHelperFingerprint.point {
    where { methodRef?.let { it.definingClass == "Landroid/support/v7/widget/RecyclerView;" && it.name == "setPadding" } == true }
}
