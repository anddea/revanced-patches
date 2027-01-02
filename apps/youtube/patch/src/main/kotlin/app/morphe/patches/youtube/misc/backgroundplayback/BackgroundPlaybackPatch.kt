/*
 * Portions of this file are ported from Morphe:
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 *
 * Modified by lavinhoque33, 2026-10-21.
 * Compatibility adaptations from lavinhoque33; modified for Reseam, 2026-12-03.
 */

package app.morphe.patches.youtube.misc.backgroundplayback

import app.morphe.extension.youtube.patches.misc.bindings.BackgroundPlaybackPatch
import app.morphe.extension.youtube.patches.misc.bindings.BackgroundPlaybackSettingAccess
import app.morphe.patches.shared.insertLiteralOverride
import app.morphe.patches.shared.mapping.resourceMappingPatch
import app.morphe.patches.shared.overrideResult
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.patch.PatchList.REMOVE_BACKGROUND_PLAYBACK_RESTRICTIONS
import app.morphe.patches.youtube.utils.playertype.playerTypeHookPatch
import app.morphe.patches.youtube.utils.playservice.is_19_34_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_49_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_51_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_15_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_30_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.morphe.patches.youtube.video.information.onCreateHook
import app.morphe.patches.youtube.video.information.videoInformationPatch
import app.morphe.patches.youtube.utils.playservice.is_21_41_or_greater
import app.reseam.patch.classTarget
import app.reseam.patch.after
import app.reseam.patch.alwaysReturn
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.literal
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.returnType
import app.reseam.patch.patch
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points

private val rows = SettingsRows()

