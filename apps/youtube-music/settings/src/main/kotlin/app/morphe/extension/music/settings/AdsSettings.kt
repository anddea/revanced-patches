package app.morphe.extension.music.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.toggle

object AdsSettings : SettingsGroup(MusicSettingsStrings) {
    val hideGeneralAds by toggle(default = true, key = "revanced_hide_general_ads")
    val hideMusicAds by toggle(default = true, key = "revanced_hide_music_ads")
    val hidePaidPromotionLabel by toggle(default = true, key = "revanced_hide_paid_promotion_label")
    val hidePremiumPromotion by toggle(default = true, key = "revanced_hide_premium_promotion")
    val hidePremiumRenewal by toggle(default = true, key = "revanced_hide_premium_renewal")
}
