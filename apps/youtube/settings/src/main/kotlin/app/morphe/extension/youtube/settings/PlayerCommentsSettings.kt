package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object PlayerCommentsSettings : SettingsGroup(YouTubeSettingsStrings) {
    val hideCommentsCarousel by
        toggle(
            default = false,
            key = "revanced_hide_comments_carousel",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideCommentsCarouselFilterStrings by
        text(
            default = "",
            multiline = true,
            key = "revanced_hide_comments_carousel_filter_strings",
            showValue = false,
        )
    val hideCommentsCarouselFilterType by
        toggle(
            default = true,
            key = "revanced_hide_comments_carousel_filter_type",
        )
    val hideAiChatSummary by
        toggle(
            default = false,
            key = "revanced_hide_ai_chat_summary",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideAiCommentsSummary by
        toggle(
            default = false,
            key = "revanced_hide_ai_comments_summary",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideChannelGuidelines by
        toggle(
            default = true,
            key = "revanced_hide_channel_guidelines",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideCommentsByMembers by
        toggle(
            default = false,
            key = "revanced_hide_comments_by_members",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideCommentsSection by
        toggle(
            default = false,
            key = "revanced_hide_comments_section",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideCommentsSectionInHomeFeed by
        toggle(
            default = false,
            key = "revanced_hide_comments_section_in_home_feed",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideCommentsCreateAShortButton by
        toggle(
            default = false,
            key = "revanced_hide_comments_create_a_short_button",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideCommentsEmojiAndTimestampButtons by
        toggle(
            default = false,
            key = "revanced_hide_comments_emoji_and_timestamp_buttons",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideCommentsGifsAndImages by
        toggle(
            default = false,
            key = "revanced_hide_comments_gifs_and_images",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideCommentsHighlightedSearchLinks by
        toggle(default = false, key = "revanced_hide_comments_highlighted_search_links")
    val hideLiveChatMessages by
        toggle(
            default = false,
            key = "revanced_hide_live_chat_messages",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hidePreviewComment by
        toggle(
            default = false,
            key = "revanced_hide_preview_comment",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hidePreviewCommentType by
        toggle(
            default = false,
            key = "revanced_hide_preview_comment_type",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hidePreviewCommentOldMethod by
        toggle(
            default = false,
            key = "revanced_hide_preview_comment_old_method",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hidePreviewCommentNewMethod by
        toggle(
            default = false,
            key = "revanced_hide_preview_comment_new_method",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideCommentsThanksButton by
        toggle(
            default = false,
            key = "revanced_hide_comments_thanks_button",
            icon = PreferenceIcons.icon("revanced_hide_thanks_button"),
        )
    val sanitizeCommentsCategoryBar by
        toggle(
            default = false,
            key = "revanced_sanitize_comments_category_bar",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
}
