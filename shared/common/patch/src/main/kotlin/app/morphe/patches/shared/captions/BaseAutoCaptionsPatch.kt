package app.morphe.patches.shared.captions

import app.morphe.extension.shared.patches.bindings.AutoCaptionsPatch
import app.morphe.patches.music.utils.playservice.versionCheckPatch as musicVersionCheckPatch
import app.morphe.patches.shared.addInMorpheOrder
import app.morphe.patches.shared.morpheOrderPatch
import app.morphe.patches.shared.startVideoInformerFingerprint
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch as youtubeVersionCheckPatch
import app.reseam.patch.before
import app.reseam.patch.patch

/**
 * @param hookSubtitleTrack If the legacy early return goes on the subtitle track. YouTube 20.26+ hooks the subtitle
 * manager instead.
 */
fun baseAutoCaptionsPatch(hookSubtitleTrack: () -> Boolean) = patch {
    dependsOn(youtubeVersionCheckPatch, musicVersionCheckPatch, morpheOrderPatch)

    execute {
        if (hookSubtitleTrack()) {
            subtitleTrackFingerprint.before {
                whenTrue(AutoCaptionsPatch.disableAutoCaptions()) { returnTrue() }
            }
        }

        mapOf(
            startVideoInformerFingerprint to false,
            storyboardRendererDecoderRecommendedLevelFingerprint to true
        ).forEach { (fingerprint, enabled) ->
            addInMorpheOrder(fingerprint, AutoCaptionsPatch.setCaptionsButtonStatus) {
                fingerprint.before { AutoCaptionsPatch.setCaptionsButtonStatus(bool(enabled)) }
            }
        }
    }
}
