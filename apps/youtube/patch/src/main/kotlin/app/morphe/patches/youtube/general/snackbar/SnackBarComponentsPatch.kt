/*
 * Copyright (C) 2025-2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 * - inotia00 (https://github.com/inotia00)
 * - kitadai31 (https://github.com/kitadai31)
 * - MondayNitro (https://github.com/MondayNitro)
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

package app.morphe.patches.youtube.general.snackbar

import app.morphe.extension.youtube.patches.general.bindings.SnackBarPatch
import app.morphe.patches.shared.drawable.addDrawableColorHook
import app.morphe.patches.shared.drawable.drawableColorHookPatch
import app.morphe.patches.shared.overrideResult
import app.morphe.patches.shared.spans.addSpanFilter
import app.morphe.patches.shared.spans.inclusiveSpanPatch
import app.morphe.patches.youtube.YouTubePatchStrings
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.extension.Constants.SPANS_PATH
import app.morphe.patches.youtube.utils.patch.PatchList.SNACK_BAR_COMPONENTS
import app.morphe.patches.youtube.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.redirectTo
import app.reseam.patch.OptionPreset

private const val FILTER_CLASS_DESCRIPTOR =
    "$SPANS_PATH/SnackBarFilter;"

internal val snackBarComponentsBytecodePatch = patch {
    dependsOn(
        settingsPatch,
        sharedResourceIdPatch,
        drawableColorHookPatch,
        inclusiveSpanPatch,
    )

    execute {
        // Let YouTube skip displaying the snackbar while still running its callbacks.
        SnackbarDisplayFingerprintMatch0.next { opcode(Opcode.MOVE_RESULT) }
            .overrideResult { SnackBarPatch.hideSnackbar(it) }

        BottomUiContainerFingerprintMatch0.before { SnackBarPatch.hideSnackBar(param(0)) }

        val darkThemeField = BottomUiContainerThemeFingerprintMatch0
            .next { opcode(Opcode.SGET_OBJECT) }
            .field("darkThemeField")

        val darkThemeType = darkThemeField.type
        BottomUiContainerThemeFingerprint.points {
            opcode(Opcode.SGET_OBJECT)
            field { owner(darkThemeField.owner); name(darkThemeField.name); type(darkThemeType) }
        }.forEach {
            // YouTube 21.51 interleaves getContext() between reading the theme enum and loading darkTheme.
            previous { invoke { returns(darkThemeType) } }
                .next { opcode(Opcode.MOVE_RESULT_OBJECT) }
                .captureAs("appTheme")
                .next {
                    opcode(Opcode.SGET_OBJECT)
                    field { owner(darkThemeField.owner); name(darkThemeField.name); type(darkThemeType) }
                }
                .captureAs("darkTheme")
                .after {
                    val app = capture("appTheme")
                    val dark = capture("darkTheme")
                    val inverted = SnackBarPatch.invertSnackBarThemeEnum(app, dark)
                    // Keep appTheme typed as the concrete theme enum (never widened to Enum or nulled)
                    // because YouTube 21.51+ reads its fields after the light/dark comparison.
                    whenFalse(
                        callStatic(
                            "Ljava/util/Objects;",
                            "equals",
                            "(Ljava/lang/Object;Ljava/lang/Object;)Z",
                            inverted,
                            app,
                        )
                    ) {
                        whenNull(inverted) {
                            dark.assign(nullObject)
                        }
                        whenNotNull(inverted) {
                            dark.assign(app)
                        }
                    }
                }
        }

        LithoSnackBarFingerprint.before { SnackBarPatch.enterLithoSnackBarCreation() }
        LithoSnackBarFingerprint.after { SnackBarPatch.exitLithoSnackBarCreation() }

        val backGroundColor = LithoSnackBarFingerprint.points {
            invokeVirtual { name("setBackgroundColor") }
        }.all.last()
        backGroundColor.captureArgumentAs("view", 0).next { }.after {
            SnackBarPatch.setLithoSnackBarBackground(capture("view"))
        }
        backGroundColor.redirectTo(SnackBarPatch.setLithoSnackBarBackgroundColor)

        LithoSnackBarFingerprint.points { checkCast("Landroid/widget/FrameLayout;") }.forEach {
            captureAs("view").after { SnackBarPatch.setLithoSnackBarBackground(capture("view")) }
        }

        classTarget("LithoSnackBarFingerprint class") { LithoSnackBarFingerprint.method.classDef }
            .method("<init>")
            .before {
                paramOfType("Landroid/content/Context;").assign(
                    SnackBarPatch.invertSnackBarThemeContext(paramOfType("Landroid/content/Context;"))
                )
                SnackBarPatch.setLithoSnackBarView(paramOfType("Landroid/widget/FrameLayout;"))
                SnackBarPatch.hideLithoSnackBar(paramOfType("Landroid/widget/FrameLayout;"))
            }

        listOf(
            LegacySnackBarConstructorFingerprint,
            YouTubeSnackBarConstructorFingerprint
        ).forEach { fingerprint ->
            fingerprint.point { invokeDirect { name("<init>") } }.after {
                param(0).assign(SnackBarPatch.invertSnackBarThemeContext(param(0)))
            }
        }

        addDrawableColorHook(SnackBarPatch.getLithoColor, passDrawable = true)
        addSpanFilter(FILTER_CLASS_DESCRIPTOR)
    }
}

private const val SNACK_BAR_COLOR_ATTR = "snackBarColor"
private const val SNACK_BAR_COLOR_DARK = "revanced_snack_bar_color_dark"
private const val SNACK_BAR_COLOR_LIGHT = "revanced_snack_bar_color_light"

private val rows = SettingsRows()

@Suppress("unused")
val snackBarComponentsPatch = patch(SNACK_BAR_COMPONENTS.title) {
    description(SNACK_BAR_COMPONENTS.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        settingsPatch,
        snackBarComponentsBytecodePatch,
    )

    settings(youtubeSettings) { rows.sections() }

    val cornerRadiusOption = stringOption(
        key = "cornerRadius",
        default = "8.0dip",
        title = YouTubePatchStrings.snackBarCornerRadius,
        description = YouTubePatchStrings.snackBarCornerRadiusDescription,
        required = true,
    )

    val applyCornerRadiusToPlaylistBottomBarOption = boolOption(
        key = "applyCornerRadiusToPlaylistBottomBar",
        default = false,
        title = YouTubePatchStrings.snackBarApplyCornerRadiusToPlaylistBottomBar,
        description = YouTubePatchStrings.snackBarApplyCornerRadiusToPlaylistBottomBarDescription,
        required = true
    )

    val darkThemeBackgroundColorOption = stringOption(
        key = "darkThemeBackgroundColor",
        default = "@color/yt_black3",
        presets = listOf(
            OptionPreset(YouTubePatchStrings.snackBarDarkThemeBackgroundColorYoutubeDark, "@color/yt_black3"),
            OptionPreset(YouTubePatchStrings.snackBarDarkThemeBackgroundColorAmoledBlack, "@android:color/black"),
            OptionPreset(YouTubePatchStrings.snackBarDarkThemeBackgroundColorMaterialYouNeutral, "@android:color/system_neutral1_900"),
            OptionPreset(YouTubePatchStrings.snackBarDarkThemeBackgroundColorMaterialYouPrimary, "@android:color/system_accent1_800"),
            OptionPreset(YouTubePatchStrings.snackBarDarkThemeBackgroundColorMaterialYouSecondary, "@android:color/system_accent2_800"),
            OptionPreset(YouTubePatchStrings.snackBarDarkThemeBackgroundColorMaterialYouTertiary, "@android:color/system_accent3_800"),
            OptionPreset(YouTubePatchStrings.snackBarDarkThemeBackgroundColorModernYoutube, "#FF0F0F0F"),
            OptionPreset(YouTubePatchStrings.snackBarDarkThemeBackgroundColorClassicOldYoutube, "#FF212121"),
            OptionPreset(YouTubePatchStrings.snackBarDarkThemeBackgroundColorCatppuccinMocha, "#FF181825"),
            OptionPreset(YouTubePatchStrings.snackBarDarkThemeBackgroundColorDarkPink, "#FF290025"),
            OptionPreset(YouTubePatchStrings.snackBarDarkThemeBackgroundColorDarkBlue, "#FF001029"),
            OptionPreset(YouTubePatchStrings.snackBarDarkThemeBackgroundColorDarkGreen, "#FF002905"),
            OptionPreset(YouTubePatchStrings.snackBarDarkThemeBackgroundColorDarkYellow, "#FF282900"),
            OptionPreset(YouTubePatchStrings.snackBarDarkThemeBackgroundColorDarkOrange, "#FF291800"),
            OptionPreset(YouTubePatchStrings.snackBarDarkThemeBackgroundColorDarkRed, "#FF290000"),
        ),
        title = YouTubePatchStrings.snackBarDarkThemeBackgroundColor,
        description = YouTubePatchStrings.snackBarDarkThemeBackgroundColorDescription,
        required = true,
    )

    val lightThemeBackgroundColorOption = stringOption(
        key = "lightThemeBackgroundColor",
        default = "@color/yt_white3",
        presets = listOf(
            OptionPreset(YouTubePatchStrings.snackBarLightThemeBackgroundColorYoutubeLight, "@color/yt_white3"),
            OptionPreset(YouTubePatchStrings.snackBarLightThemeBackgroundColorWhite, "@android:color/white"),
            OptionPreset(YouTubePatchStrings.snackBarLightThemeBackgroundColorMaterialYouNeutral, "@android:color/system_neutral1_100"),
            OptionPreset(YouTubePatchStrings.snackBarLightThemeBackgroundColorMaterialYouPrimary, "@android:color/system_accent1_200"),
            OptionPreset(YouTubePatchStrings.snackBarLightThemeBackgroundColorMaterialYouSecondary, "@android:color/system_accent2_200"),
            OptionPreset(YouTubePatchStrings.snackBarLightThemeBackgroundColorMaterialYouTertiary, "@android:color/system_accent3_200"),
            OptionPreset(YouTubePatchStrings.snackBarLightThemeBackgroundColorCatppuccinLatte, "#FFE6E9EF"),
            OptionPreset(YouTubePatchStrings.snackBarLightThemeBackgroundColorLightPink, "#FFFCCFF3"),
            OptionPreset(YouTubePatchStrings.snackBarLightThemeBackgroundColorLightBlue, "#FFD1E0FF"),
            OptionPreset(YouTubePatchStrings.snackBarLightThemeBackgroundColorLightGreen, "#FFCCFFCC"),
            OptionPreset(YouTubePatchStrings.snackBarLightThemeBackgroundColorLightYellow, "#FFFDFFCC"),
            OptionPreset(YouTubePatchStrings.snackBarLightThemeBackgroundColorLightOrange, "#FFFFE6CC"),
            OptionPreset(YouTubePatchStrings.snackBarLightThemeBackgroundColorLightRed, "#FFFFD6D6"),
        ),
        title = YouTubePatchStrings.snackBarLightThemeBackgroundColor,
        description = YouTubePatchStrings.snackBarLightThemeBackgroundColorDescription,
        required = true,
    )

    val strokeColorOption = stringOption(
        key = "strokeColor",
        default = "",
        presets = listOf(
            OptionPreset(YouTubePatchStrings.snackBarStrokeColorNone, ""),
            OptionPreset(YouTubePatchStrings.snackBarStrokeColorBlue, "?attr/ytThemedBlue"),
            OptionPreset(YouTubePatchStrings.snackBarStrokeColorChip, "?attr/ytChipBackground"),
        ),
        title = YouTubePatchStrings.snackBarStrokeColor,
        description = YouTubePatchStrings.snackBarStrokeColorDescription,
    )

    execute {

        // Check patch options first.
        val cornerRadius = options[cornerRadiusOption]
        val applyCornerRadiusToPlaylistBottomBar = options[applyCornerRadiusToPlaylistBottomBarOption]
        val strokeColor = options[strokeColorOption]

        // The snack bar of the dark theme takes the light color and the other way round.
        resources.addColor(SNACK_BAR_COLOR_DARK, options[darkThemeBackgroundColorOption])
        resources.addColor(SNACK_BAR_COLOR_LIGHT, options[lightThemeBackgroundColorOption])
        resources.addAttr(SNACK_BAR_COLOR_ATTR, "reference|color")
        mapOf(
            "Base.Theme.YouTube.Dark" to SNACK_BAR_COLOR_LIGHT,
            "Base.Theme.YouTube.Light" to SNACK_BAR_COLOR_DARK,
        ).forEach { (theme, color) -> resources.styleIn(theme, "") { this[SNACK_BAR_COLOR_ATTR] = "@color/$color" } }

        resources.editXml("drawable", "snackbar_rounded_corners_background") {
            findByTag("corners").first().apply {
                arrayOf(
                    "android:bottomLeftRadius",
                    "android:bottomRightRadius",
                    "android:topLeftRadius",
                    "android:topRightRadius",
                ).forEach {
                    this[it] = cornerRadius
                }
            }
            findByTag("solid").first()["android:color"] = "?attr/$SNACK_BAR_COLOR_ATTR"
            if (!strokeColor.isEmpty()) {
                findByTag("shape").first().appendChild(
                    createElement("stroke").apply {
                        this["android:width"] = "1.0dip"
                        this["android:color"] = strokeColor
                    }
                )
            }
        }

        if (resources.exists("dimen", "snackbar_corner_radius")) {
            resources.addDimen("snackbar_corner_radius", cornerRadius)
        }

        if (applyCornerRadiusToPlaylistBottomBar) {
            resources.editXml("drawable", "playlist_entry_point_corner_drawable") {
                findByTag("corners").first()["android:radius"] = cornerRadius
            }
        }

        // region add settings

        rows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: GENERAL",
                "SETTINGS: SNACK_BAR_COMPONENTS"
            )
        )
        SNACK_BAR_COMPONENTS.markIncluded()

        // endregion

    }
}
