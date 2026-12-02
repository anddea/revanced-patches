package app.morphe.patches.music.misc.thumbnails

import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.patch.PatchList.BYPASS_IMAGE_REGION_RESTRICTIONS
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.SettingsRows
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.shared.imageurl.addImageUrlHook
import app.morphe.patches.shared.imageurl.imageUrlHookPatch
import app.reseam.patch.patch

private val rows = SettingsRows()

@Suppress("unused")
val bypassImageRegionRestrictionsPatch = patch(BYPASS_IMAGE_REGION_RESTRICTIONS.title) {
    description(BYPASS_IMAGE_REGION_RESTRICTIONS.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

    dependsOn(
        settingsPatch,
        imageUrlHookPatch
    )

    settings(musicSettings) { rows.sections() }

    execute {
        addImageUrlHook()

        rows.addSwitchPreference(CategoryType.MISC, "revanced_bypass_image_region_restrictions")

        BYPASS_IMAGE_REGION_RESTRICTIONS.markIncluded()

    }
}
