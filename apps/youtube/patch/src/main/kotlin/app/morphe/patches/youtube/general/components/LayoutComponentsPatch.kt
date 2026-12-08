/*
 * Portions of this file are ported from Morphe:
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 *
 * Modified by lavinhoque33, 2026-10-21.
 */

package app.morphe.patches.youtube.general.components

import app.morphe.extension.youtube.patches.components.bindings.LayoutComponentsFilter
import app.morphe.extension.youtube.patches.general.bindings.GeneralPatch
import app.morphe.extension.youtube.patches.components.bindings.ExploreMenuFilter
import app.morphe.patches.youtube.general.navigation.BrowseResponseTabsFingerprintMatch1
import app.morphe.patches.youtube.utils.playservice.is_21_35_or_greater
import app.reseam.patch.before
import app.morphe.patches.shared.insertLiteralOverride
import app.morphe.patches.shared.litho.addLithoFilter
import app.morphe.patches.shared.overrideResult
import app.morphe.patches.shared.viewgroup.viewGroupMarginLayoutParamsHookPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.extension.Constants.COMPONENTS_PATH
import app.morphe.patches.youtube.utils.fix.litho.lithoLayoutPatch
import app.morphe.patches.youtube.utils.litho.lithoFilterPatch
import app.morphe.patches.youtube.utils.patch.PatchList.HIDE_LAYOUT_COMPONENTS
import app.morphe.patches.youtube.utils.playservice.is_20_21_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_04_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_11_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_25_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.proto.elementProtoParserHookPatch
import app.morphe.patches.youtube.utils.proto.hookElement
import app.morphe.patches.youtube.utils.resourceid.accountSwitcherAccessibility
import app.morphe.patches.youtube.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.youtube.utils.resourceid.ytCallToAction
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.after
import app.reseam.patch.alwaysReturn
import app.reseam.patch.classTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.typeRef
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points

private const val CUSTOM_FILTER_CLASS_DESCRIPTOR =
    "$COMPONENTS_PATH/CustomFilter;"
private const val LAYOUT_COMPONENTS_FILTER_CLASS_DESCRIPTOR =
    "$COMPONENTS_PATH/LayoutComponentsFilter;"
private const val EXPLORE_MENU_FILTER_CLASS_DESCRIPTOR =
    "$COMPONENTS_PATH/ExploreMenuFilter;"

private val rows = SettingsRows()

