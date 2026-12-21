/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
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

package app.morphe.patches.music.general.landscapemode

import app.morphe.patches.music.utils.resourceid.isTablet
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.reseam.patch.MethodRefMatch
import app.reseam.patch.PointMatch
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.methods
import app.reseam.patch.points

private val resourcesGetBoolean: MethodRefMatch.() -> Unit = {
    owner("Landroid/content/res/Resources;")
    name("getBoolean")
    params("I")
    returns("Z")
}

/** The `move-result` of `Resources.getBoolean(R.bool.is_tablet)`. */
internal val tabletCheckResult: PointMatch.() -> Unit = {
    literal(isTablet)
    then { invoke(Opcode.INVOKE_VIRTUAL, block = resourcesGetBoolean) }
    then { opcode(Opcode.MOVE_RESULT) }
}

internal val TabletIdentifierFingerprint = methods("TabletIdentifierFingerprint") {
    returns("Z")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    paramsLike("L")
    literals(isTablet)
    calls(resourcesGetBoolean)
}.points(block = tabletCheckResult).single().method

/**
 * Matches direct `Resources.getBoolean(R.bool.is_tablet)` checks.
 *
 * Newer YouTube Music versions inline this check in player and browse-layout code instead of
 * consistently calling [TabletIdentifierFingerprint]. ParentToolsActivity uses the same resource
 * for separate orientation behavior and must remain unchanged.
 */
internal val DirectTabletIdentifierFingerprint = methods("DirectTabletIdentifierFingerprint") {
    literals(isTablet)
    calls(resourcesGetBoolean)
    custom { owner != "Lcom/google/android/libraries/parenttools/youtube/ParentToolsActivity;" }
}

// The player checks for a viewport of at least 840 x 600 dp. The size provider
// changed from a static Activity helper in 9.15 to an instance method in 9.45.
private val largeScreenIdentifiers = methods("LargeScreenIdentifiers") {
    returns("Z")
    literals(840, 600)
}.points {
    invoke(Opcode.INVOKE_STATIC, Opcode.INVOKE_VIRTUAL) { returns("Landroid/graphics/Point;") }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
    then { field { owner("Landroid/graphics/Point;"); name("x") } }
    then { literal(840) }
    then { opcode(Opcode.IF_LT) }
    then { field { owner("Landroid/graphics/Point;"); name("y") } }
    then { literal(600) }
    then { opcode(Opcode.IF_LT) }
}

internal fun largeScreenCheckResults() = largeScreenIdentifiers.all.flatMap { match ->
    val identifier = match.method
    methods("LargeScreenCallers") {
        calls(identifier)
    }.points {
        calls(identifier)
        then { opcode(Opcode.MOVE_RESULT) }
    }.all
}
