package app.morphe.patches.youtube.general.updates

import app.morphe.extension.youtube.patches.general.bindings.GeneralPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.patch.PatchList.DISABLE_LAYOUT_UPDATES
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.point

private val rows = SettingsRows()

@Suppress("unused")
val layoutUpdatesPatch = patch(DISABLE_LAYOUT_UPDATES.title) {
    description(DISABLE_LAYOUT_UPDATES.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(settingsPatch)

    settings(youtubeSettings) { rows.sections() }

    execute {

        cronetHeaderFingerprint.point { stringContains("Accept-Encoding") }.before {
            param(1).assign(GeneralPatch.disableLayoutUpdates(param(0), param(1)))
        }

        // region add settings

        rows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: GENERAL",
                "PREFERENCE_CATEGORY: GENERAL_EXPERIMENTAL_FLAGS",
                "SETTINGS: DISABLE_LAYOUT_UPDATES"
            )
        )
        DISABLE_LAYOUT_UPDATES.markIncluded()

        // endregion

    }
}
