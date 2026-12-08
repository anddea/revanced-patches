package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.action
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.note
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object AlternativeThumbnailsSettings : SettingsGroup(YouTubeSettingsStrings) {
    val dearrowTitles by
        toggle(
            default = false,
            key = "revanced_dearrow_titles",
            icon = PreferenceIcons.icon("revanced_custom_branding_name"),
        )
    val dearrowTitlesIcon by toggle(default = true, key = "revanced_dearrow_titles_icon")
    val dearrowCleanUpTitles by toggle(default = false, key = "revanced_dearrow_clean_up_titles")
    val dearrowCasualMode by toggle(default = false, key = "revanced_dearrow_casual_mode")
    val dearrowVoteButton by
        toggle(
            default = false,
            key = "revanced_dearrow_vote_button",
            icon = PreferenceIcons.icon("revanced_dearrow_vote_button"),
        )
    val dearrowVoteTimeStep by
        text(
            default = "100",
            key = "revanced_dearrow_vote_time_step",
            takesEffect = TakesEffect.IMMEDIATELY,
            showValue = false,
        )
    val dearrowSeenGuidelines by
        toggle(
            default = false,
            key = "revanced_dearrow_seen_guidelines",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val dearrowCasualModeMinVotes by
        text(
            default = "2",
            key = "revanced_dearrow_casual_mode_min_votes",
            showValue = false,
        )
    val dearrowThumbnailHome by
        choice(
            default = "ORIGINAL",
            choices =
                listOf(
                    Choice("ORIGINAL", YouTubeSettingsStrings.dearrowThumbnailHomeOriginal),
                    Choice("DEARROW", YouTubeSettingsStrings.dearrowThumbnailHomeDearrow),
                    Choice("DEARROW_STILL_IMAGES", YouTubeSettingsStrings.dearrowThumbnailHomeDearrowStillImages),
                    Choice("STILL_IMAGES", YouTubeSettingsStrings.dearrowThumbnailHomeStillImages),
                ),
            key = "revanced_alt_thumbnail_home",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_navigation_home_button"),
        )
    val dearrowThumbnailPlayer by
        choice(
            default = "ORIGINAL",
            choices =
                listOf(
                    Choice("ORIGINAL", YouTubeSettingsStrings.dearrowThumbnailPlayerOriginal),
                    Choice("DEARROW", YouTubeSettingsStrings.dearrowThumbnailPlayerDearrow),
                    Choice("DEARROW_STILL_IMAGES", YouTubeSettingsStrings.dearrowThumbnailPlayerDearrowStillImages),
                    Choice("STILL_IMAGES", YouTubeSettingsStrings.dearrowThumbnailPlayerStillImages),
                ),
            key = "revanced_alt_thumbnail_player",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_preference_screen_player"),
        )
    val dearrowThumbnailSearch by
        choice(
            default = "ORIGINAL",
            choices =
                listOf(
                    Choice("ORIGINAL", YouTubeSettingsStrings.dearrowThumbnailSearchOriginal),
                    Choice("DEARROW", YouTubeSettingsStrings.dearrowThumbnailSearchDearrow),
                    Choice("DEARROW_STILL_IMAGES", YouTubeSettingsStrings.dearrowThumbnailSearchDearrowStillImages),
                    Choice("STILL_IMAGES", YouTubeSettingsStrings.dearrowThumbnailSearchStillImages),
                ),
            key = "revanced_alt_thumbnail_search",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_shorts_shelf_search"),
        )
    val dearrowThumbnailSubscriptions by
        choice(
            default = "ORIGINAL",
            choices =
                listOf(
                    Choice("ORIGINAL", YouTubeSettingsStrings.dearrowThumbnailSubscriptionsOriginal),
                    Choice("DEARROW", YouTubeSettingsStrings.dearrowThumbnailSubscriptionsDearrow),
                    Choice("DEARROW_STILL_IMAGES", YouTubeSettingsStrings.dearrowThumbnailSubscriptionsDearrowStillImages),
                    Choice("STILL_IMAGES", YouTubeSettingsStrings.dearrowThumbnailSubscriptionsStillImages),
                ),
            key = "revanced_alt_thumbnail_subscriptions",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_navigation_subscriptions_button"),
        )
    val dearrowThumbnailLibrary by
        choice(
            default = "ORIGINAL",
            choices =
                listOf(
                    Choice("ORIGINAL", YouTubeSettingsStrings.dearrowThumbnailLibraryOriginal),
                    Choice("DEARROW", YouTubeSettingsStrings.dearrowThumbnailLibraryDearrow),
                    Choice("DEARROW_STILL_IMAGES", YouTubeSettingsStrings.dearrowThumbnailLibraryDearrowStillImages),
                    Choice("STILL_IMAGES", YouTubeSettingsStrings.dearrowThumbnailLibraryStillImages),
                ),
            key = "revanced_alt_thumbnail_library",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_preference_screen_video"),
        )
    val dearrowApiUrl by
        text(
            default = "https://dearrow-thumb.ajay.app/api/v1/getThumbnail",
            key = "revanced_alt_thumbnail_dearrow_api_url",
            showValue = false,
        )
    val dearrowConnectionToast by
        toggle(
            default = false,
            key = "revanced_alt_thumbnail_dearrow_connection_toast",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val dearrowThumbnailStillsTime by
        choice(
            default = "MIDDLE",
            choices =
                listOf(
                    Choice("BEGINNING", YouTubeSettingsStrings.dearrowThumbnailStillsTimeBeginning),
                    Choice("MIDDLE", YouTubeSettingsStrings.dearrowThumbnailStillsTimeMiddle),
                    Choice("END", YouTubeSettingsStrings.dearrowThumbnailStillsTimeEnd),
                ),
            key = "revanced_alt_thumbnail_stills_time",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val dearrowAbout by action(key = "revanced_dearrow_about")
    val dearrowGuidelines by action(key = "revanced_dearrow_guidelines")
    val dearrowAccount by action(key = "revanced_dearrow_account")
    val altThumbnailStillsAbout by note(key = "revanced_alt_thumbnail_stills_about")
}
