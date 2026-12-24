/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3566
 * https://github.com/MorpheApp/morphe-patches/pull/3837
 * https://github.com/MorpheApp/morphe-patches/pull/3891
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.general.autocaptions

import app.morphe.extension.youtube.patches.bindings.TranslatedCaptionPensPatch
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.playservice.is_20_21_or_greater
import app.reseam.patch.addMethod
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.patch

/**
 * Auto-translated captions keep the pen (text style) ids of the original track, but the translated
 * text no longer lines up with the original segments. Channels that style their captions
 * (such as using an invisible pen for padding characters) can end up with the entire translated
 * line drawn with an invisible or black pen, so only the caption background is shown.
 *
 * Ignore all pens of auto-translated tracks so the translation uses the user caption style.
 */
internal val translatedCaptionPensPatch = patch {
    // Adds the caption track interface.
    dependsOn(sharedExtensionPatch, preferredCaptionLanguagePatch)

    execute {
        if (!is_20_21_or_greater) return@execute

        // Track whether the caption track that is parsed is auto-translated.
        // The track is set from the request being parsed and not from the last requested url,
        // because cached tracks are parsed without a new request.
        val trackField = CaptionFileParserFingerprintMatch1.field("captionRequestTrackField")
        val requestClass = klass(trackField.owner)
        requestClass.classDef.addInterface(TranslatedCaptionPensPatch.CaptionRequestInterface.descriptor)
        requestClass.addMethod("patch_getCaptionTrack", "()Ljava/lang/Object;") {
            returnValue(thisObject.field(trackField))
        }

        CaptionFileParserFingerprint.before { TranslatedCaptionPensPatch.setParsedRequest(param(0)) }

        val requestField = RequestResponseParserFingerprintMatch2.field("responseRequestField")
        RequestResponseParserFingerprint.before {
            TranslatedCaptionPensPatch.setParsedRequest(thisObject.field(requestField))
        }

        // Translated automatic captions can have orphan line break events,
        // and stable caption blocks use the source timing of automatic captions.
        CaptionFileParserFingerprintMatch4.callee().before {
            param(0).assign(TranslatedCaptionPensPatch.repairInput(param(0)))
        }

        // Every pen lookup of the timed text parser (<pen>, <p> and <s> elements) uses the same method.
        TimedTextSegmentElementFingerprintMatch2.callee().before {
            param(0).assign(TranslatedCaptionPensPatch.getPenId(param(0)))
        }
    }
}
