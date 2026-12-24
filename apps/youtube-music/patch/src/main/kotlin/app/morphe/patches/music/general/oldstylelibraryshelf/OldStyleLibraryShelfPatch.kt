package app.morphe.patches.music.general.oldstylelibraryshelf

import app.morphe.extension.music.patches.general.bindings.GeneralPatch
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.patch.PatchList.RESTORE_OLD_STYLE_LIBRARY_SHELF
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.SettingsRows
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.shared.overrideResult
import app.reseam.patch.dex.Opcode
import app.reseam.patch.patch
import app.reseam.patch.point

private val rows = SettingsRows()

@Suppress("unused")
val oldStyleLibraryShelfPatch = patch(RESTORE_OLD_STYLE_LIBRARY_SHELF.title) {
    description(RESTORE_OLD_STYLE_LIBRARY_SHELF.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

    dependsOn(settingsPatch)

    settings(musicSettings) { rows.sections() }

    execute {

        browseIdFingerprint.point { string("FEmusic_offline") }
            .previous { opcode(Opcode.IGET_OBJECT) }
            .overrideResult { GeneralPatch.restoreOldStyleLibraryShelf(it) }

        rows.addSwitchPreference(CategoryType.GENERAL, "revanced_restore_old_style_library_shelf")

        RESTORE_OLD_STYLE_LIBRARY_SHELF.markIncluded()

    }
}
