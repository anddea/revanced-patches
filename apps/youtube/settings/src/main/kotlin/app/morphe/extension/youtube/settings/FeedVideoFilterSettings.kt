package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.note
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object FeedVideoFilterSettings : SettingsGroup(YouTubeSettingsStrings) {
    val hideKeywordContentComments by
        toggle(
            default = false,
            key = "revanced_hide_keyword_content_comments",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_quick_actions_comment_button"),
        )
    val hideKeywordContentHome by
        toggle(
            default = false,
            key = "revanced_hide_keyword_content_home",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_navigation_home_button"),
        )
    val hideKeywordContentSearch by
        toggle(
            default = false,
            key = "revanced_hide_keyword_content_search",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_shorts_shelf_search"),
        )
    val hideKeywordContentSubscriptions by
        toggle(
            default = false,
            key = "revanced_hide_keyword_content_subscriptions",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_navigation_subscriptions_button"),
        )
    val hideKeywordContentPhrases by
        text(
            default = "",
            multiline = true,
            key = "revanced_hide_keyword_content_phrases",
            takesEffect = TakesEffect.IMMEDIATELY,
            showValue = false,
        )
    val hideKeywordContentUseAndOperator by
        toggle(
            default = false,
            key = "revanced_hide_keyword_content_use_and_operator",
        )
    val hideKeywordContentAbout by note(key = "revanced_hide_keyword_content_about")
    val hideKeywordContentAboutWholeWords by note(key = "revanced_hide_keyword_content_about_whole_words")
    val hideVideoByViewCountsAbout by note(key = "revanced_hide_video_by_view_counts_about")
}
