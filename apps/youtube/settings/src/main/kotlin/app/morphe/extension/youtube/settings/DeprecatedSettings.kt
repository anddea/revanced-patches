package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object DeprecatedSettings : SettingsGroup(YouTubeSettingsStrings) {
    val deprecatedMorpheOverrideYoutubeMusicButton by
        toggle(default = false, key = "morphe_override_youtube_music_button")
    val deprecatedRevancedOverrideYoutubeMusicButton by
        toggle(default = false, key = "revanced_override_youtube_music_button")
    val deprecatedRevancedThirdPartyYoutubeMusicPackageName by
        text(
            default = "com.google.android.apps.youtube.music",
            key = "revanced_third_party_youtube_music_package_name",
        )
    val deprecatedSwipeOverlayRectSize by
        text(
            default = "20",
            key = "revanced_swipe_overlay_rect_size",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val deprecatedSbCategorySponsorOpacity by
        text(default = "0.8", key = "sb_sponsor_opacity", takesEffect = TakesEffect.IMMEDIATELY)
    val deprecatedSbCategorySelfPromoOpacity by
        text(default = "0.8", key = "sb_selfpromo_opacity", takesEffect = TakesEffect.IMMEDIATELY)
    val deprecatedSbCategoryInteractionOpacity by
        text(default = "0.8", key = "sb_interaction_opacity", takesEffect = TakesEffect.IMMEDIATELY)
    val deprecatedSbCategoryHighlightOpacity by
        text(default = "0.8", key = "sb_highlight_opacity", takesEffect = TakesEffect.IMMEDIATELY)
    val deprecatedSbCategoryHookOpacity by
        text(default = "0.8", key = "sb_hook_opacity", takesEffect = TakesEffect.IMMEDIATELY)
    val deprecatedSbCategoryIntroOpacity by
        text(default = "0.8", key = "sb_intro_opacity", takesEffect = TakesEffect.IMMEDIATELY)
    val deprecatedSbCategoryOutroOpacity by
        text(default = "0.8", key = "sb_outro_opacity", takesEffect = TakesEffect.IMMEDIATELY)
    val deprecatedSbCategoryPreviewOpacity by
        text(default = "0.8", key = "sb_preview_opacity", takesEffect = TakesEffect.IMMEDIATELY)
    val deprecatedSbCategoryFillerOpacity by
        text(default = "0.8", key = "sb_filler_opacity", takesEffect = TakesEffect.IMMEDIATELY)
    val deprecatedSbCategoryMusicOfftopicOpacity by
        text(
            default = "0.8",
            key = "sb_music_offtopic_opacity",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
}
