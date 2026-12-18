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

package app.morphe.patches.youtube.layout.widesearchbar

import app.morphe.patches.shared.descendants
import app.morphe.extension.youtube.patches.bindings.WideSearchBarLegacyPatch
import app.morphe.patches.youtube.general.toolbar.actionBarRingoBackgroundFingerprint
import app.morphe.patches.youtube.general.toolbar.actionBarRingoBackgroundTabletCall
import app.morphe.patches.youtube.general.toolbar.actionBarRingoConstructorFingerprint
import app.morphe.patches.youtube.general.toolbar.actionBarRingoTextTabletCall
import app.morphe.patches.youtube.general.toolbar.youActionBarFingerprintMatch3
import app.morphe.patches.youtube.utils.resourceid.actionBarRingoBackground
import app.reseam.patch.ExtMethod
import app.reseam.patch.PatchRuntime
import app.reseam.patch.PointTarget
import app.reseam.patch.XmlElement
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.point
import app.reseam.patch.points

/** Passes the boolean the call at this point returns through [hook]. */
private fun PointTarget.hookResult(hook: ExtMethod) =
    next { resultOf() }.captureAs("enabled").after { capture("enabled").assign(call(hook, capture("enabled"))) }

/** Passes the boolean this branch tests through [hook]. */
private fun PointTarget.hookCondition(hook: ExtMethod) =
    captureArgumentAs("enabled", 0).before { capture("enabled").assign(call(hook, capture("enabled"))) }


internal fun applyYouTabWideSearchBar2031() =
    YouActionBarViewFingerprint2031.points { opcode(Opcode.IF_NEZ) }.all.last()
        .hookCondition(WideSearchBarLegacyPatch.enableWideSearchBarInYouTab)

/**
 * Applies the previous wide-search implementation required by YouTube versions below 20.31.
 */
internal fun PatchRuntime.applyLegacyWideSearchBar() {
    // Limitation: Premium header will not be applied for YouTube Premium users if the user uses the
    // 'Wide search bar with header' option. 'Change YouTube header' is required as a workaround.
    actionBarRingoBackgroundFingerprint.point { literal(actionBarRingoBackground) }
        .next { resultOf() }
        .captureAs("view")
        .after { WideSearchBarLegacyPatch.setWideSearchBarLayout(capture("view")) }

    actionBarRingoBackgroundTabletCall.hookResult(WideSearchBarLegacyPatch.enableWideSearchBarWithHeaderInverse)

    actionBarRingoTextTabletCall.hookResult(WideSearchBarLegacyPatch.enableWideSearchBarWithHeader)

    val staticCalls = actionBarRingoConstructorFingerprint.points {
        invokeStatic { paramCount(1); returns("Z") }
    }.all
    check(staticCalls.size == 2) { "Size of staticCalls does not match: ${staticCalls.size}" }

    mapOf(
        staticCalls[0] to WideSearchBarLegacyPatch.enableWideSearchBar,
        staticCalls[1] to WideSearchBarLegacyPatch.enableWideSearchBarWithHeader,
    ).forEach { (call, hook) ->
        call.callee().points { opcode(Opcode.RETURN) }.all.last()
            .captureArgumentAs("enabled", 0)
            .before { capture("enabled").assign(call(hook, capture("enabled"))) }
    }

    youActionBarFingerprintMatch3.hookCondition(WideSearchBarLegacyPatch.enableWideSearchBarInYouTab)

    // This attribute cannot be changed in the extension.
    resources.editXml("layout", "action_bar_ringo_background") {
        root.descendants()
            .filter { it["android:layout_marginStart"] != null }
            .forEach { it["android:layout_marginStart"] = "0.0dip" }
    }
}
