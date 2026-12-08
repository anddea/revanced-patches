/*
 * Portions of this file are ported from Morphe:
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.utils.componentlist

import app.morphe.patches.shared.litho.componentContextSubParserFingerprint2
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.method

// The patch resolves this against the class of componentContextSubParserFingerprint2.
internal val ComponentListFingerprint = method("ComponentListFingerprint") {
    inClass(classTarget("componentContextSubParserFingerprint2 class") { componentContextSubParserFingerprint2.method.classDef })
    returns("Ljava/util/List;")
    flags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    calls { name("nCopies") }
    custom {
        info.accessFlags.toInt() == (AccessFlags.PRIVATE or AccessFlags.FINAL) &&
                instructions.any { it.opcode == Opcode.INVOKE_STATIC && it.methodRef?.name == "nCopies" }
    }
}

private val ComponentContextParserFingerprint = method("ComponentContextParserFingerprint") {
    strings("Failed to parse Element proto.", "Cannot read theme key from model.")
    custom { returnType.startsWith("L") }
}

internal val TreeNodeResultListFingerprint = method("TreeNodeResultListFingerprint") {
    inClass(classTarget("ComponentContextParserFingerprint class") { ComponentContextParserFingerprint.method.classDef })
    flags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    returns("Ljava/util/List;")
    calls { name("nCopies") }
    custom {
        info.accessFlags.toInt() == (AccessFlags.PRIVATE or AccessFlags.FINAL) &&
                instructions.any { it.opcode == Opcode.INVOKE_STATIC && it.methodRef?.name == "nCopies" }
    }
}
