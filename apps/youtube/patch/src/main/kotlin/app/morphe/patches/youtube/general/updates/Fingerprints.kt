package app.morphe.patches.youtube.general.updates

import app.morphe.patches.shared.exactFlags
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.method

internal val cronetHeaderFingerprint = method("cronetHeaderFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Ljava/lang/String;", "Ljava/lang/String;")
    stringsContaining("Accept-Encoding")
    // In YouTube 19.16.39 or earlier, there are two methods with almost the same structure.
    // Check the fields of the class to identify them correctly.
    custom { classDef.fields.any { it.fieldType == "J" } }
}
