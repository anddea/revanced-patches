/*
 * Copyright (C) 2026 anddea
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

package app.morphe.patches.music.layout.branding

import app.morphe.extension.shared.settings.YouTubeSharedSettings
import app.morphe.extension.music.patches.general.bindings.GeneralPatch
import app.morphe.extension.shared.patches.bindings.CustomBrandingPatch
import app.morphe.patches.music.MusicPatchStrings
import app.morphe.patches.music.general.splash.cairoSplashAnimationPatch
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.extension.sharedExtensionPatch
import app.morphe.patches.music.utils.mainactivity.mainActivityResolvePatch
import app.morphe.patches.music.utils.patch.PatchList.CUSTOM_BRANDING_FOR_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.playservice.is_7_06_or_greater
import app.morphe.patches.music.utils.playservice.is_7_27_or_greater
import app.morphe.patches.music.utils.playservice.versionCheckPatch
import app.morphe.patches.music.utils.resourceid.actionBarLogoRingo2
import app.morphe.patches.music.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.music.utils.resourceid.ytmLogoRingo2
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.SettingsRows
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.shared.layout.branding.BrandingIcon
import app.morphe.patches.shared.layout.branding.CustomBrandingConfig
import app.morphe.patches.shared.layout.branding.NotificationBuilderFingerprintMatch0
import app.morphe.patches.shared.layout.branding.NotificationBuilderFingerprintMatch2
import app.morphe.patches.shared.layout.branding.NotificationIconFingerprintMatch1
import app.morphe.patches.shared.layout.branding.applyCustomBranding
import app.morphe.patches.shared.layout.branding.customBrandingSplashThemePatch
import app.morphe.patches.shared.layout.branding.installDynamicRvxSettingsIcon
import app.morphe.patches.shared.mainactivity.injectOnCreateMethodCall
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.points
import app.reseam.patch.OptionPreset

private const val ADAPTIVE_ICON_BACKGROUND_FILE_NAME =
    "adaptiveproduct_youtube_music_background_color_108"
private const val ADAPTIVE_ICON_FOREGROUND_FILE_NAME =
    "adaptiveproduct_youtube_music_foreground_color_108"
private const val ADAPTIVE_ICON_MONOCHROME_FILE_NAME =
    "ic_app_icons_themed_youtube_music"
private const val DEFAULT_ICON = "youtube_music"

private val availableIcon = listOf(
    BrandingIcon("afn_blue", "AFN Blue", true),
    BrandingIcon("afn_red", "AFN Red", true),
    BrandingIcon("mmt", "MMT", true),
    BrandingIcon("mmt_blue", "MMT Blue", true),
    BrandingIcon("mmt_green", "MMT Green", true),
    BrandingIcon("mmt_orange", "MMT Orange", true),
    BrandingIcon("mmt_pink", "MMT Pink", true),
    BrandingIcon("mmt_turquoise", "MMT Turquoise", true),
    BrandingIcon("mmt_yellow", "MMT Yellow", true),
    BrandingIcon("revancify_blue", "Revancify Blue", true),
    BrandingIcon("revancify_red", "Revancify Red", true),
    BrandingIcon("vanced_black", "Vanced Black", true),
    BrandingIcon("vanced_light", "Vanced Light", true),
    BrandingIcon("youtube_music", "YouTube Music", false),
    BrandingIcon("xisr_yellow", "Xisr Yellow", true),
)

private val iconOptionLabels = mapOf(
    "afn_blue" to MusicPatchStrings.customBrandingAppIconAfnBlue,
    "afn_red" to MusicPatchStrings.customBrandingAppIconAfnRed,
    "mmt" to MusicPatchStrings.customBrandingAppIconMmt,
    "mmt_blue" to MusicPatchStrings.customBrandingAppIconMmtBlue,
    "mmt_green" to MusicPatchStrings.customBrandingAppIconMmtGreen,
    "mmt_orange" to MusicPatchStrings.customBrandingAppIconMmtOrange,
    "mmt_pink" to MusicPatchStrings.customBrandingAppIconMmtPink,
    "mmt_turquoise" to MusicPatchStrings.customBrandingAppIconMmtTurquoise,
    "mmt_yellow" to MusicPatchStrings.customBrandingAppIconMmtYellow,
    "revancify_blue" to MusicPatchStrings.customBrandingAppIconRevancifyBlue,
    "revancify_red" to MusicPatchStrings.customBrandingAppIconRevancifyRed,
    "vanced_black" to MusicPatchStrings.customBrandingAppIconVancedBlack,
    "vanced_light" to MusicPatchStrings.customBrandingAppIconVancedLight,
    "youtube_music" to MusicPatchStrings.customBrandingAppIconYoutubeMusic,
    "xisr_yellow" to MusicPatchStrings.customBrandingAppIconXisrYellow,
)

private val brandingConfig = CustomBrandingConfig(
    resourceRoot = "music",
    adaptiveBackgroundFileName = ADAPTIVE_ICON_BACKGROUND_FILE_NAME,
    adaptiveForegroundFileName = ADAPTIVE_ICON_FOREGROUND_FILE_NAME,
    monochromeFileName = ADAPTIVE_ICON_MONOCHROME_FILE_NAME,
    settingsIconFileName = "revanced_settings_icon",
    originalSettingsIconKey = DEFAULT_ICON,
    settingsPreferencePaths = listOf("res/xml/settings_headers.xml"),
    settingsPreferenceKey = "revanced_settings",
    originalLauncherIconName = "ic_launcher_release",
    applicationNameKeys = arrayOf("app_name", "app_launcher_name"),
    originalNameFallback = "YouTube Music",
    namePresetLabels = listOf("YouTube Music", "ReVanced Extended Music", "RVX Music", "YT Music"),
    icons = availableIcon,
    mainActivityName = "com.google.android.apps.youtube.music.activities.MusicActivity",
    activityAliasNameWithIntents = "com.google.android.apps.youtube.music.activities.MusicActivity",
    copyAliasIntentFilters = false,
    useSplashlessLauncherActivity = false,
    dynamicHeaderResourceNames = listOf("action_bar_logo", "logo_music", "ytm_logo"),
    dynamicHeaderUsesThemes = false,
    dynamicSplashResourceName = "record",
    dynamicSplashResourceDirectories = listOf(
        "drawable-xlarge-hdpi",
        "drawable-xlarge-mdpi",
        "drawable-large-xhdpi",
        "drawable-large-hdpi",
        "drawable-large-mdpi",
        "drawable-xxhdpi",
        "drawable-xhdpi",
        "drawable-hdpi",
        "drawable-mdpi",
    ),
)

internal val changeHeaderBytecodePatch = patch {
    dependsOn(sharedResourceIdPatch, versionCheckPatch)

    execute {
        if (!is_7_06_or_greater) return@execute
        if (actionBarLogoRingo2 == -1L || ytmLogoRingo2 == -1L) {
            log.warn("Target resource not found!")
            return@execute
        }
        if (is_7_27_or_greater) {
            methods("action_bar_logo_ringo2 users") { literals(actionBarLogoRingo2) }
                .points("action_bar_logo_ringo2 loads") {
                    opcode(Opcode.CONST)
                    literal(actionBarLogoRingo2)
                }
                .forEach {
                    captureAs("drawableId", "I").after {
                        capture("drawableId").assign(GeneralPatch.getHeaderDrawableId(capture("drawableId")))
                    }
                }
        }
    }
}

internal val customBrandingBytecodePatch = patch {
    dependsOn(sharedExtensionPatch, mainActivityResolvePatch, versionCheckPatch)

    execute {
        // The launcher and persisted splash theme must be initialized before the overlay guard
        // of the splash animation is evaluated.
        injectOnCreateMethodCall(CustomBrandingPatch.setBranding)
        injectOnCreateMethodCall(CustomBrandingPatch.applySplashAnimation)

        if (is_7_27_or_greater) {
            mapOf(
                NotificationBuilderFingerprintMatch2 to CustomBrandingPatch.getColor,
                NotificationBuilderFingerprintMatch0 to CustomBrandingPatch.getSmallIcon,
            ).forEach { (builderCall, hook) ->
                builderCall.captureArgumentAs("value", 1).before { capture("value").assign(call(hook, capture("value"))) }
            }
        }

        NotificationIconFingerprintMatch1.captureArgumentAs("icon", 1).before {
            capture("icon").assign(CustomBrandingPatch.getSmallIcon(capture("icon")))
        }
    }
}

private val rows = SettingsRows()

@Suppress("unused")
val customBrandingPatch = patch(CUSTOM_BRANDING_FOR_YOUTUBE_MUSIC.title) {
    description(CUSTOM_BRANDING_FOR_YOUTUBE_MUSIC.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

    val customNameOption = stringOption(
        key = "customName",
        title = MusicPatchStrings.customBrandingAppName,
        description = MusicPatchStrings.customBrandingAppNameDescription,
    )
    val appIconOption = stringOption(
        key = "appIcon",
        default = "original",
        presets = listOf(OptionPreset(MusicPatchStrings.customBrandingAppIconStock, "original")) +
            availableIcon.map { OptionPreset(iconOptionLabels.getValue(it.key), it.key) } +
            OptionPreset(MusicPatchStrings.customBrandingAppIconCustom, "custom"),
        title = MusicPatchStrings.customBrandingAppIcon,
        description = MusicPatchStrings.customBrandingAppIconDescription,
        required = true,
    )
    val customIconOption = pathOption(
        key = "customIcon",
        title = MusicPatchStrings.customBrandingCustomIcon,
        description = MusicPatchStrings.customBrandingCustomIconDescription,
    )

    dependsOn(
        settingsPatch,
        customBrandingBytecodePatch,
        changeHeaderBytecodePatch,
        cairoSplashAnimationPatch,
        customBrandingSplashThemePatch,
    )

    settings(musicSettings) { rows.sections() }

    execute {
        val defaults = applyCustomBranding(
            brandingConfig,
            options.getOrNull(customNameOption)?.trim()?.takeIf { it.isNotEmpty() },
            options.getOrNull(customIconOption),
            options[appIconOption],
        )

        rows.show(CategoryType.GENERAL, YouTubeSharedSettings.customBrandingName.copy(default = defaults.nameIndex.toString(), choices = defaults.nameChoices))
        rows.add(CategoryType.GENERAL, "revanced_settings_name")
        rows.show(CategoryType.GENERAL, YouTubeSharedSettings.customBrandingIcon.copy(default = defaults.icon, choices = defaults.iconChoices))
        rows.add(CategoryType.GENERAL, "revanced_custom_branding_splash_animation_size")
        if (defaults.hasRvxSettingsPreference) {
            installDynamicRvxSettingsIcon("revanced_settings_icon")
            rows.show(
                CategoryType.GENERAL,
                YouTubeSharedSettings.customBrandingApplyToRvxSettings.copy(default = defaults.icon != "original"),
            )
        }
        CUSTOM_BRANDING_FOR_YOUTUBE_MUSIC.markIncluded()
    }
}
