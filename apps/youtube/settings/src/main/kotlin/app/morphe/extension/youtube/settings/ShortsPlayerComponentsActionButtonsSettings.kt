package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.toggle

object ShortsPlayerComponentsActionButtonsSettings : SettingsGroup(YouTubeSettingsStrings) {
    val hideShortsLikeButton by
        toggle(
            default = false,
            key = "revanced_hide_shorts_like_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_quick_actions_like_button"),
        )
    val hideShortsCommentsButton by
        toggle(
            default = false,
            key = "revanced_hide_shorts_comments_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_quick_actions_comment_button"),
        )
    val hideShortsSaveButton by
        toggle(
            default = false,
            key = "revanced_hide_shorts_save_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_playlist_button"),
        )
    val hideShortsRemixButton by
        toggle(
            default = false,
            key = "revanced_hide_shorts_remix_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_shorts_remix_button"),
        )
    val hideShortsShareButton by
        toggle(
            default = false,
            key = "revanced_hide_shorts_share_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_shorts_share_button"),
        )
    val hideShortsSoundButton by
        toggle(
            default = false,
            key = "revanced_hide_shorts_sound_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_shorts_sound_button"),
        )
}
