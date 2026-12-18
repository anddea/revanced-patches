package app.morphe.patches.youtube.general.dialog

import app.morphe.extension.youtube.patches.general.bindings.GeneralPatch
import app.morphe.patches.shared.dialog.baseViewerDiscretionDialogPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.patch.PatchList.REMOVE_VIEWER_DISCRETION_DIALOG
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.patch

private val rows = SettingsRows()

val viewerDiscretionDialogHookPatch = baseViewerDiscretionDialogPatch(
    GeneralPatch.confirmDialog,
    GeneralPatch.confirmDialogAgeVerified,
)

@Suppress("unused")
val viewerDiscretionDialogPatch = patch(REMOVE_VIEWER_DISCRETION_DIALOG.title) {
    description(REMOVE_VIEWER_DISCRETION_DIALOG.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        viewerDiscretionDialogHookPatch,
        settingsPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {

        // region add settings

        rows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: GENERAL",
                "SETTINGS: REMOVE_VIEWER_DISCRETION_DIALOG"
            )
        )
        REMOVE_VIEWER_DISCRETION_DIALOG.markIncluded()

        // endregion

    }
}
