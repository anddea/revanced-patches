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

package app.morphe.patches.music.layout.theme

import app.morphe.extension.music.patches.utils.bindings.DrawableColorPatch
import app.morphe.extension.music.patches.utils.bindings.PatchStatus
import app.morphe.patches.music.MusicPatchStrings
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.mainactivity.mainActivityResolvePatch
import app.morphe.patches.music.utils.patch.PatchList.DARK_THEME
import app.morphe.patches.music.utils.playservice.is_7_25_or_greater
import app.morphe.patches.music.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.SettingsRows
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.shared.copyResources
import app.morphe.patches.shared.drawable.addDrawableColorHook
import app.morphe.patches.shared.drawable.drawableColorHookPatch
import app.morphe.patches.shared.mainactivity.injectOnCreateMethodCall
import app.morphe.patches.shared.mapping.resourceMappingPatch
import app.morphe.patches.shared.layout.branding.addThemeSplashStyle
import app.morphe.patches.shared.layout.branding.customBrandingSplashThemePatch
import app.morphe.patches.shared.layout.theme.resolveThemeColor
import app.reseam.patch.PatchRuntime
import app.reseam.patch.after
import app.reseam.patch.alwaysReturn
import app.reseam.patch.dex.Opcode
import app.reseam.patch.patch
import app.reseam.patch.points
import app.reseam.patch.OptionPreset

private const val SPLASH_THEME_PREFIX = "revanced_theme_splash_"
private const val SPLASH_THEME_NO_ICON_SUFFIX = "_no_icon"
private const val SPLASH_THEME_PARENT = "@style/Theme.YouTubeMusic"
private const val PRECOMPILED_THEME_QUALIFIER_BASE = 801
private const val DEFAULT_DARK_THEME_COLOR = "#FF0F0F0F"

// These are the native YT Music dark-palette values. On Android 11+ the extension redefines the
// runtime colors with a ResourcesLoader table that it builds for the runtime colors added below.
private val stockDarkThemeColors = linkedMapOf(
    "yt_black0" to "#FF282828",
    "yt_black1" to "#FF212121",
    "yt_black1_opacity95" to "#F2212121",
    "yt_black1_opacity98" to "#FA212121",
    "yt_black2" to "#FF181818",
    "yt_black3" to "#FF0F0F0F",
    "yt_black4" to "#FF030303",
    "yt_black_pure" to "#FF000000",
    "yt_black_pure_opacity80" to "#CC000000",
    "yt_status_bar_background_dark" to "#FF131313",
    "ytm_color_grey_11" to "#FF232323",
    "ytm_color_grey_12" to "#FF1D1D1D",
    "material_grey_800" to "#FF424242",
    "material_grey_850" to "#FF303030",
)

private val runtimeDarkThemeResources =
    stockDarkThemeColors.keys.associateWith { name -> "revanced_runtime_dark_theme_${name.removePrefix("yt_")}" }

