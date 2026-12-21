/*
 * Copyright (C) 2024-2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 *
 * Licensed under the GNU General Public License v3.0.
 * Modified by lavinhoque33, 2026-10-21.
 *
 * ------------------------------------------------------------------------
 * GPLv3 Section 7 – Additional Terms & Attribution Requirements
 * ------------------------------------------------------------------------
 *
 * This file contains substantial original work by the author(s) listed above.
 *
 * In accordance with Section 7 of the GNU General Public License v3.0,
 * the following additional terms apply to this file:
 *
 * 1. Source Credit Preservation (Section 7(b)): This specific copyright notice
 *    and the list of original authors above must be preserved in any copy
 *    or derivative work. You may add your own copyright notice below it,
 *    but you may not remove the original one.
 *
 * 2. Origin & Modification Marking (Section 7(c)): Modified versions must be
 *    clearly marked as such (e.g., by adding a "Modified by" line or a new
 *    copyright notice) and must not be misrepresented as the original work.
 *
 * 3. Version Control Attribution (Section 7(b)): Any ports or substantial
 *    modifications must retain historical authorship credit in version control
 *    systems (e.g., Git), listing original author(s) appropriately and
 *    modifiers as committers or co-authors.
 *
 * 4. User Interface Attribution (Section 7(b)): Any works containing or
 *    derived from this material must maintain a visible credit or
 *    acknowledgment to the original author(s) within the application's
 *    user interface (e.g., in an "About" or "Credits" section).
 */

package app.morphe.patches.youtube.layout.visual

import app.morphe.extension.shared.settings.SharedPreferenceIcons
import app.morphe.extension.youtube.settings.PreferenceIcons
import app.morphe.patches.shared.bundledResource
import app.morphe.patches.shared.bundledResourceOrNull
import app.morphe.patches.shared.copyResources
import app.morphe.patches.shared.descendants
import app.morphe.patches.shared.layout.branding.installYouTubeRvxSettingsIconLayout
import app.morphe.patches.youtube.YouTubePatchStrings
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.patch.PatchList.VISUAL_PREFERENCES_ICONS_FOR_YOUTUBE
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.morphe.patches.shared.settings.installBackupPreferenceIcons
import app.morphe.patches.shared.settings.registerPreferenceIcons
import app.reseam.patch.PatchRuntime
import app.reseam.patch.XmlElement
import app.reseam.patch.patch
import app.reseam.patch.OptionPreset

private const val DEFAULT_ICON = "extension"
private const val EMPTY_ICON = "empty_icon"
private const val ICONS_DIRECTORY = "youtube/visual/icons"
private const val SETTINGS_ENTRY_KEY = "revanced_settings_key"

