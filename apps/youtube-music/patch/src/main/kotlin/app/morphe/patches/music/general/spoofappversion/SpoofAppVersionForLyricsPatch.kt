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
import app.morphe.patches.music.utils.patch.PatchList.SPOOF_APP_VERSION_FOR_LYRICS
import app.morphe.patches.music.utils.playservice.is_7_03_or_greater
import app.morphe.patches.music.utils.playservice.is_7_13_or_greater
import app.morphe.patches.music.utils.playservice.is_8_07_or_greater
import app.morphe.patches.music.utils.playservice.is_8_30_or_greater
import app.morphe.patches.music.utils.playservice.is_8_33_or_greater
import app.morphe.patches.music.utils.playservice.versionCheckPatch
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.SettingsRows
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.shared.copyResources
import app.reseam.patch.patch

private val rows = SettingsRows()

@Suppress("unused")
val spoofAppVersionForLyricsPatch = patch(SPOOF_APP_VERSION_FOR_LYRICS.title) {
    description(SPOOF_APP_VERSION_FOR_LYRICS.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

    dependsOn(
        settingsPatch,
        versionCheckPatch,
    )

    settings(musicSettings) { rows.sections() }

    execute {
        hookClientVersion { browseId -> GeneralPatch.getLyricsVersionOverride(browseId) }

        if (!is_7_03_or_greater) {
            log.warn("Spoof app version for lyrics is not supported in this version. Use YouTube Music 7 or later.")
            return@execute
        }

        if (is_8_30_or_greater && !is_8_33_or_greater) {
            resources.copyResources(
                "music/lyrics",
                "drawable",
                "yt_outline_experimental_translate_vd_theme_24.xml",
                "yt_outline_translate_vd_theme_24.xml",
            )
        }

        rows.addSwitchPreference(CategoryType.GENERAL, "revanced_spoof_app_version_for_lyrics")
        val target = GeneralSettings.spoofAppVersionForLyricsTarget
        val versions = listOfNotNull(
            "6.42.55",
            "7.12.52".takeIf { is_7_13_or_greater },
            "8.06.52".takeIf { is_8_07_or_greater },
            "8.33.54".takeIf { is_8_30_or_greater && !is_8_33_or_greater },
        )
        rows.show(CategoryType.GENERAL, target.copy(choices = target.choices.filter { it.value in versions }))

        SPOOF_APP_VERSION_FOR_LYRICS.markIncluded()
    }
}
