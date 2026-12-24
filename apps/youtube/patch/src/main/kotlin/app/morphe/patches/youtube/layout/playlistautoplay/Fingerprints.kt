/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2628
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.layout.playlistautoplay

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.classTarget
import app.reseam.patch.method
import app.reseam.patch.methods

internal val NavigationIntentEnumFingerprint = method("NavigationIntentEnumFingerprint") {
    exactFlags(AccessFlags.STATIC or AccessFlags.CONSTRUCTOR)
    strings("NEXT", "PREVIOUS", "AUTOPLAY", "AUTONAV", "JUMP")
    opcode(Opcode.RETURN_VOID)
    custom { classDef.methods.any { it.name == "<init>" && it.parameterTypes.size > 2 } }
}

private val NavigationIntentWrapperConstructorFingerprint = method("NavigationIntentWrapperConstructorFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    hasParam(NavigationIntentEnumFingerprint.owner)
    paramsLike(NavigationIntentEnumFingerprint.owner, "L", "L")
}

/** Holds the navigation intent of a playback request. */
internal val navigationIntentWrapperClass = classTarget("NavigationIntentWrapperConstructorFingerprint class") {
    NavigationIntentWrapperConstructorFingerprint.method.classDef
}

/**
 * Handles a playback request, in a class that also maps the request to a number.
 * 21.39 adds a handler that only passes the request on to another one, which is hooked itself.
 */
internal val navigationIntentHandlerFingerprint = methods("navigationIntentHandlerFingerprint") {
    returns("V")
    params(navigationIntentWrapperClass.descriptor)
    custom {
        val wrapper = navigationIntentWrapperClass.descriptor
        instructionCount > 0 &&
                instructions.none { it.methodRef?.let { call -> call.returnType == "V" && call.parameterTypes == listOf(wrapper) } == true } &&
                classDef.methods.any { sibling ->
                    sibling.instructionCount > 0 && sibling.info.proto == "($wrapper)I"
                }
    }
}
