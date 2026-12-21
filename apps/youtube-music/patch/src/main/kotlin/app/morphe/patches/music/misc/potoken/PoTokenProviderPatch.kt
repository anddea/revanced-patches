/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2618
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.music.misc.potoken

import app.morphe.extension.shared.settings.YouTubeSharedSettings
import app.morphe.patches.shared.misc.potoken.poTokenEnabledByDefault
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.extension.sharedExtensionPatch
import app.morphe.patches.music.utils.fix.streamingdata.spoofStreamingDataPatch
import app.morphe.patches.music.utils.patch.PatchList.POTOKEN_PROVIDER
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.SettingsRows
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.shared.misc.potoken.poTokenProviderPatch

private val rows = SettingsRows()

@Suppress("unused")
val poTokenProviderPatch = poTokenProviderPatch(
    name = POTOKEN_PROVIDER.title,
    description = POTOKEN_PROVIDER.summary,
    block = {
        compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

        dependsOn(
            sharedExtensionPatch,
            settingsPatch,
            spoofStreamingDataPatch,
        )

        settings(musicSettings) { rows.sections() }
    },
    executeBlock = {
        rows.show(CategoryType.MISC, YouTubeSharedSettings.potokenProvider.copy(default = poTokenEnabledByDefault))
        POTOKEN_PROVIDER.markIncluded()
    }
)
