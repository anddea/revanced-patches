package app.morphe.patches.music.misc.share

import app.morphe.extension.music.patches.misc.bindings.ShareSheetPatch
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.extension.Constants.COMPONENTS_PATH
import app.morphe.patches.music.utils.litho.lithoFilterPatch
import app.morphe.patches.music.utils.patch.PatchList.CHANGE_SHARE_SHEET
import app.morphe.patches.music.utils.resourceid.bottomSheetRecyclerView
import app.morphe.patches.music.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.SettingsRows
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.shared.litho.addLithoFilter
import app.reseam.patch.after
import app.reseam.patch.dex.Opcode
import app.reseam.patch.patch
import app.reseam.patch.point

private const val FILTER_CLASS_DESCRIPTOR =
    "$COMPONENTS_PATH/ShareSheetMenuFilter;"

private val rows = SettingsRows()

@Suppress("unused")
val shareSheetPatch = patch(CHANGE_SHARE_SHEET.title) {
    description(CHANGE_SHARE_SHEET.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

    dependsOn(
        settingsPatch,
        lithoFilterPatch,
        sharedResourceIdPatch
    )

    settings(musicSettings) { rows.sections() }

    execute {
        bottomSheetRecyclerViewFingerprint.point { literal(bottomSheetRecyclerView) }
            .next { opcode(Opcode.CHECK_CAST) }
            .captureAs("recyclerView")
            .after { ShareSheetPatch.onShareSheetMenuCreate(capture("recyclerView")) }

        addLithoFilter(FILTER_CLASS_DESCRIPTOR)

        rows.addSwitchPreference(CategoryType.MISC, "revanced_change_share_sheet")

        CHANGE_SHARE_SHEET.markIncluded()

    }
}
