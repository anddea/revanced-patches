package app.morphe.patches.youtube.utils.litho

import app.morphe.patches.shared.litho.lithoFilterPatch
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.litho.rendernext.disableRenderNextPatch

val lithoFilterPatch = lithoFilterPatch(
    sharedExtensionPatch,
    disableRenderNextPatch,
)
