package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.toggle

object ShortsPlayerComponentsAnimationFeedbackSettings : SettingsGroup(YouTubeSettingsStrings) {
    val disableShortsLikeButtonFountainAnimation by
        toggle(
            default = false,
            key = "revanced_disable_shorts_like_button_fountain_animation",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_quick_actions_like_button"),
        )
    val animationType by
        choice(
            default = "ORIGINAL",
            choices =
                listOf(
                    Choice("ORIGINAL", YouTubeSettingsStrings.animationTypeOriginal),
                    Choice("THUMBS_UP", YouTubeSettingsStrings.animationTypeThumbsUp),
                    Choice("THUMBS_UP_CAIRO", YouTubeSettingsStrings.animationTypeThumbsUpCairo),
                    Choice("HEART", YouTubeSettingsStrings.animationTypeHeart),
                    Choice("HEART_TINT", YouTubeSettingsStrings.animationTypeHeartTint),
                    Choice("HIDDEN", YouTubeSettingsStrings.animationTypeHidden),
                ),
            key = "revanced_shorts_double_tap_to_like_animation",
        )
    val hideShortsPlayPauseButtonBackground by
        toggle(
            default = false,
            key = "revanced_hide_shorts_play_pause_button_background",
            icon = PreferenceIcons.icon("revanced_disable_resuming_miniplayer"),
        )
}
