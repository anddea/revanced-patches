package app.morphe.patches.youtube.player.hapticfeedback

import app.morphe.extension.youtube.patches.player.bindings.PlayerPatch
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.patch.PatchList.DISABLE_HAPTIC_FEEDBACK
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.field
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point

private val rows = SettingsRows()

@Suppress("unused")
val hapticFeedbackPatch = patch(DISABLE_HAPTIC_FEEDBACK.title) {
    description(DISABLE_HAPTIC_FEEDBACK.summary)
    dependsOn(settingsPatch)

    compatibleWith(COMPATIBILITY_YOUTUBE)

    settings(youtubeSettings) { rows.sections() }

    execute {
        listOf(PlayerPatch.vibrateEffect, PlayerPatch.vibrateMilliseconds).forEach {
            bytecode.redirectCalls("Landroid/os/Vibrator;", "vibrate", it)
        }

        arrayOf(
            MarkerHapticsFingerprint to PlayerPatch.disableChapterVibrate,
            ScrubbingHapticsFingerprint to PlayerPatch.disablePreciseSeekingVibrate,
            SeekUndoHapticsFingerprint to PlayerPatch.disableSeekUndoVibrate,
            ZoomHapticsFingerprint to PlayerPatch.disableZoomVibrate
        ).forEach { (fingerprint, disableVibrate) ->
            fingerprint.before { whenTrue(call(disableVibrate)) { returnVoid() } }
        }

        val vibratorField = TapAndHoldHapticsHandlerFingerprintMatch2.field()

        // It can be the same method as [TapAndHoldSpeedFingerprint].
        method("tapAndHoldHapticsFingerprint") {
            name("run")
            exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
            returns("V")
            params()
            strings("Failed to easy seek haptics vibrate.")
            accesses { owner(vibratorField.owner); name(vibratorField.name); type(vibratorField.type) }
        }.point {
            opcode(Opcode.IGET_OBJECT)
            field { owner(vibratorField.owner); name(vibratorField.name) }
        }.captureAs("vibrator").after {
            capture("vibrator").assign(PlayerPatch.disableTapAndHoldVibrate(capture("vibrator")))
        }

        // region add settings

        rows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: PLAYER",
                "SETTINGS: DISABLE_HAPTIC_FEEDBACK"
            )
        )
        DISABLE_HAPTIC_FEEDBACK.markIncluded()

        // endregion
    }
}
