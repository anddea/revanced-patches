package app.morphe.patches.shared

import app.reseam.patch.MethodQuery
import app.reseam.patch.MethodTarget
import app.reseam.patch.MethodsTarget
import app.reseam.patch.PointMatch
import app.reseam.patch.points

/** Morphe's `accessFlags`: every flag of the method equals [mask]. */
fun MethodQuery.exactFlags(mask: Int) {
    flags(mask)
    custom { info.accessFlags.toInt() == mask }
}

/** Morphe's type declaration comparison: exact, prefix, suffix or substring by the declaration's shape. */
fun typeMatches(actual: String, declared: String): Boolean {
    val semicolon = declared.endsWith(';')
    return when {
        declared.length == 1 && declared[0] in "BCDFIJSVZ" -> actual == declared
        declared.startsWith('[') -> if (semicolon) actual == declared else actual.startsWith(declared)
        declared.startsWith('L') -> if (semicolon) actual == declared else actual.startsWith(declared)
        semicolon -> actual.endsWith(declared)
        else -> actual.contains(declared)
    }
}

/** Morphe's `returnType` for a partial declaration such as `"L"` or `"[L"`. */
fun MethodQuery.returnsLike(declared: String) = custom { typeMatches(returnType, declared) }

/** Morphe's `parameters` with partial declarations, compared per position. */
fun MethodQuery.paramsLike(vararg declared: String) {
    paramCount(declared.size)
    custom { parameterTypes.zip(declared).all { (actual, type) -> typeMatches(actual, type) } }
}

/** Morphe's default filter location, anywhere after the previous match, as a `then` distance. */
const val ANYWHERE = 0xFFFF

/** The methods among these that contain [sequence], each once, in the order they were found. */
fun MethodsTarget.containing(sequence: PointMatch.() -> Unit): List<MethodTarget> =
    points(block = sequence).all.map { it.method }.distinctBy { it.descriptor }
