package app.morphe.patches.youtube.utils.fix.playbackspeed

import app.morphe.extension.youtube.patches.utils.bindings.PlaybackSpeedWhilePlayingPatch
import app.morphe.patches.youtube.utils.engagement.engagementPanelHookPatch
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.playertype.playerTypeHookPatch
import app.morphe.patches.youtube.utils.playservice.is_19_34_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.reseam.patch.after
import app.reseam.patch.dex.Opcode
import app.reseam.patch.patch
import app.reseam.patch.points

val playbackSpeedWhilePlayingPatch = patch {
    dependsOn(
        sharedExtensionPatch,
        engagementPanelHookPatch,
        playerTypeHookPatch,
        versionCheckPatch,
    )

    execute {
        if (!is_19_34_or_greater) {
            return@execute
        }

        /**
         * There is an issue where sometimes when you click on a comment in a video and press the back button or click on the timestamp of the comment, the playback speed will change to 1.0x.
         *
         * This can be reproduced on unpatched YouTube 19.34.42+ by following these steps:
         * 1. After the video starts, manually change the playback speed to something other than 1.0x.
         * 2. If enough time has passed since the video started, open the comments panel.
         * 3. Click on a comment and press the back button, or click on the timestamp of the comment.
         * 4. Sometimes the playback speed will change to 1.0x.
         *
         * This is an issue that Google should fix, but it is not that hard to fix, so it has been implemented in the patch.
         */
        playbackSpeedInFeedsFingerprint.points {
            opcode(Opcode.IGET)
            field { type("F") }
        }.all.last().captureAs("playbackSpeed").after {
            whenTrue(PlaybackSpeedWhilePlayingPatch.playbackSpeedChanged(capture("playbackSpeed"))) { returnVoid() }
        }
    }
}
