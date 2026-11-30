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

package app.morphe.patches.music.misc.backgroundplayback

import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.patch.PatchList.REMOVE_BACKGROUND_PLAYBACK_RESTRICTIONS
import app.morphe.patches.music.utils.playservice.is_8_51_or_greater
import app.morphe.patches.music.utils.playservice.versionCheckPatch
import app.morphe.patches.music.utils.settings.settingsPatch
import app.reseam.patch.after
import app.reseam.patch.alwaysReturn
import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.point

@Suppress("unused")
val backgroundPlaybackPatch = patch(REMOVE_BACKGROUND_PLAYBACK_RESTRICTIONS.title) {
    description(REMOVE_BACKGROUND_PLAYBACK_RESTRICTIONS.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

    dependsOn(
        settingsPatch,
        versionCheckPatch,
    )

    execute {
        // region patch for background play

        BackgroundPlaybackManagerFingerprint.alwaysReturn(true)

        // endregion

        // region patch for exclusive audio playback

        // don't play music video
        MusicBrowserServiceFingerprintStringMatch0
            .next { invokeVirtual { returns("Z"); params() } }
            .callee()
            .alwaysReturn(true)

        // don't play podcast videos
        // enable by default from YouTube Music 7.05.52+

        if (PodCastConfigFingerprint.all.isNotEmpty() &&
            DataSavingSettingsFragmentFingerprint.all.isNotEmpty()
        ) {
            PodCastConfigFingerprint.single().after { returnTrue() }

            DataSavingSettingsFragmentFingerprint.single().point {
                string("pref_key_dont_play_nma_video")
                then { }
                then { }
                then { }
                then { invoke() }
            }.captureArgumentAs("enabled", 1).before { capture("enabled").assign(bool(true)) }
        }

        // endregion

        // region patch for minimized playback

        val kidsPolicyFingerprint = if (is_8_51_or_greater) {
            KidsBackgroundPlaybackPolicyControllerFingerprint
        } else {
            KidsBackgroundPlaybackPolicyControllerLegacyFingerprint
        }

        kidsPolicyFingerprint.alwaysReturn()

        // endregion

        REMOVE_BACKGROUND_PLAYBACK_RESTRICTIONS.markIncluded()
    }
}
