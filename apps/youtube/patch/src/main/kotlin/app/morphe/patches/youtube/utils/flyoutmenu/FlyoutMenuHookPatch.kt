package app.morphe.patches.youtube.utils.flyoutmenu

import app.morphe.extension.youtube.utils.bindings.VideoUtils
import app.morphe.extension.youtube.utils.bindings.VideoUtilsActions
import app.morphe.patches.shared.hookConstructors
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.playbackRateBottomSheetBuilderFingerprint
import app.morphe.patches.youtube.utils.resourceid.sharedResourceIdPatch
import app.reseam.patch.classTarget
import app.reseam.patch.patch

val flyoutMenuHookPatch = patch {
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(sharedResourceIdPatch)

    execute {
        val playbackRateBottomSheetClass = playbackRateBottomSheetBuilderFingerprint.owner
        VideoUtilsActions.showPlaybackSpeedFlyoutMenu.implement {
            param(0).cast(playbackRateBottomSheetClass).call(playbackRateBottomSheetBuilderFingerprint)
            returnVoid()
        }
        classTarget("playbackRateBottomSheetClass") { playbackRateBottomSheetBuilderFingerprint.method.classDef }
            .hookConstructors(VideoUtils.setPlaybackRateBottomSheetClass)

        val videoQualityBottomSheetClass = videoQualityBottomSheetClassFingerprint.owner
        VideoUtilsActions.showVideoQualityFlyoutMenu.implement {
            param(0).cast(videoQualityBottomSheetClass).call(videoQualityBottomSheetClassFingerprint, bool(true))
            returnVoid()
        }
        classTarget("videoQualityBottomSheetClass") { videoQualityBottomSheetClassFingerprint.method.classDef }
            .hookConstructors(VideoUtils.setVideoQualityBottomSheetClass)
    }
}
