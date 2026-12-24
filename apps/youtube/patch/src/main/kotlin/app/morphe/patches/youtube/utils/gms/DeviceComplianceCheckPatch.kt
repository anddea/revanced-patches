/*
 * Portions of this file are ported from Morphe:
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.utils.gms

import app.reseam.patch.before
import app.reseam.patch.dex.methodRef
import app.reseam.patch.field
import app.reseam.patch.patch

/**
 * Prevents GmsCore's failed device-compliance result from opening the uncertified-device screen.
 */
internal val deviceComplianceCheckPatch = patch {
    execute {
        // GmsCore answering "not compliant" sends the app to the background and opens
        // UncertifiedDeviceActivity. A failed check already emits false, so do the same.
        val emitter = GmsDeviceComplianceCheckFingerprintMatch2.instruction.methodRef!!
        val booleanFalse = field("Ljava/lang/Boolean;", "FALSE", "Ljava/lang/Boolean;")
        GmsDeviceComplianceCheckFingerprint.before {
            param(0).callVirtual(emitter.definingClass, emitter.name, emitter.proto, staticField(booleanFalse))
            returnVoid()
        }
    }
}
