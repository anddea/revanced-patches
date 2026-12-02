package app.morphe.patches.shared.extension

import app.morphe.extension.shared.patches.bindings.PatchStatus
import app.morphe.extension.shared.utils.bindings.Utils
import app.reseam.patch.MethodTarget
import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.replace

fun sharedExtensionPatch(
    vararg hooks: ExtensionHook,
) = patch {
    execute {
        hooks.forEach { it.install() }
    }

    afterDependents {
        val patchedTime = System.currentTimeMillis()
        PatchStatus.PatchedTime.target.replace { returnValue(long(patchedTime)) }
    }
}

/** Hands the app's context to the extension at the start of [target], with the method's `this`. */
class ExtensionHook internal constructor(val target: MethodTarget) {
    internal fun install() = target.before { Utils.setContext(thisObject) }
}

fun extensionHook(fingerprint: MethodTarget) = ExtensionHook(fingerprint)
