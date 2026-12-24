/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.utils.litho.rendernext

import app.morphe.patches.shared.ANYWHERE
import app.reseam.patch.MethodTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.typeRef
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.types.FieldRef
import app.reseam.patch.types.MethodRef

internal const val RenderNextFlagLiteral = 45661418L

/**
 * Getter of the RenderNext flag.
 * Until 21.29 it's also used to provide ElementsServices to the present context of the section list,
 * 21.30+ it's used only to convert Litho components to RenderNext.
 */
internal val RenderNextFeatureFlagFingerprint = methods("RenderNextFeatureFlagFingerprint") {
    returns("Z")
    params()
    literals(RenderNextFlagLiteral)
}

/**
 * Provides ElementsServices to the section list, if the RenderNext flag is enabled.
 * 21.30+ the flag is inlined here instead of using [RenderNextFeatureFlagFingerprint].
 */
internal val RenderNextPresentContextFeatureFlagFingerprint = methods("RenderNextPresentContextFeatureFlagFingerprint") {
    literals(RenderNextFlagLiteral)
    opcode(Opcode.CHECK_CAST)
    custom {
        instructions.any {
            it.opcode == Opcode.CHECK_CAST &&
                    it.typeRef == "Lcom/google/android/libraries/multiplatform/elements/ElementsServices;"
        }
    }
}

/**
 * Presents an element with RenderNext if it's a RenderNext element, otherwise with Litho.
 */
internal val HybridElementPresenterFingerprint = method("HybridElementPresenterFingerprint") {
    returns("V")
    // RenderNext element check.
    opcode(Opcode.INSTANCE_OF)
    strings("HybridElementPresenter: ElementsServices not provided through builder or PresentContext.")
}

internal val HybridElementPresenterFingerprintMatch0 = HybridElementPresenterFingerprint.point {
    opcode(Opcode.INSTANCE_OF)
}

/**
 * Reads the enable_rendernext field of an Element proto, set by the server.
 * If true, the element is presented with an ElementsView instead of Litho.
 */
internal val RenderNextEnablementCheckFingerprint = method("RenderNextEnablementCheckFingerprint") {
    returns("Z")
    strings("Failed to read Element proto passed in to RenderNextEnablementCheck: ")
}

/**
 * Callers of the enablement check, that decide if an element is RenderNext.
 * The first boolean they read is the RenderNext field of the element config, set by the server.
 */
internal fun getRenderNextConfigFieldFingerprint(enablementCheck: MethodRef) = methods("getRenderNextConfigFieldFingerprint") {
    calls(enablementCheck)
    accesses { type("Z") }
    opcode(Opcode.IGET_BOOLEAN)
}

internal fun getRenderNextConfigFieldFingerprintMatch0(fingerprint: MethodTarget) = fingerprint.point {
    opcode(Opcode.IGET_BOOLEAN)
    field { type("Z") }
}

/**
 * Reads the RenderNext field of the element config.
 */
private fun getRenderNextConfigFieldReadFingerprint(configField: FieldRef) = methods("getRenderNextConfigFieldReadFingerprint") {
    accesses { owner(configField.definingClass); name(configField.name); type(configField.fieldType) }
    opcode(Opcode.IGET_BOOLEAN)
}

internal fun getRenderNextConfigFieldReadFingerprintMatch0(configField: FieldRef) =
    getRenderNextConfigFieldReadFingerprint(configField).points {
        opcode(Opcode.IGET_BOOLEAN)
        field { owner(configField.definingClass); name(configField.name); type(configField.fieldType) }
    }

/**
 * Checks if a component identifier is in the comma separated list of the flag 45661551
 * ("template" or "parentTemplate:template"). If true, the Litho component is converted to RenderNext.
 */
internal val RenderNextTemplateCheckFingerprint = method("RenderNextTemplateCheckFingerprint") {
    flags(AccessFlags.STATIC)
    returns("Z")
    paramCount(3)
    param(1, "Ljava/lang/String;")
    param(2, "Ljava/lang/String;")
    literals(58)
    calls { owner("Ljava/lang/String;"); name("indexOf"); params("I"); returns("I") }
    calls { owner("Ljava/lang/String;"); name("substring"); params("I", "I"); returns("Ljava/lang/String;") }
    custom {
        info.accessFlags.toInt() == AccessFlags.STATIC &&
                parameterTypes[0].startsWith("L")
    }
}

/**
 * Opens the Home browse with the page fragment if the client flag 1073830434 is enabled, on phones.
 * The page fragment renders the whole page with RenderNext (ElementsPageHost) when the server sends
 * the page as an element instead of a section list.
 */
internal val PageFragmentRouteFingerprint = method("PageFragmentRouteFingerprint") {
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramCount(4)
    param(1, "Z")
    param(2, "Z")
    param(3, "Z")
    strings("top_level_browse_pane")
    literals(1073830434L)
    calls { params("I"); returns("Z") }
    opcode(Opcode.MOVE_RESULT)
    custom {
        info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) &&
                returnType.startsWith("L") &&
                parameterTypes[0].startsWith("L")
    }
}

internal val PageFragmentRouteFingerprintMatch1 = PageFragmentRouteFingerprint.point {
    string("top_level_browse_pane")
    then(within = ANYWHERE) { literal(1073830434L) }
    then(within = 5) { invoke(Opcode.INVOKE_INTERFACE) { params("I"); returns("Z") } }
    then { opcode(Opcode.MOVE_RESULT) }
}.previous { literal(1073830434L) }
