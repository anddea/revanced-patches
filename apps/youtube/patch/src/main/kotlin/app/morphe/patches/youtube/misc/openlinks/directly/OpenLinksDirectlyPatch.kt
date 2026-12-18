package app.morphe.patches.youtube.misc.openlinks.directly

import app.morphe.extension.youtube.patches.misc.bindings.OpenLinksDirectlyPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.patch.PatchList.BYPASS_URL_REDIRECTS
import app.morphe.patches.youtube.utils.playservice.is_20_10_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_37_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_49_or_greater
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.redirectTo

private val rows = SettingsRows()

val bypassURLRedirectsPatch = patch(BYPASS_URL_REDIRECTS.title) {
    description(BYPASS_URL_REDIRECTS.summary)
    dependsOn(
        sharedExtensionPatch,
        settingsPatch,
    )

    compatibleWith(COMPATIBILITY_YOUTUBE)

    settings(youtubeSettings) { rows.sections() }

    execute {
        if (is_20_10_or_greater) {
            listOfNotNull(
                HttpUriParserFingerprintMatch0,
                when {
                    // Code has moved, and now seems to be an account URL
                    // and may not be anything to do with sharing links.
                    is_20_49_or_greater -> null
                    is_20_37_or_greater -> AbUriParserFingerprintMatch2
                    else -> AbUriParserLegacyFingerprintMatch2
                }
            ).forEach { it.redirectTo(OpenLinksDirectlyPatch.parseRedirectUri) }
        } else {
            arrayOf(
                openLinksDirectlyFingerprintPrimary,
                openLinksDirectlyFingerprintSecondary
            ).forEach { fingerprint ->
                fingerprint.point { invokeStatic { name("parse") } }.redirectTo(OpenLinksDirectlyPatch.parseRedirectUri)
            }
        }

        // region add settings

        rows.addPreference(
            arrayOf(
                "SETTINGS: BYPASS_URL_REDIRECTS"
            )
        )
        BYPASS_URL_REDIRECTS.markIncluded()

        // endregion
    }
}
