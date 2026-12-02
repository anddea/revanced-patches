package app.morphe.extension.music.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.action
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object ReturnYouTubeDislikeSettings : SettingsGroup(MusicSettingsStrings) {
    val rydEnabled by
        toggle(default = true, key = "revanced_ryd_enabled", takesEffect = TakesEffect.IMMEDIATELY)
    val rydUserId by
        text(default = "", key = "revanced_ryd_user_id", takesEffect = TakesEffect.IMMEDIATELY)
    val rydDislikePercentage by
        toggle(
            default = false,
            key = "revanced_ryd_dislike_percentage",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val rydCompactLayout by
        toggle(
            default = false,
            key = "revanced_ryd_compact_layout",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val rydEstimatedLike by toggle(default = false, key = "revanced_ryd_estimated_like")
    val rydToastOnConnectionError by
        toggle(
            default = true,
            key = "revanced_ryd_toast_on_connection_error",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val rydAttribution by action(key = "revanced_ryd_attribution")
}
