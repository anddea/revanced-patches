package app.morphe.extension.music.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.toggle

object ActionBarSettings : SettingsGroup(MusicSettingsStrings) {
    val changeActionBarPosition by
        toggle(default = false, key = "revanced_change_action_bar_position")
    val hideActionButtonLikeDislike by
        toggle(
            default = false,
            key = "revanced_hide_action_button_like_dislike",
            icon = PreferenceIcons.icon("settings_header_recommendations"),
        )
    val hideActionButtonComment by
        toggle(
            default = false,
            key = "revanced_hide_action_button_comment",
            icon = PreferenceIcons.icon("revanced_hide_action_button_comment"),
        )
    val hideActionButtonLiveChatReplay by
        toggle(
            default = false,
            key = "revanced_hide_action_button_live_chat_replay",
            icon = PreferenceIcons.icon("revanced_hide_action_button_live_chat_replay"),
        )
    val hideActionButtonDetails by
        toggle(
            default = false,
            key = "revanced_hide_action_button_details",
            icon = PreferenceIcons.icon("revanced_hide_action_button_details"),
        )
    val hideActionButtonAddToPlaylist by
        toggle(
            default = false,
            key = "revanced_hide_action_button_add_to_playlist",
            icon = PreferenceIcons.icon("revanced_hide_action_button_add_to_playlist"),
        )
    val hideActionButtonDownload by
        toggle(
            default = false,
            key = "revanced_hide_action_button_download",
            icon = PreferenceIcons.icon("settings_header_downloads_and_storage"),
        )
    val hideActionButtonLyrics by
        toggle(
            default = false,
            key = "revanced_hide_action_button_lyrics",
            icon = PreferenceIcons.icon("revanced_preference_screen_lyrics"),
        )
    val hideActionButtonShare by
        toggle(
            default = false,
            key = "revanced_hide_action_button_share",
            icon = PreferenceIcons.icon("revanced_hide_action_button_share"),
        )
    val hideActionButtonSongVideo by
        toggle(default = false, key = "revanced_hide_action_button_song_video")
    val hideActionButtonRadio by
        toggle(
            default = false,
            key = "revanced_hide_action_button_radio",
            icon = PreferenceIcons.icon("revanced_hide_action_button_radio"),
        )
    val hideActionButtonDisabled by
        toggle(default = false, key = "revanced_hide_action_button_disabled")
    val hideActionButtonLabel by toggle(default = false, key = "revanced_hide_action_button_label")
    val replaceActionButtonLike by
        toggle(default = false, key = "revanced_replace_action_button_like")
    val replaceActionButtonLikeType by
        toggle(default = false, key = "revanced_replace_action_button_like_type")
}
