package app.morphe.patches.youtube.video.playback

import app.morphe.extension.youtube.patches.video.bindings.HDRVideoPatch
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.reseam.patch.patch

val disableHdrPatch = patch {
    dependsOn(sharedExtensionPatch)

    execute {
        bytecode.redirectCalls(
            $$"Landroid/view/Display$HdrCapabilities;",
            "getSupportedHdrTypes",
            HDRVideoPatch.overrideSupportedHdrTypes,
        )
    }
}
