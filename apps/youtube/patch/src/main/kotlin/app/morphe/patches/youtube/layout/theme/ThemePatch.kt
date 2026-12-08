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
 * Theme palette fixes ported from lavinhoque33, 2026-12-04.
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

package app.morphe.patches.youtube.layout.theme

import app.morphe.extension.youtube.patches.theme.bindings.ThemePatch
import app.morphe.extension.youtube.patches.utils.bindings.DrawableColorPatch
import app.morphe.extension.shared.utils.bindings.Utils
import app.morphe.patches.shared.layout.branding.addThemeSplashStyle
import app.morphe.patches.shared.layout.branding.customBrandingSplashThemePatch
import app.morphe.patches.shared.mainactivity.injectOnCreateMethodCall
import app.morphe.patches.shared.mainactivity.onConfigurationChangedMethod
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.morphe.patches.shared.mapping.resourceMappingPatch
import app.morphe.patches.youtube.YouTubePatchStrings
import app.morphe.patches.youtube.general.navigation.PivotBarBuilderFingerprint
import app.morphe.patches.youtube.general.splashanimation.splashScreenAnimationBytecodePatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.extension.hooks.applicationInitHook
import app.morphe.patches.youtube.utils.layoutConstructorFingerprint
import app.morphe.patches.youtube.utils.mainactivity.mainActivityResolvePatch
import app.morphe.patches.youtube.utils.patch.PatchList.THEME
import app.morphe.patches.youtube.utils.playservice.is_20_00_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_31_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_13_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.resourceid.newContentCount
import app.morphe.patches.youtube.utils.resourceid.newContentDot
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.themeSetterSystemFingerprint
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.PatchRuntime
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.OptionPreset

/** The background of the light theme, and also the white the app draws over a video. */
private const val STATIC_WHITE_COLOR_NAME = "yt_white1"

/** The attributes of the second use, which have to stay white to be readable. */
private val STATIC_WHITE_ATTRIBUTE_NAMES = setOf(
    "ytStaticWhite",
    "ytOverlayIconActiveOther",
)

/** Value of 'android.R.color.white'. A public id of the framework never changes. */
private const val ANDROID_WHITE_COLOR_ID = 0x106000B

private const val RUNTIME_LIGHT_THEME_COLOR = "morphe_runtime_light_theme_color"
private const val RUNTIME_LIGHT_THEME_COLOR_OPACITY70 = "morphe_runtime_light_theme_color_opacity70"
private const val RUNTIME_DARK_THEME_FIRST_COLOR_ID = 0x7f062000u
private const val RUNTIME_LIGHT_THEME_COLOR_ID = 0x7f06200fu
private const val RUNTIME_LIGHT_THEME_COLOR_OPACITY70_ID = 0x7f062010u
private const val PATCH_OPTION_DARK_THEME_COLOR = "morphe_patch_option_dark_theme_color"
private const val PATCH_OPTION_LIGHT_THEME_COLOR = "morphe_patch_option_light_theme_color"
private const val PATCH_OPTION_THEME_KEY = "patch_option"
private const val SPLASH_THEME_DARK_PREFIX = "morphe_theme_splash_dark_"
private const val SPLASH_THEME_LIGHT_PREFIX = "morphe_theme_splash_light_"
private const val SPLASH_THEME_NO_ICON_SUFFIX = "_no_icon"
private const val SPLASH_THEME_PARENT = "@style/Theme.YouTube.Home"
private const val PRECOMPILED_THEME_MCC = 801
private const val DEFAULT_LIGHT_THEME_COLOR = "#FFFFFFFF"
private const val DEFAULT_CUSTOM_DARK_THEME_COLOR = "#FF000000"

/** Neutral colors shared by player scrims and the player-status ambient layer. */
private val stockPlayerColorNames = setOf(
    "yt_black_pure",
    "yt_black_pure_opacity80",
    "yt_black_pure_opacity60",
    "yt_white1_opacity70",
)

private val stockDarkThemeColors = linkedMapOf(
    "yt_black0" to "#FF282828",
    "yt_black1" to "#FF212121",
    "yt_black1_opacity95" to "#F2212121",
    "yt_black1_opacity98" to "#FA212121",
    "yt_black2" to "#FF181818",
    "yt_black3" to "#FF0F0F0F",
    "yt_black4" to "#FF030303",
    "yt_status_bar_background_dark" to "#FF131313",
    "material_grey_850" to "#FF303030",
    "yt_black_pure" to "#FF000000",
    "material_grey_800" to "#FF424242",
    "material_grey_900" to "#FF212121",
    "yt_black0_opacity60" to "#99282828",
    "yt_black_pure_opacity80" to "#CC000000",
    "yt_black_pure_opacity60" to "#99000000",
)

