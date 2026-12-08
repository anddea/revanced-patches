/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3467
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.music.video.audio

import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.extension.sharedExtensionPatch
import app.morphe.patches.music.utils.patch.PatchList.SKIP_SILENCE
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.SettingsRows
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.shared.misc.audio.silence.skipSilencePatch

private val rows = SettingsRows()

@Suppress("unused")
val skipSilencePatch = skipSilencePatch(
    name = SKIP_SILENCE.title,
    description = SKIP_SILENCE.summary,
    block = {
        dependsOn(
            sharedExtensionPatch,
            settingsPatch
        )

        compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

        settings(musicSettings) { rows.sections() }
    },
    executeBlock = {
        rows.addSwitchPreference(CategoryType.PLAYER, "revanced_skip_silence")
        rows.addListPreference(CategoryType.PLAYER, "revanced_skip_silence_minimum_pause")
        SKIP_SILENCE.markIncluded()
    }
)
