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

package app.morphe.patches.youtube.layout.branding

import app.morphe.extension.shared.settings.YouTubeSharedSettings
import app.morphe.extension.shared.patches.bindings.CustomBrandingPatch
import app.morphe.patches.shared.layout.branding.BrandingIcon
import app.morphe.patches.shared.layout.branding.CustomBrandingConfig
import app.morphe.patches.shared.layout.branding.NotificationBuilderFingerprintMatch0
import app.morphe.patches.shared.layout.branding.NotificationBuilderFingerprintMatch2
import app.morphe.patches.shared.layout.branding.NotificationIconFingerprintMatch1
import app.morphe.patches.shared.layout.branding.applyCustomBranding
import app.morphe.patches.shared.layout.branding.customBrandingSplashThemePatch
import app.morphe.patches.shared.layout.branding.installYouTubeRvxSettingsIconLayout
import app.morphe.patches.shared.mainactivity.injectOnCreateMethodCall
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.morphe.patches.shared.overrideResult
import app.morphe.patches.youtube.YouTubePatchStrings
import app.morphe.patches.youtube.general.splashanimation.splashScreenAnimationBytecodePatch
import app.morphe.patches.youtube.general.toolbar.attributeResolverFingerprint
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.mainactivity.mainActivityResolvePatch
import app.morphe.patches.youtube.utils.patch.PatchList.CUSTOM_BRANDING_FOR_YOUTUBE
import app.morphe.patches.youtube.utils.playservice.is_20_00_or_greater
import app.morphe.patches.youtube.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.field
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.points
import app.reseam.patch.OptionPreset
import app.reseam.patch.settings.Choice

private const val ADAPTIVE_ICON_BACKGROUND_FILE_NAME =
    "adaptiveproduct_youtube_background_color_108"
private const val ADAPTIVE_ICON_FOREGROUND_FILE_NAME =
    "adaptiveproduct_youtube_foreground_color_108"
private const val ADAPTIVE_ICON_MONOCHROME_FILE_NAME =
    "adaptive_monochrome_ic_youtube_launcher"
private const val DEFAULT_ICON = "youtube"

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
    BrandingIcon(
        "rvx_system", "RVX (System)", hasAdaptiveLayers = false, hasLauncherResource = true,
        hasCustomHeader = false, systemVariants = BrandingIcon.SystemVariants(light = "rvx_white", dark = "rvx_black"),
    ),
    BrandingIcon("rvx_black", "RVX Black", hasAdaptiveLayers = true, hasMonochromeLayers = false, hasCustomHeader = false),
    BrandingIcon("rvx_white", "RVX White", hasAdaptiveLayers = true, hasMonochromeLayers = false, hasCustomHeader = false),
    BrandingIcon(
        "rvx_newyear_system", "RVX Christmas (System)", hasAdaptiveLayers = false, hasLauncherResource = true,
        hasCustomHeader = false,
        systemVariants = BrandingIcon.SystemVariants(light = "rvx_newyear_white", dark = "rvx_newyear_black"),
    ),
    BrandingIcon("rvx_newyear_black", "RVX Christmas Black", hasAdaptiveLayers = true, hasMonochromeLayers = false, hasCustomHeader = false),
    BrandingIcon("rvx_newyear_white", "RVX Christmas White", hasAdaptiveLayers = true, hasMonochromeLayers = false, hasCustomHeader = false),
    BrandingIcon("squid_game", "Squid Game", true),
    BrandingIcon("vanced_black", "Vanced Black", hasAdaptiveLayers = true, hasMonochromeLayers = false),
    BrandingIcon("vanced_light", "Vanced Light", hasAdaptiveLayers = true, hasMonochromeLayers = false),
    BrandingIcon("xisr_aurora", "Xisr Aurora", true),
    BrandingIcon("xisr_evergreen", "Xisr Evergreen", true),
    BrandingIcon("xisr_special", "Xisr Special", true),
    BrandingIcon("xisr_white", "Xisr White", true),
    BrandingIcon("xisr_winter", "Xisr Winter", true),
    BrandingIcon("xisr_yellow", "Xisr Yellow", true),
    BrandingIcon("youtube", "YouTube", false),
    BrandingIcon("youtube_black", "YouTube Black", hasAdaptiveLayers = true, hasMonochromeLayers = false),
)

