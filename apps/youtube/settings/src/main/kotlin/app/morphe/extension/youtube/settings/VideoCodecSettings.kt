package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Verbatim
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.toggle

object VideoCodecSettings : SettingsGroup(YouTubeSettingsStrings) {
    val disableHdrVideo by
        toggle(
            default = false,
            key = "revanced_disable_hdr_video",
            icon = PreferenceIcons.icon("revanced_disable_hdr_video"),
        )
    val forceHdrVideo by toggle(default = false, key = "revanced_force_hdr_video")
    val videoCodec by
        choice(
            default = "AUTO",
            choices = listOf(
                Choice("AUTO", YouTubeSettingsStrings.qualityAuto),
                Choice("DEFAULT", YouTubeSettingsStrings.playbackBufferSizeDefault),
                Choice("VP9", Verbatim("VP9")),
            ),
            key = "revanced_video_codec",
            icon = PreferenceIcons.icon("revanced_video_codec"),
        )
    val disableVp9Codec by
        toggle(
            default = false,
            key = "revanced_disable_vp9_codec",
            icon = PreferenceIcons.icon("revanced_disable_vp9_codec"),
        )
}
