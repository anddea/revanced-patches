package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.toggle

object ExploreMenuComponentsSettings : SettingsGroup(YouTubeSettingsStrings) {
    val hidePostsMenu by toggle(default = false, key = "revanced_hide_posts_menu", takesEffect = TakesEffect.IMMEDIATELY, icon = PreferenceIcons.icon("revanced_hide_posts_menu"))
    val hideExploreButton by
        toggle(
            default = false,
            key = "revanced_hide_explore_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_preference_screen_explore_menu"),
        )
    val hideCoursesMenu by
        toggle(
            default = false,
            key = "revanced_hide_courses_menu",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_courses_menu"),
        )
    val hideFashionMenu by
        toggle(
            default = false,
            key = "revanced_hide_fashion_menu",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_fashion_menu"),
        )
    val hideGamingMenu by
        toggle(
            default = false,
            key = "revanced_hide_gaming_menu",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_gaming_menu"),
        )
    val hideHypeMenu by
        toggle(
            default = false,
            key = "revanced_hide_hype_menu",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_hype_button"),
        )
    val hideLearningMenu by
        toggle(
            default = false,
            key = "revanced_hide_learning_menu",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_learning_menu"),
        )
    val hideLiveMenu by
        toggle(
            default = false,
            key = "revanced_hide_live_menu",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_live_menu"),
        )
    val hideMembershipsMenu by
        toggle(
            default = false,
            key = "revanced_hide_memberships_menu",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_memberships_menu"),
        )
    val hideMoviesMenu by
        toggle(
            default = false,
            key = "revanced_hide_movies_menu",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_movies_menu"),
        )
    val hideMusicMenu by
        toggle(
            default = false,
            key = "revanced_hide_music_menu",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_music_menu"),
        )
    val hideNewsMenu by
        toggle(
            default = false,
            key = "revanced_hide_news_menu",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_news_menu"),
        )
    val hidePlayablesMenu by
        toggle(
            default = false,
            key = "revanced_hide_playables_menu",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_playables_menu"),
        )
    val hidePodcastsMenu by
        toggle(
            default = false,
            key = "revanced_hide_podcasts_menu",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_quick_actions_open_mix_playlist_button"),
        )
    val hideShoppingMenu by
        toggle(
            default = false,
            key = "revanced_hide_shopping_menu",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("subscription_product_setting_key"),
        )
    val hideSportsMenu by
        toggle(
            default = false,
            key = "revanced_hide_sports_menu",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_sports_menu"),
        )
    val hideYoutubeCreateMenu by
        toggle(
            default = false,
            key = "revanced_hide_youtube_create_menu",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_navigation_create_button"),
        )
    val hideYoutubeKidsMenu by
        toggle(
            default = false,
            key = "revanced_hide_youtube_kids_menu",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_youtube_kids_menu"),
        )
    val hideYoutubeMusicMenu by
        toggle(
            default = false,
            key = "revanced_hide_youtube_music_menu",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_player_youtube_music_button"),
        )
    val hideYoutubePremiumMenu by
        toggle(
            default = false,
            key = "revanced_hide_youtube_premium_menu",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("premium_early_access_browse_page_key"),
        )
    val hideYoutubeStudioMenu by
        toggle(
            default = false,
            key = "revanced_hide_youtube_studio_menu",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_youtube_studio_menu"),
        )
    val hideYoutubeWorksMenu by
        toggle(
            default = false,
            key = "revanced_hide_youtube_works_menu",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("about_key"),
        )
    val hidePrivacyTosFooter by
        toggle(
            default = false,
            key = "revanced_hide_privacy_tos_footer",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("privacy_key"),
        )
}
