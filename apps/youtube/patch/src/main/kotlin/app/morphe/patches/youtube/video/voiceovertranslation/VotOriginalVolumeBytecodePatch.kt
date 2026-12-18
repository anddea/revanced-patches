/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 * - Jav1x (https://github.com/Jav1x)
 *
 * Licensed under the GNU General Public License v3.0.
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
 */

package app.morphe.patches.youtube.video.voiceovertranslation

import app.morphe.extension.youtube.patches.voiceovertranslation.bindings.VotOriginalVolumePatch
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point

// Two audio sinks set the track volume this way; the hook goes on the one the class loader meets first.
private val AudioTrackSetVolumeMethodFingerprint = method("AudioTrackSetVolumeMethodFingerprint") {
    returns("V")
    params()
    calls {
        owner("Landroid/media/AudioTrack;")
        name("setVolume")
        params("F")
        returns("I")
    }
    firstInAppOrder()
}

val votOriginalVolumeBytecodePatch = patch {
    dependsOn(voiceOverTranslationBytecodePatch)

    execute {
        AudioTrackSetVolumeMethodFingerprint.point {
            invoke(Opcode.INVOKE_VIRTUAL, Opcode.INVOKE_VIRTUAL_RANGE) {
                owner("Landroid/media/AudioTrack;")
                name("setVolume")
                params("F")
                returns("I")
            }
        }.captureArgumentAs("audioTrack", 0).captureArgumentAs("volume", 1).before {
            capture("volume").assign(VotOriginalVolumePatch.applyVolumeMultiplier(capture("audioTrack"), capture("volume")))
        }
    }
}
