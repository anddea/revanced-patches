package app.morphe.patches.youtube.alternative.thumbnails

import app.morphe.patches.shared.imageurl.addImageUrlHook
import app.morphe.patches.shared.imageurl.cronetRequestImageUrlHookPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.patch.PatchList.BYPASS_IMAGE_REGION_RESTRICTIONS
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.patch

private val rows = SettingsRows()

@Suppress("unused")
val bypassImageRegionRestrictionsPatch = patch(BYPASS_IMAGE_REGION_RESTRICTIONS.title) {
    description(BYPASS_IMAGE_REGION_RESTRICTIONS.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        cronetRequestImageUrlHookPatch,
        settingsPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {

        addImageUrlHook()

        // region add settings

        rows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: DEARROW",
                "SETTINGS: BYPASS_IMAGE_REGION_RESTRICTIONS"
            )
        )
        BYPASS_IMAGE_REGION_RESTRICTIONS.markIncluded()

        // endregion

    }
}
