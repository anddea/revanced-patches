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

package app.morphe.patches.music.video.playerresponse

import app.morphe.patches.music.utils.extension.sharedExtensionPatch
import app.morphe.patches.music.utils.playservice.is_7_03_or_greater
import app.morphe.patches.music.utils.playservice.is_8_51_or_greater
import app.morphe.patches.music.utils.playservice.versionCheckPatch
import app.reseam.patch.ExtMethod
import app.reseam.patch.RunList
import app.reseam.patch.before
import app.reseam.patch.patch

private val hooks = RunList<Hook>()

fun addPlayerResponseMethodHook(hook: Hook) {
    hooks.add(hook)
}

val playerResponseMethodHookPatch = patch {
    dependsOn(
        sharedExtensionPatch,
        versionCheckPatch,
    )

    afterDependents {
        val registered = hooks.values
        if (registered.isEmpty()) return@afterDependents

        val playerResponseMethod = if (is_8_51_or_greater) {
            ModernPlayerParameterBuilderFingerprint
        } else if (is_7_03_or_greater) {
            PlayerParameterBuilderFingerprint
        } else {
            PlayerParameterBuilderLegacyFingerprint
        }

        playerResponseMethod.before {
            val videoId = param(0)
            val playerParameter = param(2)
            registered.filterIsInstance<Hook.ProtoBufferParameterBeforeVideoId>()
                .forEach { playerParameter.assign(call(it.method, videoId, playerParameter)) }
            registered.filterIsInstance<Hook.VideoId>()
                .forEach { call(it.method, videoId) }
            registered.filterIsInstance<Hook.VideoIdAndPlaylistId>()
                .forEach { call(it.method, videoId, param(3), param(4)) }
            registered.filterIsInstance<Hook.PlayerParameter>()
                .forEach { playerParameter.assign(call(it.method, videoId, playerParameter)) }
        }
    }
}

sealed class Hook(val method: ExtMethod) {
    class VideoId(method: ExtMethod) : Hook(method)
    class VideoIdAndPlaylistId(method: ExtMethod) : Hook(method)

    class PlayerParameter(method: ExtMethod) : Hook(method)
    class ProtoBufferParameterBeforeVideoId(method: ExtMethod) : Hook(method)
}
