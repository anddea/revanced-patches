package app.morphe.patches.youtube.layout.livering

import app.morphe.extension.youtube.patches.bindings.OpenChannelOfLiveAvatarPatch
import app.morphe.patches.shared.addInMorpheOrder
import app.morphe.patches.shared.morpheOrderPatch
import app.morphe.patches.youtube.shorts.components.shortsComponentPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.patch.PatchList.OPEN_CHANNEL_OF_LIVE_AVATAR
import app.morphe.patches.youtube.utils.playservice.is_21_20_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.morphe.patches.youtube.video.playbackstart.playbackStartDescriptorPatch
import app.morphe.patches.youtube.video.playbackstart.playbackStartVideoIdReference
import app.reseam.patch.CodeScope
import app.reseam.patch.ValueRef
import app.reseam.patch.before
import app.reseam.patch.patch

/** Opens the channel of the live stream instead of playing it, when the extension decides so. */
private fun CodeScope.openChannel(playbackStartDescriptorMap: ValueRef, playerDescriptor: ValueRef) {
    val videoId = playbackStartVideoIdReference
    val opened = OpenChannelOfLiveAvatarPatch.openChannel(
        playbackStartDescriptorMap,
        playerDescriptor.cast(videoId.definingClass).callVirtual(videoId.definingClass, videoId.name, videoId.proto),
    )
    whenTrue(opened) { returnVoid() }
}

private val rows = SettingsRows()

@Suppress("unused")
val openChannelOfLiveAvatarPatch = patch(OPEN_CHANNEL_OF_LIVE_AVATAR.title) {
    description(OPEN_CHANNEL_OF_LIVE_AVATAR.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        morpheOrderPatch,
        sharedExtensionPatch,
        settingsPatch,
        versionCheckPatch,
        playbackStartDescriptorPatch,
        shortsComponentPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {
        rows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: FEED",
                "SETTINGS: OPEN_CHANNEL_OF_LIVE_AVATAR",
            )
        )
        OPEN_CHANNEL_OF_LIVE_AVATAR.markIncluded()

        // Activity is used as the context to launch an Intent.
        addInMorpheOrder(YouTubeActivityOnCreateFingerprint, OpenChannelOfLiveAvatarPatch.setMainActivity) { YouTubeActivityOnCreateFingerprint.before { OpenChannelOfLiveAvatarPatch.setMainActivity(thisObject) } }

        clientSettingEndpointFingerprintMatch1.captureAs("playerDescriptor")
            .next { string("PLAYBACK_START_DESCRIPTOR_MUTATOR") }
            .before { openChannel(param(1), capture("playerDescriptor")) }

        val shortsPlaybackIntent =
            if (is_21_20_or_greater) ShortsPlaybackIntentFingerprint else ShortsPlaybackIntentFingerprintLegacy
        addInMorpheOrder(shortsPlaybackIntent, OpenChannelOfLiveAvatarPatch.openChannel) {
            shortsPlaybackIntent.before { openChannel(param(1), param(0)) }
        }
    }
}
