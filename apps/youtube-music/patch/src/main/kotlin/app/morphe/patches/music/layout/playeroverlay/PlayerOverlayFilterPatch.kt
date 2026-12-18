package app.morphe.patches.music.layout.playeroverlay

import app.morphe.patches.shared.descendants
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.patch.PatchList.HIDE_PLAYER_OVERLAY_FILTER
import app.reseam.patch.XmlElement
import app.reseam.patch.patch
import app.reseam.patch.resourceRef

@Suppress("unused")
val playerOverlayFilterPatch = patch(HIDE_PLAYER_OVERLAY_FILTER.title) {
    description(HIDE_PLAYER_OVERLAY_FILTER.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)
    enabledByDefault(false)

    execute {
        val playerControlScreen = resources.id("id", "player_control_screen")
        if (playerControlScreen != null && resources.exists("layout", "music_controls_overlay")) {
            resources.editXml("layout", "music_controls_overlay") {
                root.descendants()
                    .filter { resourceRef(it["android:id"].orEmpty()) == playerControlScreen }
                    .forEach { element ->
                        listOf("android:layout_height", "android:layout_width")
                            .filter { element[it] != null }
                            .forEach { element[it] = "0dp" }
                    }
            }
        }

        HIDE_PLAYER_OVERLAY_FILTER.markIncluded()
    }
}

