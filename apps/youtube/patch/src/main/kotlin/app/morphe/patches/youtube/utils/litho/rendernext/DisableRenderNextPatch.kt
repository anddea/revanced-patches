/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.utils.litho.rendernext

import app.morphe.patches.youtube.utils.compatibility.Constants.YOUTUBE_PACKAGE_NAME
import app.morphe.patches.youtube.utils.playservice.is_20_29_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_47_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_30_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_35_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.reseam.patch.PointTarget
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.alwaysReturn
import app.reseam.patch.dex.Opcode
import app.reseam.patch.patch
import app.reseam.patch.point

/**
 * RenderNext (ElementsView) is a Google UI library alternative to Litho, enabled by some A/B tests.
 * Items rendered with it are not seen by the Litho filters and hooks, so it's always disabled.
 */
val disableRenderNextPatch = patch {
    dependsOn(versionCheckPatch)

    execute {
        // The Litho filter dependency is shared with YouTube Music in this project.
        if (manifest.packageName != YOUTUBE_PACKAGE_NAME) return@execute

        // Do not provide ElementsServices to the section list, required to convert Litho components.
        // The flag is inlined in 21.30+, so it's overridden only where the section list uses it.
        val renderNextFlag = (if (is_21_30_or_greater) {
            RenderNextPresentContextFeatureFlagFingerprint
        } else {
            RenderNextFeatureFlagFingerprint
        }).all.also { check(it.size < 2) { "RenderNext flag matched ${it.size} methods" } }
            .singleOrNull() ?: return@execute
        renderNextFlag.point { literal(RenderNextFlagLiteral) }.overrideNextResult()

        // Do not present elements with RenderNext, even if the server enables it.
        // An element is RenderNext if the enablement check of its proto
        // or the RenderNext field of its config is true.
        val configRenderNextField = getRenderNextConfigFieldFingerprint(RenderNextEnablementCheckFingerprint.ref).all
            .map { getRenderNextConfigFieldFingerprintMatch0(it).field().ref }
            .distinct()
            .single()
        RenderNextEnablementCheckFingerprint.alwaysReturn(false)

        // Every read of the config field decides if an element is RenderNext.
        getRenderNextConfigFieldReadFingerprintMatch0(configRenderNextField).forEach { overrideResult() }

        if (is_20_29_or_greater) {
            // Do not convert Litho components to RenderNext.
            RenderNextTemplateCheckFingerprint.alwaysReturn(false)
        }

        if (is_21_35_or_greater) {
            // Do not open the Home with the page fragment, which renders the whole page with RenderNext
            // if the server sends it as an element. The Home is opened with the browse fragment instead.
            PageFragmentRouteFingerprintMatch1.overrideNextResult()
        }

        if (is_20_47_or_greater) {
            // Safeguard: always present elements with Litho, even if they are RenderNext elements.
            HybridElementPresenterFingerprintMatch0.overrideResult()
        }
    }
}

/** Overrides the result read by the first `move-result` after the point with false. */
private fun PointTarget.overrideNextResult() = next { opcode(Opcode.MOVE_RESULT) }.overrideResult()

/** Overrides the value the instruction at the point writes with false. */
private fun PointTarget.overrideResult() =
    captureAs("renderNext", Type.Boolean).after { capture("renderNext").assign(bool(false)) }
