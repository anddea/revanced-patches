package app.morphe.patches.music.misc.debugging

import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.patch.PatchList.ENABLE_DEBUG_LOGGING
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.SettingsRows
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.reseam.patch.patch

private val rows = SettingsRows()

@Suppress("unused")
val debuggingPatch = patch(ENABLE_DEBUG_LOGGING.title) {
    description(ENABLE_DEBUG_LOGGING.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

    dependsOn(settingsPatch)

    settings(musicSettings) { rows.sections() }

    execute {
        rows.addSwitchPreference(CategoryType.MISC, "revanced_debug")
        rows.addSwitchPreference(CategoryType.MISC, "revanced_debug_protobuffer")
        rows.addSwitchPreference(CategoryType.MISC, "revanced_debug_spannable")

        ENABLE_DEBUG_LOGGING.markIncluded()

    }
}