@Suppress("unused")
val backgroundPlaybackPatch = patch(REMOVE_BACKGROUND_PLAYBACK_RESTRICTIONS.title) {
    description(REMOVE_BACKGROUND_PLAYBACK_RESTRICTIONS.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        playerTypeHookPatch,
        videoInformationPatch,
        settingsPatch,
        resourceMappingPatch,
        versionCheckPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {

        BackgroundPlaybackManagerFingerprint.after {
            returnValue(BackgroundPlaybackPatch.isBackgroundPlaybackAllowed(result))
        }
        BackgroundPlaybackManagerShortsFingerprint.after {
            returnValue(BackgroundPlaybackPatch.isBackgroundShortsPlaybackAllowed(result))
        }

        // Enable background playback option in YouTube settings
        if (is_21_41_or_greater) BackgroundPlaybackSettingsModernGate.alwaysReturn(true)
        else BackgroundPlaybackSettingsFingerprint.points { where { methodRef?.returnType == "Z" } }.all[1]
            .callee().alwaysReturn(true)

        // Force allowing background play for Shorts.
        ShortsBackgroundPlaybackFeatureFlagFingerprint.point { literal(SHORTS_BACKGROUND_PLAYBACK_FEATURE_FLAG) }
            .insertLiteralOverride(BackgroundPlaybackPatch.isBackgroundShortsPlaybackAllowed)

        // Fix PiP mode issue.
        if (is_19_34_or_greater) {
            // 21.39 inlines the flag getter into the two fragment lifecycle methods.
            // Force the flag to false in each of them; otherwise use the legacy fingerprints.
            val inlinedFlagReads = BackgroundPlaybackManagerCairoFragmentInlinedFlagFingerprintMatch1.all

            if (is_21_41_or_greater) {
                // The manager wiring is unconditional now. Remove only the two field operations,
                // preserving the super calls and subscription cleanup in both lifecycle callbacks.
                val managerField = BackgroundPlaybackCairoCloseStore.previous { opcode(Opcode.IGET_OBJECT) }.field()
                val activeField = BackgroundPlaybackCairoCloseStore.field()
                val lifecycle = classTarget("Cairo fragment lifecycle class") {
                    BackgroundPlaybackManagerCairoFragmentParentFingerprint.method.classDef
                }.methods("Cairo fragment lifecycle") { returns("V"); params() }
                    .points {
                        opcode(Opcode.INVOKE_SUPER)
                        then { opcode(Opcode.IGET_OBJECT); field { owner(managerField.owner); name(managerField.name); type(managerField.type) } }
                        then(within = 3) { opcode(Opcode.IPUT_OBJECT); field { owner(activeField.owner); name(activeField.name); type(activeField.type) } }
                    }.all
                check(lifecycle.size == 2) { "Expected both Cairo fragment lifecycle callbacks" }
                lifecycle.forEach { store ->
                    val method = store.method.method
                    val storeIndex = store.index
                    val managerIndex = store.previous { opcode(Opcode.IGET_OBJECT) }.index
                    method.removeInstructions(storeIndex, 1)
                    method.removeInstructions(managerIndex, 1)
                }
            } else if (inlinedFlagReads.isNotEmpty()) {
                inlinedFlagReads.forEach { it.insertLiteralOverride(false) }
            } else {
                arrayOf(
                    BackgroundPlaybackManagerCairoFragmentPrimaryFingerprintMatch0,
                    BackgroundPlaybackManagerCairoFragmentSecondaryFingerprintMatch0,
                ).forEach { superCall ->
                    superCall.next { opcode(Opcode.MOVE_RESULT) }.overrideResult { bool(false) }
                }
            }

            // 21.39: pip_input_consumer feature flag was removed; skip when absent.
            // There is nothing to override as the flag no longer exists there.
            PipInputConsumerFeatureFlagFingerprint.all.singleOrNull()
                ?.point { literal(PIP_INPUT_CONSUMER_FEATURE_FLAG) }
                ?.insertLiteralOverride(false)
        }

        // Prevents playback from resuming if it was interrupted from the notification
        // and the app was subsequently brought to the foreground.
        if (is_21_15_or_greater) {
            // The same flag resumes the video when a Short opened over it is closed, so it is only
            // overridden where the main activity goes to the background and returns to the foreground
            // (https://github.com/MorpheApp/morphe-patches/issues/2506).
            //
            // If the background playback setting of YouTube does not allow background playback,
            // the app pauses the video when it goes to the background, and the flag keeps the value
            // of the account so the video resumes when the app returns to the foreground
            // (https://github.com/MorpheApp/morphe-patches/issues/4639).
            // The extension reads the setting through a function the patch implements.
            val settingClass = backgroundPlaybackSettingFingerprint.owner
            backgroundPlaybackSettingConstructorFingerprintMatch0(
                backgroundPlaybackSettingConstructorFingerprint(
                    settingClassType = settingClass,
                    settingStoreType = backgroundPlaybackSettingFingerprintMatch0.instruction.methodRef!!.definingClass,
                    audioManagerType = BackgroundPlaybackSettingAllowedFingerprint.parameterTypes[1],
                )
            ).after {
                // After the super constructor call, before the register of 'this' can be reused.
                BackgroundPlaybackPatch.setBackgroundPlaybackSetting(thisObject)
            }

            BackgroundPlaybackSettingAccess.isBackgroundPlaybackAllowed.implement {
                returnValue(param(0).cast(settingClass).call(backgroundPlaybackSettingFingerprint))
            }

            val backgroundedClasses = PlayingWhenBackgroundedFingerprint.all.map { it.owner }.distinct()

            if (is_21_30_or_greater) {
                backgroundedClasses.forEach { classType ->
                    automaticForegroundPlaybackResumeFeatureFlagFingerprint(classType).forEach {
                        point { literal(AUTOMATIC_FOREGROUND_PLAYBACK_RESUME_FLAG) }
                            .insertLiteralOverride(BackgroundPlaybackPatch.isAutomaticForegroundPlaybackAllowed)
                    }
                }
            } else {
                // 21.29 and older read the flag with a single accessor method.
                backgroundedClasses.forEach { classType ->
                    automaticForegroundPlaybackResumeFlagAccessorCallFingerprintMatch0(
                        automaticForegroundPlaybackResumeFlagAccessorCallFingerprint(classType)
                    ).forEach {
                        next { opcode(Opcode.MOVE_RESULT) }
                            .overrideResult { BackgroundPlaybackPatch.isAutomaticForegroundPlaybackAllowed(it) }
                    }
                }
            }
        }

        // Prevents playback from pausing when the overlay video settings is invoked.
        if (is_20_49_or_greater) {
            AutomaticPlaybackPausedInFlyoutFeatureFlagFingerprint.forEach {
                point { literal(AUTOMATIC_PLAYBACK_PAUSED_IN_FLYOUT_FEATURE_FLAG) }
                    .insertLiteralOverride(BackgroundPlaybackPatch.isAutomaticPlaybackPauseInFlyout)
            }
        }

        // The playback media session publishes its state, and the playback notification is shown, once the state
        // has its artwork, or after a short wait without other changes, which a playing video can keep from ending.
        // Without a thumbnail, such as when it fails to load, the missing artwork is not a change of the state,
        // so the notification can be missing and the service is not kept in the foreground, which stops the audio
        // in the background after a while. The artwork is now always a change of the state, also when it is missing.
        if (is_20_51_or_greater) {
            val change = MediaSessionArtworkStateFingerprintMatch9.instruction.literal!!.toInt()
            MediaSessionArtworkStateFingerprint.point { opcode(Opcode.CONST_4) }
                .captureAs("noChange", "I")
                .after { capture("noChange").assign(int(change)) }
        }

        // Force allowing background play for videos labeled for kids.
        (if (KidsBackgroundPlaybackPolicyControllerFingerprint.all.isNotEmpty()) {
            KidsBackgroundPlaybackPolicyControllerFingerprint.single()
        } else {
            KidsBackgroundPlaybackPolicyController2151Fingerprint
        }).alwaysReturn()

        onCreateHook(BackgroundPlaybackPatch.initialize)

        // region add settings

        rows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: SHORTS",
                "SETTINGS: DISABLE_SHORTS_BACKGROUND_PLAYBACK",
                "SETTINGS: AUTO_PAUSE_ON_SCREEN_LOCK"
            )
        )
        REMOVE_BACKGROUND_PLAYBACK_RESTRICTIONS.markIncluded()

        // endregion

    }
}
