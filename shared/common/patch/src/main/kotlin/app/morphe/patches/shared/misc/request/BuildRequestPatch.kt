/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.shared.misc.request

import app.morphe.extension.shared.innertube.utils.bindings.AuthUtils
import app.morphe.extension.shared.spoof.bindings.SpoofVideoStreamsPatch
import app.morphe.extension.youtube.patches.general.bindings.GeneralPatch
import app.morphe.extension.youtube.patches.general.bindings.TranscriptCookiePatch
import app.morphe.patches.shared.inMorpheOrder
import app.reseam.patch.CodeScope
import app.reseam.patch.ExtMethod
import app.reseam.patch.RunList
import app.reseam.patch.before
import app.reseam.patch.patch

private class RequestHook(val hook: ExtMethod, val code: CodeScope.() -> Unit)

private val requestHooks = RunList<RequestHook>()

private val morpheOrder = listOf(
    GeneralPatch.fixVideoActionBarHeaders,
    SpoofVideoStreamsPatch.fetchStreams,
    AuthUtils.setRequestHeaders,
    TranscriptCookiePatch.fixTranscriptRequestBody,
)

private val requestBuilder = BuildRequestFingerprintMatch0.captureArgumentAs("url", 1)

val buildRequestPatch = patch {
    afterDependents {
        requestHooks.values.inMorpheOrder(morpheOrder) { it.hook }.forEach { requestBuilder.before(it.code) }
    }
}

/**
 * Hooks an InnerTube request after its URL and headers have been assembled.
 *
 * Header hooks replace the map so callers can atomically update related values such as
 * cold-config data and its matching hash.
 */
fun hookBuildRequest(
    hook: ExtMethod,
    hookHeader: Boolean = false,
    includeBody: Boolean = false,
) = requestHooks.add(RequestHook(hook) {
    when {
        hookHeader -> param(1).assign(call(hook, capture("url"), param(1)))
        includeBody -> call(hook, capture("url"), param(1), param(2))
        else -> call(hook, capture("url"), param(1))
    }
})

fun hookBuildRequestBody(hook: ExtMethod) =
    requestHooks.add(RequestHook(hook) { param(2).assign(call(hook, capture("url"), param(2))) })