@Suppress("unused")
val visualPreferencesIconsPatch = patch(VISUAL_PREFERENCES_ICONS_FOR_YOUTUBE.title) {
    description(VISUAL_PREFERENCES_ICONS_FOR_YOUTUBE.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(settingsPatch)

    val settingsMenuIconOption = stringOption(
        key = "settingsMenuIcon",
        default = DEFAULT_ICON,
        presets = listOf(
            OptionPreset(YouTubePatchStrings.visualPreferencesIconsSettingsMenuIconExtension, DEFAULT_ICON),
            OptionPreset(YouTubePatchStrings.visualPreferencesIconsSettingsMenuIconGear, "gear"),
            OptionPreset(YouTubePatchStrings.visualPreferencesIconsSettingsMenuIconYtAlt, "yt_alt"),
            OptionPreset(YouTubePatchStrings.visualPreferencesIconsSettingsMenuIconRevanced, "revanced"),
            OptionPreset(YouTubePatchStrings.visualPreferencesIconsSettingsMenuIconRevancedColored, "revanced_colored"),
            OptionPreset(YouTubePatchStrings.visualPreferencesIconsSettingsMenuIconRvxLetters, "rvx_letters"),
            OptionPreset(YouTubePatchStrings.visualPreferencesIconsSettingsMenuIconRvxLettersBold, "rvx_letters_bold"),
        ),
        title = YouTubePatchStrings.visualPreferencesIconsSettingsMenuIcon,
        description = YouTubePatchStrings.visualPreferencesIconsSettingsMenuIconDescription,
        required = true,
    )

    val applyToAllOption = boolOption(
        key = "applyToAll",
        default = true,
        title = YouTubePatchStrings.visualPreferencesIconsApplyToAll,
        description = YouTubePatchStrings.visualPreferencesIconsApplyToAllDescription,
        required = true,
    )

    execute {
        val selectedIconType = options[settingsMenuIconOption].lowercase().replace(" ", "_")
        val preferenceKey = preferenceKey(options[applyToAllOption])

        // region copy shared resources

        val iconTemplate = bundledResource(ICONS_DIRECTORY, "drawable/icon.xml").decodeToString()
        preferenceKey.filterValues { it !in preferenceKey }.forEach { (title, pathData) ->
            resources.addFile(
                "drawable",
                "${title}_icon",
                "res/drawable/${title}_icon.xml",
                iconTemplate.replace("android:pathData=\"\"", "android:pathData=\"$pathData\"").encodeToByteArray(),
            )
        }

        resources.copyResources(ICONS_DIRECTORY, "drawable-xxhdpi", "$EMPTY_ICON.png")

        // endregion

        // region copy RVX settings menu icon

        // A custom icon type without bundled icons falls back to the extension icon.
        val iconDirectory = "$ICONS_DIRECTORY/$selectedIconType"
            .takeIf { bundledResourceOrNull(it, "drawable/revanced_settings_key_icon.xml") != null }
            ?: "$ICONS_DIRECTORY/$DEFAULT_ICON"
        resources.copyResources(iconDirectory, "drawable", "revanced_settings_key_icon.xml")

        installYouTubeRvxSettingsIconLayout()

        // endregion

        // The settings patch shows no icons on the settings screen; these show again.
        youtubeSettings.showIconsOf(preferenceKey.keys)
        if (options[applyToAllOption]) registerPreferenceIcons(preferenceKey, emptyTitles)
        installBackupPreferenceIcons()

        VISUAL_PREFERENCES_ICONS_FOR_YOUTUBE.markIncluded()
    }

    afterDependents {
        // region set visual preferences icon

        val applyToAll = options[applyToAllOption]
        val preferenceKey = preferenceKey(applyToAll)
        listOf("settings_fragment", "settings_fragment_cairo", "settings_fragment_legacy")
            .filter { resources.exists("xml", it) }
            .forEach { name ->
                val isCairoSettingsFragment = name == "settings_fragment_cairo"
                resources.editXml("xml", name) {
                    val elements = root.descendants().toList()
                    val shownKeys = elements.mapNotNullTo(mutableSetOf()) { it.preferenceKey }
                    elements.forEach { node ->
                        val key = node.preferenceKey ?: return@forEach
                        val isCairoSettingsMenu = isCairoSettingsFragment && key == SETTINGS_ENTRY_KEY
                        val drawableName = when {
                            isCairoSettingsFragment && key != SETTINGS_ENTRY_KEY -> null
                            key in preferenceKey -> iconOf(key, preferenceKey, shownKeys)
                            key == SETTINGS_ENTRY_KEY -> "${SETTINGS_ENTRY_KEY}_icon"
                            key in emptyTitles -> EMPTY_ICON
                            else -> null
                        } ?: return@forEach
                        if (drawableName == EMPTY_ICON && !applyToAll) return@forEach

                        if (isCairoSettingsMenu) {
                            // Remove dynamic icon binding to prevent programmatic tinting
                            node.removeAttribute("android:icon")
                            node.removeAttribute("android:iconTint")
                            node.removeAttribute("app:iconTint")
                            node["android:layout"] = "@layout/revanced_preference_with_icon"
                            node["app:iconSpaceReserved"] = "true"
                        } else {
                            node["android:icon"] = "@drawable/$drawableName"
                        }
                    }
                }
            }

        // endregion
    }
}

private val XmlElement.preferenceKey get() = this["android:key"]?.removePrefix("@string/")

/**
 * The drawable of [key]. A key maps to path data or to another key. An alias without a drawable
 * of its own uses the drawable of the key it maps to, or an empty icon when a row with that key
 * is already shown.
 */
private fun PatchRuntime.iconOf(key: String, preferenceKey: Map<String, String>, shownKeys: Set<String>): String {
    var iconKey = key
    val visitedKeys = mutableSetOf<String>()
    var useEmptyIcon = false
    while (visitedKeys.add(iconKey)) {
        val nextKey = preferenceKey[iconKey] ?: break
        if (nextKey !in preferenceKey) break
        iconKey = nextKey
        if (resources.exists("drawable", "${iconKey}_icon")) break
        if (iconKey in shownKeys) {
            useEmptyIcon = true
            break
        }
    }
    check(useEmptyIcon || resources.exists("drawable", "${iconKey}_icon")) {
        "Missing icon or cyclic preference mapping for $key"
    }
    return if (useEmptyIcon) EMPTY_ICON else "${iconKey}_icon"
}

private fun preferenceKey(applyToAll: Boolean) =
    if (applyToAll) {
        PreferenceIcons.settingsMenu + PreferenceIcons.rvx + SharedPreferenceIcons.appearance
    } else PreferenceIcons.settingsMenu

private val emptyTitles = setOf(
    "revanced_app_refresh_rate_type",
    "revanced_auto_translate_additional_languages",
    "revanced_copy_comments",
    "revanced_copy_select_text",
    "revanced_custom_branding_apply_to_rvx_settings",
    "revanced_custom_branding_splash_animation_size",
    "revanced_custom_branding_use_as_system_splash",
    "revanced_dark_theme_custom_color",
    "revanced_dearrow_casual_mode",
    "revanced_dearrow_casual_mode_min_votes",
    "revanced_dearrow_clean_up_titles",
    "revanced_dearrow_titles_icon",
    "revanced_debug_saved_push_notifications",
    "revanced_disable_system_splash",
    "revanced_download_force_4k",
    "revanced_download_audio_language",
    "revanced_feed_download_flyout_button",
    "revanced_fullscreen_video_scale",
    "revanced_fullscreen_video_scale_button_fullscreen_only",
    "revanced_light_theme_custom_color",
    "revanced_mark_downloads_as_watched",
    "revanced_miniplayer_glass",
    "revanced_miniplayer_glass_bottom_spacing",
    "revanced_music_package_name",
    "revanced_native_downloads",
    "revanced_notification_dot_color",
    "revanced_player_control_buttons_background_opacity",
    "revanced_replace_links_with_shortener",
    "revanced_settings_name",
    "revanced_skip_silence_minimum_pause",
    "revanced_swap_save_and_queue_actions",
    "revanced_theme_color_change_foreground",
    "revanced_video_quality_prioritize",
    "revanced_volume_boost",
    "revanced_advanced_video_quality_menu",
    "revanced_advanced_video_quality_menu_type",
    "revanced_change_start_page_type",
    "revanced_custom_playback_audio_pitches",
    "revanced_custom_playback_speed_menu_type",
    "revanced_custom_playback_speeds",
    "revanced_debug_protobuffer",
    "revanced_debug_spannable",
    "revanced_debug_toast_on_error",
    "revanced_default_video_quality_mobile",
    "revanced_default_video_quality_mobile_shorts",
    "revanced_disable_default_playback_speed_music_type",
    "revanced_disable_like_dislike_glow",
    "revanced_double_tap_seek_backward",
    "revanced_double_tap_seek_forward",
    "revanced_enable_custom_playback_speed",
    "revanced_enable_playback_audio_pitch_controls",
    "revanced_enable_wide_search_bar_in_you_tab",
    "revanced_enable_wide_search_bar_with_header",
    "revanced_external_downloader_package_name_playlist",
    "revanced_external_downloader_package_name_playlist_dialog",
    "revanced_external_downloader_package_name_video",
    "revanced_external_downloader_package_name_video_dialog",
    "revanced_external_downloader_package_name_video_long_press",
    "revanced_external_downloader_package_name_video_long_press_dialog",
    "revanced_force_hdr_video",
    "revanced_gms_show_dialog",
    "revanced_hide_live_chat_replay_button",
    "revanced_hide_player_flyout_menu_captions_footer",
    "revanced_hide_player_flyout_menu_quality_footer",
    "revanced_hide_player_flyout_menu_quality_header",
    "revanced_hide_shorts_paused_overlay_buttons",
    "revanced_hide_shorts_preview_comment",
    "revanced_in_app_downloader",
    "revanced_miniplayer_disable_horizontal_drag_playback",
    "revanced_miniplayer_disable_horizontal_reposition",
    "revanced_miniplayer_double_tap_action",
    "revanced_miniplayer_drag_and_drop",
    "revanced_miniplayer_hide_overlay_buttons",
    "revanced_miniplayer_hide_rewind_forward",
    "revanced_miniplayer_hide_subtext",
    "revanced_miniplayer_hide_title",
    "revanced_miniplayer_horizontal_drag",
    "revanced_miniplayer_opacity",
    "revanced_miniplayer_rounded_corners",
    "revanced_miniplayer_width_dip",
    "revanced_offline_aspect_mode",
    "revanced_offline_audio_aac",
    "revanced_offline_audio_folder",
    "revanced_offline_audio_opus",
    "revanced_offline_codec_av1",
    "revanced_offline_codec_h264",
    "revanced_offline_codec_vp9",
    "revanced_offline_file_name_video_id",
    "revanced_offline_max_height",
    "revanced_offline_speed_limit",
    "revanced_offline_min_height",
    "revanced_offline_remaining_time",
    "revanced_offline_save_thumbnail",
    "revanced_offline_show_format_ids",
    "revanced_offline_show_option_icons",
    "revanced_offline_sponsorblock_include",
    "revanced_offline_subtitles_format",
    "revanced_offline_subtitles_include",
    "revanced_offline_subtitles_languages",
    "revanced_offline_subtitles_style",
    "revanced_offline_thumbnail_folder",
    "revanced_offline_use_youtube_player",
    "revanced_offline_video_folder",
    "revanced_offline_voice_over_include",
    "revanced_open_offline_library",
    "revanced_overlay_button_external_downloader_queue_manager",
    "revanced_overlay_button_loop_segment_marker_size",
    "revanced_overlay_button_loop_segment_seekbar",
    "revanced_overlay_button_play_all_type",
    "revanced_overlay_button_speed_dialog_type",
    "revanced_override_video_download_button_queue_manager",
    "revanced_playback_audio_time_stretching",
    "revanced_remember_playback_speed_last_selected",
    "revanced_remember_playback_speed_last_selected_toast",
    "revanced_remember_playback_speed_shorts_last_selected",
    "revanced_remember_playback_speed_shorts_last_selected_toast",
    "revanced_remember_video_quality_last_selected",
    "revanced_remember_video_quality_last_selected_toast",
    "revanced_remember_video_quality_shorts_last_selected",
    "revanced_remember_video_quality_shorts_last_selected_toast",
    "revanced_replace_downloads_page",
    "revanced_set_transcript_cookies_all",
    "revanced_shorts_autoplay_background",
    "revanced_shorts_custom_actions_speed_dialog_type",
    "revanced_shorts_double_tap_to_like_animation",
    "revanced_shorts_navigation_bar_height_percentage",
    "revanced_show_offline_library_button",
    "revanced_show_toolbar_settings_button_index",
    "revanced_show_toolbar_settings_button_type",
    "revanced_show_toolbar_settings_button_type_in_you_tab",
    "revanced_show_toolbar_settings_button_type_in_you_tab",
    "revanced_spoof_device_dimensions",
    "revanced_swipe_brightness_distance",
    "revanced_swipe_delay",
    "revanced_swipe_overlay_progress_brightness_color",
    "revanced_swipe_overlay_progress_seek_color",
    "revanced_swipe_overlay_progress_speed_color",
    "revanced_swipe_overlay_progress_volume_color",
    "revanced_swipe_seek_distance",
    "revanced_swipe_speed_distance",
    "revanced_swipe_volume_distance",
    "revanced_swipe_volumes_sensitivity",
    "revanced_transcript_cookies",
    "revanced_transcript_cookies_about",
    "revanced_watch_next_processing_delay",
    "revanced_whitelist_settings",
)
