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

import app.morphe.extension.youtube.utils.bindings.VideoUtils
import app.morphe.patches.shared.overrideResult
import app.morphe.patches.youtube.utils.playservice.is_21_04_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_45_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.reseam.patch.dex.Opcode
import app.reseam.patch.patch

val pipStateHookPatch = patch {
    dependsOn(versionCheckPatch)

    execute {
        // YouTube 21.39: PiP entry method signature changed (returns Z); use the V2 fingerprint.
        val pipAllowedCheck =
            if (is_21_04_or_greater) {
                if (is_21_45_or_greater) {
                    if (pipPlaybackModernV3Fingerprint.all.isNotEmpty()) pipPlaybackModernV3FingerprintMatch2
                    else pipPlaybackModernV4FingerprintMatch2
                }
                else if (pipPlaybackModernFingerprint.all.isNotEmpty()) pipPlaybackModernFingerprintMatch2
                else pipPlaybackModernV2FingerprintMatch2
            } else pipPlaybackFingerprintMatch4

        pipAllowedCheck.previous { opcode(Opcode.MOVE_RESULT) }
            .overrideResult { VideoUtils.getExternalDownloaderLaunchedState(it) }
    }
}
