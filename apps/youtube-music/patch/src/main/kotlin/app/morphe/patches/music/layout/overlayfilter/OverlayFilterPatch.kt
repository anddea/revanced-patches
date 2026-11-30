package app.morphe.patches.music.layout.overlayfilter

import app.morphe.extension.music.patches.general.bindings.GeneralPatch
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.patch.PatchList.HIDE_OVERLAY_FILTER
import app.morphe.patches.music.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.music.utils.settings.settingsPatch
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.patch

private const val OVERLAY_BACKGROUND = "ytOverlayBackgroundMedium"

@Suppress("unused")
val overlayFilterPatch = patch(HIDE_OVERLAY_FILTER.title) {
    description(HIDE_OVERLAY_FILTER.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)
    enabledByDefault(false)

    dependsOn(
        settingsPatch,
        sharedResourceIdPatch,
    )

    execute {
        designBottomSheetDialogFingerprintMatch2.previous { opcode(Opcode.INVOKE_VIRTUAL) }.before {
            GeneralPatch.disableDimBehind(
                thisObject.callVirtual(designBottomSheetDialogFingerprint.owner, "getWindow", "()Landroid/view/Window;"),
            )
        }

        resources.names("style").forEach { style ->
            if (resources.styleItems(style)?.get(OVERLAY_BACKGROUND) == "@color/yt_black_pure_opacity60") {
                resources.styleIn(style, "") { this[OVERLAY_BACKGROUND] = "@android:color/transparent" }
            }
        }

        HIDE_OVERLAY_FILTER.markIncluded()
    }
}