// Mainstage is a separate stock palette in 21.43+. Do not flatten it when the preset is Stock.
private val stockMainstageThemeColors = linkedMapOf(
    "yt_ref_color_constants_colors_mainstage_grey5" to "#FF141416",
    "yt_ref_color_constants_colors_mainstage_grey20" to "#FF2D2D31",
    "yt_ref_color_constants_colors_mainstage_grey25" to "#FF2A2A2D",
)

private val stockRuntimeDarkThemeColors = stockDarkThemeColors + stockMainstageThemeColors

/**
 * YouTube 21.13 introduced baseline styles that bypass the legacy yt_* color aliases. Keep their
 * neutral references connected to the same aliases, but leave static black/player scrims stock.
 */
private val youtube21_13DarkThemeColorAliases = linkedMapOf(
    "yt_ref_color_constants_baseline_black_black0" to "yt_black0",
    "yt_ref_color_constants_baseline_black_black1" to "yt_black1",
    "yt_ref_color_constants_baseline_black_black2" to "yt_black2",
    "yt_ref_color_constants_baseline_black_black3" to "yt_black3",
    "yt_ref_color_constants_baseline_black_black4" to "yt_black4",
    "yt_ref_color_constants_default_baseline_black_black0" to "yt_black0",
    "yt_ref_color_constants_default_baseline_black_black1" to "yt_black1",
    "yt_ref_color_constants_default_baseline_black_black2" to "yt_black2",
    "yt_ref_color_constants_default_baseline_black_black3" to "yt_black3",
    "yt_ref_color_constants_default_baseline_black_black4" to "yt_black4",
    "yt_ref_color_constants_default_grey25" to "yt_black0",
    "yt_ref_color_constants_default_grey20" to "yt_black1",
    "yt_ref_color_constants_default_grey10" to "yt_black2",
    "yt_ref_color_constants_default_grey5" to "yt_black3",
    "yt_ref_color_constants_default_grey1" to "yt_black4",
    "yt_sys_color_baseline_dark_default_menu_background" to "yt_black0",
)

private val youtube21_13LightThemeColorAliases = linkedMapOf(
    "yt_ref_color_constants_baseline_white_white1" to "yt_white1",
    "yt_ref_color_constants_baseline_white_white2" to "yt_white2",
    "yt_ref_color_constants_baseline_white_white3" to "yt_white3",
    "yt_ref_color_constants_baseline_white_white4" to "yt_white4",
    "yt_ref_color_constants_default_baseline_white_white2" to "yt_white2",
    "yt_ref_color_constants_default_baseline_white_white3" to "yt_white3",
    "yt_ref_color_constants_default_baseline_white_white4" to "yt_white4",
    "yt_ref_color_constants_default_grey99" to "yt_white2",
    "yt_ref_color_constants_default_grey95" to "yt_white3",
    "yt_ref_color_constants_default_grey90" to "yt_white4",
)

private val runtimeDarkThemeResources = stockRuntimeDarkThemeColors.keys.associateWith { name ->
    "morphe_runtime_dark_theme_${name.removePrefix("yt_")}"
}

@Suppress("SameParameterValue")
private fun lightThemeColorWithOpacity70(color: String): String {
    val hex = color.removePrefix("#")
    return when (hex.length) {
        6 -> "#B3$hex"
        8 -> "#B3${hex.substring(2)}"
        else -> "#B3FFFFFF"
    }
}

/** Preserves each stock resource's alpha while replacing its RGB channels. */
private fun darkThemeColorWithStockAlpha(color: String, stockColor: String): String {
    val colorHex = color.removePrefix("#")
    val stockHex = stockColor.removePrefix("#")
    if (colorHex.length !in setOf(6, 8) || stockHex.length != 8) return color

    return "#${stockHex.substring(0, 2)}${colorHex.takeLast(6)}"
}

/**
 * Writes one precompiled palette variant. Foreground-disabled variants deliberately contain only
 * the active app background palette, so the opposite palette falls back to YouTube's stock
 * resources instead of inheriting a selected theme color.
 */
