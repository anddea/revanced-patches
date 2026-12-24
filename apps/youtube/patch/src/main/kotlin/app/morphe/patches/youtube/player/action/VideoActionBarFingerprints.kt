/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.player.action

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.reseam.patch.MethodTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.typeRef
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point

internal val RelatedItemSectionFingerprint = method("RelatedItemSectionFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    returns("Z")
    paramsLike("L")
    opcode(Opcode.AND_INT_LIT8, Opcode.IGET_OBJECT)
    accesses { type("Ljava/lang/String;") }
    strings("related-items")
}

internal val RelatedItemSectionFingerprintMatch1 = RelatedItemSectionFingerprint.point {
    opcode(Opcode.AND_INT_LIT8)
    then(within = ANYWHERE) {
        opcode(Opcode.IGET_OBJECT)
        field { type("Ljava/lang/String;") }
    }
    then(within = 4) { string("related-items") }
}.previous {
    opcode(Opcode.IGET_OBJECT)
    field { type("Ljava/lang/String;") }
}

internal val WatchNextResponseModelClassResolverFingerprint = method("WatchNextResponseModelClassResolverFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params()
    strings("Request being made from non-critical thread")
    calls { owner("Lcom/google/common/util/concurrent/ListenableFuture;"); name("get"); params(); returns("Ljava/lang/Object;") }
    opcode(Opcode.CHECK_CAST)
}

internal val WatchNextResponseModelClassResolverFingerprintMatch2 = WatchNextResponseModelClassResolverFingerprint.point {
    string("Request being made from non-critical thread")
    then(within = ANYWHERE) {
        invokeInterface { owner("Lcom/google/common/util/concurrent/ListenableFuture;"); name("get"); params(); returns("Ljava/lang/Object;") }
    }
    then(within = 4) { opcode(Opcode.CHECK_CAST) }
}

/**
 * The method of the watch next response model that reads the sections of the watch page.
 * The first instruction match is the field of the sections, and the last one is the
 * item section renderer field of the section class.
 */
internal fun watchNextResultsFingerprint(
    sectionsType: String,
    resultsClass: String,
) = method("watchNextResultsFingerprint") {
    inClass(klass(WatchNextResponseModelClassResolverFingerprintMatch2.instruction.typeRef!!))
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    returns("V")
    params(resultsClass)
    opcode(Opcode.IGET_OBJECT)
    accesses { owner(resultsClass); type(sectionsType) }
    calls { name("iterator") }
    accesses { type(RelatedItemSectionFingerprintMatch1.instruction.fieldRef!!.definingClass) }
}

internal fun watchNextResultsFingerprintMatch0(fingerprint: MethodTarget, sectionsType: String, resultsClass: String) =
    fingerprint.point {
        opcode(Opcode.IGET_OBJECT)
        field { owner(resultsClass); type(sectionsType) }
        then { invokeInterface { name("iterator") } }
    }.previous {
        opcode(Opcode.IGET_OBJECT)
        field { owner(resultsClass); type(sectionsType) }
    }

internal fun watchNextResultsFingerprintMatch2(fingerprint: MethodTarget, sectionsType: String, resultsClass: String) =
    fingerprint.point {
        opcode(Opcode.IGET_OBJECT)
        field { owner(resultsClass); type(sectionsType) }
        then { invokeInterface { name("iterator") } }
        then(within = ANYWHERE) {
            opcode(Opcode.IGET_OBJECT)
            field { type(RelatedItemSectionFingerprintMatch1.instruction.fieldRef!!.definingClass) }
        }
    }
