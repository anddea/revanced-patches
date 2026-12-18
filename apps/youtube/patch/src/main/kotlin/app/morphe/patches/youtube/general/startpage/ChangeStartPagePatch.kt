package app.morphe.patches.youtube.general.startpage

import app.morphe.extension.youtube.patches.general.bindings.ChangeStartPagePatch
import app.morphe.patches.shared.overrideResult
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.patch.PatchList.CHANGE_START_PAGE
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.before
import app.reseam.patch.patch

private val rows = SettingsRows()

val changeStartPagePatch = patch(CHANGE_START_PAGE.title) {
    description(CHANGE_START_PAGE.summary)

    dependsOn(
        sharedExtensionPatch,
        settingsPatch,
    )

    compatibleWith(COMPATIBILITY_YOUTUBE)

    settings(youtubeSettings) { rows.sections() }

    execute {
        // Hook browseId.
        BrowseIdFingerprintMatch0.overrideResult { ChangeStartPagePatch.overrideBrowseId(it) }

        // There is no browserId assigned to Shorts and Search.
        // Just hook the Intent action.
        IntentActionFingerprint.before { ChangeStartPagePatch.overrideIntentAction(param(0)) }
        // region add settings

        rows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: GENERAL",
                "SETTINGS: CHANGE_START_PAGE"
            )
        )
        CHANGE_START_PAGE.markIncluded()

        // endregion
    }
}
