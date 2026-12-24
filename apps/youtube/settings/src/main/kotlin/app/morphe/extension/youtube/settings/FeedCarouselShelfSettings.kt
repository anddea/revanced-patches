package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.note
import app.reseam.patch.settings.toggle

object FeedCarouselShelfSettings : SettingsGroup(YouTubeSettingsStrings) {
    val hideCarouselShelfHome by
        toggle(
            default = false,
            key = "revanced_hide_carousel_shelf_home",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideCarouselShelfSearch by
        toggle(
            default = false,
            key = "revanced_hide_carousel_shelf_search",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideCarouselShelfSubscriptions by
        toggle(
            default = false,
            key = "revanced_hide_carousel_shelf_subscriptions",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideCarouselShelfAbout by note(key = "revanced_hide_carousel_shelf_about")
}
