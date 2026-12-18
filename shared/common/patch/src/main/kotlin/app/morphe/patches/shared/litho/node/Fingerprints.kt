/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.shared.litho.node

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.returnsLike
import app.morphe.patches.shared.typeMatches
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.dex.typeRef
import app.reseam.patch.method
import app.reseam.patch.point

private val ComponentContextParserFingerprint = method("ComponentContextParserFingerprint") {
    returnsLike("L")
    strings("Failed to parse Element proto.", "Cannot read theme key from model.")
}

internal val TreeNodeResultListFingerprint = method("TreeNodeResultListFingerprint") {
    inClass(classTarget("ComponentContextParserFingerprint class") { ComponentContextParserFingerprint.method.classDef })
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    returns("Ljava/util/List;")
    calls { name("nCopies") }
    opcode(Opcode.INVOKE_STATIC)
}

private const val ATOMIC_REFERENCE = "Ljava/util/concurrent/atomic/AtomicReference;"

internal val TreeNodeListFingerprint = method("TreeNodeListFingerprint") {
    exactFlags(AccessFlags.PROTECTED or AccessFlags.FINAL)
    returnsLike("L")
    paramsLike("L")
    accesses { type(ATOMIC_REFERENCE) }
    calls { owner(ATOMIC_REFERENCE); name("get"); params(); returns("Ljava/lang/Object;") }
    // Match close to start of method.
    custom {
        instructions.take(6).any {
            it.opcode == Opcode.IGET_OBJECT &&
                it.fieldRef?.let { field -> field.definingClass == owner && field.fieldType.startsWith("L") } == true
        }
    }
}

internal val TreeNodeListFingerprintMatch0 = TreeNodeListFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    field { owner(TreeNodeListFingerprint.owner) }
    where { fieldRef?.fieldType?.startsWith("L") == true }
    then(within = 6) {
        opcode(Opcode.IGET_OBJECT)
        field { type(ATOMIC_REFERENCE) }
    }
    then(within = 3) {
        opcode(Opcode.IGET_OBJECT)
        field { type(ATOMIC_REFERENCE) }
    }
    then(within = 3) { invokeVirtual { owner(ATOMIC_REFERENCE); name("get"); params(); returns("Ljava/lang/Object;") } }
}.previous {
    opcode(Opcode.IGET_OBJECT)
    field { type(ATOMIC_REFERENCE) }
}.previous {
    opcode(Opcode.IGET_OBJECT)
    field { type(ATOMIC_REFERENCE) }
}.previous {
    opcode(Opcode.IGET_OBJECT)
    field { owner(TreeNodeListFingerprint.owner) }
    where { fieldRef?.fieldType?.startsWith("L") == true }
}

internal val TreeNodeListHelperParentFingerprint = method("TreeNodeListHelperParentFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returnsLike("L")
    paramsLike("L", "L")
    calls { owner("Ljava/util/ArrayList;"); name("<init>"); params(); returns("V") }
    opcode(Opcode.NEW_INSTANCE, Opcode.INVOKE_DIRECT, Opcode.INVOKE_VIRTUAL_RANGE, Opcode.INVOKE_STATIC)
    custom {
        instructions.any {
            (it.opcode == Opcode.NEW_INSTANCE || it.opcode == Opcode.NEW_ARRAY) && it.typeRef == "Ljava/util/ArrayList;"
        } &&
            instructions.any { insn ->
                insn.opcode == Opcode.INVOKE_STATIC &&
                    insn.methodRef?.let { ref ->
                        ref.returnType == "V" && ref.parameterTypes.size == 2 &&
                            ref.parameterTypes.all { type -> typeMatches(type, "L") }
                    } == true
            } &&
            instructions.firstOrNull { it.opcode == Opcode.INVOKE_VIRTUAL_RANGE }?.methodRef?.parameterTypes
                ?.let { params -> params.size == 8 && params[5] == "I" && params[7] == "Z" } == true
    }
}

internal val TreeNodeListHelperConstructorFingerprint = method("TreeNodeListHelperConstructorFingerprint") {
    inClass(
        classTarget("TreeNodeListHelperParentFingerprint class") { TreeNodeListHelperParentFingerprint.method.classDef }
    )
    name("<init>")
    opcode(Opcode.IPUT_OBJECT)
}
