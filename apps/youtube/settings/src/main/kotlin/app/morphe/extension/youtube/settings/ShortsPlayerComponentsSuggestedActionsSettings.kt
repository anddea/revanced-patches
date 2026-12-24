package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.toggle

object ShortsPlayerComponentsSuggestedActionsSettings : SettingsGroup(YouTubeSettingsStrings) {
    val hideShortsBuySuperThanksButton by
        toggle(
            default = false,
            key = "revanced_hide_shorts_buy_super_thanks_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_thanks_button"),
        )
    val hideShortsGreenScreenButton by
        toggle(
            default = false,
            key = "revanced_hide_shorts_green_screen_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_shorts_green_screen_button"),
        )
    val hideShortsLocationButton by
        toggle(
            default = false,
            key = "revanced_hide_shorts_location_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_shorts_location_button"),
        )
    val hideShortsSaveMusicButton by
        toggle(
            default = false,
            key = "revanced_hide_shorts_save_music_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_shorts_save_music_button"),
        )
    val hideShortsSearchSuggestionsButton by
        toggle(
            default = false,
            key = "revanced_hide_shorts_search_suggestions_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_shorts_shelf_search"),
        )
    val hideShortsShopButton by
        toggle(
            default = false,
            key = "revanced_hide_shorts_shop_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_shop_button"),
        )
    val hideShortsTaggedProducts by
        toggle(
            default = false,
            key = "revanced_hide_shorts_tagged_products",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_shorts_tagged_products"),
        )
    val hideShortsUseThisSoundButton by
        toggle(
            default = false,
            key = "revanced_hide_shorts_use_this_sound_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_shorts_use_this_sound_button"),
        )
    val hideShortsUseThisTemplateButton by
        toggle(
            default = false,
            key = "revanced_hide_shorts_use_this_template_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_shorts_use_this_template_button"),
        )
    val hideShortsNewPostsButton by
        toggle(
            default = false,
            key = "revanced_hide_shorts_new_posts_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_shorts_new_posts_button"),
        )
    val hideShortsHashtagButton by
        toggle(
            default = false,
            key = "revanced_hide_shorts_hashtag_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_hide_shorts_hashtag_button"),
        )
}
