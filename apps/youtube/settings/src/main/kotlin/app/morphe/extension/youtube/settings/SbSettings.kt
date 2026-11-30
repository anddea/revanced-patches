package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.action
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.color
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object SbSettings : SettingsGroup(YouTubeSettingsStrings) {
    private val behaviours =
        listOf(
            Choice("skip", YouTubeSettingsStrings.sbSkipAutomatically),
            Choice("skip-once", YouTubeSettingsStrings.sbSkipAutomaticallyOnce),
            Choice("manual-skip", YouTubeSettingsStrings.sbSkipShowbutton),
            Choice("seekbar-only", YouTubeSettingsStrings.sbSkipSeekbaronly),
            Choice("ignore", YouTubeSettingsStrings.sbSkipIgnore),
        )
    private val behavioursWithoutSkipOnce = behaviours.filter { it.value != "skip-once" }

    val sbEnabled by
        toggle(default = true, key = "sb_enabled", takesEffect = TakesEffect.IMMEDIATELY)
    val sbOfflineSegments by
        toggle(default = true, key = "sb_offline_segments", takesEffect = TakesEffect.IMMEDIATELY)
    val sbPrivateUserId by
        text(
            default = "",
            key = "sb_private_user_id_Do_Not_Share",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val sbCreateNewSegmentStep by
        text(
            default = "150",
            key = "sb_create_new_segment_step",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val sbNewSegmentPanelPosition by
        text(
            default = "0",
            key = "sb_new_segment_panel_position",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val sbVotingButton by
        toggle(
            default = false,
            key = "sb_voting_button",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("sb_voting_button"),
        )
    val sbCreateNewSegment by
        toggle(
            default = false,
            key = "sb_create_new_segment",
            takesEffect = TakesEffect.IMMEDIATELY,
            icon = PreferenceIcons.icon("revanced_preference_screen_sb"),
        )
    val sbSquareLayout by
        toggle(default = false, key = "sb_square_layout", takesEffect = TakesEffect.IMMEDIATELY)
    val sbCompactSkipButton by
        toggle(
            default = false,
            key = "sb_compact_skip_button",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val sbAutoHideSkipButton by
        toggle(
            default = true,
            key = "sb_auto_hide_skip_button",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val sbAutoHideSkipButtonDuration by
        choice(
            default = "FOUR_SECONDS",
            choices =
                listOf(
                    Choice("ONE_SECOND", YouTubeSettingsStrings.sbAutoHideSkipButtonDurationOneSecond),
                    Choice("TWO_SECONDS", YouTubeSettingsStrings.sbAutoHideSkipButtonDurationTwoSeconds),
                    Choice("THREE_SECONDS", YouTubeSettingsStrings.sbAutoHideSkipButtonDurationThreeSeconds),
                    Choice("FOUR_SECONDS", YouTubeSettingsStrings.sbAutoHideSkipButtonDurationFourSeconds),
                    Choice("FIVE_SECONDS", YouTubeSettingsStrings.sbAutoHideSkipButtonDurationFiveSeconds),
                    Choice("SIX_SECONDS", YouTubeSettingsStrings.sbAutoHideSkipButtonDurationSixSeconds),
                    Choice("SEVEN_SECONDS", YouTubeSettingsStrings.sbAutoHideSkipButtonDurationSevenSeconds),
                    Choice("EIGHT_SECONDS", YouTubeSettingsStrings.sbAutoHideSkipButtonDurationEightSeconds),
                    Choice("NINE_SECONDS", YouTubeSettingsStrings.sbAutoHideSkipButtonDurationNineSeconds),
                    Choice("TEN_SECONDS", YouTubeSettingsStrings.sbAutoHideSkipButtonDurationTenSeconds),
                ),
            key = "sb_auto_hide_skip_button_duration",
            takesEffect = TakesEffect.IMMEDIATELY,
            showValue = false,
        )
    val sbToastOnSkip by
        toggle(default = true, key = "sb_toast_on_skip", takesEffect = TakesEffect.IMMEDIATELY)
    val sbToastOnSkipDuration by
        choice(
            default = "FOUR_SECONDS",
            choices =
                listOf(
                    Choice("ONE_SECOND", YouTubeSettingsStrings.sbToastOnSkipDurationOneSecond),
                    Choice("TWO_SECONDS", YouTubeSettingsStrings.sbToastOnSkipDurationTwoSeconds),
                    Choice("THREE_SECONDS", YouTubeSettingsStrings.sbToastOnSkipDurationThreeSeconds),
                    Choice("FOUR_SECONDS", YouTubeSettingsStrings.sbToastOnSkipDurationFourSeconds),
                    Choice("FIVE_SECONDS", YouTubeSettingsStrings.sbToastOnSkipDurationFiveSeconds),
                    Choice("SIX_SECONDS", YouTubeSettingsStrings.sbToastOnSkipDurationSixSeconds),
                    Choice("SEVEN_SECONDS", YouTubeSettingsStrings.sbToastOnSkipDurationSevenSeconds),
                    Choice("EIGHT_SECONDS", YouTubeSettingsStrings.sbToastOnSkipDurationEightSeconds),
                    Choice("NINE_SECONDS", YouTubeSettingsStrings.sbToastOnSkipDurationNineSeconds),
                    Choice("TEN_SECONDS", YouTubeSettingsStrings.sbToastOnSkipDurationTenSeconds),
                ),
            key = "sb_toast_on_skip_duration",
            takesEffect = TakesEffect.IMMEDIATELY,
            showValue = false,
        )
    val sbToastOnConnectionError by
        toggle(
            default = true,
            key = "sb_toast_on_connection_error",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val sbTrackSkipCount by
        toggle(default = true, key = "sb_track_skip_count", takesEffect = TakesEffect.IMMEDIATELY)
    val sbSegmentMinDuration by
        text(default = "0", key = "sb_min_segment_duration", takesEffect = TakesEffect.IMMEDIATELY)
    val sbVideoLengthWithoutSegments by
        toggle(
            default = false,
            key = "sb_video_length_without_segments",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val sbApiUrl by
        text(
            default = "https://sponsor.ajay.app",
            key = "sb_api_url",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val sbUserIsVip by
        toggle(default = false, key = "sb_user_is_vip", takesEffect = TakesEffect.IMMEDIATELY)
    val sbLocalTimeSavedNumberSegments by
        text(
            default = "0",
            key = "sb_local_time_saved_number_segments",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val sbLocalTimeSavedMilliseconds by
        text(
            default = "0",
            key = "sb_local_time_saved_milliseconds",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val sbCategorySponsor by
        choice(
            default = "skip-once",
            choices = behaviours,
            key = "sb_sponsor",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val sbCategorySponsorColor by
        color(
            default = 0xCC00D400,
            key = "sb_sponsor_color",
            takesEffect = TakesEffect.IMMEDIATELY,
            opacity = true,
            choice = sbCategorySponsor,
        )
    val sbCategorySelfPromo by
        choice(
            default = "manual-skip",
            choices = behaviours,
            key = "sb_selfpromo",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val sbCategorySelfPromoColor by
        color(
            default = 0xCCFFFF00,
            key = "sb_selfpromo_color",
            takesEffect = TakesEffect.IMMEDIATELY,
            opacity = true,
            choice = sbCategorySelfPromo,
        )
    val sbCategoryInteraction by
        choice(
            default = "manual-skip",
            choices = behaviours,
            key = "sb_interaction",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val sbCategoryInteractionColor by
        color(
            default = 0xCCCC00FF,
            key = "sb_interaction_color",
            takesEffect = TakesEffect.IMMEDIATELY,
            opacity = true,
            choice = sbCategoryInteraction,
        )
    val sbCategoryHighlight by
        choice(
            default = "manual-skip",
            choices = behavioursWithoutSkipOnce,
            key = "sb_highlight",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val sbCategoryHighlightColor by
        color(
            default = 0xCCFF1684,
            key = "sb_highlight_color",
            takesEffect = TakesEffect.IMMEDIATELY,
            opacity = true,
            choice = sbCategoryHighlight,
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
            default = 0xCC395699,
            key = "sb_hook_color",
            takesEffect = TakesEffect.IMMEDIATELY,
            opacity = true,
            choice = sbCategoryHook,
        )
    val sbCategoryIntro by
        choice(
            default = "manual-skip",
            choices = behaviours,
            key = "sb_intro",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val sbCategoryIntroColor by
        color(
            default = 0xCC00FFFF,
            key = "sb_intro_color",
            takesEffect = TakesEffect.IMMEDIATELY,
            opacity = true,
            choice = sbCategoryIntro,
        )
    val sbCategoryOutro by
        choice(
            default = "manual-skip",
            choices = behaviours,
            key = "sb_outro",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val sbCategoryOutroColor by
        color(
            default = 0xCC0202ED,
            key = "sb_outro_color",
            takesEffect = TakesEffect.IMMEDIATELY,
            opacity = true,
            choice = sbCategoryOutro,
        )
    val sbCategoryPreview by
        choice(
            default = "ignore",
            choices = behaviours,
            key = "sb_preview",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val sbCategoryPreviewColor by
        color(
            default = 0xCC008FD6,
            key = "sb_preview_color",
            takesEffect = TakesEffect.IMMEDIATELY,
            opacity = true,
            choice = sbCategoryPreview,
        )
    val sbCategoryFiller by
        choice(
            default = "ignore",
            choices = behaviours,
            key = "sb_filler",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val sbCategoryFillerColor by
        color(
            default = 0xCC7300FF,
            key = "sb_filler_color",
            takesEffect = TakesEffect.IMMEDIATELY,
            opacity = true,
            choice = sbCategoryFiller,
        )
    val sbCategoryMusicOfftopic by
        choice(
            default = "manual-skip",
            choices = behaviours,
            key = "sb_music_offtopic",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val sbCategoryMusicOfftopicColor by
        color(
            default = 0xCCFF9900,
            key = "sb_music_offtopic_color",
            takesEffect = TakesEffect.IMMEDIATELY,
            opacity = true,
            choice = sbCategoryMusicOfftopic,
        )
    val sbCategoryUnsubmitted by
        text(default = "skip", key = "sb_unsubmitted", takesEffect = TakesEffect.IMMEDIATELY)
    val sbCategoryUnsubmittedColor by
        color(
            default = 0xFFFFFFFF,
            opacity = true,
            key = "sb_unsubmitted_color",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val sbLastVipCheck by
        text(default = "0", key = "sb_last_vip_check", takesEffect = TakesEffect.IMMEDIATELY)
    val sbHideExportWarning by
        toggle(
            default = false,
            key = "sb_hide_export_warning",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val sbSeenGuidelines by
        toggle(default = false, key = "sb_seen_guidelines", takesEffect = TakesEffect.IMMEDIATELY)
    val sbGuidelines by action(key = "sb_guidelines")
    val sbImportExport by action(key = "sb_import_export")
    val sbAboutApi by action(key = "revanced_sb_about_api")
    val sbStats by action(key = "revanced_sb_stats")
}
