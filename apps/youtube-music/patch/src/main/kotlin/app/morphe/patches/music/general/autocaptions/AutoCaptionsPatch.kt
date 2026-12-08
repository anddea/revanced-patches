package app.morphe.patches.music.general.autocaptions

import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.patch.PatchList.DISABLE_FORCED_AUTO_CAPTIONS
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.SettingsRows
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.shared.captions.baseAutoCaptionsPatch
import app.reseam.patch.patch

private val rows = SettingsRows()

internal val musicBaseAutoCaptionsPatch = baseAutoCaptionsPatch { true }

@Suppress("unused")
val autoCaptionsPatch = patch(DISABLE_FORCED_AUTO_CAPTIONS.title) {
    description(DISABLE_FORCED_AUTO_CAPTIONS.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

    dependsOn(
        musicBaseAutoCaptionsPatch,
        settingsPatch
    )

    settings(musicSettings) { rows.sections() }

    execute {
        rows.addSwitchPreference(CategoryType.GENERAL, "revanced_disable_auto_captions")

        DISABLE_FORCED_AUTO_CAPTIONS.markIncluded()

    }
}
