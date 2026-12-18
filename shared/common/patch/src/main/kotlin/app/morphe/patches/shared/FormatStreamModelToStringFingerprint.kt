/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.shared

import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.method
import app.reseam.patch.point

val FormatStreamModelToStringFingerprint = method("FormatStreamModelToStringFingerprint") {
    name("toString")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Ljava/lang/String;")
    strings(
        " isDefaultAudioTrack=",
        " audioTrackId=",
        " audioTrackDisplayName=",
        " width=",
        " height=",
        "FormatStream(itag=",
        " mimeType=",
    )
    custom {
        instructions.any {
            it.opcode == Opcode.IGET_OBJECT &&
                it.fieldRef?.let { field -> field.definingClass == owner && field.fieldType.startsWith("L") } == true
        }
    }
}

// formatStreamModelFormatField.
val FormatStreamModelToStringFingerprintMatch5 = FormatStreamModelToStringFingerprint.point {
    string(" isDefaultAudioTrack=")
    then(within = ANYWHERE) { string(" audioTrackId=") }
    then(within = ANYWHERE) { string(" audioTrackDisplayName=") }
    then(within = ANYWHERE) { string(" width=") }
    then(within = ANYWHERE) { string(" height=") }
    then(within = ANYWHERE) {
        opcode(Opcode.IGET_OBJECT)
        field { owner(FormatStreamModelToStringFingerprint.owner) }
        where { fieldRef?.fieldType?.startsWith("L") == true }
    }
}
