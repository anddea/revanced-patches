/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.misc.share

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.typeRef
import app.reseam.patch.method

/**
 * Command resolver of the share endpoint.
 * Builds and sends the `share/get_share_panel` request,
 * whose response opens the in-app (Litho) share sheet.
 */
internal val ShareEndpointCommandFingerprint = method("ShareEndpointCommandFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike("L", "Ljava/util/Map;")
    calls { owner("Ljava/util/Iterator;"); name("next"); params(); returns("Ljava/lang/Object;") }
    accesses { owner("Landroid/content/pm/ResolveInfo;"); name("activityInfo"); type("Landroid/content/pm/ActivityInfo;") }
    accesses { owner("Landroid/content/pm/ActivityInfo;"); name("applicationInfo"); type("Landroid/content/pm/ApplicationInfo;") }
    accesses { owner("Landroid/content/pm/ApplicationInfo;"); name("packageName"); type("Ljava/lang/String;") }
    accesses { owner("Landroid/content/pm/ActivityInfo;"); name("name"); type("Ljava/lang/String;") }
    calls { owner("Landroid/text/TextUtils;"); name("isEmpty"); params("Ljava/lang/CharSequence;"); returns("Z") }
    opcodeSequence(
        Opcode.INVOKE_INTERFACE,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.CHECK_CAST,
        Opcode.IGET_OBJECT,
        Opcode.IGET_OBJECT,
        Opcode.IGET_OBJECT,
        Opcode.IGET_OBJECT,
        Opcode.IGET_OBJECT,
        Opcode.IF_EQZ,
        Opcode.INVOKE_STATIC,
    )
    custom { instructions.any { it.opcode == Opcode.CHECK_CAST && it.typeRef == "Landroid/content/pm/ResolveInfo;" } }
}

/**
 * Command resolver of the share entity service endpoint.
 * Opens the share panel fragment, which sends the `share/get_share_panel` request.
 */
internal val ShareEntityEndpointCommandFingerprint = method("ShareEntityEndpointCommandFingerprint") {
    returns("V")
    paramsLike("L", "Ljava/util/Map;")
    strings("Command not in share entity endpoint proto.")
}

/**
 * Action sheet controller method that handles `ShowActionSheetCommand`.
 * The share button in flyout menus opens an empty action sheet (loading spinner)
 * and then resolves the share endpoint to fill it.
 */
internal val ShowActionSheetCommandFingerprint = method("ShowActionSheetCommandFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike("L", "L")
    strings("ShowActionSheetCommand needs to provided.")
}
