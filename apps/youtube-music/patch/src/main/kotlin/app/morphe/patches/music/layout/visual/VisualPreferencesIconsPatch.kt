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

package app.morphe.patches.music.layout.visual

import app.morphe.extension.shared.settings.SharedPreferenceIcons
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.shared.descendants
import app.morphe.extension.music.settings.PreferenceIcons
import app.morphe.patches.music.MusicPatchStrings
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.patch.PatchList.VISUAL_PREFERENCES_ICONS_FOR_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.shared.bundledResource
import app.morphe.patches.shared.bundledResourceOrNull
import app.morphe.patches.shared.copyResources
import app.morphe.patches.shared.layout.branding.installDynamicRvxSettingsIcon
import app.morphe.patches.shared.settings.installBackupPreferenceIcons
import app.morphe.patches.shared.settings.registerPreferenceIcons
import app.reseam.patch.XmlElement
import app.reseam.patch.patch
import app.reseam.patch.OptionPreset

private const val DEFAULT_ICON = "extension"
private const val EMPTY_ICON = "empty_icon"
private const val ICONS_DIRECTORY = "music/visual/icons"

@Suppress("unused")
val visualPreferencesIconsPatch = patch(VISUAL_PREFERENCES_ICONS_FOR_YOUTUBE_MUSIC.title) {
    description(VISUAL_PREFERENCES_ICONS_FOR_YOUTUBE_MUSIC.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

    dependsOn(settingsPatch)

    val settingsMenuIconOption = stringOption(
        key = "settingsMenuIcon",
        default = DEFAULT_ICON,
        presets = listOf(
            OptionPreset(MusicPatchStrings.visualPreferencesIconsSettingsMenuIconExtension, DEFAULT_ICON),
            OptionPreset(MusicPatchStrings.visualPreferencesIconsSettingsMenuIconGear, "gear"),
            OptionPreset(MusicPatchStrings.visualPreferencesIconsSettingsMenuIconYtAlt, "yt_alt"),
            OptionPreset(MusicPatchStrings.visualPreferencesIconsSettingsMenuIconRevanced, "revanced"),
            OptionPreset(MusicPatchStrings.visualPreferencesIconsSettingsMenuIconRevancedColored, "revanced_colored"),
            OptionPreset(MusicPatchStrings.visualPreferencesIconsSettingsMenuIconRvxLetters, "rvx_letters"),
            OptionPreset(MusicPatchStrings.visualPreferencesIconsSettingsMenuIconRvxLettersBold, "rvx_letters_bold"),
        ),
        title = MusicPatchStrings.visualPreferencesIconsSettingsMenuIcon,
        description = MusicPatchStrings.visualPreferencesIconsSettingsMenuIconDescription,
        required = true,
    )

    val applyToAllOption = boolOption(
        key = "applyToAll",
        default = true,
        title = MusicPatchStrings.visualPreferencesIconsApplyToAll,
        description = MusicPatchStrings.visualPreferencesIconsApplyToAllDescription,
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
            .takeIf { bundledResourceOrNull(it, "drawable/revanced_settings_icon.xml") != null }
            ?: "$ICONS_DIRECTORY/$DEFAULT_ICON"
        resources.copyResources(iconDirectory, "drawable", "revanced_settings_icon.xml")

        installDynamicRvxSettingsIcon("revanced_settings_icon")

        // endregion

        // The settings patch shows no icons on the settings screen; these show again.
        musicSettings.showIconsOf(preferenceKey.keys)
        if (options[applyToAllOption]) registerPreferenceIcons(preferenceKey, emptyTitles)
        installBackupPreferenceIcons()

        VISUAL_PREFERENCES_ICONS_FOR_YOUTUBE_MUSIC.markIncluded()
    }

    afterDependents {
        // region set visual preferences icon

        val applyToAll = options[applyToAllOption]
        val preferenceKey = preferenceKey(applyToAll)
        resources.editXml("xml", "settings_headers") {
            root.descendants().forEach { node ->
                val title = node["android:key"] ?: return@forEach
                val drawableName = when (title) {
                    in preferenceKey.keys -> {
                        val pathData = preferenceKey.getValue(title)

                        // If pathData is another title then use it as an icon title
                        if (preferenceKey.containsKey(pathData)) "${pathData}_icon" else "${title}_icon"
                    }

                    // Add custom RVX settings menu icon
                    in intentKey -> intentIcon[title]
                    in emptyTitles -> EMPTY_ICON
                    else -> null
                }
                if (drawableName == EMPTY_ICON && !applyToAll) return@forEach

                drawableName?.let { node["android:icon"] = "@drawable/$it" }
            }
        }

        // endregion
    }
}



private fun preferenceKey(applyToAll: Boolean) =
    if (applyToAll) {
        PreferenceIcons.settingsMenu + PreferenceIcons.rvx + SharedPreferenceIcons.appearance +
            ("revanced_preference_screen_theme_settings" to PreferenceIcons.rvx.getValue("revanced_dark_theme"))
    } else PreferenceIcons.settingsMenu

private val intentKey = setOf(
    "revanced_settings",
)

private val intentIcon = intentKey.associateWith { "${it}_icon" }

private val emptyTitles = setOf(
    "revanced_custom_branding_apply_to_rvx_settings",
    "revanced_custom_branding_splash_animation_size",
    "revanced_custom_branding_use_as_system_splash",
    "revanced_custom_filter_strings",
    "revanced_custom_playback_speeds",
    "revanced_dark_theme_custom_color",
    "revanced_debug_protobuffer",
    "revanced_debug_spannable",
    "revanced_disable_music_video_in_album_redirect_type",
    "revanced_enable_zen_mode_podcast",
    "revanced_external_downloader_flyout_menu",
    "revanced_external_downloader_package_name_dialog",
    "revanced_gms_show_dialog",
    "revanced_hide_fullscreen_ads_type",
    "revanced_music_downloads_mark",
    "revanced_music_in_app_downloads",
    "revanced_music_native_downloads",
    "revanced_notification_dot_color",
    "revanced_remember_playback_speed_last_selected_toast",
    "revanced_remember_video_quality_last_selected_toast",
    "revanced_replace_flyout_menu_dismiss_queue_continue_watch",
    "revanced_replace_flyout_menu_report_only_player",
    "revanced_replace_music_with_youtube",
    "revanced_settings_name",
    "revanced_skip_silence_minimum_pause",
    "revanced_smart_downloads_limit",
    "revanced_smart_downloads_listened",
    "revanced_spoof_client_type",
    "revanced_spoof_streaming_data_no_sdk_auth_token_about",
    "revanced_spoof_streaming_data_sign_in_android_no_sdk_about",
    "revanced_spoof_streaming_data_sign_in_android_vr_about",
    "revanced_spoof_streaming_data_vr_auth_token_about",
    "revanced_spoof_video_streams_client_type",
    "revanced_spoof_video_streams_default_client",
    "revanced_spoof_video_streams_player_js_hash_value",
    "revanced_spoof_video_streams_sign_in_android_vr_about",
    "revanced_spoof_video_streams_sign_in_mweb_about",
)
