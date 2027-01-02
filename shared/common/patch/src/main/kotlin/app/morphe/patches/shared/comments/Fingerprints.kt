/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 * - inotia00 (https://github.com/inotia00)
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

package app.morphe.patches.shared.comments

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.mapping.ResourceType.ID
import app.morphe.patches.shared.mapping.getResourceId
import app.morphe.patches.shared.paramsLike
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.isSet
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.typeRef
import app.reseam.patch.method

internal val engagementPanelIdFingerprint = method("engagementPanelIdFingerprint") {
    returns("Ljava/lang/String;")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    paramsLike("L")
    opcodeSequence(
        Opcode.IGET,
        Opcode.CONST_16,
        Opcode.IF_NE,
        Opcode.IGET_OBJECT,
        Opcode.CHECK_CAST,
    )
    literals(18L)
}

internal val engagementPanelRecyclerViewFingerprint = method("engagementPanelRecyclerViewFingerprint") {
    returns("V")
    literals(49399797L)
    custom {
        !isStatic &&
                classDef.fields.any { field -> field.fieldType == "Lcom/google/android/libraries/youtube/rendering/ui/widget/loadingframe/LoadingFrameLayout;" } &&
                classDef.fields.any { field -> field.fieldType == "Lj$/util/Optional;" } &&
                instructions.any {
                    it.opcode == Opcode.CHECK_CAST && it.typeRef == "Landroid/support/v7/widget/RecyclerView;"
                } &&
                instructions.any {
                    it.opcode == Opcode.INVOKE_VIRTUAL && it.methodRef?.name?.startsWith("ifPresent") == true
                }
    }
}

// Resolved in the class of the matched engagement panel. A second global match can
// select a sibling class in YouTube Music 9.15.
internal val engagementPanelRecyclerViewOptionalFingerprint = method("engagementPanelRecyclerViewOptionalFingerprint") {
    inClass(classTarget("engagementPanelRecyclerViewFingerprint class") { engagementPanelRecyclerViewFingerprint.method.classDef })
    returns("Lj${'$'}/util/Optional;")
    params()
    custom {
        instructions.any {
            it.opcode == Opcode.CHECK_CAST && it.typeRef == "Landroid/support/v7/widget/RecyclerView;"
        }
    }
}

internal val engagementPanelTitleFingerprint = method("engagementPanelTitleFingerprint") {
    inClass(classTarget("engagementPanelTitleParentFingerprint class") { engagementPanelTitleParentFingerprint.method.classDef })
    literals(
        getResourceId(ID, "information_button"),
        getResourceId(ID, "modern_title"),
        getResourceId(ID, "title"),
    )
}

internal val engagementPanelTitleParentFingerprint = method("engagementPanelTitleParentFingerprint") {
    strings("[EngagementPanelTitleHeader] Cannot remove action buttons from header as the child count is out of sync. Buttons to remove exceed current header child count.")
}

internal val recyclerViewSmoothScrollToPositionFingerprint = method("recyclerViewSmoothScrollToPositionFingerprint") {
    returns("V")
    params("I")
    // YouTube 21.51 drops FINAL from RecyclerView.smoothScrollToPosition(int).
    custom { AccessFlags.PUBLIC.isSet(info.accessFlags) && !isStatic }
    strings("Cannot smooth scroll without a LayoutManager set. Call setLayoutManager with a non-null argument.")
}
