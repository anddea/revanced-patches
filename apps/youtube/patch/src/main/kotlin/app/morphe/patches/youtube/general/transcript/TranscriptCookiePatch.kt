package app.morphe.patches.youtube.general.transcript

import app.morphe.extension.youtube.patches.general.bindings.TranscriptCookiePatch
import app.morphe.extension.youtube.settings.GeneralSettings
import app.morphe.extension.youtube.settings.preference.bindings.GetCookiesDialog
import app.morphe.patches.shared.misc.request.buildRequestPatch
import app.morphe.patches.shared.misc.request.hookBuildRequestBody
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.patch.PatchList.SET_TRANSCRIPT_COOKIES
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.morphe.patches.youtube.utils.webview.webViewPatch
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.settings.onAction

private val rows = SettingsRows()

@Suppress("unused")
val autoCaptionsPatch = patch(SET_TRANSCRIPT_COOKIES.title) {
    description(SET_TRANSCRIPT_COOKIES.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        settingsPatch,
        webViewPatch,
        buildRequestPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {

        // region patch for replace transcript api

        transcriptUrlFingerprintNewUrlRequestBuilder.captureArgumentAs("url", 1).before {
            TranscriptCookiePatch.checkUrl(capture("url"))
        }
        transcriptUrlFingerprintNewUrlRequestBuilder.next { resultOf() }.captureAs("builder").after {
            TranscriptCookiePatch.setUrlRequestHeaders(capture("builder"))
        }

        // endregion

        // region patch for fix transcript

        hookBuildRequestBody(TranscriptCookiePatch.fixTranscriptRequestBody)

        // endregion

        // region add settings

        rows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: GENERAL",
                "SETTINGS: FIX_TRANSCRIPT",
                "SETTINGS: SET_TRANSCRIPT_COOKIES"
            )
        )
        onAction(GeneralSettings.transcriptCookiesAbout) { GetCookiesDialog.show(activity) }
        SET_TRANSCRIPT_COOKIES.markIncluded()

        // endregion

    }
}
