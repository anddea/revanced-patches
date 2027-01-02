package app.morphe.patches.youtube.player.components

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.returnsLike
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.point

/**
 * A/B flag that turns off the two-finger double tap chapter skip.
 */
internal val DoubleTapChapterSkipFeatureFlagFingerprint = method("DoubleTapChapterSkipFeatureFlagFingerprint") {
    literals(45767151L)
}

internal val DoubleTapChapterSkipFeatureFlagFingerprintMatch0 = DoubleTapChapterSkipFeatureFlagFingerprint.point {
    literal(45767151L)
}

/**
 * Where the two-finger double tap chapter skip is turned on: a server config value
 * (and on 21.11+ an A/B flag that turns it off, see [DoubleTapChapterSkipFeatureFlagFingerprint]).
 */
internal val DoubleTapChapterSkipConfigFingerprint = method("DoubleTapChapterSkipConfigFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    returnsLike("L")
    opcodeSequence(Opcode.IGET_BOOLEAN, Opcode.CONST_4, Opcode.IF_EQZ)
    opcode(Opcode.IPUT_BOOLEAN)
    // YouTube 21.51 moves Handler into a wrapper parameter; match by feature flag 45767151L instead.
    literals(45767151L)
}

internal val DoubleTapChapterSkipConfigFingerprintMatch0 = DoubleTapChapterSkipConfigFingerprint.point {
    opcode(Opcode.IGET_BOOLEAN)
    field { type("Z") }
    then { opcode(Opcode.CONST_4) }
    then { opcode(Opcode.IF_EQZ) }
}.previous {
    opcode(Opcode.IGET_BOOLEAN)
    field { type("Z") }
}
