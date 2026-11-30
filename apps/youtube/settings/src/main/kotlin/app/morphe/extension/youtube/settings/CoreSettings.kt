package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Slider
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.action
import app.reseam.patch.settings.number
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object CoreSettings : SettingsGroup(YouTubeSettingsStrings) {
    val stableCaptionBlocks by toggle(default = false, key = "morphe_stable_caption_blocks")
    val dualCaptionsEnabled by
        toggle(
            default = true,
            key = "morphe_dual_captions_enabled",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val secondaryCaptionLanguage by text(default = "off", key = "morphe_secondary_caption_language")
    val secondaryCaptionLanguageDialog by action(key = "morphe_secondary_caption_language_dialog")
    val captionScale by
        number(
            default = 100.0,
            key = "morphe_caption_scale",
            slider = Slider(30.0, 150.0, 5.0, "%", dialog = true),
        )
}
