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

import app.morphe.patches.shared.addInMorpheOrder
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.morpheOrderPatch
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.reseam.patch.ExtMethod
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.field
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point

private val browseEndpointField = BrowseFragmentOnCreateViewFingerprintMatch1.field("browseEndpointField")

// Browse data is an extension of the endpoint, and reading it starts with that field.
private val browseDataExtensionField = BrowseFragmentOnCreateViewFingerprintMatch1
    .next { opcode(Opcode.SGET_OBJECT) }
    .field("browseDataExtensionField")

// Matches two 100% identical methods in the same class, either method works here.
private val browseIdMethod = method("browseIdMethod") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    returns("Ljava/lang/String;")
    params(browseEndpointField.type)
    accesses {
        owner(browseDataExtensionField.owner)
        name(browseDataExtensionField.name)
        type(browseDataExtensionField.type)
    }
    first()
}

// The fragment is handed the endpoint of every page it shows, including a page that
// is returned to and served from cache, which makes no browse request to read.
private val browseEndpointSetter = method("browseEndpointSetter") {
    inClass(classTarget("browseFragmentClass") { BrowseFragmentOnCreateViewFingerprint.method.classDef })
    returns("V")
    params(browseEndpointField.type)
    accesses {
        owner(browseEndpointField.owner)
        name(browseEndpointField.name)
        type(browseEndpointField.type)
    }
}

private val browseEndpointStore = browseEndpointSetter.point {
    opcode(Opcode.IPUT_OBJECT)
    field {
        owner(browseEndpointField.owner)
        name(browseEndpointField.name)
        type(browseEndpointField.type)
    }
}

/**
 * Calls the extension method with the browse id of every browse page that is shown, including
 * a page that is returned to and served from cache. Channel pages use the channel id as browse id.
 *
 * @param hook Static extension method with a single String parameter, which can be null.
 */
fun addBrowseIdHook(hook: ExtMethod) =
    browseEndpointStore.after { call(hook, call(browseIdMethod, param(0))) }

/**
 * Calls the extension method when the search feed is shown. It is not a browse page,
 * so returning to it from a browse page does not call the hooks of [addBrowseIdHook].
 *
 * @param hook Static extension method with no parameters.
 */
fun addSearchResultsHook(hook: ExtMethod) =
    addInMorpheOrder(SearchResultsFragmentOnCreateViewFingerprint, hook) {
        SearchResultsFragmentOnCreateViewFingerprint.before { call(hook) }
    }

internal val browseIdHookPatch = patch {
    dependsOn(sharedExtensionPatch, morpheOrderPatch)

    execute {
        listOf(browseIdMethod, browseEndpointSetter, SearchResultsFragmentOnCreateViewFingerprint).forEach { it.method }
        browseEndpointStore.index
    }
}
