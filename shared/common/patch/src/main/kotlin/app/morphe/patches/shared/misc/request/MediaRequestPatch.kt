/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/4316
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.shared.misc.request

import app.morphe.extension.shared.patches.bindings.MediaHttpHeader
import app.morphe.extension.shared.patches.bindings.MediaHttpRequest
import app.reseam.patch.ClassTarget
import app.reseam.patch.ExtMethod
import app.reseam.patch.FieldTarget
import app.reseam.patch.addMethod
import app.reseam.patch.before
import app.reseam.patch.fieldOfType
import app.reseam.patch.klass
import app.reseam.patch.patch

private const val ARRAY_LIST = "Ljava/util/ArrayList;"

private fun ClassTarget.addGetter(methodName: String, field: FieldTarget) =
    addMethod(methodName, "()${field.type}") { returnValue(thisObject.field(field)) }

/**
 * Lets the extension read the media requests that native code starts, and replace them.
 */
internal val mediaRequestPatch = patch {
    execute {
        klass(HTTP_REQUEST_CLASS_TYPE).apply {
            classDef.addInterface(MediaHttpRequest.descriptor)

            // Each field of the request has its own type.
            val bodyField = fieldOfType("[B")
            val headersField = fieldOfType(ARRAY_LIST)

            addGetter("patch_getUrl", fieldOfType("Ljava/lang/String;"))
            addGetter("patch_getBody", bodyField)
            addGetter("patch_getHeaders", headersField)

            val constructor = HttpRequestConstructorFingerprint
            addMethod("patch_withBodyAndHeaders", "([B$ARRAY_LIST)${MediaHttpRequest.descriptor}") {
                val arguments = constructor.parameterTypes.map { type ->
                    when (type) {
                        bodyField.type -> param(0)
                        headersField.type -> param(1)
                        else -> thisObject.field(fieldOfType(type))
                    }
                }
                returnValue(newInstance(descriptor, constructor.proto, *arguments.toTypedArray()))
            }
        }

        klass(HTTP_HEADER_CLASS_TYPE).apply {
            classDef.addInterface(MediaHttpHeader.descriptor)

            addGetter("patch_getName", HttpHeaderConstructorFingerprintMatch0.field())
            addGetter("patch_getValue", HttpHeaderConstructorFingerprintMatch1.field())
        }
    }
}

/**
 * Calls the extension when native code starts a media request.
 *
 * @param hook Static method that takes the request and the callbacks of the request.
 * @param replacesRequest If the method returns the request to start instead,
 *                        which can be a copy made by the extension.
 */
internal fun hookMediaRequest(hook: ExtMethod, replacesRequest: Boolean = false) =
    NetFetchStartFetchTaskFingerprint.before {
        if (replacesRequest) {
            param(0).assign(call(hook, param(0), param(1)).cast(HTTP_REQUEST_CLASS_TYPE))
        } else {
            call(hook, param(0), param(1))
        }
    }

/**
 * Calls the extension with each chunk of a media response, before native code reads it.
 *
 * @param hook Static method that takes the callbacks of the request and the chunk.
 */
internal fun hookMediaResponseChunk(hook: ExtMethod) =
    NetFetchResponseChunkFingerprint.before { call(hook, thisObject, param(0)) }