private val iconOptionLabels = mapOf(
    "afn_blue" to YouTubePatchStrings.customBrandingAppIconAfnBlue,
    "afn_red" to YouTubePatchStrings.customBrandingAppIconAfnRed,
    "mmt" to YouTubePatchStrings.customBrandingAppIconMmt,
    "mmt_blue" to YouTubePatchStrings.customBrandingAppIconMmtBlue,
    "mmt_green" to YouTubePatchStrings.customBrandingAppIconMmtGreen,
    "mmt_orange" to YouTubePatchStrings.customBrandingAppIconMmtOrange,
    "mmt_pink" to YouTubePatchStrings.customBrandingAppIconMmtPink,
    "mmt_turquoise" to YouTubePatchStrings.customBrandingAppIconMmtTurquoise,
    "mmt_yellow" to YouTubePatchStrings.customBrandingAppIconMmtYellow,
    "revancify_blue" to YouTubePatchStrings.customBrandingAppIconRevancifyBlue,
    "revancify_red" to YouTubePatchStrings.customBrandingAppIconRevancifyRed,
    "rvx_system" to YouTubePatchStrings.customBrandingAppIconRvxSystem,
    "rvx_black" to YouTubePatchStrings.customBrandingAppIconRvxBlack,
    "rvx_white" to YouTubePatchStrings.customBrandingAppIconRvxWhite,
    "rvx_newyear_system" to YouTubePatchStrings.customBrandingAppIconRvxNewyearSystem,
    "rvx_newyear_black" to YouTubePatchStrings.customBrandingAppIconRvxNewyearBlack,
    "rvx_newyear_white" to YouTubePatchStrings.customBrandingAppIconRvxNewyearWhite,
    "squid_game" to YouTubePatchStrings.customBrandingAppIconSquidGame,
    "vanced_black" to YouTubePatchStrings.customBrandingAppIconVancedBlack,
    "vanced_light" to YouTubePatchStrings.customBrandingAppIconVancedLight,
    "xisr_aurora" to YouTubePatchStrings.customBrandingAppIconXisrAurora,
    "xisr_evergreen" to YouTubePatchStrings.customBrandingAppIconXisrEvergreen,
    "xisr_special" to YouTubePatchStrings.customBrandingAppIconXisrSpecial,
    "xisr_white" to YouTubePatchStrings.customBrandingAppIconXisrWhite,
    "xisr_winter" to YouTubePatchStrings.customBrandingAppIconXisrWinter,
    "xisr_yellow" to YouTubePatchStrings.customBrandingAppIconXisrYellow,
    "youtube" to YouTubePatchStrings.customBrandingAppIconYoutube,
    "youtube_black" to YouTubePatchStrings.customBrandingAppIconYoutubeBlack,
)

private val brandingConfig = CustomBrandingConfig(
    resourceRoot = "youtube",
    adaptiveBackgroundFileName = ADAPTIVE_ICON_BACKGROUND_FILE_NAME,
    adaptiveForegroundFileName = ADAPTIVE_ICON_FOREGROUND_FILE_NAME,
    monochromeFileName = ADAPTIVE_ICON_MONOCHROME_FILE_NAME,
    settingsIconFileName = "revanced_settings_key_icon",
    originalSettingsIconKey = DEFAULT_ICON,
    settingsPreferencePaths = listOf(
        "res/xml/settings_fragment.xml",
        "res/xml/settings_fragment_cairo.xml",
        "res/xml/settings_fragment_legacy.xml",
    ),
    settingsPreferenceKey = "revanced_settings_key",
    originalLauncherIconName = "ic_launcher",
    applicationNameKeys = arrayOf("application_name"),
    originalNameFallback = "YouTube",
    namePresetLabels = listOf("YouTube", "ReVanced Extended", "RVX", "YouTube RVX"),
    icons = availableIcon,
    mainActivityName = "com.google.android.apps.youtube.app.watchwhile.MainActivity",
    activityAliasNameWithIntents = $$"com.google.android.youtube.app.honeycomb.Shell$HomeActivity",
    copyAliasIntentFilters = true,
    dynamicHeaderResourceNames = listOf("yt_wordmark_header", "yt_premium_wordmark_header"),
    dynamicSplashResourceName = "product_logo_youtube_color_144",
    themedSplashIconKeys = setOf("squid_game"),
)

private val applicationName
    get() = getResourceId(ResourceType.STRING, "application_name")

private val applicationNameFingerprintMatch0 =
    methods("applicationNameFingerprint") { literals(applicationName) }.points { literal(applicationName) }

private val notificationIcon = field("Landroid/app/Notification;", "icon", "I")

