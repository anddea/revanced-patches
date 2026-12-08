package app.morphe.patches.shared

import app.reseam.patch.CodeScope
import app.reseam.patch.MethodTarget
import app.reseam.patch.PointTarget
import app.reseam.patch.ValueRef
import app.reseam.patch.after
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.regA
import app.reseam.patch.points
import app.reseam.patch.reserveLocal

private val returns = arrayOf(Opcode.RETURN_VOID, Opcode.RETURN, Opcode.RETURN_WIDE, Opcode.RETURN_OBJECT)
private val endsBlock = setOf(Opcode.GOTO, Opcode.GOTO_16, Opcode.GOTO_32, Opcode.THROW, *returns)

/** Whether the instruction before this one can fall into it: code Morphe inserts here is reachable without a branch. */
val PointTarget.fallenInto: Boolean
    get() = previous { }.instruction.opcode !in endsBlock

/**
 * Morphe's `addInstruction(returnIndex)` at every return: [block] gets the returned value (null for
 * `return-void`) and runs only when the code before a return falls into it, so branches to the
 * return skip it.
 */
fun MethodTarget.beforeReturnsFallenInto(block: CodeScope.(returned: ValueRef?) -> Unit) {
    points { opcode(*returns) }.all.forEachIndexed { i, ret ->
        if (!ret.fallenInto) return@forEachIndexed
        val previous = ret.previous { }
        if (ret.instruction.opcode == Opcode.RETURN_VOID) {
            previous.after { block(null) }
            return@forEachIndexed
        }
        // An instruction that writes or stores the returned register holds the returned value on
        // every path that falls into the return, also where branches reach the return with
        // another value.
        if (previous.instruction.regA == ret.instruction.regA) {
            previous.captureAs("returned$i").after { block(capture("returned$i")) }
            return@forEachIndexed
        }
        val returned = reserveLocal("returned$i", proto.substringAfter(')'))
        ret.writer(0).captureAs("returned").after { local(returned).assign(capture("returned")) }
        previous.after { block(local(returned)) }
    }
}
