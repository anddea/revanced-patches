/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 * - COOLak (https://github.com/COOLak)
 * - Jav1x (https://github.com/Jav1x)
 *
 * Licensed under the GNU General Public License v3.0.
 *
 * ------------------------------------------------------------------------
 * GPLv3 Section 7 – Additional Terms & Attribution Requirements
 * ------------------------------------------------------------------------
 *
 * This file contains substantial original work by the author(s) listed above.
 *
 * In accordance with Section 7 of the GNU General Public License v3.0,
 * the following additional terms apply to this file:
 *
 * 1. Source Credit Preservation (Section 7(b)): This specific copyright notice
 *    and the list of original authors above must be preserved in any copy
 *    or derivative work. You may add your own copyright notice below it,
 *    but you may not remove the original one.
 *
 * 2. Origin & Modification Marking (Section 7(c)): Modified versions must be
 *    clearly marked as such (e.g., by adding a "Modified by" line or a new
 *    copyright notice) and must not be misrepresented as the original work.
 *
 * 3. Version Control Attribution (Section 7(b)): Any ports or substantial
 *    modifications must retain historical authorship credit in version control
 *    systems (e.g., Git), listing original author(s) appropriately and
 *    modifiers as committers or co-authors.
 *
 * 4. User Interface Attribution (Section 7(b)): Any works containing or
 *    derived from this material must maintain a visible credit or
 *    acknowledgment to the original author(s) within the application's
 *    user interface (e.g., in an "About" or "Credits" section).
 */

package app.morphe.patches.youtube.video.voiceovertranslation

import app.morphe.extension.shared.settings.preference.bindings.UrlLink
import app.morphe.extension.youtube.patches.utils.bindings.PatchStatus
import app.morphe.extension.youtube.patches.voiceovertranslation.bindings.GoogleVoiceOverTranslationPatch
import app.morphe.extension.youtube.patches.voiceovertranslation.bindings.TranslationPlaybackController
import app.morphe.extension.youtube.patches.voiceovertranslation.bindings.VoiceOverTranslationPatch
import app.morphe.extension.youtube.patches.voiceovertranslation.bindings.VotProxyHostRefresh
import app.morphe.extension.youtube.settings.VoiceOverTranslationGoogleSettings
import app.morphe.extension.youtube.settings.VoiceOverTranslationYandexSettings
import app.morphe.extension.youtube.settings.preference.bindings.VotOAuthDialog
import app.morphe.patches.shared.WATCH_NEXT_RESPONSE_PROCESSING_DELAY_STRING
import app.morphe.patches.shared.addInMorpheOrder
import app.morphe.patches.shared.fieldFromToString
import app.morphe.patches.shared.misc.fix.proto.fixProtoLibraryPatch
import app.morphe.patches.shared.misc.spoof.CreateStreamingDataFingerprint
import app.morphe.patches.shared.misc.spoof.CreateStreamingDataFingerprintMatch1
import app.morphe.patches.shared.misc.spoof.CreateStreamingDataFingerprintMatch2
import app.morphe.patches.shared.misc.spoof.CreateStreamingDataFingerprintMatch5
import app.morphe.patches.shared.morpheOrderPatch
import app.morphe.patches.shared.playbackStartParametersToStringFingerprint
import app.morphe.patches.youtube.misc.debugging.currentWatchNextResponseParentFingerprint
import app.morphe.patches.youtube.player.overlaybuttons.overlayButtonsPatch
import app.morphe.patches.youtube.utils.auth.authHookPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.patch.PatchList.VOICE_OVER_TRANSLATION
import app.morphe.patches.youtube.utils.playertype.playerTypeHookPatch
import app.morphe.patches.youtube.utils.playservice.is_21_04_or_greater
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.morphe.patches.youtube.video.information.ModernChannelInformationFingerprint
import app.morphe.patches.youtube.video.information.hookBackgroundPlayVideoInformation
import app.morphe.patches.youtube.video.information.hookPlayWhenReady
import app.morphe.patches.youtube.video.information.hookVideoInformation
import app.morphe.patches.youtube.video.information.onCreateHook
import app.morphe.patches.youtube.video.information.onCreateHookWithPlayer
import app.morphe.patches.youtube.video.information.videoInformationPatch
import app.morphe.patches.youtube.video.information.videoTimeHook
import app.morphe.patches.youtube.video.videoid.hookBackgroundPlayVideoId
import app.morphe.patches.youtube.video.videoid.hookVideoId
import app.morphe.patches.youtube.video.videoid.videoIdPatch
import app.reseam.patch.after
import app.reseam.patch.alwaysReturn
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.onAction

val voiceOverTranslationBytecodePatch = patch {
    dependsOn(
        morpheOrderPatch,
        videoInformationPatch,
        videoIdPatch,
        playerTypeHookPatch,
        fixProtoLibraryPatch,
        authHookPatch,
    )

    execute {
        onCreateHookWithPlayer(TranslationPlaybackController.initialize)
        hookPlayWhenReady(TranslationPlaybackController.overridePlayWhenReady)

        // The visible/background UI callbacks can both be absent when switching tracks
        // from a settings screen. LocalDirector.loadVideo receives the selected response
        // independently of the UI. Do not use response construction (which also preloads).
        if (is_21_04_or_greater) {
            val detailsField = CreateStreamingDataFingerprintMatch2.field("videoDetails")
            val channelInformationMethods = ModernChannelInformationFingerprint.all
            check(channelInformationMethods.size in 2..3) {
                "Expected 2 to 3 channel information methods, found ${channelInformationMethods.size}"
            }
            val responseType = channelInformationMethods.first().parameterTypes.first()
            val responseGetter = method("responseGetter") {
                inClass(klass(responseType))
                params()
                returns(detailsField.owner)
            }
            channelInformationMethods.forEach { method ->
                addInMorpheOrder(method, TranslationPlaybackController.nativeVideoLoaded) {
                    method.before {
                        val response = param(0)
                        whenNotNull(response) {
                            val details = response.call(responseGetter)
                            whenNotNull(details) {
                                TranslationPlaybackController.nativeVideoLoaded(thisObject, details.field(detailsField))
                            }
                        }
                    }
                }
            }
        }

        // The watch page normally waits for playback or a timeout. A translation hold
        // must not leave details/comments blank. Override the consumed delay, after
        // any debugging override in PlaybackStartParameters' constructor.
        val watchNextDelayField = playbackStartParametersToStringFingerprint
            .fieldFromToString(WATCH_NEXT_RESPONSE_PROCESSING_DELAY_STRING)
        classTarget("currentWatchNextResponseParentFingerprint class") {
            currentWatchNextResponseParentFingerprint.method.classDef
        }.methods("watchNextDelayReader") {
            accesses {
                owner(watchNextDelayField.owner)
                name(watchNextDelayField.name)
                type(watchNextDelayField.type)
            }
        }.single().point {
            opcode(Opcode.IGET)
            field {
                owner(watchNextDelayField.owner)
                name(watchNextDelayField.name)
                type(watchNextDelayField.type)
            }
        }.captureAs("delay").after {
            capture("delay").assign(TranslationPlaybackController.overrideWatchNextProcessingDelay(capture("delay")))
        }

        // Read the final native fields after optional stream spoofing has completed.
        // The response's VideoDetails identifies the source even during preloading.
        val streamField = CreateStreamingDataFingerprintMatch1.field("streamingData")
        val videoDetailsField = CreateStreamingDataFingerprintMatch5.field("videoDetails")
        classTarget("CreateStreamingDataFingerprint class") { CreateStreamingDataFingerprint.method.classDef }
            .methods("CreateStreamingDataFingerprint constructors") { name("<init>") }
            .forEach {
                after {
                    VoiceOverTranslationPatch.cacheAudioSources(
                        thisObject.field(streamField),
                        thisObject.field(videoDetailsField),
                    )
                }
            }

        // Hook video time updates for audio sync
        videoTimeHook(VoiceOverTranslationPatch.setVideoTime)

        // Hook player initialization (Yandex)
        onCreateHook(VoiceOverTranslationPatch.initialize)

        // Hook new video started event to trigger translation (Yandex)
        hookVideoInformation(VoiceOverTranslationPatch.newVideoStarted)
        hookBackgroundPlayVideoInformation(VoiceOverTranslationPatch.newVideoStarted)

        // Update the patch status to enabled for the extension (Yandex)
        PatchStatus.VoiceOverTranslation.target.alwaysReturn(true)

        // Hook video time updates for TTS synchronization (Google)
        videoTimeHook(GoogleVoiceOverTranslationPatch.videoTimeChanged)

        // The metadata bridge can still contain the previous video's ID during a transition.
        // Raw foreground/background IDs also cover the older player implementation.
        hookVideoId(TranslationPlaybackController.newVideoLoaded)
        hookBackgroundPlayVideoId(TranslationPlaybackController.newVideoLoaded)

        // Hook new video loaded event to load transcript (Google)
        hookVideoId(GoogleVoiceOverTranslationPatch.newVideoLoaded)

        // Update the patch status to enabled for the extension (Google)
        PatchStatus.GoogleVoiceOverTranslation.target.alwaysReturn(true)
    }
}

private val rows = SettingsRows()

@Suppress("unused")
val voiceOverTranslationPatch = patch(VOICE_OVER_TRANSLATION.title) {
    description(VOICE_OVER_TRANSLATION.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        overlayButtonsPatch,
        voiceOverTranslationBytecodePatch,
        votOriginalVolumeBytecodePatch,
        settingsPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {
        /**
         * Add settings
         */
        rows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: VOICE_OVER_TRANSLATION"
            )
        )
        onAction(VoiceOverTranslationGoogleSettings.votOpenrouterInfo) {
            UrlLink.open(activity, string("https://openrouter.ai"))
        }
        onAction(VoiceOverTranslationGoogleSettings.votMymemoryInfo) {
            UrlLink.open(activity, string("https://mymemory.translated.net"))
        }
        onAction(VoiceOverTranslationYandexSettings.votProxyUrlFetch) { VotProxyHostRefresh.run() }
        onAction(VoiceOverTranslationYandexSettings.votOauthSignIn) { VotOAuthDialog.show(activity) }
        VOICE_OVER_TRANSLATION.markIncluded()
    }
}
