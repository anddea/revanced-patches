/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.general.navigation

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.methods

internal val ShortsBottomBarContainerFingerprint = method("ShortsBottomBarContainerFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("Landroid/view/View;", "Landroid/os/Bundle;")
    strings("r_pfvc")
    literals(getResourceId(ResourceType.ID, "bottom_bar_container"))
}

// YouTube 21.51 extracts setting the Shorts player bottom padding into a private static `(View, I)V` helper.
internal val ShortsBottomBarPaddingHelper2151Fingerprint = method("ShortsBottomBarPaddingHelper2151Fingerprint") {
    inClass(classTarget("ShortsBottomBarContainerFingerprint class") { ShortsBottomBarContainerFingerprint.method.classDef })
    exactFlags(AccessFlags.PRIVATE or AccessFlags.STATIC)
    returns("V")
    params("Landroid/view/View;", "I")
    calls { owner("Landroid/view/View;"); name("setPadding") }
}

internal val ShortsBottomBarGetHeightPoints = ShortsBottomBarContainerFingerprint.let {
    methods("ShortsBottomBarGetHeightCheck") {
        exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
        returns("V")
        params("Landroid/view/View;", "Landroid/os/Bundle;")
        strings("r_pfvc")
        literals(getResourceId(ResourceType.ID, "bottom_bar_container"))
        calls { name("getHeight") }
        opcode(Opcode.MOVE_RESULT)
    }
}
