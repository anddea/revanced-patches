package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Slider
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.action
import app.reseam.patch.settings.note
import app.reseam.patch.settings.number
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object AisListSettings : SettingsGroup(YouTubeSettingsStrings) {
    val hideAislistBlocklistHome by
        toggle(
            default = false,
            key = "revanced_hide_aislist_blocklist_home",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideAislistBlocklistSearch by
        toggle(
            default = false,
            key = "revanced_hide_aislist_blocklist_search",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideAislistWarnlistHome by
        toggle(
            default = false,
            key = "revanced_hide_aislist_warnlist_home",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideAislistWarnlistSearch by
        toggle(
            default = false,
            key = "revanced_hide_aislist_warnlist_search",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val aislistBlocklistCache by
        text(
            default = "",
            key = "revanced_aislist_blocklist_cache",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val aislistWarnlistCache by
        text(
            default = "",
            key = "revanced_aislist_warnlist_cache",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val aislistLastFetchMs by
        text(
            default = "0",
            key = "revanced_aislist_last_fetch_ms",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val aislistHideCountHome by
        text(
            default = "0",
            key = "revanced_aislist_hide_count_home",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val aislistHideCountSearch by
        text(
            default = "0",
            key = "revanced_aislist_hide_count_search",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val aislistHides24h by
        text(default = "", key = "revanced_aislist_hides_24h", takesEffect = TakesEffect.IMMEDIATELY)
    val aislistSubmitFlyoutMenu by
        toggle(
            default = false,
            key = "revanced_aislist_submit_flyout_menu",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val aislistSubmitUsername by
        text(
            default = "",
            key = "revanced_aislist_submit_username",
            takesEffect = TakesEffect.IMMEDIATELY,
            showValue = false,
        )
    val hideVideoByViewCountsHome by
        toggle(
            default = false,
            key = "revanced_hide_video_by_view_counts_home",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideVideoByViewCountsSearch by
        toggle(
            default = false,
            key = "revanced_hide_video_by_view_counts_search",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideVideoByViewCountsSubscriptions by
        toggle(
            default = false,
            key = "revanced_hide_video_by_view_counts_subscriptions",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideVideoViewCountsLessThan by
        number(
            default = 1000.0,
            key = "revanced_hide_video_view_counts_less_than",
            slider = Slider(0.0, 1_000_000_000_000.0, 1_000.0, logarithmic = true),
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideVideoViewCountsGreaterThan by
        number(
            default = 1000000000000.0,
            key = "revanced_hide_video_view_counts_greater_than",
            slider = Slider(0.0, 1_000_000_000_000.0, 1_000.0, logarithmic = true),
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val hideVideoViewCountsMultiplier by
        text(
            default = "K -> 1 000\nM -> 1 000 000\nB -> 1 000 000 000\nviews -> views",
            multiline = true,
            key = "revanced_hide_video_view_counts_multiplier",
            showValue = false,
        )
    val hideAislistAttribution by action(key = "revanced_hide_aislist_attribution")
    val aislistHiddenDay by action(key = "revanced_hide_stats_hidden_24h")
    val aislistHiddenAllTime by action(key = "revanced_hide_stats_hidden_all")
    val aislistBlocklistChannels by note(key = "revanced_hide_aislist_stats_blocklist_channels")
    val aislistWarnlistChannels by note(key = "revanced_hide_aislist_stats_warnlist_channels")
    val hideAislistAbout by note(key = "revanced_hide_aislist_about")
}
