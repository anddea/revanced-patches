/*
 * Copyright (C) 2024-2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Licensed under the GNU General Public License v3.0.
 *
 * ------------------------------------------------------------------------
 * GPLv3 Section 7 – Additional Terms & Attribution Requirements
 * ------------------------------------------------------------------------
 *
 * This file contains substantial original work by the author(s) listed above.
 *
 * In accordance with Section 7 of the GNU General Public License v3.0,
 * the following additional terms apply to this file:
 *
 * 1. Source Credit Preservation (Section 7(b)): This specific copyright notice
 *    and the list of original authors above must be preserved in any copy
 *    or derivative work. You may add your own copyright notice below it,
 *    but you may not remove the original one.
 *
 * 2. Origin & Modification Marking (Section 7(c)): Modified versions must be
 *    clearly marked as such (e.g., by adding a "Modified by" line or a new
 *    copyright notice) and must not be misrepresented as the original work.
 *
 * 3. Version Control Attribution (Section 7(b)): Any ports or substantial
 *    modifications must retain historical authorship credit in version control
 *    systems (e.g., Git), listing original author(s) appropriately and
 *    modifiers as committers or co-authors.
 *
 * 4. User Interface Attribution (Section 7(b)): Any works containing or
 *    derived from this material must maintain a visible credit or
 *    acknowledgment to the original author(s) within the application's
 *    user interface (e.g., in an "About" or "Credits" section).
 */

package app.morphe.patches.youtube.general.startpage

import app.reseam.patch.dex.literal
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point

internal val IntentActionFingerprint = method("IntentActionFingerprint") {
    params("Landroid/content/Intent;")
    strings("has_handled_intent")
}

internal val IntentResolverFingerprint = method("IntentResolverFingerprint") {
    returns("Lcom/google/common/util/concurrent/ListenableFuture;")
    params("Landroid/content/Intent;", "Z")
    strings("com.google.android.apps.wellbeing.VIEW_APP_USAGE")
}

private val paneDescriptorClass = klass("paneDescriptorClass") { strings("PaneDescriptor for ") }

internal val BrowseIdFingerprint = method("BrowseIdFingerprint") {
    returns(paneDescriptorClass.descriptor)

    //parameters() // 20.30 and earlier is no parameters = listOf(.  20.31+ parameter is L.),
    strings("FEwhat_to_watch")
    // YouTube 21.51 removed literal 512 from the helper taking 1 parameter.
    custom { instructions.any { it.literal == 512L } || parameterTypes.size == 1 }
}

internal val BrowseIdFingerprintMatch0 = BrowseIdFingerprint.point { string("FEwhat_to_watch") }