private fun PatchRuntime.writePrecompiledThemeVariant(
    qualifiers: String,
    darkThemeResources: Map<String, String>,
    lightThemeResources: Iterable<String>,
    selectedDarkColor: String?,
    selectedLightColor: String,
    includeDark: Boolean,
    includeLight: Boolean,
) {
    if (includeDark) {
        darkThemeResources.forEach { (stockName, stockColor) ->
            val color = selectedDarkColor?.let { darkThemeColorWithStockAlpha(it, stockColor) } ?: stockColor
            resources.addColor(stockName, color, qualifiers)
        }
    }
    if (includeLight) {
        lightThemeResources.forEach { name -> resources.addColor(name, selectedLightColor, qualifiers) }
    }
}

private val darkThemeKeys = listOf(
    "amoled_black", "material_you_neutral", "material_you_primary",
    "material_you_secondary", "material_you_tertiary", "modern_youtube",
    "classic_youtube", "catppuccin_mocha", "dark_pink", "dark_blue",
    "dark_green", "dark_yellow", "dark_orange", "dark_red",
)

private val lightThemeKeys = listOf(
    "white", "material_you_neutral", "material_you_primary",
    "material_you_secondary", "material_you_tertiary", "catppuccin_latte",
    "light_pink", "light_blue", "light_green", "light_yellow", "light_orange",
    "light_red", "pale_blue", "pale_green", "pale_yellow",
)

private val precompiledDarkThemeColors = mapOf(
    "amoled_black" to "#FF000000",
    "modern_youtube" to "#FF0F0F0F",
    "classic_youtube" to "#FF212121",
    "catppuccin_mocha" to "#FF181825",
    "dark_pink" to "#FF290025",
    "dark_blue" to "#FF001029",
    "dark_green" to "#FF002905",
    "dark_yellow" to "#FF282900",
    "dark_orange" to "#FF291800",
    "dark_red" to "#FF290000",
)

private val precompiledLightThemeColors = mapOf(
    "white" to "#FFFFFFFF",
    "catppuccin_latte" to "#FFE6E9EF",
    "light_pink" to "#FFFCCFF3",
    "light_blue" to "#FFD1E0FF",
    "light_green" to "#FFCCFFCC",
    "light_yellow" to "#FFFDFFCC",
    "light_orange" to "#FFFFE6CC",
    "light_red" to "#FFFFD6D6",
    "pale_blue" to "#FFD4FFF8",
    "pale_green" to "#FFD1FFCC",
    "pale_yellow" to "#FFFFE9AA",
)

/** Static colors used by Android's system process when it draws the starting window. */
private val splashDarkThemeColors = linkedMapOf(
    "stock" to stockDarkThemeColors.getValue("yt_black3"),
    "amoled_black" to precompiledDarkThemeColors.getValue("amoled_black"),
    "material_you_neutral" to "@android:color/system_neutral1_900",
    "material_you_primary" to "@android:color/system_accent1_800",
    "material_you_secondary" to "@android:color/system_accent2_800",
    "material_you_tertiary" to "@android:color/system_accent3_800",
    "modern_youtube" to precompiledDarkThemeColors.getValue("modern_youtube"),
    "classic_youtube" to precompiledDarkThemeColors.getValue("classic_youtube"),
    "catppuccin_mocha" to precompiledDarkThemeColors.getValue("catppuccin_mocha"),
    "dark_pink" to precompiledDarkThemeColors.getValue("dark_pink"),
    "dark_blue" to precompiledDarkThemeColors.getValue("dark_blue"),
    "dark_green" to precompiledDarkThemeColors.getValue("dark_green"),
    "dark_yellow" to precompiledDarkThemeColors.getValue("dark_yellow"),
    "dark_orange" to precompiledDarkThemeColors.getValue("dark_orange"),
    "dark_red" to precompiledDarkThemeColors.getValue("dark_red"),
    // A custom color is resolved by the app process, so use the stock fallback for the system splash.
    "custom" to stockDarkThemeColors.getValue("yt_black3"),
)

