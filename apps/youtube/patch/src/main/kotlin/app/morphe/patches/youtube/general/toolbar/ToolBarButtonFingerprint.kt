/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2640
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.general.toolbar

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.morphe.patches.shared.typeMatches
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.method
import app.reseam.patch.types.MethodRef

internal val ToolBarButtonFingerprint = method("ToolBarButtonFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    literals(getResourceId(ResourceType.ID, "menu_item_view"))
    calls(MethodRef("Landroid/view/MenuItem;", "setShowAsAction", "(I)V"))
    callsMethod { parameterTypes == listOf("I") && typeMatches(returnType, "L") }
    opcode(Opcode.MOVE_RESULT_OBJECT, Opcode.MOVE_RESULT)
    callsMethod { parameterTypes.size == 1 && typeMatches(parameterTypes[0], "L") && returnType == "I" }
    accesses { type("Landroid/widget/ImageView;") }
    calls { owner("Landroid/content/res/Resources;"); name("getDrawable") }
    calls { owner("Landroid/widget/ImageView;"); name("setImageDrawable") }
}
