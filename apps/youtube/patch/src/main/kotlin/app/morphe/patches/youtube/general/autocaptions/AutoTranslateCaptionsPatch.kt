/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3566
 * https://github.com/MorpheApp/morphe-patches/pull/3754
 * Adapted from https://github.com/itolkien/morphe-universal-captions
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.general.autocaptions

import app.morphe.extension.youtube.patches.bindings.AutoTranslateCaptionsPatch
import app.morphe.extension.youtube.patches.bindings.PreferredCaptionLanguagePatch
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.playservice.is_20_21_or_greater
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.addMethod
import app.reseam.patch.dex.Opcode
import app.reseam.patch.after
import app.reseam.patch.klass
import app.reseam.patch.patch
import app.reseam.patch.point

private val rows = SettingsRows()

internal val autoTranslateCaptionsPatch = patch {
    dependsOn(
        sharedExtensionPatch,
        settingsPatch,
        preferredCaptionLanguagePatch
    )

    settings(youtubeSettings) { rows.sections() }

    execute {
        if (!is_20_21_or_greater) return@execute

        rows.addPreference(arrayOf("PREFERENCE_SCREEN: GENERAL", "SETTINGS: AUTO_TRANSLATE_ADDITIONAL_LANGUAGES"))

        val captionTrackInterface = AutoTranslateCaptionsPatch.CaptionTrackInterface.descriptor
        val tracksManagerInterface = PreferredCaptionLanguagePatch.CaptionTracksManagerInterface.descriptor

        val labelField = CaptionTrackBuilderBuildFingerprintMatch0.field()
        val urlField = CaptionTracksManagerAutoTranslateTracksFingerprintMatch0.field()

        val setLanguageCodeMethod = CaptionTrackBuilderSetterFingerprint("Null languageCode")
        val setUrlMethod = CaptionTrackBuilderSetterFingerprint("Null url")
        val setVssIdMethod = CaptionTrackBuilderSetterFingerprint("Null vssId")

        // Add interface and helper methods to allow extension code to call obfuscated code.
        klass(CaptionTrackBuilderBuildFingerprint.returnType).apply {
            classDef.addInterface(captionTrackInterface)

            // 20.x tracks are an abstract class, and the url field is in the subclass.
            addMethod("patch_getUrl", "()Ljava/lang/String;") {
                returnValue(thisObject.cast(urlField.owner).field(urlField))
            }

            addMethod(
                "patch_copyTranslation",
                "(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/CharSequence;)$captionTrackInterface",
            ) {
                val builder = newInstance(
                    captionTrackBuilderClass.descriptor,
                    CaptionTrackBuilderCopyConstructorFingerprint.proto,
                    thisObject,
                )
                builder.call(setLanguageCodeMethod, param(0))
                builder.call(setUrlMethod, param(1))
                builder.call(setVssIdMethod, param(2))
                builder.set(labelField, param(3))
                returnValue(builder.call(CaptionTrackBuilderBuildFingerprint))
            }
        }

        // Keep both original getters intact. The adapter calls them once and cannot call itself.
        // Replaces the plain getter added by the preferred caption language patch.
        val adapter = captionTracksManagerClass.addMethod("patch_getAutoTranslateTracks", "()Ljava/util/List;") {
            returnValue(
                AutoTranslateCaptionsPatch.restoreTranslationTracks(
                    thisObject.call(CaptionTracksManagerAutoTranslateTracksFingerprint),
                    thisObject.call(CaptionTracksManagerDirectTracksFingerprint),
                    PreferredCaptionLanguagePatch.getTranslationSource(thisObject.cast(tracksManagerInterface)),
                )
            )
        }

        // Route the UI getter and the existing preferred-language interface getter through it.
        val autoTracks = CaptionTracksManagerAutoTranslateTracksFingerprint.ref
        val autoTracksCalls = AutoTranslateTracksCallFingerprintMatch0(AutoTranslateTracksCallFingerprint(autoTracks), autoTracks).all
        check(autoTracksCalls.isNotEmpty()) { "No calls of the auto-translate tracks getter" }
        autoTracksCalls.forEach { it.method.method.replaceMethodCall(it.index, adapter.ref) }

        // Reuse YouTube's localized option factory and preserve its remaining native checks.
        // The count is read after the direct tracks are added to the returned list.
        CaptionTracksManagerTranslationCountFingerprint.point {
            invokeVirtual { owner("Ljava/util/ArrayList;"); name("add") }
        }.captureArgumentAs("tracks", 0, "Ljava/util/List;")
            .next {
                invoke { name("size"); params(); returns("I") }
                then { opcode(Opcode.MOVE_RESULT) }
                then { opcode(Opcode.IF_LEZ) }
                then {
                    opcode(Opcode.IGET_BOOLEAN)
                    field { owner(CaptionTracksManagerTranslationCountFingerprint.owner); type("Z") }
                }
                then { opcode(Opcode.IF_NEZ) }
            }
            .previous { opcode(Opcode.MOVE_RESULT) }
            .captureAs("count")
            .after {
                capture("count").assign(
                    AutoTranslateCaptionsPatch.getTranslationCount(
                        capture("count"),
                        capture("tracks"),
                        PreferredCaptionLanguagePatch.getTranslationSource(thisObject.cast(tracksManagerInterface)),
                    )
                )
            }

        CaptionTracksManagerAutoTranslateTracksFingerprint.after {
            returnValue(AutoTranslateCaptionsPatch.addTranslationLanguages(result))
        }
    }
}