@Suppress("unused")
val layoutComponentsPatch = patch(HIDE_LAYOUT_COMPONENTS.title) {
    description(HIDE_LAYOUT_COMPONENTS.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        settingsPatch,
        elementProtoParserHookPatch,
        lithoFilterPatch,
        lithoLayoutPatch,
        sharedResourceIdPatch,
        viewGroupMarginLayoutParamsHookPatch,
        versionCheckPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {
        // Removes hidden post-button data before layout so the remaining buttons use its space.
        hookElement(LayoutComponentsFilter.setPostButtons)

        val settingArray = arrayOf(
            "PREFERENCE_SCREEN: GENERAL",
            "SETTINGS: HIDE_LAYOUT_COMPONENTS"
        )

        // region patch for disable pip notification

        if (!is_21_04_or_greater) {
            val checkCastCalls = pipNotificationFingerprint.points {
                where { typeRef == "Lcom/google/apps/tiktok/account/AccountId;" }
            }.all
            check(checkCastCalls.size == 3) { "Couldn't find target index, size: ${checkCastCalls.size}" }

            listOf(checkCastCalls[1], checkCastCalls[0]).forEach { it.after { returnVoid() } }
        } else {
            log.warn("\"Disable PiP notification\" is not supported in this version. Use YouTube versions up to 20.51.")
        }

        // endregion

        // region patch for disable update screen

        classTarget("appBlockingCheckResultToStringFingerprint class") {
            appBlockingCheckResultToStringFingerprint.method.classDef
        }.method("<init>") {
            params("Landroid/content/Intent;", "Z")
        }.before { param(0).assign(nullObject) }

        // endregion

        // region patch for hide account menu

        // for you tab
        accountListFingerprint.point { literal(ytCallToAction) }
            .next { invokeVirtual { name("setText") } }
            .captureArgumentAs("view", 0)
            .captureArgumentAs("menuTitle", 1)
            .before { GeneralPatch.hideAccountList(capture("view"), capture("menuTitle")) }

        // for tablet and old clients
        accountMenuFingerprintMatch0.next { opcode(Opcode.INVOKE_STATIC) }
            .captureArgumentAs("view", 0)
            .captureArgumentAs("menuTitle", 1)
            .before { GeneralPatch.hideAccountMenu(capture("view"), capture("menuTitle")) }

        // endregion

        // region collapse filtered boxes of the fullscreen engagement panel

        // The box keeps its rounded border and padding when the element in it is filtered.
        MetadataHighlightsColumnMeasureFingerprint.points {
            invoke(Opcode.INVOKE_SUPER) { name("onMeasure") }
        }.forEach {
            captureArgumentAs("box", 0).after {
                val box = capture("box")
                whenTrue(LayoutComponentsFilter.isEngagementPanelBoxEmpty(box)) {
                    box.callVirtual(MetadataHighlightsColumnMeasureFingerprint.owner, "setMeasuredDimension", "(II)V", int(0), int(0))
                }
            }
        }

        // endregion

        // region patch for hide floating microphone

        val showFloatingMicrophoneButtonMatches = mutableListOf(
            if (is_21_11_or_greater) ShowFloatingMicrophoneButtonFingerprintMatch0
            else ShowFloatingMicrophoneButtonLegacyFingerprintMatch2
        )
        if (is_21_25_or_greater) {
            showFloatingMicrophoneButtonMatches += ShowFloatingMicrophoneButtonStubFingerprintMatch0
        }

        showFloatingMicrophoneButtonMatches.forEach {
            it.overrideResult { flag -> GeneralPatch.hideFloatingMicrophone(flag) }
        }

        // endregion

        // region patch for hide handle

        accountSwitcherAccessibilityLabelFingerprint.point { literal(accountSwitcherAccessibility) }
            .next { opcode(Opcode.IF_EQZ) }
            .next { invokeVirtual { name("setVisibility") } }
            .captureArgumentAs("visibility", 1)
            .before { capture("visibility").assign(GeneralPatch.hideHandle(capture("visibility"))) }

        // endregion

        // region patch for hide tooltip content

        // YouTube 21.39 removed feature flag 45384061 (fullscreen tooltip) entirely; skip this hook if the method is gone.
        // The fullscreen tooltip code path is gone in 21.39, and the remaining tooltips are still hidden below.
        tooltipContentFullscreenFingerprint.forEach {
            point { literal(45384061L) }.insertLiteralOverride(false)
        }

        tooltipContentViewFingerprint.alwaysReturn()

        // endregion

        // region hide sync button

        if (is_20_21_or_greater) {
            SyncButtonFingerprintMatch2.captureAs("view").after {
                LayoutComponentsFilter.hideSyncButton(capture("view"))
            }
        }

        // endregion


        // region fix live chat text field behind the navigation bar

        // https://github.com/MorpheApp/morphe-patches/issues/3453
        // The flag is read by different layouts, and each must use the same value,
        // otherwise other panels such as the comments show the bottom padding twice.
        // Flag was removed in 21.25+.
        if (is_21_11_or_greater && !is_21_25_or_greater) {
            EngagementPanelEdgeToEdgeFeatureFlagFingerprint.forEach {
                point { literal(45744676L) }.insertLiteralOverride(false)
            }
        }

        // endregion

        // region hide HaTS surveys

        // Older targets may lack the HaTS bottom-container display method.
        HatsSurveyDisplayFingerprint.forEach {
            before { whenTrue(LayoutComponentsFilter.hideHatsSurvey()) { returnVoid() } }
        }

        // endregion

        addLithoFilter(CUSTOM_FILTER_CLASS_DESCRIPTOR)
        addLithoFilter(LAYOUT_COMPONENTS_FILTER_CLASS_DESCRIPTOR)
        addLithoFilter(EXPLORE_MENU_FILTER_CLASS_DESCRIPTOR)
        if (is_21_35_or_greater) {
            BrowseResponseTabsFingerprintMatch1.captureArgumentAs("tabs", 0).before {
                capture("tabs").assign(ExploreMenuFilter.filterBrowseTabs(capture("tabs")))
            }
        }

        // region add settings

        rows.addPreference(settingArray)
        HIDE_LAYOUT_COMPONENTS.markIncluded()

        // endregion

    }
}
