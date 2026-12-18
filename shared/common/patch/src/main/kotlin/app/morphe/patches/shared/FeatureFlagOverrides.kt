package app.morphe.patches.shared

import app.reseam.patch.CodeScope
import app.reseam.patch.ExtMethod
import app.reseam.patch.MethodsTarget
import app.reseam.patch.PatchRuntime
import app.reseam.patch.PointTarget
import app.reseam.patch.PointsTarget
import app.reseam.patch.ValueRef
import app.reseam.patch.after
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.buildInstructions
import app.reseam.patch.dex.regA
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points

/**
 * Morphe's `insertLiteralOverride`: replaces the result of the first `move-result` after this point,
 * usually a feature flag literal, with what [override] returns for it.
 */
fun PointTarget.overrideLiteralResult(override: CodeScope.(flag: ValueRef) -> ValueRef) =
    next { opcode(Opcode.MOVE_RESULT) }.overrideResult(override)

/** Morphe's `insertLiteralOverride` with a constant: the first `move-result` after this point reads [override]. */
fun PointTarget.insertLiteralOverride(override: Boolean) = overrideLiteralResult { bool(override) }

/** Morphe's `insertLiteralOverride` with a hook: the first `move-result` after this point goes through [hook], `(Z)Z`. */
fun PointTarget.insertLiteralOverride(hook: ExtMethod) = overrideLiteralResult { call(hook, it) }

/** Replaces the value this `move-result` reads with what [override] returns for it. */
fun PointTarget.overrideResult(override: CodeScope.(result: ValueRef) -> ValueRef) =
    captureAs("result").after { capture("result").assign(override(capture("result"))) }

/** A one-register primitive hook for crowded methods whose frame cannot grow safely. */
fun PointTarget.overrideResultInPlace(hook: ExtMethod) {
    check(hook.isStatic && hook.proto in setOf("(I)I", "(Z)Z"))
    val register = requireNotNull(instruction.regA)
    method.method.insertInstructions(index + 1, buildInstructions {
        invokeRange(Opcode.INVOKE_STATIC_RANGE, hook.ref, register, 1)
        moveResult(register, hook.proto.substringAfter(')'))
    })
}

/**
 * Morphe's `forEachInlinedFeatureFlagSite`: every `move-result` of an inlined read of feature flag [literal].
 * Newer YouTube builds inline flag getters into their callers: the literal, a `(…J…)Z` flag check
 * shortly after, and its `move-result`.
 */
fun inlinedFeatureFlagReads(literal: Long): PointsTarget =
    methods("feature flag $literal") { literals(literal) }.points("inlined reads of $literal") {
        literal(literal)
        then(within = 3) { invoke { hasParam("J"); returns("Z") } }
        then { opcode(Opcode.MOVE_RESULT) }
    }

/**
 * Morphe's `injectLiteralInstructionBooleanCall`: overrides feature flag [literal] where [getter] reads it,
 * or at every inlined read when the release inlined the getter (YouTube 21.39).
 * Returns false when the release no longer has the flag at all.
 */
fun PatchRuntime.overrideFeatureFlag(
    getter: MethodsTarget,
    literal: Long,
    warnIfMissing: Boolean = true,
    override: CodeScope.(flag: ValueRef) -> ValueRef,
): Boolean {
    if (getter.all.isNotEmpty()) {
        getter.single().point { literal(literal) }.overrideLiteralResult(override)
        return true
    }

    val inlinedReads = inlinedFeatureFlagReads(literal).all
    if (inlinedReads.isNotEmpty()) {
        inlinedReads.forEach { it.overrideResult(override) }
        return true
    }

    check(methods("feature flag $literal") { literals(literal) }.all.isEmpty()) {
        "$getter: feature flag $literal is read, but neither its getter nor an inlined read matched"
    }
    if (warnIfMissing) log.warn("$getter: feature flag $literal no longer exists in this app version. Skipping.")
    return false
}

/**
 * Morphe's `insertLiteralOverride` on each of [getterLiterals] followed by `insertLiteralOverrideAtInlinedSites`:
 * overrides the read of [literal] in its getters and every inlined read elsewhere, once each.
 */
fun overrideFeatureFlagAndInlinedReads(
    getterLiterals: List<PointTarget>,
    literal: Long,
    override: CodeScope.(flag: ValueRef) -> ValueRef,
) {
    check(getterLiterals.isNotEmpty()) { "No getter reads feature flag $literal" }
    val getterReads = getterLiterals.map { it.next { opcode(Opcode.MOVE_RESULT) } }
    val getterSites = getterReads.map { it.method.descriptor to it.index }.toSet()
    val inlinedReads = inlinedFeatureFlagReads(literal).all.filterNot { (it.method.descriptor to it.index) in getterSites }
    (inlinedReads + getterReads).forEach { it.overrideResult(override) }
}
