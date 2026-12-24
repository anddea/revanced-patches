package app.morphe.patches.youtube.layout.dimming

import app.morphe.patches.shared.descendants
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.patch.PatchList.HIDE_SHORTS_DIMMING
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.reseam.patch.PatchRuntime
import app.reseam.patch.XmlElement
import app.reseam.patch.patch
import app.reseam.patch.resourceRef


/** Shrinks the views of the scrim [ids] in [layout] to nothing, so they no longer darken the Shorts player. */
private fun PatchRuntime.removeOverlayBackground(layout: String, vararg ids: String) {
    if (!resources.exists("layout", layout)) return
    val scrims = ids.mapNotNull { resources.id("id", it) }.toSet()
    resources.editXml("layout", layout) {
        root.descendants()
            .filter { element -> element["android:id"]?.let(::resourceRef) in scrims }
            .forEach { element ->
                listOf("android:layout_height", "android:layout_width")
                    .filter { element[it] != null }
                    .forEach { element[it] = "0.0dip" }
            }
    }
}

@Suppress("unused")
val shortsDimmingPatch = patch(HIDE_SHORTS_DIMMING.title) {
    description(HIDE_SHORTS_DIMMING.summary)
    enabledByDefault(false)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(settingsPatch)

    execute {

        removeOverlayBackground("reel_player_overlay_scrims", "reel_player_overlay_v2_scrims_vertical")
        removeOverlayBackground("reel_watch_fragment", "reel_scrim_shorts_while_top")

        HIDE_SHORTS_DIMMING.markIncluded()

    }
}
