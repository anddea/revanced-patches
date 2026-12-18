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

import app.morphe.extension.music.patches.general.bindings.GeneralPatch
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.patch.PatchList.ENABLE_LANDSCAPE_MODE
import app.morphe.patches.music.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.SettingsRows
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.shared.containing
import app.morphe.patches.shared.overrideResult
import app.reseam.patch.patch
import app.reseam.patch.point

private val rows = SettingsRows()

@Suppress("unused")
val landScapeModePatch = patch(ENABLE_LANDSCAPE_MODE.title) {
    description(ENABLE_LANDSCAPE_MODE.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

    dependsOn(
        sharedResourceIdPatch,
        settingsPatch,
    )

    settings(musicSettings) { rows.sections() }

    execute {
        val tabletIdentifier = TabletIdentifierFingerprint.descriptor
        val directChecks = DirectTabletIdentifierFingerprint.containing(tabletCheckResult)
            .filter { it.descriptor != tabletIdentifier }
            .map { it.point(block = tabletCheckResult) }
        val largeScreenChecks = LargeScreenIdentifierFingerprint.containing(largeScreenCheckResult).map { it.point(block = largeScreenCheckResult) }

        (listOf(TabletIdentifierFingerprint.point(block = tabletCheckResult)) + directChecks + largeScreenChecks)
            .forEach { check -> check.overrideResult { GeneralPatch.enableLandScapeMode(it) } }

        rows.addSwitchPreference(CategoryType.GENERAL, "revanced_enable_landscape_mode")

        ENABLE_LANDSCAPE_MODE.markIncluded()

    }
}
