/*
 * Portions of this file are ported from Morphe:
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2524
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.music.layout.theme

import app.morphe.patches.music.utils.resourceid.elementsContainer
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.point

internal val ElementsContainerFingerprint = method("ElementsContainerFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    opcode(Opcode.INVOKE_DIRECT_RANGE)
    literals(elementsContainer)
}

/**
 * The top bar creates the view stub of the new content count, which is the number next to the
 * notification icon.
 */
internal val TopBarNewContentCountFingerprint = method("TopBarNewContentCountFingerprint") {
    literals(getResourceId(ResourceType.ID, "new_content_count"))
    // The app calls this on a view group and not on a view, so only the name is matched.
    calls { name("findViewById") }
    opcode(Opcode.CHECK_CAST)
    calls { owner("Landroid/view/ViewStub;"); name("inflate"); params(); returns("Landroid/view/View;") }
}

internal val TopBarNewContentCountFingerprintMatch2 = TopBarNewContentCountFingerprint.point {
    literal(getResourceId(ResourceType.ID, "new_content_count"))
    then { invoke { name("findViewById") } }
    then(within = 4) { opcode(Opcode.CHECK_CAST) }
}

/**
 * The dot the same button shows when there is no count, which the layout declares as a view of
 * its own and not as a stub. It is created right before the stub of the count.
 */
internal val TopBarNewContentDotFingerprint = method("TopBarNewContentDotFingerprint") {
    literals(
        getResourceId(ResourceType.ID, "new_content_dot"),
        getResourceId(ResourceType.ID, "new_content_count"),
    )
    calls { name("findViewById") }
    opcode(Opcode.MOVE_RESULT_OBJECT)
}

internal val TopBarNewContentDotFingerprintMatch2 = TopBarNewContentDotFingerprint.point {
    literal(getResourceId(ResourceType.ID, "new_content_dot"))
    then { invoke { name("findViewById") } }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
}
