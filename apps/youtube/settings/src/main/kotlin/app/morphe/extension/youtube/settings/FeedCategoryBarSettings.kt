package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.toggle

object FeedCategoryBarSettings : SettingsGroup(YouTubeSettingsStrings) {
    val hideCategoryBarInComments by
        toggle(default = false, key = "revanced_hide_category_bar_in_comments")
    val hideCategoryBarInFeed by toggle(default = false, key = "revanced_hide_category_bar_in_feed")
    val hideCategoryBarInHistory by
        toggle(
            default = false,
            key = "revanced_hide_category_bar_in_history",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideCategoryBarInPlaylist by
        toggle(
            default = false,
            key = "revanced_hide_category_bar_in_playlist",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideCategoryBarInSearch by
        toggle(default = false, key = "revanced_hide_category_bar_in_search")
    val hideCategoryBarInRelatedVideos by
        toggle(default = false, key = "revanced_hide_category_bar_in_related_videos")
}
