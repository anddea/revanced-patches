package app.morphe.patches.shared.imageurl

import app.morphe.extension.shared.patches.bindings.BypassImageRegionRestrictionsPatch
import app.reseam.patch.ExtMethod
import app.reseam.patch.RunList
import app.reseam.patch.addMethod
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point

private class ImageUrlHook(val hook: ExtMethod, val highPriority: Boolean)

private val imageUrlHooks = RunList<ImageUrlHook>()

val imageUrlHookPatch = patch {
    afterDependents {
        val (highPriority, lowPriority) = imageUrlHooks.values.partition { it.highPriority }
        (highPriority.reversed() + lowPriority).forEach {
            messageDigestImageUrlFingerprint.before { param(0).assign(call(it.hook, param(0))) }
        }
    }
}

val cronetRequestImageUrlHookPatch = patch {
    dependsOn(imageUrlHookPatch)

    execute {
        // The URL is required for the failure callback hook, but the URL field is obfuscated.
        // Add a helper get method that returns the URL field.
        // The url is the only string field that is set inside the constructor.
        val urlField = requestFingerprint.point {
            opcode(Opcode.IPUT_OBJECT)
            field { type("Ljava/lang/String;") }
        }.field()

        klass(CRONET_URL_REQUEST_CLASS_DESCRIPTOR).addMethod(
            "getHookedUrl",
            "()Ljava/lang/String;",
            AccessFlags.PUBLIC,
        ) {
            returnValue(thisObject.field(urlField))
        }
    }
}

/**
 * @param highPriority If the hook should be called before all other hooks.
 */
fun addImageUrlHook(
    hook: ExtMethod = BypassImageRegionRestrictionsPatch.overrideImageURL,
    highPriority: Boolean = true
) = imageUrlHooks.add(ImageUrlHook(hook, highPriority))

/**
 * If a connection completed, which includes normal 200 responses but also includes
 * status 404 and other error like http responses.
 */
fun addImageUrlSuccessCallbackHook(hook: ExtMethod) =
    klass(onResponseStartedFingerprint.owner).method("onSucceeded").before { call(hook, param(0), param(1)) }

/**
 * If a connection outright failed to complete any connection.
 */
fun addImageUrlErrorCallbackHook(hook: ExtMethod) =
    klass(onResponseStartedFingerprint.owner).method("onFailed").before { call(hook, param(0), param(1), param(2)) }
