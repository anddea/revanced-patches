package app.morphe.patches.youtube.misc.tracking

import app.morphe.patches.shared.misc.privacy.sanitizeSharingLinksPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.patch.PatchList.SANITIZE_SHARING_LINKS
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings

private val rows = SettingsRows()

@Suppress("unused")
val sanitizeUrlQueryPatch = sanitizeSharingLinksPatch(
    SANITIZE_SHARING_LINKS.title,
    SANITIZE_SHARING_LINKS.summary,
    block = {
        compatibleWith(COMPATIBILITY_YOUTUBE)

        dependsOn(settingsPatch)

        settings(youtubeSettings) { rows.sections() }
    },
    executeBlock = {
        // region add settings

        rows.addPreference(
            arrayOf(
                "SETTINGS: SANITIZE_SHARING_LINKS"
            )
        )
        SANITIZE_SHARING_LINKS.markIncluded()

        // endregion
    }
)
