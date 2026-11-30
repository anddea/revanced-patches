package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.toggle

object VideoCodecSettings : SettingsGroup(YouTubeSettingsStrings) {
    val disableHdrVideo by
        toggle(
            default = false,
            key = "revanced_disable_hdr_video",
            icon = PreferenceIcons.icon("revanced_disable_hdr_video"),
        )
    val forceHdrVideo by toggle(default = false, key = "revanced_force_hdr_video")
    val disableVp9Codec by
        toggle(
            default = false,
            key = "revanced_disable_vp9_codec",
            icon = PreferenceIcons.icon("revanced_disable_vp9_codec"),
        )
}
