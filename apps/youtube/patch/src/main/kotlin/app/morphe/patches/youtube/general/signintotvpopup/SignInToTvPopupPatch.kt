/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.general.signintotvpopup

import app.morphe.extension.youtube.patches.general.bindings.GeneralPatch
import app.morphe.patches.shared.mapping.resourceMappingPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.patch.PatchList.DISABLE_SIGN_IN_TO_TV_POPUP
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.before
import app.reseam.patch.patch

private val rows = SettingsRows()

@Suppress("unused")
val signInToTvPopupPatch = patch(DISABLE_SIGN_IN_TO_TV_POPUP.title) {
    description(DISABLE_SIGN_IN_TO_TV_POPUP.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        settingsPatch,
        resourceMappingPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {
        SignInToTVPopupFingerprintMatch1.before {
            whenTrue(GeneralPatch.disableSignInToTvPopup()) {
                thisObject.call(SignInToTVPopupDismissFingerprint)
            }
        }

        // region add settings

        rows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: GENERAL",
                "SETTINGS: DISABLE_SIGN_IN_TO_TV_POPUP"
            )
        )
        DISABLE_SIGN_IN_TO_TV_POPUP.markIncluded()

        // endregion

    }
}
