/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/4149
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.general.autocaptions

import app.morphe.extension.youtube.patches.bindings.CaptionViewportPatch
import app.morphe.patches.youtube.utils.playertype.playerTypeHookPatch
import app.morphe.patches.youtube.utils.playservice.is_21_10_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.video.format.hookAdaptiveFormat
import app.morphe.patches.youtube.video.format.videoFormatPatch
import app.morphe.patches.youtube.video.videoid.hookVideoId
import app.morphe.patches.youtube.video.videoid.videoIdPatch
import app.reseam.patch.before
import app.reseam.patch.patch

/**
 * Keeps fullscreen captions proportional to the fitted video on near-square screens.
 */
internal val captionViewportPatch = patch {
    dependsOn(versionCheckPatch, videoFormatPatch, videoIdPatch, playerTypeHookPatch)

    execute {
        if (!is_21_10_or_greater) {
            return@execute
        }

        hookVideoId(CaptionViewportPatch.onVideoId)
        hookAdaptiveFormat(CaptionViewportPatch.onFormats)

        // Font size is calculated from the overlay size. Use the height of the fitted video instead.
        CaptionFontSizeFingerprint.before {
            param(2).assign(CaptionViewportPatch.normalizeHeight(thisObject, param(0), param(1), param(2)))
        }

        // All native font paths end at this setter, including overrides of the base formula.
        CaptionWindowFontSizeFingerprint.before {
            param(0).assign(CaptionViewportPatch.scaleFontSize(param(0)))
        }
    }
}
