package app.morphe.patches.youtube.general.spoofappversion

import app.morphe.extension.youtube.patches.general.bindings.GeneralPatch
import app.morphe.extension.youtube.patches.spoof.bindings.SpoofAppVersionPatch
import app.morphe.extension.youtube.settings.GeneralSettings
import app.morphe.extension.youtube.patches.utils.bindings.PatchStatus
import app.morphe.patches.shared.insertLiteralOverride
import app.morphe.patches.shared.spoof.appversion.baseSpoofAppVersionPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.patch.PatchList.SPOOF_APP_VERSION
import app.morphe.patches.youtube.utils.playservice.is_19_26_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_00_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_31_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_05_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_39_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.alwaysReturn
import app.reseam.patch.before
import app.reseam.patch.patch

internal val spoofAppVersionBytecodePatch = patch {

    dependsOn(
        settingsPatch,
        versionCheckPatch,
        clientContextHookPatch,
    )

    execute {
        if (!is_19_26_or_greater) {
            return@execute
        }

        PatchStatus.SpoofAppVersion.target.alwaysReturn(true)

        /**
         * Older spoofed layouts can omit player controls. YouTube 21.39 registers their null
         * views as seekbar touch targets and crashes in the target constructor when controls open.
         * Ignore absent views before constructing a target; existing views register normally.
         */
        if (is_21_39_or_greater) {
            SeekbarTouchTargetRegistrationFingerprint.forEach {
                before { whenNull(param(0)) { returnVoid() } }
            }
        }

        /**
         * Fix Shorts no overlay when a modern YouTube client is spoofed to an older version.
         * The legacy Reel response is not understood by YouTube 20.05 and newer, so only Reel
         * requests use the oldest client version that still returns the modern overlay response.
         */
        if (is_21_05_or_greater) {
            addClientVersionHook(Endpoint.REEL, SpoofAppVersionPatch.getShortsAppVersionOverride)
        } else if (is_20_31_or_greater) {
            listOf(
                ShortsBoldIconsPrimaryFeatureFlagFingerprintMatch0,
                ShortsBoldIconsSecondaryFeatureFlagFingerprintMatch0,
            ).forEach { it.insertLiteralOverride(SpoofAppVersionPatch.disableShortsBoldIcons) }
        }
    }

}

internal val spoofAppVersionHookPatch = baseSpoofAppVersionPatch(GeneralPatch.getVersionOverride)

private val rows = SettingsRows()

@Suppress("unused")
val spoofAppVersionPatch = patch(SPOOF_APP_VERSION.title) {
    description(SPOOF_APP_VERSION.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        spoofAppVersionHookPatch,
        spoofAppVersionBytecodePatch,
        settingsPatch,
        versionCheckPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {
        if (!is_19_26_or_greater) {
            log.warn("\"Spoof app version\" is not supported in this version. Use YouTube 19.43.41 or later.")
            return@execute
        }

        if (!is_20_00_or_greater) {
            rows.show(GeneralSettings.spoofAppVersion.copy(default = true))
        }

        rows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: GENERAL",
                "PREFERENCE_CATEGORY: GENERAL_EXPERIMENTAL_FLAGS",
                "SETTINGS: SPOOF_APP_VERSION"
            )
        )
        SPOOF_APP_VERSION.markIncluded()
    }
}
