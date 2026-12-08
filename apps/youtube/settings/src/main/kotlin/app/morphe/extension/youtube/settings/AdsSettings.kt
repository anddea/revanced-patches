package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object AdsSettings : SettingsGroup(YouTubeSettingsStrings) {
    val hideCreatorStoreShelf by
        toggle(
            default = true,
            key = "revanced_hide_creator_store_shelf",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideEndScreenStoreBanner by
        toggle(default = true, key = "revanced_hide_end_screen_store_banner")
    val hideGeneralAds by
        toggle(
            default = true,
            key = "revanced_hide_general_ads",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideMerchandiseShelf by
        toggle(
            default = true,
            key = "revanced_hide_merchandise_shelf",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hidePaidPromotionLabel by
        toggle(
            default = true,
            key = "revanced_hide_paid_promotion_label",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hidePlayerPopupAds by
        toggle(
            default = true,
            key = "revanced_hide_player_popup_ads",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideSelfSponsorCards by
        toggle(
            default = true,
            key = "revanced_hide_self_sponsor_cards",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideShoppingLinks by
        toggle(
            default = true,
            key = "revanced_hide_shopping_links",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideVideoAds by toggle(default = true, key = "revanced_hide_video_ads")
    val adsChannelWhitelist by
        text(
            default = "",
            key = "revanced_ads_channel_whitelist",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideViewProducts by
        toggle(
            default = true,
            key = "revanced_hide_view_products",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideWebSearchResults by
        toggle(
            default = true,
            key = "revanced_hide_web_search_results",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideYoutubePremiumPromotion by
        toggle(default = true, key = "revanced_hide_youtube_premium_promotion")
}
