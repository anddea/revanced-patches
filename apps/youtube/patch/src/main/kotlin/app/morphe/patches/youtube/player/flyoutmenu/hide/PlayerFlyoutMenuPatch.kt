package app.morphe.patches.youtube.player.flyoutmenu.hide

import app.morphe.extension.youtube.patches.player.bindings.PlayerPatch
import app.morphe.patches.shared.litho.addLithoFilter
import app.morphe.patches.shared.overrideFeatureFlagAndInlinedReads
import app.morphe.patches.youtube.utils.litho.lithoFilterPatch
import app.morphe.patches.youtube.utils.YOUTUBE_VIDEO_QUALITY_CLASS_TYPE
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.componentlist.hookComponentList
import app.morphe.patches.youtube.utils.componentlist.lazilyConvertedElementHookPatch
import app.morphe.patches.youtube.utils.extension.Constants.COMPONENTS_PATH
import app.morphe.patches.youtube.utils.fix.litho.lithoLayoutPatch
import app.morphe.patches.youtube.utils.patch.PatchList.HIDE_PLAYER_FLYOUT_MENU
import app.morphe.patches.youtube.utils.playertype.playerTypeHookPatch
import app.morphe.patches.youtube.utils.playservice.is_19_30_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_04_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.proto.elementProtoParserHookPatch
import app.morphe.patches.youtube.utils.proto.hookElement
import app.morphe.patches.youtube.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.morphe.patches.youtube.video.information.videoInformationPatch
import app.reseam.patch.PointTarget
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.field
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.redirectTo

private const val PANELS_FILTER_CLASS_DESCRIPTOR =
    "$COMPONENTS_PATH/PlayerFlyoutMenuFilter;"

private const val PIP_MODE_MENU_FEATURE_FLAG = 45427407L

private fun List<PointTarget>.checkCount(range: IntRange) = also {
    check(size in range) { "Expected $range matches, got $size" }
}

private val rows = SettingsRows()

@Suppress("unused")
val playerFlyoutMenuPatch = patch(HIDE_PLAYER_FLYOUT_MENU.title) {
    description(HIDE_PLAYER_FLYOUT_MENU.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        settingsPatch,
        lithoFilterPatch,
        lithoLayoutPatch,
        lazilyConvertedElementHookPatch,
        playerTypeHookPatch,
        elementProtoParserHookPatch,
        sharedResourceIdPatch,
        videoInformationPatch,
        versionCheckPatch
    )

    settings(youtubeSettings) { rows.sections() }

    execute {
        var settingArray = arrayOf(
            "PREFERENCE_SCREEN: PLAYER",
            "PREFERENCE_SCREENS: FLYOUT_MENU",
            "SETTINGS: HIDE_PLAYER_FLYOUT_MENU"
        )

        // region hide player flyout menu header, footer (non-litho)

        hookElement(PlayerPatch.hideNativeBottomSheetHeader)
        hookComponentList(PlayerPatch.hideNativeBottomSheetFooter)

        CaptionsOldBottomSheetLayoutInflaterFingerprintMatch3.all.checkCount(1..2).forEach {
            it.redirectTo(PlayerPatch.hidePlayerFlyoutMenuCaptionsFooter)
        }

        val qualityFooters = QualityOldBottomSheetLayoutInflaterFingerprintMatch2.all.checkCount(2..3)
        val qualityHeaders = QualityOldBottomSheetLayoutInflaterFingerprintMatch1.all
        qualityFooters.forEach { it.redirectTo(PlayerPatch.hidePlayerFlyoutMenuQualityFooter) }
        qualityHeaders.forEach { it.redirectTo(PlayerPatch.hidePlayerFlyoutMenuQualityHeader) }

        // endregion

        // region patch for hide '1080p Premium' label

        if (!is_21_04_or_greater) {
            CurrentVideoFormatConstructorFingerprint.point {
                opcode(Opcode.IPUT_OBJECT)
                field { type("[$YOUTUBE_VIDEO_QUALITY_CLASS_TYPE") }
            }.captureAs("videoQualities", "[$YOUTUBE_VIDEO_QUALITY_CLASS_TYPE").before {
                capture("videoQualities").assign(
                    PlayerPatch.hidePlayerFlyoutMenuEnhancedBitrateLegacy(capture("videoQualities"))
                )
            }
        } else {
            val videoQualityArray = DefaultOverflowOverlayOnClickFingerprintMatch1.field().type

            getCurrentVideoFormatConstructorFingerprintMatch0(
                getCurrentVideoFormatConstructorFingerprint(videoQualityArray),
                videoQualityArray,
            ).captureAs("videoQualities", videoQualityArray).before {
                capture("videoQualities").assign(
                    PlayerPatch.hidePlayerFlyoutMenuEnhancedBitrate(capture("videoQualities")).cast(videoQualityArray)
                )
            }
        }

        // endregion

        // region patch for hide pip mode menu

        // YouTube 21.39 inlines the flag into more callers than the matched config method.
        overrideFeatureFlagAndInlinedReads(
            PipModeConfigFingerprint.all.map { it.point { literal(PIP_MODE_MENU_FEATURE_FLAG) } },
            PIP_MODE_MENU_FEATURE_FLAG,
        ) { PlayerPatch.hidePiPModeMenu(it) }

        // endregion

        // region patch for hide sleep timer menu

        if (is_19_30_or_greater) {
            // Sleep timer menu in Additional settings (deprecated)
            // TODO: A patch will be implemented to assign this deprecated menu to another action.
            settingArray += "SETTINGS: HIDE_SLEEP_TIMER_MENU"
        }

        // endregion

        addLithoFilter(PANELS_FILTER_CLASS_DESCRIPTOR)

        // region add settings

        rows.addPreference(settingArray)
        HIDE_PLAYER_FLYOUT_MENU.markIncluded()

        // endregion

    }
}
