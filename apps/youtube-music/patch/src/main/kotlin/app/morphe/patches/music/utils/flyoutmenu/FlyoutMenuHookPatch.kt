package app.morphe.patches.music.utils.flyoutmenu

import app.morphe.extension.music.utils.bindings.PlayerActions
import app.morphe.extension.music.utils.bindings.VideoUtils
import app.morphe.patches.music.utils.extension.sharedExtensionPatch
import app.morphe.patches.music.utils.keepInstanceFor
import app.morphe.patches.music.utils.playbackRateBottomSheetClassFingerprint
import app.morphe.patches.music.utils.resourceid.sharedResourceIdPatch
import app.reseam.patch.patch

val flyoutMenuHookPatch = patch {
    dependsOn(
        sharedExtensionPatch,
        sharedResourceIdPatch,
    )

    execute {
        keepInstanceFor(
            playbackRateBottomSheetClassFingerprint,
            VideoUtils.playbackRateBottomSheetClass,
            PlayerActions.showPlaybackSpeedFlyoutMenu,
        )
    }
}
