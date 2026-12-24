package app.morphe.patches.music.utils.navigation

import app.morphe.extension.music.shared.bindings.NavigationBar
import app.morphe.patches.music.utils.extension.sharedExtensionPatch
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.reserveLocal

val navigationBarHookPatch = patch {
    dependsOn(sharedExtensionPatch)

    execute {
        val tabIndex = tabLayoutViewSetSelectedFingerprint.reserveLocal("tabIndex", Type.Int)

        tabLayoutChildAt.captureArgumentAs("tabIndex", 1).before {
            local(tabIndex).assign(capture("tabIndex"))
        }
        tabLayoutSetActivated.forEach {
            captureArgumentAs("isSelected", 1).before {
                NavigationBar.navigationTabSelected(local(tabIndex), capture("isSelected"))
            }
        }
    }
}
