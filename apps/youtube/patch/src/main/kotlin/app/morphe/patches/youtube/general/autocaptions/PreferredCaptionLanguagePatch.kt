/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3566
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.general.autocaptions

import app.morphe.extension.youtube.patches.bindings.PreferredCaptionLanguagePatch
import app.morphe.patches.shared.addInMorpheOrder
import app.morphe.patches.shared.morpheOrderPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.patch.PatchList.PREFERRED_CAPTION_LANGUAGE
import app.morphe.patches.youtube.utils.playservice.is_20_21_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_02_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_10_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.morphe.patches.youtube.video.information.onCreateHook
import app.morphe.patches.youtube.video.information.videoInformationPatch
import app.reseam.patch.ClassTarget
import app.reseam.patch.CodeScope
import app.reseam.patch.PointTarget
import app.reseam.patch.ValueRef
import app.reseam.patch.addMethod
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.field
import app.reseam.patch.patch
import app.reseam.patch.point

private const val LIST = "Ljava/util/List;"

private val rows = SettingsRows()

@Suppress("unused")
val preferredCaptionLanguagePatch = patch(PREFERRED_CAPTION_LANGUAGE.title) {
    description(PREFERRED_CAPTION_LANGUAGE.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        morpheOrderPatch,
        sharedExtensionPatch,
        settingsPatch,
        versionCheckPatch,
        videoInformationPatch
    )

    settings(youtubeSettings) { rows.sections() }

    execute {
        if (!is_20_21_or_greater) {
            log.warn("\"Preferred caption language\" is not supported in this version. Use YouTube v20.21 or later.")
            return@execute
        }

        rows.addPreference(arrayOf("PREFERENCE_SCREEN: GENERAL", "SETTINGS: PREFERRED_CAPTION_LANGUAGE"))
        PREFERRED_CAPTION_LANGUAGE.markIncluded()

        val captionTrackInterface = PreferredCaptionLanguagePatch.CaptionTrackInterface.descriptor
        val tracksManagerInterface = PreferredCaptionLanguagePatch.CaptionTracksManagerInterface.descriptor
        val subtitleManagerInterface = PreferredCaptionLanguagePatch.SubtitleManagerInterface.descriptor

        // Add interfaces and helper methods to allow extension code to call obfuscated code.

        val trackClass: ClassTarget
        val languageCode: PointTarget
        val vssId: PointTarget
        if (is_21_02_or_greater) {
            trackClass = captionTrackClass
            languageCode = CaptionTrackIsDisableOptionFingerprintMatch1
            vssId = CaptionTrackIsAutoTranslatedFingerprintMatch0
        } else {
            trackClass = captionTrackLegacyClass
            languageCode = CaptionTrackIsDisableOptionLegacyFingerprintMatch1
            vssId = CaptionTrackIsAutoTranslatedLegacyFingerprintMatch0
        }

        trackClass.apply {
            /**
             * Field access or getter call of the matched instruction.
             */
            fun ClassTarget.addGetter(name: String, getter: PointTarget) {
                if (is_21_02_or_greater) {
                    val field = getter.field()
                    addMethod(name, "()Ljava/lang/String;") { returnValue(thisObject.field(field)) }
                } else {
                    val method = getter.callee()
                    addMethod(name, "()Ljava/lang/String;") { returnValue(thisObject.call(method)) }
                }
            }

            classDef.addInterface(captionTrackInterface)
            addGetter("patch_getLanguageCode", languageCode)
            addGetter("patch_getVssId", vssId)
        }

        // Source YouTube uses to translate captions of the current audio track,
        // or the default caption track of the current audio track.
        val captionTrackType = CaptionTrackBuilderBuildFingerprint.returnType
        val defaultSourceMethod = CaptionTracksManagerDefaultSourceFingerprint(captionTrackType)
        val metadataField = CaptionTracksManagerTranslationSourceFingerprintMatch0.field()
        val audioTrackField = CaptionTracksManagerTranslationSourceFingerprintMatch1.field()
        val sourceIndicesField = CaptionTracksManagerTranslationSourceFingerprintMatch5.field()
        val audioCaptionIndicesField = CaptionTracksManagerTranslationSourceFingerprintMatch8.field()
        val captionTracksField = CaptionTracksManagerTranslationSourceFingerprintMatch10.field()
        val convertMethod = CaptionTracksManagerTranslationSourceFingerprintMatch12.callee()

        val autoTranslateTracks = captionTracksManagerClass.run {
            classDef.addInterface(tracksManagerInterface)

            addMethod("patch_getCaptionTrackCount", "()I") {
                val metadata = thisObject.field(metadataField)
                whenNull(metadata) { returnValue(int(0)) }
                returnValue(metadata.field(captionTracksField).cast(LIST).size())
            }
            addMethod("patch_getCaptionTrack", "(I)$captionTrackInterface") {
                val track = thisObject.field(metadataField).field(captionTracksField).cast(LIST)[param(0)]
                returnValue(thisObject.call(convertMethod, track.cast(convertMethod.parameterTypes.single())))
            }
            addMethod("patch_getTranslationSourceIndices", "()$LIST") {
                returnValue(thisObject.field(metadataField).field(sourceIndicesField).cast(LIST))
            }
            addMethod("patch_getAudioCaptionIndices", "()$LIST") {
                val audioTrack = thisObject.field(audioTrackField)
                whenNull(audioTrack) { returnNull() }
                returnValue(audioTrack.field(audioCaptionIndicesField).cast(LIST))
            }
            addMethod("patch_getDefaultSource", "()$captionTrackInterface") {
                returnValue(thisObject.call(defaultSourceMethod))
            }
            addMethod("patch_getAutoTranslateTracks", "()$LIST") {
                returnValue(thisObject.call(CaptionTracksManagerAutoTranslateTracksFingerprint))
            }
        }

        defaultCaptionTrackClass.apply {
            val tracksManagerField = SubtitleManagerDirectTracksFingerprintMatch0(
                SubtitleManagerDirectTracksFingerprint(CaptionTracksManagerDirectTracksFingerprint.ref),
                CaptionTracksManagerDirectTracksFingerprint.ref,
            ).field()

            classDef.addInterface(subtitleManagerInterface)

            fun addTracksManagerGetter(name: String, returnType: String, getter: CodeScope.(ValueRef) -> ValueRef) =
                addMethod(name, "()$returnType") {
                    val tracksManager = thisObject.field(tracksManagerField)
                    whenNull(tracksManager) { returnNull() }
                    returnValue(getter(tracksManager))
                }

            addTracksManagerGetter("patch_getDirectCaptionTracks", LIST) {
                it.call(CaptionTracksManagerDirectTracksFingerprint)
            }
            addTracksManagerGetter("patch_getAllCaptionTracks", LIST) {
                PreferredCaptionLanguagePatch.getAllCaptionTracks(it.cast(tracksManagerInterface))
            }
            addTracksManagerGetter("patch_getAutoTranslateCaptionTracks", LIST) {
                it.call(autoTranslateTracks)
            }
            addTracksManagerGetter("patch_getCaptionTranslationSource", captionTrackInterface) {
                PreferredCaptionLanguagePatch.getTranslationSource(it.cast(tracksManagerInterface))
            }
            addTracksManagerGetter("patch_getCurrentAudioCaptionSource", captionTrackInterface) {
                it.call(defaultSourceMethod)
            }
        }

        // Override the default caption track.

        // Hook the call site and not the default track method itself,
        // so the subtitle manager instance is available.
        val trackType = DefaultCaptionTrackFingerprint.returnType

        preferredCaptionsTrackFingerprint.point { calls(DefaultCaptionTrackFingerprint) }
            .captureArgumentAs("subtitleManager", 0)
            .next { opcode(Opcode.MOVE_RESULT_OBJECT) }
            .captureAs("track")
            .after {
                capture("track").assign(
                    PreferredCaptionLanguagePatch.getPreferredCaptionTrack(
                        capture("subtitleManager").cast(subtitleManagerInterface),
                        capture("track").cast(captionTrackInterface),
                    ).cast(trackType)
                )
            }

        // Native selection of a track, used to apply a change of the bilingual captions toggle.
        if (is_21_10_or_greater) {
            val selector = CaptionSelectionFingerprint(SetSubtitleTrackFingerprint.ref)
            val reasonType = selector.parameterTypes[1]
            val defaultReason = captionDefaultSelectionFingerprintMatch2(
                captionDefaultSelectionFingerprint(reasonType),
                reasonType,
            ).field()

            subtitleManagerClass.addMethod(
                "patch_selectCaptionTrack",
                "($captionTrackInterface)V",
            ) {
                thisObject.call(selector, param(0).cast(trackType), staticField(defaultReason))
                returnVoid()
            }
        }

        SetSubtitleTrackFingerprint.before {
            param(0).assign(
                PreferredCaptionLanguagePatch.onSetSubtitleTrack(
                    thisObject.cast(subtitleManagerInterface),
                    param(0).cast(captionTrackInterface),
                    param(1),
                ).cast(trackType)
            )
        }

        onCreateHook(PreferredCaptionLanguagePatch.newVideoStarted)

        addInMorpheOrder(StartVideoInformerFingerprint, PreferredCaptionLanguagePatch.videoInformationLoaded) {
            StartVideoInformerFingerprint.before { PreferredCaptionLanguagePatch.videoInformationLoaded() }
        }
    }
}
