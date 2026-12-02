package app.morphe.patches.youtube.player.flyoutmenu.toggle

import app.morphe.extension.youtube.patches.player.bindings.PlayerPatch
import app.morphe.patches.shared.overrideResult
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.patch.PatchList.CHANGE_PLAYER_FLYOUT_MENU_TOGGLES
import app.morphe.patches.youtube.utils.playservice.is_21_07_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.MethodTarget
import app.reseam.patch.after
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points

private val rows = SettingsRows()

@Suppress("unused")
val changeTogglePatch = patch(CHANGE_PLAYER_FLYOUT_MENU_TOGGLES.title) {
    description(CHANGE_PLAYER_FLYOUT_MENU_TOGGLES.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        settingsPatch,
        versionCheckPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {
        if (is_21_07_or_greater) {
            log.warn("\"Change player flyout menu toggles\" is not supported in this version. Use YouTube versions up to 21.04.")
            return@execute
        }

        fun changeToggleCinematicLightingHook() {
            val setMenuItemText = stableVolumeFingerprint.point {
                invokeVirtual { params("Ljava/lang/String;", "Ljava/lang/String;"); returns("V") }
            }.callee()

            cinematicLightingFingerprint.point { string("menu_item_cinematic_lighting") }
                .next { invokeVirtual { } }
                .captureArgumentAs("menu", 0)
                .captureArgumentAs("enabled", 2)
                .after {
                    val text = PlayerPatch.getCinematicLightingToggleString(capture("enabled"))
                    whenNotNull(text) {
                        capture("menu").call(setMenuItemText, string("menu_item_cinematic_lighting"), text)
                    }
                }
        }

        fun changeToggleHook(fingerprint: MethodTarget) {
            val configReads = fingerprint.points { calls(additionalSettingsConfigFingerprint) }.all
            if (configReads.isNotEmpty()) {
                configReads.first().next { resultOf() }.overrideResult { PlayerPatch.changeSwitchToggle(it) }
            } else {
                if (fingerprint == cinematicLightingFingerprint)
                    changeToggleCinematicLightingHook()
                else
                    error("Target reference was not found in $fingerprint.")
            }
        }

        var fingerprintArray = arrayOf(
            cinematicLightingFingerprint,
            playbackLoopInitFingerprint,
            playbackLoopOnClickListenerFingerprint,
            stableVolumeFingerprint
        )

        if (pipFingerprint.all.isNotEmpty()) {
            fingerprintArray += pipFingerprint.single()
        }

        fingerprintArray.forEach { fingerprint ->
            changeToggleHook(fingerprint)
        }

        // region add settings

        rows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: PLAYER",
                "PREFERENCE_SCREENS: FLYOUT_MENU",
                "SETTINGS: CHANGE_PLAYER_FLYOUT_MENU_TOGGLE"
            )
        )
        CHANGE_PLAYER_FLYOUT_MENU_TOGGLES.markIncluded()

        // endregion

    }
}
