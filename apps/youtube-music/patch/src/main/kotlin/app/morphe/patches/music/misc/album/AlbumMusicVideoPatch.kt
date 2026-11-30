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

package app.morphe.patches.music.misc.album

import app.morphe.extension.music.patches.misc.bindings.AlbumMusicVideoPatch
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.patch.PatchList.DISABLE_MUSIC_VIDEO_IN_ALBUM
import app.morphe.patches.music.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.SettingsRows
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.music.video.information.videoIdHook
import app.morphe.patches.music.video.information.videoInformationPatch
import app.morphe.patches.music.video.playerresponse.Hook
import app.morphe.patches.music.video.playerresponse.addPlayerResponseMethodHook
import app.morphe.patches.music.video.playerresponse.playerResponseMethodHookPatch
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.method
import app.reseam.patch.patch

private val rows = SettingsRows()

@Suppress("unused")
val albumMusicVideoPatch = patch(DISABLE_MUSIC_VIDEO_IN_ALBUM.title) {
    description(DISABLE_MUSIC_VIDEO_IN_ALBUM.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC.copy(
        versions = COMPATIBILITY_YOUTUBE_MUSIC.versions - setOf("6.20.51", "7.25.53")
    ))
    enabledByDefault(false)

    dependsOn(
        settingsPatch,
        sharedResourceIdPatch,
        videoInformationPatch,
        playerResponseMethodHookPatch,
    )

    settings(musicSettings) { rows.sections() }

    execute {
        // region hook player response

        addPlayerResponseMethodHook(Hook.VideoIdAndPlaylistId(AlbumMusicVideoPatch.newPlayerResponse))

        // endregion

        // region hook video id

        videoIdHook(AlbumMusicVideoPatch.newVideoLoaded)

        // endregion

        // region patch for hide snack bar

        snackBarFingerprint.before {
            whenTrue(AlbumMusicVideoPatch.hideSnackBar()) { returnVoid() }
        }

        // endregion

        // region patch for setOnClick / setOnLongClick listener

        audioVideoSwitchSetOnClickListener.captureArgumentAs("view", 0).after {
            AlbumMusicVideoPatch.setAudioVideoSwitchToggleOnLongClickListener(capture("view"))
        }

        val onClickListenerSynthetic = audioVideoSwitchSetOnClickListener
            .previous { invokeDirect { name("<init>") } }
            .callee()
        classTarget("audioVideoSwitchOnClickListener class") {
            requireNotNull(bytecode.findClass(onClickListenerSynthetic.owner))
        }.method("onClick").before {
            whenTrue(AlbumMusicVideoPatch.openMusic()) { returnVoid() }
        }

        // endregion

        rows.addSwitchPreference(CategoryType.MISC, "revanced_disable_music_video_in_album")
        rows.addListPreference(CategoryType.MISC, "revanced_disable_music_video_in_album_redirect_type")

        DISABLE_MUSIC_VIDEO_IN_ALBUM.markIncluded()
    }
}
