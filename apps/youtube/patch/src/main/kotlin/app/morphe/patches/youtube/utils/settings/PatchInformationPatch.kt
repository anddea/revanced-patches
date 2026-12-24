package app.morphe.patches.youtube.utils.settings

import app.morphe.extension.youtube.settings.YouTubeSettingsStrings
import app.morphe.patches.youtube.utils.patch.PatchList
import app.reseam.patch.ReseamPatch
import app.reseam.patch.patch
import app.reseam.patch.settings.StringRef
import app.reseam.patch.settings.noteOf
import app.reseam.patch.settings.section

// RVX's patch information page: each heading with the patches under it, in RVX's order.
private val patchInformation: List<Pair<StringRef, List<PatchList>>> = listOf(
    YouTubeSettingsStrings.sectionRevancedPreferenceScreenAdsTitle to listOf(
        PatchList.HIDE_ADS,
    ),
    YouTubeSettingsStrings.sectionRevancedDearrowVoteTitle to listOf(
        PatchList.DEARROW,
        PatchList.BYPASS_IMAGE_REGION_RESTRICTIONS,
    ),
    YouTubeSettingsStrings.sectionRevancedPreferenceScreenFeedTitle to listOf(
        PatchList.DISABLE_AUTO_FEED_REFRESH,
        PatchList.HIDE_FEED_COMPONENTS,
        PatchList.HIDE_FEED_FLYOUT_MENU,
        PatchList.PLAYBACK_IN_FEEDS,
        PatchList.SKIP_SILENCE,
    ),
    YouTubeSettingsStrings.sectionRevancedPreferenceScreenGeneralTitle to listOf(
        PatchList.CHANGE_FORM_FACTOR,
        PatchList.CHANGE_START_PAGE,
        PatchList.CUSTOM_DPI,
        PatchList.DISABLE_FORCED_AUTO_CAPTIONS,
        PatchList.DISABLE_LAYOUT_UPDATES,
        PatchList.DISABLE_SIGN_IN_TO_TV_POPUP,
        PatchList.ENABLE_GRADIENT_LOADING_SCREEN,
        PatchList.FORCE_ORIGINAL_AUDIO,
        PatchList.HIDE_LAYOUT_COMPONENTS,
        PatchList.HOOK_DOWNLOAD_ACTIONS,
        PatchList.OVERRIDE_YOUTUBE_MUSIC_BUTTONS,
        PatchList.NAVIGATION_BAR_COMPONENTS,
        PatchList.REMOVE_VIEWER_DISCRETION_DIALOG,
        PatchList.SET_TRANSCRIPT_COOKIES,
        PatchList.SETTINGS_MENU_FILTER,
        PatchList.SNACK_BAR_COMPONENTS,
        PatchList.SPOOF_APP_VERSION,
        PatchList.TOOLBAR_COMPONENTS,
        PatchList.WIDE_SEARCH_BAR,
    ),
    YouTubeSettingsStrings.sectionRevancedPreferenceScreenPlayerTitle to listOf(
        PatchList.AMBIENT_MODE_CONTROL,
        PatchList.CHANGE_PLAYER_FLYOUT_MENU_TOGGLES,
        PatchList.DESCRIPTION_COMPONENTS,
        PatchList.DISABLE_HAPTIC_FEEDBACK,
        PatchList.DISABLE_RESUMING_MINIPLAYER_ON_STARTUP,
        PatchList.FULLSCREEN_COMPONENTS,
        PatchList.HIDE_ACTION_BUTTONS,
        PatchList.HIDE_COMMENTS_COMPONENTS,
        PatchList.HIDE_PLAYER_BUTTONS,
        PatchList.HIDE_PLAYER_FLYOUT_MENU,
        PatchList.MINIPLAYER,
        PatchList.OVERLAY_BUTTONS,
        PatchList.FEED_VIDEO_ACTIONS,
        PatchList.DOWNLOAD_POST_IMAGES,
        PatchList.COPY_TEXT,
        PatchList.PICTURE_IN_PICTURE_BUTTON,
        PatchList.PLAYER_COMPONENTS,
        PatchList.RELOAD_VIDEO,
        PatchList.SAVE_TO_WATCH_LATER,
        PatchList.SEEKBAR_COMPONENTS,
    ),
    YouTubeSettingsStrings.sectionRevancedChangeStartPageEntryShorts to listOf(
        PatchList.DISABLE_RESUMING_SHORTS_ON_STARTUP,
        PatchList.SHORTS_COMPONENTS,
    ),
    YouTubeSettingsStrings.sectionRevancedPreferenceScreenSwipeControlsTitle to listOf(
        PatchList.SWIPE_CONTROLS,
    ),
    YouTubeSettingsStrings.sectionRevancedPreferenceScreenVideoTitle to listOf(
        PatchList.GEMINI,
        PatchList.SPOOF_VIDEO_STREAMS,
        PatchList.VIDEO_PLAYBACK,
        PatchList.VOICE_OVER_TRANSLATION,
    ),
    YouTubeSettingsStrings.sectionRevancedPreferenceScreenMiscTitle to listOf(
        PatchList.BYPASS_URL_REDIRECTS,
        PatchList.CHANGE_SHARE_SHEET,
        PatchList.DISABLE_QUIC_PROTOCOL,
        PatchList.ENABLE_DEBUG_LOGGING,
        PatchList.OPEN_LINKS_EXTERNALLY,
        PatchList.REMOVE_BACKGROUND_PLAYBACK_RESTRICTIONS,
        PatchList.SANITIZE_SHARING_LINKS,
        PatchList.WATCH_HISTORY,
    ),
    YouTubeSettingsStrings.sectionRevancedPreferenceCategoryOthers to listOf(
        PatchList.CUSTOM_BRANDING_FOR_YOUTUBE,
        PatchList.CUSTOM_DOUBLE_TAP_LENGTH,
        PatchList.CUSTOM_SHORTS_ACTION_BUTTONS,
        PatchList.GMSCORE_SUPPORT,
        PatchList.HIDE_ACCESSIBILITY_CONTROLS_DIALOG,
        PatchList.HIDE_SHORTS_DIMMING,
        PatchList.HIDE_SHORTCUTS,
        PatchList.RETURN_YOUTUBE_DISLIKE,
        PatchList.RETURN_YOUTUBE_USERNAME,
        PatchList.SETTINGS_FOR_YOUTUBE,
        PatchList.SPONSORBLOCK,
        PatchList.THEME,
        PatchList.TRANSLATIONS_FOR_YOUTUBE,
        PatchList.VISUAL_PREFERENCES_ICONS_FOR_YOUTUBE,
    ),
)

