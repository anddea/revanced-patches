package app.morphe.patches.youtube.utils.extension.hooks

import app.morphe.patches.shared.extension.extensionHook
import app.reseam.patch.method
import app.reseam.patch.methodTarget
import app.reseam.patch.methods

private val applicationInitLegacy = methods("applicationInitHook legacy") {
    name("onCreate")
    params()
    returns("V")
    strings("Application creation", "Application.onCreate")
}

// YouTube 21.51+ moves the trace strings out of Application.onCreate() into a non-Context helper (Lcj;->bo()).
private val applicationInit2151 = method("applicationInitHook 21.51+") {
    name("onCreate")
    params()
    returns("V")
    strings("elements", "cfg")
}

/**
 * Hooks the context when the app is launched as a regular application (and is not an embedded video playback).
 */
// Extension context is the Application itself.
internal val applicationInitHook = extensionHook(
    fingerprint = methodTarget("applicationInitHook") {
        applicationInitLegacy.all.singleOrNull()?.method ?: applicationInit2151.method
    }
)
