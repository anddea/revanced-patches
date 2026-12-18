/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/5123
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.music.layout.glassmenus

import app.morphe.patches.music.MusicPatchStrings
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.settings.MusicSettingsPages
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.shared.drawable.drawableColorHookPatch
import app.morphe.patches.shared.glassmenus.glassMenusSettings
import app.morphe.patches.shared.glassmenus.installGlassMenusHooks
import app.morphe.patches.shared.mapping.resourceMappingPatch
import app.reseam.patch.patch

@Suppress("unused")
val glassMenusPatch = patch(MusicPatchStrings.glassMenus) {
    description(MusicPatchStrings.glassMenusDescription)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)
    dependsOn(settingsPatch, resourceMappingPatch, drawableColorHookPatch)

    settings(musicSettings, glassMenusSettings(MusicSettingsPages.general))

    execute { installGlassMenusHooks() }
}
