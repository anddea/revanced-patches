package app.morphe.patches.music.general.dialog

import app.morphe.extension.music.patches.general.bindings.GeneralPatch
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.patch.PatchList.REMOVE_VIEWER_DISCRETION_DIALOG
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.SettingsRows
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.shared.dialog.baseViewerDiscretionDialogPatch
import app.reseam.patch.patch

private val rows = SettingsRows()

// Tell the shared patch it runs on Music (YouTube's is_20_21_or_greater is uninitialized here).
internal val viewerDiscretionDialogHookPatch = baseViewerDiscretionDialogPatch(GeneralPatch.confirmDialog, isYouTubeMusic = true)

@Suppress("unused")
val viewerDiscretionDialogPatch = patch(REMOVE_VIEWER_DISCRETION_DIALOG.title) {
    description(REMOVE_VIEWER_DISCRETION_DIALOG.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

    dependsOn(
        viewerDiscretionDialogHookPatch,
        settingsPatch,
    )

    settings(musicSettings) { rows.sections() }

    execute {
        rows.addSwitchPreference(CategoryType.GENERAL, "revanced_remove_viewer_discretion_dialog")

        REMOVE_VIEWER_DISCRETION_DIALOG.markIncluded()

    }
}