private val splashLightThemeColors = linkedMapOf(
    "white" to DEFAULT_LIGHT_THEME_COLOR,
    "material_you_neutral" to "@android:color/system_neutral1_100",
    "material_you_primary" to "@android:color/system_accent1_200",
    "material_you_secondary" to "@android:color/system_accent2_200",
    "material_you_tertiary" to "@android:color/system_accent3_200",
    "catppuccin_latte" to precompiledLightThemeColors.getValue("catppuccin_latte"),
    "light_pink" to precompiledLightThemeColors.getValue("light_pink"),
    "light_blue" to precompiledLightThemeColors.getValue("light_blue"),
    "light_green" to precompiledLightThemeColors.getValue("light_green"),
    "light_yellow" to precompiledLightThemeColors.getValue("light_yellow"),
    "light_orange" to precompiledLightThemeColors.getValue("light_orange"),
    "light_red" to precompiledLightThemeColors.getValue("light_red"),
    "pale_blue" to precompiledLightThemeColors.getValue("pale_blue"),
    "pale_green" to precompiledLightThemeColors.getValue("pale_green"),
    "pale_yellow" to precompiledLightThemeColors.getValue("pale_yellow"),
    // A custom color is resolved by the app process, so use the stock fallback for the system splash.
    "custom" to DEFAULT_LIGHT_THEME_COLOR,
)
internal val runtimeThemeBytecodePatch = patch {
    dependsOn(settingsPatch, mainActivityResolvePatch, versionCheckPatch, resourceMappingPatch)

    execute {
        // Keep the runtime theme hook owned by Theme so it is applied whenever this patch is selected.
        injectOnCreateMethodCall(ThemePatch.setActivityTheme)

        // Android replaces the synthetic MCC/MNC when rotating the Activity. Restore the palette
        // after the superclass handles the configuration, before YouTube inflates new menu views.
        onConfigurationChangedMethod.point { invoke(Opcode.INVOKE_SUPER) { name("onConfigurationChanged") } }
            .after { ThemePatch.onConfigurationChanged(thisObject) }

        // Prepare the overlay before the first Activity. The shared extension hook initializes its
        // Context at the beginning of Application.onCreate, so call it right after that call.
        // The Activity hook then applies the selected starting-window theme before onCreate
        // invokes the original Activity implementation.
        applicationInitHook.target.point { calls(Utils.setContext.target) }
            .after { ThemePatch.setTheme(thisObject) }

        // YouTube can force an appearance that differs from Android's night configuration. Wait
        // for its own theme resolver, then select the resource variant for that appearance so
        // navigation and chip-bar foregrounds do not follow the device theme by mistake.
        themeSetterSystemFingerprint.after { ThemePatch.onAppThemeResolved(result) }

        // The player previous and next buttons read the same color as a value and not through
        // an attribute, so the id itself is swapped. A disabled one carries a gray of its own.
        if (is_20_31_or_greater) {
            val staticWhite = getResourceId(ResourceType.COLOR, STATIC_WHITE_COLOR_NAME)
            layoutConstructorFingerprint.points { literal(staticWhite) }.forEach {
                captureAs("color", "I").after { capture("color").assign(int(ANDROID_WHITE_COLOR_ID)) }
            }
        }
    }
}

/**
 * Themes direct foreground colors used by Elements rows, such as the native Shorts Captions item.
 * These colors are supplied by the server and therefore never resolve the patched yt_white3
 * resource used by adjacent native menu rows.
 */
internal val elementsForegroundColorBytecodePatch = patch {
    dependsOn(versionCheckPatch)

    execute {
        if (is_20_00_or_greater) {
            ElementsTextColorFingerprintMatch0.captureArgumentAs("color", 1).before {
                capture("color").assign(DrawableColorPatch.getElementsTextColor(capture("color")))
            }
        }
    }
}

/** Hooks the pivot-bar and notification-button indicators for dynamic or user-selected colors. */
val newContentIndicatorBytecodePatch = patch {
    dependsOn(settingsPatch, resourceMappingPatch, versionCheckPatch)

    execute {
        // The pivot bar has a stub for both the dot and the count next to it.
        // NavigationBarComponentsPatch can replace its findViewById calls with extension methods,
        // and then the pivot bar builder is used. The ViewStub cast after each id stays unchanged.
        val pivotBar = PivotBarNewContentDotFingerprint.all.singleOrNull() ?: PivotBarBuilderFingerprint
        listOf(newContentDot, newContentCount).forEach { id ->
            pivotBar.point { literal(id) }
                .next { opcode(Opcode.CHECK_CAST) }
                .captureAs("stub")
                .after { ThemePatch.onNewContentIndicatorStub(capture("stub")) }
        }

        // The notification button of the top bar has a separate pair of indicators.
        listOf(TopBarNewContentCountFingerprintMatch2, TopBarNewContentCountFingerprintMatch5).forEach {
            it.captureAs("stub").after { ThemePatch.onNewContentIndicatorStub(capture("stub")) }
        }
    }
}

private val rows = SettingsRows()

