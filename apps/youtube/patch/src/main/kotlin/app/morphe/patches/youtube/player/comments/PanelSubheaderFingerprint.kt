/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.player.comments

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method

internal val PanelSubheaderFingerprint = method("PanelSubheaderFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    returns("V")
    literals(
        getResourceId(ResourceType.ID, "panel_header"),
        getResourceId(ResourceType.ID, "close_button"),
        getResourceId(ResourceType.ID, "panel_subheader"),
    )
    opcode(Opcode.INVOKE_VIRTUAL)
    calls { name("removeAllViews") }
}
