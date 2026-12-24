package app.morphe.patches.youtube.general.loadingscreen

import app.morphe.extension.youtube.patches.general.bindings.GeneralPatch
import app.morphe.patches.shared.overrideFeatureFlag
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.patch.PatchList.ENABLE_GRADIENT_LOADING_SCREEN
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.patch

private val rows = SettingsRows()

@Suppress("unused")
val gradientLoadingScreenPatch = patch(ENABLE_GRADIENT_LOADING_SCREEN.title) {
    description(ENABLE_GRADIENT_LOADING_SCREEN.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(settingsPatch)

    settings(youtubeSettings) { rows.sections() }

    execute {

        overrideFeatureFlag(useGradientLoadingScreenFingerprint, GRADIENT_LOADING_SCREEN_AB_CONSTANT) {
            GeneralPatch.enableGradientLoadingScreen()
        }

        // region add settings

        rows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: GENERAL",
                "SETTINGS: ENABLE_GRADIENT_LOADING_SCREEN"
            )
        )
        ENABLE_GRADIENT_LOADING_SCREEN.markIncluded()

        // endregion

    }
}
