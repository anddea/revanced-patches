package app.morphe.extension.music.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.action
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.color
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object SbSettings : SettingsGroup(MusicSettingsStrings) {
    private val behaviours =
        listOf(
            Choice("skip", MusicSettingsStrings.sbSkipAutomatically),
            Choice("skip-once", MusicSettingsStrings.sbSkipAutomaticallyOnce),
            Choice("ignore", MusicSettingsStrings.sbSkipIgnore),
        )

    val sbEnabled by
        toggle(default = true, key = "sb_enabled", takesEffect = TakesEffect.IMMEDIATELY)
    val sbToastOnConnectionError by
        toggle(
            default = true,
            key = "sb_toast_on_connection_error",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val sbToastOnSkip by
        toggle(default = true, key = "sb_toast_on_skip", takesEffect = TakesEffect.IMMEDIATELY)
    val sbApiUrl by
        text(
            default = "https://sponsor.ajay.app",
            key = "sb_api_url",
            takesEffect = TakesEffect.IMMEDIATELY,
            showValue = false,
        )
    val sbPrivateUserId by
        text(default = "", key = "sb_private_user_id", takesEffect = TakesEffect.IMMEDIATELY)
    val sbUserIsVip by
        toggle(default = false, key = "sb_user_is_vip", takesEffect = TakesEffect.IMMEDIATELY)
    val sbCategorySponsor by
        choice(
            default = "skip",
            choices = behaviours,
            key = "sb_sponsor",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val sbCategorySponsorColor by
        color(
            default = 0xFF00D400,
            key = "sb_sponsor_color",
            takesEffect = TakesEffect.IMMEDIATELY,
            opacity = true,
            choice = sbCategorySponsor,
        )
    val sbCategorySelfPromo by
        choice(
            default = "skip",
            choices = behaviours,
            key = "sb_selfpromo",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val sbCategorySelfPromoColor by
        color(
            default = 0xFFFFFF00,
            key = "sb_selfpromo_color",
            takesEffect = TakesEffect.IMMEDIATELY,
            opacity = true,
            choice = sbCategorySelfPromo,
        )
    val sbCategoryInteraction by
        choice(
            default = "skip",
            choices = behaviours,
            key = "sb_interaction",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val sbCategoryInteractionColor by
        color(
            default = 0xFFCC00FF,
            key = "sb_interaction_color",
            takesEffect = TakesEffect.IMMEDIATELY,
            opacity = true,
            choice = sbCategoryInteraction,
        )
    val sbCategoryHook by
        choice(
            default = "ignore",
            choices = behaviours,
            key = "sb_hook",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val sbCategoryHookColor by
        color(
            default = 0xFF395699,
            key = "sb_hook_color",
            takesEffect = TakesEffect.IMMEDIATELY,
            opacity = true,
            choice = sbCategoryHook,
        )
    val sbCategoryIntro by
        choice(
            default = "skip",
            choices = behaviours,
            key = "sb_intro",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val sbCategoryIntroColor by
        color(
            default = 0xFF00FFFF,
            key = "sb_intro_color",
            takesEffect = TakesEffect.IMMEDIATELY,
            opacity = true,
            choice = sbCategoryIntro,
        )
    val sbCategoryOutro by
        choice(
            default = "skip",
            choices = behaviours,
            key = "sb_outro",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val sbCategoryOutroColor by
        color(
            default = 0xFF0202ED,
            key = "sb_outro_color",
            takesEffect = TakesEffect.IMMEDIATELY,
            opacity = true,
            choice = sbCategoryOutro,
        )
    val sbCategoryPreview by
        choice(
            default = "skip",
            choices = behaviours,
            key = "sb_preview",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val sbCategoryPreviewColor by
        color(
            default = 0xFF008FD6,
            key = "sb_preview_color",
            takesEffect = TakesEffect.IMMEDIATELY,
            opacity = true,
            choice = sbCategoryPreview,
        )
    val sbCategoryFiller by
        choice(
            default = "skip",
            choices = behaviours,
            key = "sb_filler",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val sbCategoryFillerColor by
        color(
            default = 0xFF7300FF,
            key = "sb_filler_color",
            takesEffect = TakesEffect.IMMEDIATELY,
            opacity = true,
            choice = sbCategoryFiller,
        )
    val sbCategoryMusicOfftopic by
        choice(
            default = "skip",
            choices = behaviours,
            key = "sb_music_offtopic",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val sbCategoryMusicOfftopicColor by
        color(
            default = 0xFFFF9900,
            key = "sb_music_offtopic_color",
            takesEffect = TakesEffect.IMMEDIATELY,
            opacity = true,
            choice = sbCategoryMusicOfftopic,
        )
    val sbLastVipCheck by
        text(default = "0", key = "sb_last_vip_check", takesEffect = TakesEffect.IMMEDIATELY)
    val sbAboutApi by action(key = "sb_about_api")
}