private val darkThemeKeys = listOf(
    "amoled_black",
    "material_you_neutral",
    "material_you_primary",
    "material_you_secondary",
    "material_you_tertiary",
    "modern_youtube",
    "classic_youtube",
    "catppuccin_mocha",
    "dark_pink",
    "dark_blue",
    "dark_green",
    "dark_yellow",
    "dark_orange",
    "dark_red",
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

/** Static colors used by Android's system process when it draws the Music starting window. */
private val splashThemeColors = linkedMapOf(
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
    "custom" to DEFAULT_DARK_THEME_COLOR,
)

/** Preserves each stock resource's alpha while replacing its RGB channels. */
private fun darkThemeColorWithStockAlpha(color: String, stockColor: String): String {
    val colorHex = color.removePrefix("#")
    val stockHex = stockColor.removePrefix("#")
    if (colorHex.length !in setOf(6, 8) || stockHex.length != 8) return color

    return "#${stockHex.substring(0, 2)}${colorHex.takeLast(6)}"
}

internal val darkThemeBytecodePatch = patch {
    dependsOn(
        settingsPatch,
        sharedResourceIdPatch,
        resourceMappingPatch,
        drawableColorHookPatch,
        mainActivityResolvePatch,
    )

    execute {
        injectOnCreateMethodCall(DrawableColorPatch.setTheme)
        addDrawableColorHook(DrawableColorPatch.getLithoColor)

        // The top bar shows either a count stub or a standalone dot for new content.
        if (is_7_25_or_greater) {
            TopBarNewContentCountFingerprintMatch2.captureAs("stub").after {
                DrawableColorPatch.onNewContentIndicatorStub(capture("stub"))
            }

            TopBarNewContentDotFingerprintMatch2.captureAs("dot").after {
                DrawableColorPatch.onNewContentIndicatorView(capture("dot"))
            }
        }

        // The images in the playlist and album headers have a black gradient (probably applied server-side).
        // Applies a new gradient to the images in the playlist and album headers.
        ElementsContainerFingerprint.points { opcode(Opcode.CHECK_CAST) }.all.last()
            .captureAs("viewGroup")
            .after { DrawableColorPatch.setHeaderGradient(capture("viewGroup")) }

        PatchStatus.DarkTheme.target.alwaysReturn(true)
    }
}

private val rows = SettingsRows()

@Suppress("unused")
val darkThemePatch = patch(DARK_THEME.title) {
    description(DARK_THEME.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

    val darkThemeColorOption = stringOption(
        key = "darkThemeColor",
        default = "#FF000000",
        presets = listOf(
            MusicPatchStrings.darkThemeDarkThemeColorStock to "stock",
            MusicPatchStrings.darkThemeDarkThemeColorAmoledBlack to "amoled_black",
            MusicPatchStrings.darkThemeDarkThemeColorMaterialYouNeutral to "material_you_neutral",
            MusicPatchStrings.darkThemeDarkThemeColorMaterialYouPrimary to "material_you_primary",
            MusicPatchStrings.darkThemeDarkThemeColorMaterialYouSecondary to "material_you_secondary",
            MusicPatchStrings.darkThemeDarkThemeColorMaterialYouTertiary to "material_you_tertiary",
            MusicPatchStrings.darkThemeDarkThemeColorModernYoutube to "modern_youtube",
            MusicPatchStrings.darkThemeDarkThemeColorClassicYoutube to "classic_youtube",
            MusicPatchStrings.darkThemeDarkThemeColorCatppuccinMocha to "catppuccin_mocha",
            MusicPatchStrings.darkThemeDarkThemeColorDarkPink to "dark_pink",
            MusicPatchStrings.darkThemeDarkThemeColorDarkBlue to "dark_blue",
            MusicPatchStrings.darkThemeDarkThemeColorDarkGreen to "dark_green",
            MusicPatchStrings.darkThemeDarkThemeColorDarkYellow to "dark_yellow",
            MusicPatchStrings.darkThemeDarkThemeColorDarkOrange to "dark_orange",
            MusicPatchStrings.darkThemeDarkThemeColorDarkRed to "dark_red",
        ).map { (label, key) -> OptionPreset(label, splashThemeColors.getValue(key)) },
        title = MusicPatchStrings.darkThemeDarkThemeColor,
        description = MusicPatchStrings.darkThemeDarkThemeColorDescription,
        required = true,
    )

    val precompileLegacyThemesOption = boolOption(
        key = "precompileLegacyThemes",
        default = false,
        title = MusicPatchStrings.darkThemePrecompileLegacyThemes,
        description = MusicPatchStrings.darkThemePrecompileLegacyThemesDescription,
    )

    dependsOn(darkThemeBytecodePatch, customBrandingSplashThemePatch)

    settings(musicSettings) { rows.sections() }

    execute {
        val customDarkThemeColor = resources.resolveThemeColor(options[darkThemeColorOption])
        fun hasColor(name: String) = resources.exists("color", name)
        val precompiledDarkThemeResources = stockDarkThemeColors.filterKeys(::hasColor)

        // Android 8–10 have no public ResourcesLoader API. Precompile each fixed palette under
        // a synthetic MCC qualifier, then select those concrete resources before inflation.
        if (options[precompileLegacyThemesOption]) {
            (listOf("stock") + darkThemeKeys).forEachIndexed { index, key ->
                val selectedColor = if (key == "stock") null else precompiledDarkThemeColors[key]
                precompiledDarkThemeResources.forEach { (stockName, stockColor) ->
                    resources.addColor(
                        stockName,
                        selectedColor?.let { darkThemeColorWithStockAlpha(it, stockColor) } ?: stockColor,
                        "mcc${PRECOMPILED_THEME_QUALIFIER_BASE + index}",
                    )
                }
            }
        }

        runtimeDarkThemeResources.values.forEach { resources.addColor(it, DEFAULT_DARK_THEME_COLOR) }

        // The stock colors of the default and the Android 12 configuration point at the runtime colors.
        runtimeDarkThemeResources.filterKeys(::hasColor).forEach { (name, runtimeName) ->
            listOf("", "v31").forEach { qualifiers -> resources.add("color", name, "@color/$runtimeName", qualifiers) }
        }

        resources.copyResources("music/theme", "drawable", "revanced_header_gradient.xml")

        addSplashTheme(customDarkThemeColor)

        rows.addListPreference(CategoryType.GENERAL, "revanced_dark_theme")
        rows.addTextPreference(CategoryType.GENERAL, "revanced_dark_theme_custom_color")
        rows.addTextPreference(CategoryType.GENERAL, "revanced_notification_dot_color")
        DARK_THEME.markIncluded()
    }
}

/**
 * Adds stable starting-window styles for every built-in Music dark-theme preset.
 *
 * Android 12 creates the original splash before the runtime resource overlay is installed. The
 * generated styles therefore keep concrete colors for the system process, while the Activity
 * hook selects the matching style on the next launch.
 */
private fun PatchRuntime.addSplashTheme(customDarkThemeColor: String) {
    (splashThemeColors + ("custom" to customDarkThemeColor)).forEach { (themeKey, color) ->
        listOf("" to false, SPLASH_THEME_NO_ICON_SUFFIX to true).forEach { (iconSuffix, hideSplashIcon) ->
            val themeName = SPLASH_THEME_PREFIX + themeKey + iconSuffix
            // The Android 12 configuration first, so it does not start from the default items.
            resources.styleIn(themeName, "v31", SPLASH_THEME_PARENT) {
                this["android:windowBackground"] = color
                this["android:windowSplashScreenBackground"] = color
                if (hideSplashIcon) {
                    this["android:windowSplashScreenAnimatedIcon"] = "@android:color/transparent"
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
