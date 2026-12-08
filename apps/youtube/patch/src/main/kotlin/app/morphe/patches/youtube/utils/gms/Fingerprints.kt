/*
 * Portions of this file are ported from Morphe:
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 *
 * Modified by lavinhoque33, 2026-10-21.
 */

package app.morphe.patches.youtube.utils.gms

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.youtube.utils.resourceid.icOfflineNoContentUpsideDown
import app.morphe.patches.youtube.utils.resourceid.offlineNoContentBodyTextNotOfflineEligible
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points

internal val SpecificNetworkErrorViewControllerFingerprint = methods("SpecificNetworkErrorViewControllerFingerprint") {
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    literals(offlineNoContentBodyTextNotOfflineEligible)
    calls { name("getString"); returns("Ljava/lang/String;") }
    opcode(Opcode.MOVE_RESULT_OBJECT)
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}

internal val SpecificNetworkErrorViewControllerFingerprintMatch2 = SpecificNetworkErrorViewControllerFingerprint.points {
    literal(offlineNoContentBodyTextNotOfflineEligible)
    then(within = ANYWHERE) {
        where { methodRef?.let { it.name == "getString" && it.returnType == "Ljava/lang/String;" } == true }
    }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
}

// It's not clear if this second class is ever used and it may be dead code,
// but it the layout image / text is identical to the network error fingerprint above.
internal val LoadingFrameLayoutControllerFingerprint = method("LoadingFrameLayoutControllerFingerprint") {
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    // YouTube 21.39 changed the single parameter from an object to a boolean (`qzf.a(Z)V`).
    paramCount(1)
    literals(icOfflineNoContentUpsideDown, offlineNoContentBodyTextNotOfflineEligible)
    calls { name("getString"); returns("Ljava/lang/String;") }
    opcode(Opcode.MOVE_RESULT_OBJECT)
    custom {
        info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) &&
                parameterTypes.first().let { it.startsWith("L") || it == "Z" }
    }
}

internal val GmsDeviceComplianceCheckFingerprint = method("GmsDeviceComplianceCheckFingerprint") {
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramCount(1) // Rx single emitter.
    strings("failsafe_enable_gms_device_compliance_check")
    // GServices lookup of the flag above.
    calls { params("Ljava/lang/String;"); returns("Z") }
    // Emits false and returns when the check is turned off.
    calls { params("Ljava/lang/Object;"); returns("V") }
    custom {
        info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) &&
                parameterTypes[0].startsWith("L")
    }
}

internal val GmsDeviceComplianceCheckFingerprintMatch2 = GmsDeviceComplianceCheckFingerprint.point {
    string("failsafe_enable_gms_device_compliance_check")
    then(within = ANYWHERE) {
        where { methodRef?.let { it.parameterTypes == listOf("Ljava/lang/String;") && it.returnType == "Z" } == true }
    }
    then(within = ANYWHERE) {
        invoke(Opcode.INVOKE_VIRTUAL) { params("Ljava/lang/Object;"); returns("V") }
    }
}

/**
 * Asks GmsCore if the account has a capability, such as being a supervised account.
 */
internal val AccountHasCapabilitiesFingerprint = method("AccountHasCapabilitiesFingerprint") {
    returns("Ljava/lang/Integer;")
    params("Landroid/accounts/Account;", "[Ljava/lang/String;")
    strings("This call can involve network request. It is unsafe to call from main thread.")
}

// Morphe #5743. The SDK client initializes CastContext from its Context and Executor fields.
internal val castSdkClient = method("Cast SDK client") { strings("Error fetching CastContext.") }
internal val initializeCastSdkClient = method("Initialize Cast SDK client") {
    inClass(app.reseam.patch.klass(castSdkClient.owner)); returns("V"); params()
    calls { params("Landroid/content/Context;", "Ljava/util/concurrent/Executor;") }
}
