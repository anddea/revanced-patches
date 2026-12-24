package app.morphe.patches.youtube.misc.watchhistory

import app.morphe.extension.shared.settings.preference.bindings.UrlLink
import app.morphe.extension.youtube.settings.MiscellaneousSettings
import app.morphe.patches.shared.trackingurlhook.hookWatchHistory
import app.morphe.patches.shared.trackingurlhook.trackingUrlHookPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.patch.PatchList.WATCH_HISTORY
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.patch
import app.reseam.patch.settings.onAction

private val rows = SettingsRows()

@Suppress("unused")
val watchHistoryPatch = patch(WATCH_HISTORY.title) {
    description(WATCH_HISTORY.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        settingsPatch,
        trackingUrlHookPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {

        hookWatchHistory()

        // region add settings

        rows.addPreference(
            arrayOf(
                "SETTINGS: WATCH_HISTORY"
            )
        )
        onAction(MiscellaneousSettings.watchHistoryManagement) {
            UrlLink.open(activity, string("https://history.google.com/history/youtube/watch"))
        }
        WATCH_HISTORY.markIncluded()

        // endregion

    }
}
