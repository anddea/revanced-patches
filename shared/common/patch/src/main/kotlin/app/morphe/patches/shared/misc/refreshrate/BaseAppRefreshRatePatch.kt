/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2695
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.shared.misc.refreshrate

import app.morphe.extension.shared.patches.bindings.BaseAppRefreshRatePatch
import app.morphe.extension.shared.settings.YouTubeSharedSettings
import app.morphe.extension.shared.settings.preference.bindings.AppRefreshRateDialog
import app.reseam.patch.PatchBuilder
import app.reseam.patch.PatchRuntime
import app.reseam.patch.alwaysReturn
import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.settings.StringRef
import app.reseam.patch.settings.onAction
import app.reseam.patch.settings.onEnabled
import app.reseam.patch.settings.onSummary

fun baseAppRefreshRatePatch(
    name: StringRef,
    description: StringRef,
    block: PatchBuilder.() -> Unit,
    executeBlock: PatchRuntime.() -> Unit = {},
) = patch(name) {
    description(description)

    block()

    execute {
        ActivityOnCreateFingerprint.forEach { before { BaseAppRefreshRatePatch.setActivityRefreshRate(thisObject) } }

        BaseAppRefreshRatePatch.isPatchIncluded.target.alwaysReturn(true)

        onAction(YouTubeSharedSettings.appRefreshRateDialog) { AppRefreshRateDialog.show(activity) }
        onSummary(YouTubeSharedSettings.appRefreshRateDialog) { returnValue(AppRefreshRateDialog.summary()) }
        onEnabled(YouTubeSharedSettings.appRefreshRateType) { returnValue(AppRefreshRateDialog.overridable()) }

        executeBlock()
    }
}
