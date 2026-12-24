/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3592
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.interaction.copytext

import app.morphe.extension.youtube.patches.bindings.CopyTextPatch
import app.morphe.patches.shared.addInMorpheOrder
import app.morphe.patches.shared.morpheOrderPatch
import app.morphe.patches.shared.textcomponent.copytext.hookLithoSpannableString
import app.morphe.patches.shared.textcomponent.copytext.lithoSpannableStringPatch
import app.morphe.patches.shared.textcomponent.textComponentPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.patch.PatchList.COPY_TEXT
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.morphe.patches.youtube.video.information.videoInformationPatch
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.patch

private val rows = SettingsRows()

@Suppress("unused")
val copyTextPatch = patch(COPY_TEXT.title) {
    description(COPY_TEXT.summary)
    dependsOn(
        morpheOrderPatch,
        sharedExtensionPatch,
        settingsPatch,
        lithoSpannableStringPatch,
        textComponentPatch,
        videoInformationPatch
    )

    compatibleWith(COMPATIBILITY_YOUTUBE)

    settings(youtubeSettings) { rows.sections() }

    execute {
        rows.addPreference(arrayOf("PREFERENCE_SCREEN: GENERAL", "SETTINGS: COPY_TEXT"))
        COPY_TEXT.markIncluded()

        // Verify stubbed classes are not obfuscated.
        klass("Lcom/facebook/litho/TextContent;").classDef

        // The shown texts are recognized by the path of their component,
        // and the title can be auto-translated, so it is taken from the text that is drawn.
        hookLithoSpannableString(CopyTextPatch.onLithoTextLoaded)

        // The texts are drawn by Litho and have no view of their own,
        // so the host that draws them is found by its text when touched.
        addInMorpheOrder(ComponentHostDispatchTouchEventFingerprint, CopyTextPatch.onComponentHostTouch) {
            ComponentHostDispatchTouchEventFingerprint.before { CopyTextPatch.onComponentHostTouch(thisObject, param(0)) }
        }
    }
}
