/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 * - inotia00 (https://github.com/inotia00)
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

package app.morphe.patches.music.utils.settings

import app.morphe.extension.music.patches.utils.bindings.InitializationPatch
import app.morphe.extension.music.settings.MiscellaneousSettings
import app.morphe.extension.music.settings.bindings.ActivityHook
import app.morphe.extension.music.settings.preference.bindings.AppInfoDialogBuilder
import app.morphe.extension.shared.patches.bindings.SettingsNamePatch
import app.morphe.extension.music.settings.GeneralSettings
import app.morphe.extension.shared.settings.BaseAppSettings
import app.morphe.extension.shared.settings.SharedSettingsStrings
import app.morphe.extension.shared.settings.YouTubeSharedSettings
import app.morphe.extension.shared.settings.bindings.SettingsMigration
import app.morphe.extension.shared.settings.preference.bindings.OpenDefaultAppSettings
import app.morphe.extension.shared.utils.bindings.BaseThemeUtils
import app.morphe.extension.shared.utils.bindings.Utils
import app.morphe.patches.music.MusicPatchStrings
import app.morphe.patches.music.layout.hide.settingsmenu.SettingsHeadersOnCreatePreferencesFingerprint
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.extension.sharedExtensionPatch
import app.morphe.patches.music.utils.mainactivity.mainActivityResolvePatch
import app.morphe.patches.music.utils.patch.PatchList.SETTINGS_FOR_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.playservice.is_6_39_or_greater
import app.morphe.patches.music.utils.playservice.is_8_40_or_greater
import app.morphe.patches.music.utils.playservice.versionCheckPatch
import app.morphe.patches.shared.BOLD_ICONS_FEATURE_FLAG
import app.morphe.patches.shared.beforeReturnsFallenInto
import app.morphe.patches.shared.boldIconsFeatureFlagMethodFingerprint
import app.morphe.patches.shared.bundledResource
import app.morphe.patches.shared.copyResources
import app.morphe.patches.shared.mainactivity.injectConstructorMethodCall
import app.morphe.patches.shared.mainactivity.injectOnCreateMethodCall
import app.morphe.patches.shared.misc.settingsmenu.PreferenceSetTitleFingerprint
import app.morphe.patches.shared.settingmenu.PreferenceGroupFindPreferenceFingerprint
import app.morphe.patches.shared.settings.addSharedSettingsResources
import app.morphe.patches.shared.settings.addTranslations
import app.morphe.patches.shared.settings.addValues
import app.morphe.patches.shared.settings.baseSettingsPatch
import app.morphe.patches.shared.settings.previewAppearanceOptions
import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.onAction
import app.reseam.patch.settings.section
import app.reseam.patch.settings.stored
import app.reseam.patch.OptionPreset

private val TRANSLATIONS = setOf(
    "ar",
    "de-rDE",
    "es-rES",
    "fr-rFR",
    "hu-rHU",
    "in",
    "it-rIT",
    "ja-rJP",
    "ko-rKR",
    "pl-rPL",
    "pt-rBR",
    "ru-rRU",
    "tr-rTR",
    "uk-rUA",
    "zh-rCN",
    "zh-rTW",
)

private const val SETTINGS_HEADERS_FRAGMENT_CLASS =
    "Lcom/google/android/apps/youtube/music/settings/fragment/SettingsHeadersFragment;"

val settingsBytecodePatch = patch {
    dependsOn(
        sharedExtensionPatch,
        mainActivityResolvePatch,
        versionCheckPatch,
        baseSettingsPatch,
    )

    execute {
        // apply the current theme of the settings page
        BaseThemeUtils.setThemeColor.target.before { BaseThemeUtils.updateDarkModeStatus() }

        injectOnCreateMethodCall(InitializationPatch.onCreate)
        injectConstructorMethodCall(Utils.setActivity)

        // Enable Music's bold icon set after first-run initialization, matching morphe.
        if (is_8_40_or_greater) {
            boldIconsFeatureFlagMethodFingerprint.point { literal(BOLD_ICONS_FEATURE_FLAG) }
                .next { opcode(Opcode.MOVE_RESULT) }
                .captureAs("useBoldIcons")
                .after { capture("useBoldIcons").assign(ActivityHook.useBoldIcons(capture("useBoldIcons"))) }
        }

        accountIdentityConstructorFingerprint.before { InitializationPatch.onLoggedIn(param(6)) }

        // Shows the name the user gave the settings on the entry row.
        SettingsHeadersOnCreatePreferencesFingerprint.beforeReturnsFallenInto {
            val name = SettingsNamePatch.getCustomSettingsName()
            whenNotNull(name) {
                val screen = thisObject.callVirtual(
                    SETTINGS_HEADERS_FRAGMENT_CLASS,
                    "getPreferenceScreen",
                    "()Landroidx/preference/PreferenceScreen;",
                )
                whenNotNull(screen) {
                    val entry = screen.call(PreferenceGroupFindPreferenceFingerprint, string(SETTINGS_ENTRY_KEY))
                    whenNotNull(entry) { entry.call(PreferenceSetTitleFingerprint, name) }
                }
            }
        }
    }
}

private const val DEFAULT_ELEMENT = "pref_key_parent_tools"
private const val DEFAULT_LABEL = "RVX"
private const val FALLBACK_ELEMENT = "settings_header_general"

private const val DIVIDER_ABOVE = "allowDividerAbove"
private const val DIVIDER_BELOW = "allowDividerBelow"

/** The app's preference styles that turn dividers on, and which of the two each one sets. */
private val PREFERENCE_STYLE_DIVIDERS = mapOf(
    "CheckBoxPreferenceStyle.Settings" to listOf(DIVIDER_ABOVE, DIVIDER_BELOW),
    "DialogPreferenceStyle.Settings" to listOf(DIVIDER_ABOVE, DIVIDER_BELOW),
    "DropdownPreferenceStyle.Settings" to listOf(DIVIDER_ABOVE, DIVIDER_BELOW),
    "EditTextPreferenceStyle.Settings" to listOf(DIVIDER_ABOVE, DIVIDER_BELOW),
    "Preference.Category.Material" to listOf(DIVIDER_ABOVE, DIVIDER_BELOW),
    "PreferenceCategoryStyle.Settings" to listOf(DIVIDER_ABOVE),
    "PreferenceFragmentListStyle.Settings" to listOf(DIVIDER_ABOVE, DIVIDER_BELOW),
    "PreferenceInformationStyle.Settings" to listOf(DIVIDER_ABOVE, DIVIDER_BELOW),
    "PreferenceScreenStyle.Settings" to listOf(DIVIDER_ABOVE, DIVIDER_BELOW),
    "PreferenceStyle.Settings" to listOf(DIVIDER_ABOVE, DIVIDER_BELOW),
    "SwitchPreferenceCompatStyle.Settings" to listOf(DIVIDER_ABOVE, DIVIDER_BELOW),
    "SwitchPreferenceStyle.Settings" to listOf(DIVIDER_ABOVE, DIVIDER_BELOW),
    "Preference.CheckBoxPreference.Material" to listOf(DIVIDER_BELOW),
    "Preference.DialogPreference.EditTextPreference.Material" to listOf(DIVIDER_BELOW),
    "Preference.DialogPreference.Material" to listOf(DIVIDER_BELOW),
    "Preference.DropDown.Material" to listOf(DIVIDER_BELOW),
    "Preference.Material" to listOf(DIVIDER_BELOW),
    "Preference.PreferenceScreen.Material" to listOf(DIVIDER_BELOW),
    "Preference.SeekBarPreference.Material" to listOf(DIVIDER_BELOW),
    "Preference.SwitchPreferenceCompat.Material" to listOf(DIVIDER_BELOW),
    "Preference.SwitchPreference.Material" to listOf(DIVIDER_BELOW),
)

val settingsPatch = patch(SETTINGS_FOR_YOUTUBE_MUSIC.title) {
    description(SETTINGS_FOR_YOUTUBE_MUSIC.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

    dependsOn(
        settingsBytecodePatch,
        versionCheckPatch,
        musicSettings,
    )

    val insertPosition = stringOption(
        key = "insertPosition",
        title = MusicPatchStrings.settingsInsertPosition,
        description = MusicPatchStrings.settingsInsertPositionDescription,
        default = DEFAULT_ELEMENT,
        presets = listOf(
            OptionPreset(MusicPatchStrings.settingsInsertPositionParentSettings, DEFAULT_ELEMENT),
            OptionPreset(MusicPatchStrings.settingsInsertPositionGeneral, FALLBACK_ELEMENT),
            OptionPreset(MusicPatchStrings.settingsInsertPositionPlayback, "settings_header_playback"),
            OptionPreset(MusicPatchStrings.settingsInsertPositionDataSaving, "settings_header_data_saving"),
            OptionPreset(MusicPatchStrings.settingsInsertPositionDownloadsStorage, "settings_header_downloads_and_storage"),
            OptionPreset(MusicPatchStrings.settingsInsertPositionNotifications, "settings_header_notifications"),
            OptionPreset(MusicPatchStrings.settingsInsertPositionPrivacyData, "settings_header_privacy_and_location"),
            OptionPreset(MusicPatchStrings.settingsInsertPositionRecommendations, "settings_header_recommendations"),
            OptionPreset(MusicPatchStrings.settingsInsertPositionPaidMemberships, "settings_header_paid_memberships"),
            OptionPreset(MusicPatchStrings.settingsInsertPositionAboutYoutubeMusic, "settings_header_about_youtube_music"),
        ),
        required = true,
    )

    val rvxSettingsLabel = stringOption(
        key = "rvxSettingsLabel",
        title = MusicPatchStrings.rvxSettingsLabel,
        description = MusicPatchStrings.rvxSettingsLabelDescription,
        default = DEFAULT_LABEL,
        presets = listOf(
            OptionPreset(MusicPatchStrings.rvxSettingsLabelRevancedExtended, "ReVanced Extended"),
            OptionPreset(MusicPatchStrings.rvxSettingsLabelRvx, DEFAULT_LABEL),
        ),
        required = true,
    )

    val misc = MusicSettingsPages.of(CategoryType.MISC)
    settings(
        musicSettings,
        stored(BaseAppSettings.settingsSearchEntries),
        section(
            MusicSettingsPages.themeSettings,
            SharedSettingsStrings.sectionRvxSettingsTitle,
            YouTubeSharedSettings.settingsUseAppTheme,
            YouTubeSharedSettings.settingsAccentColor,
            YouTubeSharedSettings.settingsCardShading,
            YouTubeSharedSettings.settingsWinterStyle,
        ),
        section(
            misc,
            misc.title,
            YouTubeSharedSettings.settingsNewIndicatorDays,
            BaseAppSettings.settingsSearchHistory,
            BaseAppSettings.showSliderSummaries,
            BaseAppSettings.defaultAppSettings,
            MiscellaneousSettings.appInfo,
        ),
    )

    execute {
        appEntry { SettingsMigration.moveMorpheMusicSettings(application) }
        // Settings icons come with the visual preferences icons patch, which shows them again.
        musicSettings.showIconsOf(emptySet())
        onAction(BaseAppSettings.defaultAppSettings) { OpenDefaultAppSettings.open(activity) }
        onAction(MiscellaneousSettings.appInfo) { AppInfoDialogBuilder.showDialog(activity) }
        enableRowsLikeRvx()
        summariseRowsLikeRvx()
        reactLikeRvxRows()
        previewAppearanceOptions(YouTubeSharedSettings.customBrandingIcon, GeneralSettings.darkTheme, null, music = true)

        var insertKey = options[insertPosition]

        if (!is_6_39_or_greater && insertKey == DEFAULT_ELEMENT) {
            // 'Parent settings' does not exist in YT Music 6.38.
            // Fallback to 'General'
            insertKey = FALLBACK_ELEMENT
            log.info("Since this version does not have \"Parent settings\", patch option \"Insert position\" is replaced with \"General\".")
        }

        // The styles use the drawables.
        resources.addSharedSettingsResources()
        resources.copyResources("music/settings", "drawable", "revanced_settings_toolbar_arrow_left.xml")
        listOf("strings", "colors", "styles", "arrays").forEach {
            addValues(bundledResource("music/settings", "host/values/$it.xml").inputStream())
        }
        addTranslations("music", TRANSLATIONS)

        /**
         * hide divider
         */
        PREFERENCE_STYLE_DIVIDERS.forEach { (style, dividers) ->
            resources.style(style) { dividers.forEach { this[it] = "false" } }
        }

        /**
         * Change colors
         */
        resources.addColor("material_deep_teal_500", "@android:color/white")

        addSettingsEntry(insertKey, options[rvxSettingsLabel])

        SETTINGS_FOR_YOUTUBE_MUSIC.markIncluded()
    }
}
