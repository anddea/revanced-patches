package app.morphe.patches.youtube.video.playbackstart

import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.playservice.is_20_40_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.reseam.patch.dex.methodRef
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.types.MethodRef

/** The obfuscated PlaybackStartDescriptor.videoId(). */
internal val playbackStartVideoIdReference: MethodRef
    get() = if (is_20_40_or_greater) {
        PlaybackStartDescriptorToStringFingerprintMatch1
    } else {
        playbackStartFeatureFlagFingerprint.point {
            invoke { owner(PLAYBACK_START_DESCRIPTOR_CLASS_DESCRIPTOR); returns("Ljava/lang/String;") }
        }
    }.instruction.methodRef!!

val playbackStartDescriptorPatch = patch {
    dependsOn(
        sharedExtensionPatch,
        versionCheckPatch,
    )

    execute {
        playbackStartVideoIdReference
    }
}
