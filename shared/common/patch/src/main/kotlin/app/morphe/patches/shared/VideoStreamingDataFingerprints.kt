/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2640
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.shared

import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.typeRef
import app.reseam.patch.method
import app.reseam.patch.point

private const val STREAMING_DATA = $$"Lcom/google/protos/youtube/api/innertube/StreamingDataOuterClass$StreamingData;"

val VideoStreamingDataToStringFingerprint = method("VideoStreamingDataToStringFingerprint") {
    name("toString")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Ljava/lang/String;")
    strings("VideoStreamingData(itags=")
}

internal val VideoStreamingDataConstructorFingerprint = method("VideoStreamingDataConstructorFingerprint") {
    inClass(classTarget("VideoStreamingDataToStringFingerprint class") { VideoStreamingDataToStringFingerprint.method.classDef })
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    accesses { owner(STREAMING_DATA) }
    accesses { type("Ljava/lang/String;") }
    opcode(Opcode.IGET_OBJECT, Opcode.NEW_INSTANCE)
    custom { instructions.any { it.opcode == Opcode.NEW_INSTANCE && it.typeRef == "Ljava/util/ArrayList;" } }
}

internal val VideoStreamingDataConstructorFingerprintMatch1 = VideoStreamingDataConstructorFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    field { owner(STREAMING_DATA) }
    then(within = ANYWHERE) {
        opcode(Opcode.IGET_OBJECT)
        field { owner(VideoStreamingDataConstructorFingerprint.owner); type("Ljava/lang/String;") }
    }
}
