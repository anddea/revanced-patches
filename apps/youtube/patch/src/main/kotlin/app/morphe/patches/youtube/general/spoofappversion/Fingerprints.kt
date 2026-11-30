/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 *
 * Modified by lavinhoque33, 2026-10-21.
 */

package app.morphe.patches.youtube.general.spoofappversion

import app.morphe.patches.shared.CLIENT_INFO_CLASS_DESCRIPTOR
import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.youtube.utils.seekbarFingerprint
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.opcode
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point

/** Matches both seekbar touch-target registration methods, without relying on obfuscated names. */
internal val SeekbarTouchTargetRegistrationFingerprint = methods("SeekbarTouchTargetRegistrationFingerprint") {
    inClass(classTarget("seekbarFingerprint class") { seekbarFingerprint.method.classDef })
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("Landroid/view/View;")
    calls { owner("Ljava/util/IdentityHashMap;"); name("containsKey") }
    calls { owner("Ljava/util/IdentityHashMap;"); name("put") }
}

internal val ShortsBoldIconsPrimaryFeatureFlagFingerprint = method("ShortsBoldIconsPrimaryFeatureFlagFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Z")
    params()
    literals(45632000L)
}

internal val ShortsBoldIconsPrimaryFeatureFlagFingerprintMatch0 =
    ShortsBoldIconsPrimaryFeatureFlagFingerprint.point { literal(45632000L) }

internal val ShortsBoldIconsSecondaryFeatureFlagFingerprint = method("ShortsBoldIconsSecondaryFeatureFlagFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Z")
    params()
    literals(45632045L)
}

internal val ShortsBoldIconsSecondaryFeatureFlagFingerprintMatch0 =
    ShortsBoldIconsSecondaryFeatureFlagFingerprint.point { literal(45632045L) }

internal val BuildDummyClientContextBodyFingerprint = method("BuildDummyClientContextBodyFingerprint") {
    accesses { name("instance") }
    strings("10.29")
    accesses { owner(CLIENT_INFO_CLASS_DESCRIPTOR); type("Ljava/lang/String;") }
    accesses { type(CLIENT_INFO_CLASS_DESCRIPTOR) }
    opcode(Opcode.IGET_OBJECT, Opcode.IPUT_OBJECT)
}

internal val BuildDummyClientContextBodyFingerprintMatch2 = BuildDummyClientContextBodyFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    field { name("instance") }
    then(within = 11) { string("10.29") }
    then {
        opcode(Opcode.IPUT_OBJECT)
        field { owner(CLIENT_INFO_CLASS_DESCRIPTOR); type("Ljava/lang/String;") }
    }
}

internal val BuildDummyClientContextBodyFingerprintMatch0 = BuildDummyClientContextBodyFingerprintMatch2
    .previous { string("10.29") }
    .previous {
        opcode(Opcode.IGET_OBJECT)
        field { name("instance") }
    }

internal val BuildDummyClientContextBodyFingerprintMatch3 = BuildDummyClientContextBodyFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    field { name("instance") }
    then(within = 11) { string("10.29") }
    then {
        opcode(Opcode.IPUT_OBJECT)
        field { owner(CLIENT_INFO_CLASS_DESCRIPTOR); type("Ljava/lang/String;") }
    }
    then(within = ANYWHERE) {
        opcode(Opcode.IPUT_OBJECT)
        field { type(CLIENT_INFO_CLASS_DESCRIPTOR) }
    }
}

internal val ReelCreateItemsEndpointConstructorFingerprint = methods("ReelCreateItemsEndpointConstructorFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    returns("V")
    strings("reel/create_reel_items")
}

internal val ReelItemWatchEndpointConstructorFingerprint = methods("ReelItemWatchEndpointConstructorFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    returns("V")
    strings("reel/reel_item_watch")
}

internal val ReelWatchSequenceEndpointConstructorFingerprint = methods("ReelWatchSequenceEndpointConstructorFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    returns("V")
    strings("reel/reel_watch_sequence")
}

internal val GetWatchEndpointConstructorPrimaryFingerprint = methods("GetWatchEndpointConstructorPrimaryFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    returns("V")
    strings("get_watch")
    custom { classDef.fields.any { it.fieldType == "Ljava/util/function/Consumer;" } }
}

internal val GetWatchEndpointConstructorSecondaryFingerprint = methods("GetWatchEndpointConstructorSecondaryFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    returns("V")
    strings("get_watch")
    custom { classDef.fields.none { it.fieldType == "Ljava/util/function/Consumer;" } }
}

internal val NextEndpointParentFingerprint = methods("NextEndpointParentFingerprint") {
    returns("Ljava/lang/String;")
    strings("watchNextType")
}
