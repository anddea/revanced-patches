/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 * - inotia00 (https://github.com/inotia00)
 *
 * Licensed under the GNU General Public License v3.0.
 * Modified by lavinhoque33, 2026-10-21.
 *
 * ------------------------------------------------------------------------
 * GPLv3 Section 7 – Additional Terms & Attribution Requirements
 * ------------------------------------------------------------------------
 *
 * This file contains substantial original work by the author(s) listed above.
 *
 * In accordance with Section 7 of the GNU General Public License v3.0,
 * the following additional terms apply to this file:
 *
 * 1. Source Credit Preservation (Section 7(b)): This specific copyright notice
 *    and the list of original authors above must be preserved in any copy
 *    or derivative work. You may add your own copyright notice below it,
 *    but you may not remove the original one.
 *
 * 2. Origin & Modification Marking (Section 7(c)): Modified versions must be
 *    clearly marked as such (e.g., by adding a "Modified by" line or a new
 *    copyright notice) and must not be misrepresented as the original work.
 *
 * 3. Version Control Attribution (Section 7(b)): Any ports or substantial
 *    modifications must retain historical authorship credit in version control
 *    systems (e.g., Git), listing original author(s) appropriately and
 *    modifiers as committers or co-authors.
 *
 * 4. User Interface Attribution (Section 7(b)): Any works containing or
 *    derived from this material must maintain a visible credit or
 *    acknowledgment to the original author(s) within the application's
 *    user interface (e.g., in an "About" or "Credits" section).
 * Compatibility adaptations from lavinhoque33; modified for Reseam, 2026-12-03.
 */

package app.morphe.patches.music.video.information

import app.morphe.patches.music.utils.playbackSpeedParentFingerprint
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.typeMatches
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.isSet
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.method
import app.reseam.patch.point

internal val playerControllerSetTimeReferenceFingerprint = method("playerControllerSetTimeReferenceFingerprint") {
    returns("V")
    opcodeSequence(
        Opcode.INVOKE_DIRECT_RANGE,
        Opcode.IGET_OBJECT
    )
    stringsStartingWith("Media progress reported outside media playback: ")
}

internal val playerControllerSetTimeReferenceFingerprintMatch0 = playerControllerSetTimeReferenceFingerprint.point {
    opcode(Opcode.INVOKE_DIRECT_RANGE)
    then { opcode(Opcode.IGET_OBJECT) }
}.previous { opcode(Opcode.INVOKE_DIRECT_RANGE) }

internal val videoEndFingerprint = method("videoEndFingerprint") {
    stringsStartingWith("Attempting to seek during an ad")
}

internal val videoIdFingerprint = method("videoIdFingerprint") {
    returns("V")
    paramsLike("L", "Ljava/lang/String;")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    strings("Null initialPlayabilityStatus")
}

/** Modern player seek method used by YouTube Music 8.51+. */
internal val ModernVideoEndFingerprint = method("ModernVideoEndFingerprint") {
    paramsLike("J", "L")
    strings("currentPositionMs.", ";seekTimeUs.")
}

/** Modern track-load callback, including the extra boolean introduced after 9.15. */
// YouTube Music 9.40 made the method private and it returns an object (`acdn.M(Lwei;String)Lacdm;`),
// so any final instance method with the string and parameters is accepted.
internal val ModernVideoIdFingerprint = method("ModernVideoIdFingerprint") {
    strings("Null initialPlayabilityStatus")
    custom {
        AccessFlags.FINAL.isSet(info.accessFlags) &&
                !AccessFlags.STATIC.isSet(info.accessFlags) &&
                listOf(
                    listOf("L", "Ljava/lang/String;"),
                    listOf("L", "Ljava/lang/String;", "Z"),
                ).any { declared ->
                    parameterTypes.size == declared.size &&
                            parameterTypes.zip(declared).all { (actual, type) -> typeMatches(actual, type) }
                }
    }
}

internal val ModernPlayerControllerSetTimeReferenceFingerprint = method("ModernPlayerControllerSetTimeReferenceFingerprint") {
    // 9.45 dispatches progress directly to the player without reading a director field.
    returns("V")
    stringsStartingWith("Media progress reported outside media playback: ")
}

/**
 * Playback speed setter, searched inside the class of [app.morphe.patches.music.utils.playbackSpeedParentFingerprint].
 */
// YouTube Music 9.40 hoisted `const/high16 1.0f` to the top of `huy.t()V`, so it no longer sits
// between the check-cast and the `Labrl;->I(F)V` call. Match on the call instead.
internal val ModernPlaybackSpeedFingerprint = method("ModernPlaybackSpeedFingerprint") {
    inClass(classTarget("playbackSpeedParentFingerprint class") { playbackSpeedParentFingerprint.method.classDef })
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    returns("V")
    params()
    opcodeSequence(
        Opcode.CHECK_CAST,
        Opcode.INVOKE_VIRTUAL
    )
    opcode(Opcode.CONST_HIGH16)
    custom {
        instructions.any {
            it.opcode == Opcode.INVOKE_VIRTUAL &&
                    it.methodRef?.let { reference ->
                        reference.returnType == "V" && reference.parameterTypes == listOf("F")
                    } == true
        }
    }
}
