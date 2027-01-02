/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - COOLak (https://github.com/COOLak)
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

package app.morphe.patches.youtube.utils.pip

import app.morphe.patches.youtube.utils.PLAYER_RESPONSE_MODEL_CLASS_DESCRIPTOR
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point

internal val pipPlaybackFingerprint = method("pipPlaybackFingerprint") {
    returns("Z")
    params(PLAYER_RESPONSE_MODEL_CLASS_DESCRIPTOR)
    opcodeSequence(
        Opcode.INVOKE_INTERFACE,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.INVOKE_STATIC,
        Opcode.MOVE_RESULT,
        Opcode.IF_NEZ
    )
}

internal val pipPlaybackFingerprintMatch4 = pipPlaybackFingerprint.point {
    opcode(Opcode.INVOKE_INTERFACE)
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
    then { opcode(Opcode.INVOKE_STATIC) }
    then { opcode(Opcode.MOVE_RESULT) }
    then { opcode(Opcode.IF_NEZ) }
}

internal val pipPlaybackModernFingerprint = methods("pipPlaybackModernFingerprint") {
    returns("Lcom/google/common/util/concurrent/ListenableFuture;")
    params("Landroid/view/View;")
    opcodeSequence(
        Opcode.INVOKE_DIRECT,
        Opcode.MOVE_RESULT,
        Opcode.IF_NEZ
    )
    stringsContaining("Error entering picture and picture")
}

internal val pipPlaybackModernFingerprintMatch2 = pipPlaybackModernFingerprint.single().point {
    opcode(Opcode.INVOKE_DIRECT)
    then { opcode(Opcode.MOVE_RESULT) }
    then { opcode(Opcode.IF_NEZ) }
}

// YouTube 21.39: the PiP entry method now returns Z (was ListenableFuture) and the
// 'is PiP allowed' check is an invoke-virtual instead of invoke-direct.
internal val pipPlaybackModernV2Fingerprint = method("pipPlaybackModernV2Fingerprint") {
    returns("Z")
    params("Landroid/view/View;")
    opcodeSequence(
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT,
        Opcode.IF_NEZ
    )
    stringsContaining("Error entering picture and picture")
}

internal val pipPlaybackModernV2FingerprintMatch2 = pipPlaybackModernV2Fingerprint.point {
    opcode(Opcode.INVOKE_VIRTUAL)
    then { opcode(Opcode.MOVE_RESULT) }
    then { opcode(Opcode.IF_NEZ) }
}

// 21.45 makes the eligibility helper private and branches on false.
internal val pipPlaybackModernV3Fingerprint = methods("pipPlaybackModernV3Fingerprint") {
    returns("Z")
    params("Landroid/view/View;")
    stringsContaining("Error entering picture and picture")
    opcodeSequence(Opcode.INVOKE_DIRECT, Opcode.MOVE_RESULT, Opcode.IF_EQZ)
}

internal val pipPlaybackModernV3FingerprintMatch2 = pipPlaybackModernV3Fingerprint.single().point {
    opcode(Opcode.INVOKE_DIRECT)
    then { opcode(Opcode.MOVE_RESULT) }
    then { opcode(Opcode.IF_EQZ) }
}

// YouTube 21.51 extracts enterPictureInPictureMode + error logging into a static helper.
private val pipEnterHelperFingerprint = method("pipEnterHelperFingerprint") {
    returns("Z")
    stringsContaining("Error entering picture and picture")
}

internal val pipPlaybackModernV4Fingerprint = method("pipPlaybackModernV4Fingerprint") {
    returns("Z")
    params("Landroid/view/View;")
    opcodeSequence(Opcode.INVOKE_DIRECT, Opcode.MOVE_RESULT, Opcode.IF_EQZ)
    calls {
        owner(pipEnterHelperFingerprint.owner)
        name(pipEnterHelperFingerprint.name)
    }
}

internal val pipPlaybackModernV4FingerprintMatch2 = pipPlaybackModernV4Fingerprint.point {
    opcode(Opcode.INVOKE_DIRECT)
    then { opcode(Opcode.MOVE_RESULT) }
    then { opcode(Opcode.IF_EQZ) }
}