internal val customBrandingBytecodePatch = patch {
    dependsOn(sharedExtensionPatch, mainActivityResolvePatch, sharedResourceIdPatch)

    execute {
        // The launcher and persisted splash theme must be initialized before the overlay guard
        // of the splash animation is evaluated.
        injectOnCreateMethodCall(CustomBrandingPatch.setBranding)
        injectOnCreateMethodCall(CustomBrandingPatch.applyYouTubeSplashAnimation)

        // application_name is used by YouTube for client metadata and several in-app labels. The
        // manifest aliases still provide the launcher fallback, while this hook makes the chosen
        // preset visible to code that resolves the application name at runtime.
        applicationNameFingerprintMatch0.forEach {
            next { opcode(Opcode.MOVE_RESULT_OBJECT) }.overrideResult { CustomBrandingPatch.getApplicationName(it) }
        }

        // All supported YouTube versions funnel premium and non-premium wordmarks through this
        // shared resolver. Wrapping each return covers every header caller without modifying its
        // registers. The extension leaves unrelated drawable attributes untouched.
        attributeResolverFingerprint.after {
            returnValue(CustomBrandingPatch.getYouTubeHeaderDrawable(param(1), result))
        }

        if (is_20_00_or_greater) {
            mapOf(
                NotificationBuilderFingerprintMatch2 to CustomBrandingPatch.getColor,
                NotificationBuilderFingerprintMatch0 to CustomBrandingPatch.getSmallIcon,
            ).forEach { (builderCall, hook) ->
                builderCall.captureArgumentAs("value", 1).before { capture("value").assign(call(hook, capture("value"))) }
            }
        }

        // The icon is stored, and stored again with the extension's value.
        NotificationIconFingerprintMatch1.previous { opcode(Opcode.IGET_OBJECT) }
            .captureAs("notification")
            .next { opcode(Opcode.IPUT) }
            .after {
                val notification = capture("notification")
                notification.set(notificationIcon, CustomBrandingPatch.getSmallIcon(notification.field(notificationIcon)))
            }
    }
}

private val rows = SettingsRows()

@Suppress("unused")
val customBrandingPatch = patch(CUSTOM_BRANDING_FOR_YOUTUBE.title) {
    description(CUSTOM_BRANDING_FOR_YOUTUBE.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    val customNameOption = stringOption(
        key = "customName",
        title = YouTubePatchStrings.customBrandingAppName,
        description = YouTubePatchStrings.customBrandingAppNameDescription,
    )
    val appIconOption = stringOption(
        key = "appIcon",
        default = "rvx_system",
        presets = listOf(OptionPreset(YouTubePatchStrings.customBrandingAppIconStock, "original")) +
            availableIcon.map { OptionPreset(iconOptionLabels.getValue(it.key), it.key) } +
            OptionPreset(YouTubePatchStrings.customBrandingAppIconCustom, "custom"),
        title = YouTubePatchStrings.customBrandingAppIcon,
        description = YouTubePatchStrings.customBrandingAppIconDescription,
        required = true,
    )
    val customIconOption = pathOption(
        key = "customIcon",
        title = YouTubePatchStrings.customBrandingCustomIcon,
        description = YouTubePatchStrings.customBrandingCustomIconDescription,
    )

    dependsOn(
        settingsPatch,
        customBrandingBytecodePatch,
        splashScreenAnimationBytecodePatch,
        customBrandingSplashThemePatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {
        val defaults = applyCustomBranding(
            brandingConfig,
            options.getOrNull(customNameOption)?.trim()?.takeIf { it.isNotEmpty() },
            options.getOrNull(customIconOption),
            options[appIconOption],
        )
        val iconChoices = defaults.iconChoices.map { choice ->
            if (choice.value.startsWith("rvx_newyear_")) {
                Choice(choice.value, iconOptionLabels.getValue(choice.value))
            } else {
                choice
            }
        }
        rows.show(YouTubeSharedSettings.customBrandingIcon.copy(default = defaults.icon, choices = iconChoices))
        rows.show(YouTubeSharedSettings.customBrandingName.copy(default = defaults.nameIndex.toString(), choices = defaults.nameChoices))
        rows.show(YouTubeSharedSettings.customBrandingApplyToRvxSettings.copy(default = defaults.icon != "original"))
        installYouTubeRvxSettingsIconLayout()
        rows.addPreference(
            arrayOf(
                "SETTINGS: THEME_SETTINGS",
                "SETTINGS: CUSTOM_BRANDING",
            )
        )
        CUSTOM_BRANDING_FOR_YOUTUBE.markIncluded()
    }
}
