package app.morphe.patches.shared

import app.reseam.patch.FieldTarget
import app.reseam.patch.MethodTarget
import app.reseam.patch.PointTarget
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.returnType
import app.reseam.patch.fieldTarget
import app.reseam.patch.methodTarget
import app.reseam.patch.point

private const val STRING_BUILDER = "Ljava/lang/StringBuilder;"

/** The instruction that writes the value this `toString()` appends right after the label containing [fieldName]. */
private fun MethodTarget.appendedValue(fieldName: String): PointTarget =
    point { stringContains(fieldName) }
        .next {
            invoke { owner(STRING_BUILDER) }
            argument(1) { stringContains(fieldName) }
        }
        .next { invoke { owner(STRING_BUILDER); name("append") } }
        .writer(1)

/**
 * Morphe's `findFieldFromToString`: the field this `toString()` appends right after the label containing [fieldName].
 * Values converted with `Object.toString()` or `String.valueOf(object)` before they are appended are followed back
 * to their field, up to 3 calls deep.
 */
fun MethodTarget.fieldFromToString(fieldName: String): FieldTarget = fieldTarget("$this field $fieldName") {
    var value = appendedValue(fieldName)

    repeat(3) {
        if (value.instruction.opcode?.isMoveResult == true) value = value.previous { }
        value.instruction.fieldRef?.let { return@fieldTarget it }

        val call = value.instruction.methodRef
        require(call?.returnType == "Ljava/lang/String;") {
            "Unknown reference or instruction for $fieldName: ${value.instruction}"
        }
        value = value.writer(0)
    }
    error("Could not find the field of $fieldName in $this")
}

/** Morphe's `findMethodFromToString`: the method whose result this `toString()` appends right after the label containing [fieldName]. */
fun MethodTarget.methodFromToString(fieldName: String): MethodTarget = methodTarget("$this method $fieldName") {
    val value = appendedValue(fieldName).let { if (it.instruction.opcode?.isMoveResult == true) it.previous { } else it }
    val call = value.instruction.methodRef
        ?: error("Unknown reference or instruction for $fieldName: ${value.instruction}")
    bytecode.findClass(call.definingClass)?.method(call.name, call.proto)
        ?: error("Could not find the method of $fieldName: $call")
}
