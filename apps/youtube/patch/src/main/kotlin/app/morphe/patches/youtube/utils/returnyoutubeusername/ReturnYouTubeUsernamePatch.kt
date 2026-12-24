package app.morphe.patches.youtube.utils.returnyoutubeusername

import app.morphe.extension.shared.settings.BaseAppSettings
import app.morphe.extension.shared.settings.preference.bindings.YouTubeDataAPIDialogBuilder
import app.morphe.patches.shared.returnyoutubeusername.baseReturnYouTubeUsernamePatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.patch.PatchList.RETURN_YOUTUBE_USERNAME
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.patch
import app.reseam.patch.settings.onAction

private val rows = SettingsRows()

@Suppress("unused")
val returnYouTubeUsernamePatch = patch(RETURN_YOUTUBE_USERNAME.title) {
    description(RETURN_YOUTUBE_USERNAME.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        baseReturnYouTubeUsernamePatch,
        settingsPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {

        // region add settings

        rows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: RETURN_YOUTUBE_USERNAME"
            )
        )
        onAction(BaseAppSettings.returnYoutubeUsernameYoutubeDataApiV3About) {
            YouTubeDataAPIDialogBuilder.showDialog(activity)
        }
        RETURN_YOUTUBE_USERNAME.markIncluded()

        // endregion
    }
}
