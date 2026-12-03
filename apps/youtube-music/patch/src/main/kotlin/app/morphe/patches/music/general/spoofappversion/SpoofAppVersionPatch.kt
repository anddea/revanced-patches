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

package app.morphe.patches.music.general.spoofappversion

import app.morphe.extension.music.patches.general.bindings.GeneralPatch
import app.morphe.extension.music.settings.GeneralSettings
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.extension.sharedExtensionPatch
import app.morphe.patches.music.utils.patch.PatchList.SPOOF_APP_VERSION
import app.morphe.patches.music.utils.playservice.is_7_17_or_greater
import app.morphe.patches.music.utils.playservice.is_8_03_or_greater
import app.morphe.patches.music.utils.playservice.versionCheckPatch
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.SettingsRows
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.shared.clientTypeFingerprintStringMatch0
import app.morphe.patches.shared.spoof.browse.addClientInfoHook
import app.reseam.patch.CodeScope
import app.reseam.patch.PatchRuntime
import app.reseam.patch.ValueRef
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.regA
import app.reseam.patch.patch

private val rows = SettingsRows()

/**
 * Music below 7.17 only gets a browse feed from the server when the client claims this version or a later one.
 * Older native versions are answered with the "unsupported version" screen.
 */
private const val LEGACY_BROWSE_VERSION = "8.04.51"

@Suppress("unused")
val spoofAppVersionPatch = patch(SPOOF_APP_VERSION.title) {
    description(SPOOF_APP_VERSION.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

    dependsOn(
        sharedExtensionPatch,
        settingsPatch,
        versionCheckPatch,
        legacyInlineImagePatch,
    )

    settings(musicSettings) { rows.sections() }

    execute {
        if (is_8_03_or_greater) {
            log.warn("Spoof app version is not supported in this version. Use YouTube Music versions up to 8.03.")
            return@execute
        }

        if (!is_7_17_or_greater) {
            useLegacyBrowseVersion()
            return@execute
        }

        hookClientVersion { browseId -> GeneralPatch.getBrowseVersionOverride(browseId) }

        // The setting is declared off, but the patch spoofs the browse version of every version it supports.
        rows.show(CategoryType.GENERAL, GeneralSettings.spoofAppVersion.copy(default = true))
        rows.addListPreference(CategoryType.GENERAL, "revanced_spoof_app_version_target")

        SPOOF_APP_VERSION.markIncluded()
    }
}

/**
 * Makes every browse request claim [LEGACY_BROWSE_VERSION], whatever the settings say. A lyrics override still wins,
 * and the native playback version stays unchanged.
 */
private fun PatchRuntime.useLegacyBrowseVersion() {
    hookClientVersion { browseId ->
        val version = GeneralPatch.getLyricsVersionOverride(browseId)
        whenNull(version) { version.assign(string(LEGACY_BROWSE_VERSION)) }
        version
    }

    log.warn(
        "Music below 7.17 requires browse version $LEGACY_BROWSE_VERSION to avoid the server's update block. " +
            "Keeping this compatibility override fixed; skipping general spoof controls."
    )
    SPOOF_APP_VERSION.markIncluded()
}

/** Overrides the client version of browse requests with the version [override] returns, when it returns one. */
internal fun hookClientVersion(
    override: CodeScope.(browseId: ValueRef) -> ValueRef,
) {
    val dummyClientVersionRegister = clientTypeFingerprintStringMatch0.instruction.regA
    val clientVersionField = clientTypeFingerprintStringMatch0.next {
        opcode(Opcode.IPUT_OBJECT)
        field { type("Ljava/lang/String;") }
        where { regA == dummyClientVersionRegister }
    }.field()

    addClientInfoHook { clientInfo, browseId ->
        val version = override(browseId)
        whenNotNull(version) { clientInfo.set(clientVersionField, version) }
    }
}
