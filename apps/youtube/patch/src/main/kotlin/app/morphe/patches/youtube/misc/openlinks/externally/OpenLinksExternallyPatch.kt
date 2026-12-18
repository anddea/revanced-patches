package app.morphe.patches.youtube.misc.openlinks.externally

import app.morphe.extension.youtube.patches.misc.bindings.OpenLinksExternallyPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.patch.PatchList.OPEN_LINKS_EXTERNALLY
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.after
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.points

private const val CUSTOM_TABS_SERVICE_ACTION = "android.support.customtabs.action.CustomTabsService"

private val customTabsServiceActions =
    methods("customTabsServiceActions") { strings(CUSTOM_TABS_SERVICE_ACTION) }
        .points { string(CUSTOM_TABS_SERVICE_ACTION) }

private val rows = SettingsRows()

@Suppress("unused")
val openLinksExternallyPatch = patch(OPEN_LINKS_EXTERNALLY.title) {
    description(OPEN_LINKS_EXTERNALLY.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(settingsPatch)

    settings(youtubeSettings) { rows.sections() }

    execute {
        // Hook the intent string.
        customTabsServiceActions.forEach {
            captureAs("intent").after {
                capture("intent").assign(OpenLinksExternallyPatch.openLinksExternally(capture("intent")))
            }
        }

        // region add settings

        rows.addPreference(
            arrayOf(
                "SETTINGS: OPEN_LINKS_EXTERNALLY"
            )
        )
        OPEN_LINKS_EXTERNALLY.markIncluded()

        // endregion

    }
}
