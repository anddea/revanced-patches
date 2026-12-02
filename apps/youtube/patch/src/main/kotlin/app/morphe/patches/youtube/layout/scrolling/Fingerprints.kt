/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2582
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.layout.scrolling

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.typeRef
import app.reseam.patch.method
import app.reseam.patch.point

internal const val SNAPPY_RECYCLER_VIEW = "Lcom/google/android/apps/youtube/app/common/rendering/SnappyRecyclerView;"

internal val SnappyRecyclerViewSetFlingLimitFingerprint = method("SnappyRecyclerViewSetFlingLimitFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    accesses { owner(SNAPPY_RECYCLER_VIEW); type("Z") }
    custom { instructions.any { it.opcode == Opcode.CHECK_CAST && it.typeRef == SNAPPY_RECYCLER_VIEW } }
}

internal val SnappyRecyclerViewSetFlingLimitFingerprintMatch1 = SnappyRecyclerViewSetFlingLimitFingerprint.point {
    checkCast(SNAPPY_RECYCLER_VIEW)
    then(within = ANYWHERE) {
        opcode(Opcode.IPUT_BOOLEAN)
        field { owner(SNAPPY_RECYCLER_VIEW); type("Z") }
    }
}
