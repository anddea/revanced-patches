/*
 * Portions of this file are ported from Morphe:
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 §7(b) and §7(c) terms that apply to Morphe contributions.
 *
 * Modified by lavinhoque33, 2026-10-21.
 */

package app.morphe.patches.youtube.general.autocaptions

import app.morphe.extension.shared.patches.bindings.AutoCaptionsPatch
import app.morphe.patches.shared.addInMorpheOrder
import app.morphe.patches.shared.captions.baseAutoCaptionsPatch
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.inlinedFeatureFlagReads
import app.morphe.patches.shared.morpheOrderPatch
import app.morphe.patches.shared.overrideResult
import app.morphe.patches.shared.startVideoInformerFingerprint
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.patch.PatchList.DISABLE_FORCED_AUTO_CAPTIONS
import app.morphe.patches.youtube.utils.playservice.is_20_26_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.morphe.patches.youtube.video.information.onCreateHook
import app.morphe.patches.youtube.video.information.videoInformationPatch
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.replace

/**
 * YouTube 20.26+ feature flag that enables automatic captions while muted.
 */
private const val NO_VOLUME_CAPTIONS_FEATURE_FLAG = 45692436L

internal val NoVolumeCaptionsFeatureFlagFingerprint = methods("NoVolumeCaptionsFeatureFlagFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Z")
    literals(NO_VOLUME_CAPTIONS_FEATURE_FLAG)
}

private val rows = SettingsRows()

internal val youtubeBaseAutoCaptionsPatch = baseAutoCaptionsPatch { !is_20_26_or_greater }

@Suppress("unused")
val autoCaptionsPatch = patch(DISABLE_FORCED_AUTO_CAPTIONS.title) {
    description(DISABLE_FORCED_AUTO_CAPTIONS.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        morpheOrderPatch,
        translatedCaptionPensPatch,
        youtubeBaseAutoCaptionsPatch,
        videoInformationPatch,
        autoTranslateCaptionsPatch,
        settingsPatch,
        versionCheckPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {

        if (is_20_26_or_greater) {
            SubtitleManagerFingerprintMatch3.previous { opcode(Opcode.MOVE_RESULT) }.overrideResult {
                AutoCaptionsPatch.disableAutoCaptionsOverride(it)
            }

            SubtitleManagerFingerprintMatch0.captureAs("reason").after {
                AutoCaptionsPatch.setCaptionSelectionReason(capture("reason"))
            }

            onCreateHook(AutoCaptionsPatch.newVideoStarted)
            addInMorpheOrder(startVideoInformerFingerprint, AutoCaptionsPatch.videoInformationLoaded) {
                startVideoInformerFingerprint.before { AutoCaptionsPatch.videoInformationLoaded() }
            }

            SubtitleManagerForcedTrackFingerprintMatch0.overrideResult { AutoCaptionsPatch.showForcedCaptions(it) }

            // 21.39 inlines the flag getter into its callers, so the dedicated getter method
            // no longer exists. Fall back to overriding every inlined flag read.
            if (NoVolumeCaptionsFeatureFlagFingerprint.all.isNotEmpty()) {
                NoVolumeCaptionsFeatureFlagFingerprint.single().replace {
                    returnValue(AutoCaptionsPatch.disableMuteAutoCaptions())
                }
            } else {
                val flagReads = inlinedFeatureFlagReads(NO_VOLUME_CAPTIONS_FEATURE_FLAG).all
                check(flagReads.isNotEmpty()) { "NoVolumeCaptionsFeatureFlag: no flag read found" }
                flagReads.forEach { it.overrideResult { AutoCaptionsPatch.disableMuteAutoCaptions() } }
            }
        }

        // region add settings

        rows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: GENERAL",
                if (is_20_26_or_greater) {
                    "SETTINGS: AUTO_CAPTIONS_STYLE"
                } else {
                    "SETTINGS: DISABLE_AUTO_CAPTIONS"
                },
            )
        )
        DISABLE_FORCED_AUTO_CAPTIONS.markIncluded()

        // endregion

    }
}