// RVX's page names these patches without "for YouTube".
private val rvxTitles: Map<PatchList, StringRef> = mapOf(
    PatchList.CUSTOM_BRANDING_FOR_YOUTUBE to YouTubeSettingsStrings.patchInformationCustomBranding,
    PatchList.SETTINGS_FOR_YOUTUBE to YouTubeSettingsStrings.patchInformationSettings,
    PatchList.TRANSLATIONS_FOR_YOUTUBE to YouTubeSettingsStrings.patchInformationTranslations,
    PatchList.VISUAL_PREFERENCES_ICONS_FOR_YOUTUBE to YouTubeSettingsStrings.patchInformationVisualPreferencesIcons,
)

/** Lists RVX's patches on the patch information page, each as included or excluded by this run. */
internal val patchInformationPatch: ReseamPatch = patch {
    dependsOn(youtubeSettings)

    afterDependents {
        youtubeSettings.register(
            patchInformationPatch,
            patchInformation.map { (heading, patches) ->
                val notes = patches.map { patch ->
                    noteOf(
                        key = "revanced_patch_information_${patch.name.lowercase()}",
                        title = rvxTitles[patch] ?: patch.title,
                        summary =
                            if (patch.included) YouTubeSettingsStrings.patchesIncluded
                            else YouTubeSettingsStrings.patchesExcluded,
                    )
                }
                section(YouTubeSettingsPages.patchInformation, heading, *notes.toTypedArray())
            },
        )
    }
}
