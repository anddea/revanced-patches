package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object FeedChannelPageSettings : SettingsGroup(YouTubeSettingsStrings) {
    val hideChannelTab by
        toggle(
            default = false,
            key = "revanced_hide_channel_tab",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideChannelTabFilterStrings by
        text(
            default = "",
            multiline = true,
            key = "revanced_hide_channel_tab_filter_strings",
            showValue = false,
        )
    val hideCommunityButton by
        toggle(
            default = true,
            key = "revanced_hide_community_button",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideGetPremiumButton by
        toggle(
            default = false,
            key = "revanced_hide_get_premium_button",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideJoinButtonInChannelPage by
        toggle(
            default = false,
            key = "revanced_hide_join_button_in_channel_page",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideLinksPreview by
        toggle(
            default = true,
            key = "revanced_hide_links_preview",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideMembersShelf by
        toggle(
            default = true,
            key = "revanced_hide_members_shelf",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideStoreButton by
        toggle(
            default = true,
            key = "revanced_hide_store_button",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideSubscribeButtonInChannelPage by
        toggle(
            default = false,
            key = "revanced_hide_subscribe_button_in_channel_page",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
}