@Suppress("unused")
val themePatch = patch(THEME.title) {
    description(THEME.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    val darkThemeColorOption = stringOption(
        key = "darkThemeColor",
        default = DEFAULT_CUSTOM_DARK_THEME_COLOR,
        presets = listOf(
            YouTubePatchStrings.themeDarkThemeColorStock to "stock",
            YouTubePatchStrings.themeDarkThemeColorAmoledBlack to "amoled_black",
            YouTubePatchStrings.themeDarkThemeColorMaterialYouNeutral to "material_you_neutral",
            YouTubePatchStrings.themeDarkThemeColorMaterialYouPrimary to "material_you_primary",
            YouTubePatchStrings.themeDarkThemeColorMaterialYouSecondary to "material_you_secondary",
            YouTubePatchStrings.themeDarkThemeColorMaterialYouTertiary to "material_you_tertiary",
            YouTubePatchStrings.themeDarkThemeColorModernYoutube to "modern_youtube",
            YouTubePatchStrings.themeDarkThemeColorClassicYoutube to "classic_youtube",
            YouTubePatchStrings.themeDarkThemeColorCatppuccinMocha to "catppuccin_mocha",
            YouTubePatchStrings.themeDarkThemeColorDarkPink to "dark_pink",
            YouTubePatchStrings.themeDarkThemeColorDarkBlue to "dark_blue",
            YouTubePatchStrings.themeDarkThemeColorDarkGreen to "dark_green",
            YouTubePatchStrings.themeDarkThemeColorDarkYellow to "dark_yellow",
            YouTubePatchStrings.themeDarkThemeColorDarkOrange to "dark_orange",
            YouTubePatchStrings.themeDarkThemeColorDarkRed to "dark_red",
        ).map { (label, key) -> OptionPreset(label, splashDarkThemeColors.getValue(key)) },
        title = YouTubePatchStrings.themeDarkThemeColor,
        description = YouTubePatchStrings.themeDarkThemeColorDescription,
        required = true,
    )
    val lightThemeColorOption = stringOption(
        key = "lightThemeColor",
        default = DEFAULT_LIGHT_THEME_COLOR,
        presets = listOf(
            YouTubePatchStrings.themeLightThemeColorWhite to "white",
            YouTubePatchStrings.themeLightThemeColorMaterialYouNeutral to "material_you_neutral",
            YouTubePatchStrings.themeLightThemeColorMaterialYouPrimary to "material_you_primary",
            YouTubePatchStrings.themeLightThemeColorMaterialYouSecondary to "material_you_secondary",
            YouTubePatchStrings.themeLightThemeColorMaterialYouTertiary to "material_you_tertiary",
            YouTubePatchStrings.themeLightThemeColorCatppuccinLatte to "catppuccin_latte",
            YouTubePatchStrings.themeLightThemeColorLightPink to "light_pink",
            YouTubePatchStrings.themeLightThemeColorLightBlue to "light_blue",
            YouTubePatchStrings.themeLightThemeColorLightGreen to "light_green",
            YouTubePatchStrings.themeLightThemeColorLightYellow to "light_yellow",
            YouTubePatchStrings.themeLightThemeColorLightOrange to "light_orange",
            YouTubePatchStrings.themeLightThemeColorLightRed to "light_red",
            YouTubePatchStrings.themeLightThemeColorPaleBlue to "pale_blue",
            YouTubePatchStrings.themeLightThemeColorPaleGreen to "pale_green",
            YouTubePatchStrings.themeLightThemeColorPaleYellow to "pale_yellow",
        ).map { (label, key) -> OptionPreset(label, splashLightThemeColors.getValue(key)) },
        title = YouTubePatchStrings.themeLightThemeColor,
        description = YouTubePatchStrings.themeLightThemeColorDescription,
        required = true,
    )

    val precompileLegacyThemesOption = boolOption(
        key = "precompileLegacyThemes",
        default = false,
        title = YouTubePatchStrings.themePrecompileLegacyThemes,
        description = YouTubePatchStrings.themePrecompileLegacyThemesDescription,
    )

    dependsOn(
        sharedThemePatch,
        settingsPatch,
        versionCheckPatch,
        splashScreenAnimationBytecodePatch,
        runtimeThemeBytecodePatch,
        elementsForegroundColorBytecodePatch,
        newContentIndicatorBytecodePatch,
        customBrandingSplashThemePatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {
        val customDarkThemeColor = options[darkThemeColorOption]
        val customLightThemeColor = options[lightThemeColorOption]
        fun hasColor(name: String) = resources.exists("color", name)

        // Replacing the resource repaints both of its uses, because the resource system
        // cannot tell them apart, so these attributes keep the value the app gives them.
        resources.names("style").forEach { style ->
            val staticWhiteItems = resources.styleItems(style).orEmpty()
                .filter { (attribute, value) -> attribute in STATIC_WHITE_ATTRIBUTE_NAMES && value == "@color/$STATIC_WHITE_COLOR_NAME" }
            if (staticWhiteItems.isNotEmpty()) {
                resources.styleIn(style, "") { staticWhiteItems.keys.forEach { this[it] = "@android:color/white" } }
            }
        }

        // Keep YouTube's neutral player colors stock globally. The status-bar fallback shares the
        // translucent entries, so its selected RGB is applied only at the bytecode fingerprint.
        val youtube21_13DarkThemeResources = if (is_21_13_or_greater) {
            youtube21_13DarkThemeColorAliases
                .filterKeys(::hasColor)
                .mapValues { (_, stockName) -> stockRuntimeDarkThemeColors.getValue(stockName) }
        } else {
            emptyMap()
        }
        val youtube21_13LightThemeResources = if (is_21_13_or_greater) {
            youtube21_13LightThemeColorAliases.keys.filter(::hasColor)
        } else {
            emptySet()
        }
        val precompiledDarkThemeResources = (
            stockRuntimeDarkThemeColors.filterKeys { name ->
                name !in stockPlayerColorNames && hasColor(name)
            } + setOf(
                "yt_ref_color_constants_default_baseline_black_black1",
                "yt_ref_color_constants_default_baseline_black_black3",
                "yt_sys_color_baseline_dark_menu_background",
                "yt_sys_color_baseline_dark_static_black",
                "yt_sys_color_baseline_dark_raised_background",
                "yt_sys_color_baseline_dark_base_background",
                "yt_sys_color_baseline_light_inverted_background",
                "yt_sys_color_baseline_light_static_black",
            ).filter(::hasColor).associateWith { "#FF0F0F0F" }
                + youtube21_13DarkThemeResources
        )

        val precompiledLightThemeResources = setOf(
            "yt_white1",
            "yt_white1_opacity95",
            "yt_white1_opacity98",
            "yt_white2",
            "yt_white3",
            "yt_white4",
            "material_grey_50",
            "material_grey_100",
            "yt_sys_color_baseline_light_base_background",
            "yt_sys_color_baseline_light_raised_background",
            "yt_sys_color_baseline_light_menu_background",
            "yt_sys_color_baseline_mobile_light_default_base_background",
            "yt_sys_color_baseline_mobile_light_default_raised_background",
            "yt_sys_color_baseline_light_default_menu_background",
        ).filter(::hasColor) + youtube21_13LightThemeResources
        val youtube21_13RuntimeThemeAliases = if (is_21_13_or_greater) {
            youtube21_13DarkThemeColorAliases
                .filterKeys(::hasColor)
                .mapValues { (_, stockName) -> runtimeDarkThemeResources.getValue(stockName) } +
                    youtube21_13LightThemeColorAliases.keys.filter(::hasColor).associateWith { RUNTIME_LIGHT_THEME_COLOR }
        } else {
            emptyMap()
        }
        val modernLightThemeAliases = youtube21_13LightThemeColorAliases.keys.filter { name ->
            (name.startsWith("yt_ref_color_constants_default_baseline_white_") ||
                    name.startsWith("yt_ref_color_constants_default_grey")) &&
                    name in youtube21_13RuntimeThemeAliases
        }
        // Save the original modern foreground before redirecting the shared white resources.
        // The embedded runtime table overrides these slots only for MNC 1/3; MNC 2 falls
        // back to these app entries. This also avoids MCC/MNC writes through ResourceScope.
        fun originalColor(name: String): String {
            var current = name
            repeat(16) {
                val value = requireNotNull(resources.getRaw("color", current)).toUInt()
                val reference = resources.reference(value)
                if (reference?.startsWith("@color/") == true) {
                    current = reference.removePrefix("@color/")
                } else {
                    return "#${value.toString(16).padStart(8, '0')}"
                }
            }
            error("Cyclic stock theme color: $name")
        }
        (2..4).forEach { shade ->
            resources.addAt(0x7f062014u + (shade - 2).toUInt(), "color",
                "morphe_runtime_modern_white$shade", originalColor("yt_white$shade"))
        }
        if (hasColor("yt_ref_color_constants_default_grey5")) {
            val lightBackgroundAttributes = setOf(
                "yt_sys_color_baseline_base_background", "yt_sys_color_baseline_raised_background",
                "yt_sys_color_baseline_menu_background", "yt_sys_color_baseline_static_white_background",
            )
            resources.styleItems("yt.sys.color.baseline").orEmpty().keys
                .filter { it in lightBackgroundAttributes }.forEach { attribute ->
                    resources.styleIn("yt.sys.color.baseline", "") {
                        this[attribute] = "@color/$STATIC_WHITE_COLOR_NAME"
                    }
                }
        }

        // Android 8–10 have no public ResourcesLoader API. Precompile every dark/light pair under
        // one synthetic MCC and a pair-specific MNC, plus separate foreground-disabled MNCs for
        // the app's dark and light appearances. A day/night qualifier cannot be used here because
        // YouTube can force an appearance that differs from the device configuration. Keeping the
        // MCC synthetic prevents these variants from matching real mobile networks on Android 11+,
        // where the runtime loader remains authoritative.
        if (options[precompileLegacyThemesOption] == true) {
            val precompiledDarkThemeKeys = listOf("stock") + darkThemeKeys + PATCH_OPTION_THEME_KEY
            val precompiledLightThemeKeys = lightThemeKeys + PATCH_OPTION_THEME_KEY
            val precompiledThemePairCount =
                precompiledDarkThemeKeys.size * precompiledLightThemeKeys.size
            precompiledDarkThemeKeys.forEachIndexed { darkIndex, darkKey ->
                val selectedDarkColor =
                    when (darkKey) {
                        "stock" -> null
                        PATCH_OPTION_THEME_KEY -> customDarkThemeColor
                        else -> precompiledDarkThemeColors[darkKey]
                    }
                precompiledLightThemeKeys.forEachIndexed { lightIndex, lightKey ->
                    val selectedLightColor =
                        if (lightKey == PATCH_OPTION_THEME_KEY) {
                            customLightThemeColor
                        } else {
                            precompiledLightThemeColors[lightKey] ?: DEFAULT_LIGHT_THEME_COLOR
                        }
                    val mnc = darkIndex * precompiledLightThemeKeys.size + lightIndex + 1
                    listOf(
                        mnc to (true to true),
                        mnc + precompiledThemePairCount to (true to false),
                        mnc + precompiledThemePairCount * 2 to (false to true),
                    ).forEach { (variantMnc, palettes) ->
                        writePrecompiledThemeVariant(
                            "mcc$PRECOMPILED_THEME_MCC-mnc${variantMnc.toString().padStart(3, '0')}",
                            precompiledDarkThemeResources,
                            precompiledLightThemeResources,
                            selectedDarkColor,
                            selectedLightColor,
                            includeDark = palettes.first,
                            includeLight = palettes.second,
                        )
                    }
                }
            }
        }

        // Runtime colors are deliberately defined only in the base configuration. A v31
        // definition outranks ResourcesLoader on Android 12+ and forces the fallback color.
        // The extension's prebuilt runtime color table refers to them by these ids.
        runtimeDarkThemeResources.entries.forEachIndexed { index, (stockName, runtimeName) ->
            // Keep the existing light IDs at 0x200f/0x2010.
            val offset = if (index < stockDarkThemeColors.size) index else index + 2
            resources.addAt(RUNTIME_DARK_THEME_FIRST_COLOR_ID + offset.toUInt(), "color", runtimeName, stockRuntimeDarkThemeColors.getValue(stockName))
        }
        resources.addAt(RUNTIME_LIGHT_THEME_COLOR_ID, "color", RUNTIME_LIGHT_THEME_COLOR, DEFAULT_LIGHT_THEME_COLOR)
        resources.addAt(
            RUNTIME_LIGHT_THEME_COLOR_OPACITY70_ID,
            "color",
            RUNTIME_LIGHT_THEME_COLOR_OPACITY70,
            lightThemeColorWithOpacity70(DEFAULT_LIGHT_THEME_COLOR),
        )
        resources.addColor(PATCH_OPTION_DARK_THEME_COLOR, customDarkThemeColor)
        resources.addColor(PATCH_OPTION_LIGHT_THEME_COLOR, customLightThemeColor)

        val runtimeThemeAliases = runtimeDarkThemeResources.filterKeys { it !in stockPlayerColorNames } +
                listOf(
                    "yt_ref_color_constants_default_baseline_black_black1",
                    "yt_sys_color_baseline_dark_raised_background",
                ).associateWith { runtimeDarkThemeResources.getValue("yt_black1") } +
                ("yt_sys_color_baseline_dark_menu_background" to runtimeDarkThemeResources.getValue("yt_black0")) +
                listOf(
                    "yt_ref_color_constants_default_baseline_black_black3",
                    "yt_sys_color_baseline_dark_static_black",
                    "yt_sys_color_baseline_dark_base_background",
                    "yt_sys_color_baseline_light_inverted_background",
                    "yt_sys_color_baseline_light_static_black",
                ).associateWith { runtimeDarkThemeResources.getValue("yt_black3") } +
                listOf(
                    "yt_white1", "yt_white1_opacity95", "yt_white1_opacity98",
                    "yt_white2", "yt_white3", "yt_white4",
                    "material_grey_50", "material_grey_100",
                    "yt_sys_color_baseline_light_base_background",
                    "yt_sys_color_baseline_light_raised_background",
                    "yt_sys_color_baseline_light_menu_background",
                    "yt_sys_color_baseline_mobile_light_default_base_background",
                    "yt_sys_color_baseline_mobile_light_default_raised_background",
                    "yt_sys_color_baseline_light_default_menu_background",
                ).associateWith { RUNTIME_LIGHT_THEME_COLOR } +
                youtube21_13RuntimeThemeAliases

        // The stock colors the default and the Android 12 configuration define point at the runtime colors.
        runtimeThemeAliases.forEach { (name, runtimeName) ->
            val target = if (name in modernLightThemeAliases) {
                "morphe_runtime_modern_${youtube21_13LightThemeColorAliases.getValue(name).removePrefix("yt_")}"
            } else runtimeName
            listOf("", "v31").filter { resources.exists("color", name, it) }.forEach { qualifiers ->
                resources.add("color", name, "@color/$target", qualifiers)
            }
        }

        addSplashThemes(customDarkThemeColor, customLightThemeColor)

        val themeSettings = mutableListOf(
            "PREFERENCE_SCREEN: GENERAL",
            "SETTINGS: THEME_SETTINGS",
            "SETTINGS: RUNTIME_THEME",
            "SETTINGS: SPLASH_SCREEN_ANIMATION_STYLE",
            "SETTINGS: DISABLE_SYSTEM_SPLASH",
        )
        if (is_20_00_or_greater) {
            themeSettings += "SETTINGS: THEME_COLOR_CHANGE_FOREGROUND"
        }
        rows.addPreference(themeSettings.toTypedArray())
        THEME.markIncluded()
    }
}

/**
 * Adds stable starting-window themes for every built-in app-theme preset.
 *
 * The system creates the original splash screen before Application.onCreate, so the runtime
 * resource overlay cannot affect the manifest theme in time. These styles contain concrete colors
 * that the system process can resolve before the app process starts; the Activity hook selects the
 * matching style after installing the existing overlay.
 */
private fun PatchRuntime.addSplashThemes(
    customDarkThemeColor: String,
    customLightThemeColor: String,
) {
    val themes = listOf(
        SPLASH_THEME_DARK_PREFIX to
                (splashDarkThemeColors +
                        ("custom" to customDarkThemeColor) +
                        (PATCH_OPTION_THEME_KEY to customDarkThemeColor)),
        SPLASH_THEME_LIGHT_PREFIX to
                (splashLightThemeColors +
                        ("custom" to customLightThemeColor) +
                        (PATCH_OPTION_THEME_KEY to customLightThemeColor)),
    )

    themes.forEach { (themePrefix, themeColors) ->
        themeColors.forEach { (themeKey, color) ->
            listOf("" to false, SPLASH_THEME_NO_ICON_SUFFIX to true).forEach { (iconSuffix, hideSplashIcon) ->
                val themeName = themePrefix + themeKey + iconSuffix
                // The Android 12 configuration first, so it does not start from the default items.
                resources.styleIn(themeName, "v31", SPLASH_THEME_PARENT) {
                    this["android:windowBackground"] = color
                    this["android:windowSplashScreenBackground"] = color
                    if (hideSplashIcon) {
                        // Clear all artwork layers so the persisted no-icon theme cannot
                        // briefly reveal stock branding on OEM splash implementations.
                        arrayOf(
                            "android:windowSplashScreenAnimatedIcon",
                            "android:windowSplashScreenBrandingImage",
                            "android:windowSplashScreenIconBackgroundColor",
                        ).forEach { attribute -> this[attribute] = "@android:color/transparent" }
                        this["android:windowSplashScreenAnimationDuration"] = "0"
                    }
                }
                resources.styleIn(themeName, "", SPLASH_THEME_PARENT) {
                    this["android:windowBackground"] = color
                }
                addThemeSplashStyle(themeName)
            }
        }
    }
}
