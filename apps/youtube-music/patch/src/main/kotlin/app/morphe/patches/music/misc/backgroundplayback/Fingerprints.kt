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
 */

package app.morphe.patches.music.misc.backgroundplayback

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.returnsLike
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point

internal val BackgroundPlaybackManagerFingerprint = method("BackgroundPlaybackManagerFingerprint") {
    returns("Z")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    paramsLike("L")
    literals(64657230L)
}

internal val DataSavingSettingsFragmentFingerprint = methods("DataSavingSettingsFragmentFingerprint") {
    returns("V")
    params("Landroid/os/Bundle;", "Ljava/lang/String;")
    strings("pref_key_dont_play_nma_video")
    name("onCreatePreferences")
    custom { owner.endsWith("/DataSavingSettingsFragment;") }
}

/**
 * Matches the kids playback policy before the YouTube Music 8.51 playback policy rewrite.
 *
 * The method has no stable literals in YouTube Music 6.20, so the older versions are matched by
 * the policy-state opcode sequence that was used before the feature flag was added.
 */
internal val KidsBackgroundPlaybackPolicyControllerLegacyFingerprint = method("KidsBackgroundPlaybackPolicyControllerLegacyFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("I", "L", "Z")
    opcodeSequence(
        Opcode.IGET,
        Opcode.IF_NE,
        Opcode.IGET_OBJECT,
        Opcode.IF_NE,
        Opcode.IGET_BOOLEAN,
        Opcode.IF_EQ,
        Opcode.GOTO,
        Opcode.RETURN_VOID,
        Opcode.SGET_OBJECT,
        Opcode.CONST_4,
        Opcode.IF_NE,
        Opcode.IPUT_BOOLEAN
    )
}

/**
 * Matches the YouTube Music 8.51+ kids playback policy by its stable feature flag.
 *
 * The 9.15 policy method keeps the same `(I, L, Z) -> V` contract but no longer matches the old
 * policy-state opcode sequence.
 */
internal val KidsBackgroundPlaybackPolicyControllerFingerprint = method("KidsBackgroundPlaybackPolicyControllerFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("I", "L", "Z")
    literals(45638079L)
}

// 9.40: getRoot() is now (String, int, Bundle) instead of (String, Bundle); both shapes are accepted.
internal val MusicBrowserServiceFingerprint = method("MusicBrowserServiceFingerprint") {
    returnsLike("L")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    strings("android.service.media.extra.RECENT")
    custom {
        owner.endsWith("/MusicBrowserService;") &&
                (parameterTypes == listOf("Ljava/lang/String;", "Landroid/os/Bundle;") ||
                        parameterTypes == listOf("Ljava/lang/String;", "I", "Landroid/os/Bundle;"))
    }
}

internal val MusicBrowserServiceFingerprintStringMatch0 = MusicBrowserServiceFingerprint.point {
    string("android.service.media.extra.RECENT")
}

internal val PodCastConfigFingerprint = methods("PodCastConfigFingerprint") {
    returns("Z")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    literals(45388403L)
}
