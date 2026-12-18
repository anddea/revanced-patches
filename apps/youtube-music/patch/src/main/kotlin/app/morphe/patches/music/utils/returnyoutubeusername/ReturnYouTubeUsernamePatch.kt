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

package app.morphe.patches.music.utils.returnyoutubeusername

import app.morphe.extension.shared.settings.BaseAppSettings
import app.morphe.extension.shared.settings.preference.bindings.YouTubeDataAPIDialogBuilder
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.patch.PatchList.RETURN_YOUTUBE_USERNAME
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.SettingsRows
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.shared.returnyoutubeusername.baseReturnYouTubeUsernamePatch
import app.reseam.patch.patch
import app.reseam.patch.settings.onAction

private val rows = SettingsRows()

@Suppress("unused")
val returnYouTubeUsernamePatch = patch(RETURN_YOUTUBE_USERNAME.title) {
    description(RETURN_YOUTUBE_USERNAME.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

    dependsOn(
        baseReturnYouTubeUsernamePatch,
        settingsPatch,
    )

    settings(musicSettings) { rows.sections() }

    execute {
        rows.addSwitchPreference(
            CategoryType.RETURN_YOUTUBE_USERNAME,
            "revanced_return_youtube_username_enabled",
        )
        rows.addListPreference(
            CategoryType.RETURN_YOUTUBE_USERNAME,
            "revanced_return_youtube_username_display_format",
        )
        rows.addTextPreference(
            CategoryType.RETURN_YOUTUBE_USERNAME,
            "revanced_return_youtube_username_youtube_data_api_v3_developer_key",
        )
        rows.add(CategoryType.RETURN_YOUTUBE_USERNAME, "revanced_return_youtube_username_youtube_data_api_v3_about")
        onAction(BaseAppSettings.returnYoutubeUsernameYoutubeDataApiV3About) {
            YouTubeDataAPIDialogBuilder.showDialog(activity)
        }

        RETURN_YOUTUBE_USERNAME.markIncluded()
    }
}
