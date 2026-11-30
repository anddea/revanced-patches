package app.morphe.patches.youtube.utils.playlist

import app.morphe.extension.youtube.patches.utils.bindings.PlaylistPatch
import app.morphe.patches.shared.mainactivity.getMainActivityMethod
import app.morphe.patches.youtube.interaction.reload.backButtonKeepsActivityPatch
import app.morphe.patches.youtube.player.overlaybuttons.geminiButton
import app.morphe.patches.youtube.utils.auth.authHookPatch
import app.morphe.patches.youtube.utils.dismiss.dismissPlayerHookPatch
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.mainactivity.mainActivityResolvePatch
import app.morphe.patches.youtube.utils.playertype.playerTypeHookPatch
import app.morphe.patches.youtube.utils.playservice.is_20_31_or_greater
import app.morphe.patches.youtube.video.information.videoInformationPatch
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.typeRef
import app.reseam.patch.field
import app.reseam.patch.patch
import app.reseam.patch.point

val playlistPatch = patch {
    dependsOn(
        geminiButton,

        sharedExtensionPatch,
        mainActivityResolvePatch,
        dismissPlayerHookPatch,
        playerTypeHookPatch,
        backButtonKeepsActivityPatch,
        videoInformationPatch,
        authHookPatch,
    )

    execute {
        // Open the queue manager by pressing and holding the back button.
        getMainActivityMethod("onKeyLongPress").before {
            whenTrue(PlaylistPatch.onKeyLongPress(param(0))) { returnTrue() }
        }

        // Users deleted videos via YouTube's flyout menu.
        if (!is_20_31_or_greater) {
            val setVideoIdField = playlistEndpointFingerprint.point {
                opcode(Opcode.IPUT_OBJECT)
                field { type("Ljava/lang/String;") }
            }.field("setVideoIdField")

            val cast = editPlaylistFingerprint.point {
                opcode(Opcode.CHECK_CAST)
                then { opcode(Opcode.IGET_OBJECT) }
            }.previous { opcode(Opcode.CHECK_CAST) }

            val castClass = cast.instruction.typeRef
            check(castClass == setVideoIdField.owner) { "Method signature parameter did not match: $castClass" }

            cast.captureAs("playlistItem").after {
                PlaylistPatch.removeFromQueue(capture("playlistItem").field(setVideoIdField))
            }
        }

    }
}
