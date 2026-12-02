package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.toggle

object FeedCommunityPostsSettings : SettingsGroup(YouTubeSettingsStrings) {
    val hideCommunityPostsChannel by
        toggle(
            default = false,
            key = "revanced_hide_community_posts_channel",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideCommunityPostsHomeRelatedVideos by
        toggle(
            default = true,
            key = "revanced_hide_community_posts_home_related_videos",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideCommunityPostsSubscriptions by
        toggle(
            default = false,
            key = "revanced_hide_community_posts_subscriptions",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
}
