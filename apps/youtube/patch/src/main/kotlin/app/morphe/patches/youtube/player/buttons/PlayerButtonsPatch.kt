package app.morphe.patches.youtube.player.buttons

import app.morphe.extension.youtube.patches.player.bindings.PlayerCastButtonPatch
import app.morphe.extension.youtube.patches.player.bindings.PlayerPatch
import app.morphe.extension.youtube.patches.utils.bindings.PatchStatus
import app.morphe.patches.shared.insertLiteralOverride
import app.morphe.patches.shared.overrideFeatureFlagAndInlinedReads
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.fix.bottomui.cfBottomUIPatch
import app.morphe.patches.youtube.utils.inflateControlsGroupLayoutStubFingerprint
import app.morphe.patches.youtube.utils.layoutConstructorFingerprint
import app.morphe.patches.youtube.utils.patch.PatchList.HIDE_PLAYER_BUTTONS
import app.morphe.patches.youtube.utils.playservice.is_18_31_or_greater
import app.morphe.patches.youtube.utils.playservice.is_19_26_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_28_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.resourceid.autoNavToggle
import app.morphe.patches.youtube.utils.resourceid.fullScreenButton
import app.morphe.patches.youtube.utils.resourceid.playerCollapseButton
import app.morphe.patches.youtube.utils.resourceid.playerControlPreviousButtonTouchArea
import app.morphe.patches.youtube.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.youtube.utils.resourceid.titleAnchor
import app.morphe.patches.youtube.utils.resourceid.youTubeControlsButtonGroupLayoutStub
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.after
import app.reseam.patch.alwaysReturn
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.redirectTo

private const val HAS_NEXT = 5
private const val HAS_PREVIOUS = 6

private val rows = SettingsRows()

@Suppress("unused")
val playerButtonsPatch = patch(HIDE_PLAYER_BUTTONS.title) {
    description(HIDE_PLAYER_BUTTONS.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        cfBottomUIPatch,
        sharedResourceIdPatch,
        settingsPatch,
        versionCheckPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {

        // region patch for hide autoplay button

        val autoplayButtonId = layoutConstructorFingerprint.point { literal(autoNavToggle) }
        val afterAutoplayButton = autoplayButtonId.next { where { true } }
            .next { opcode(Opcode.INVOKE_VIRTUAL) }
            .next { where { true } }
        autoplayButtonId.before { whenTrue(PlayerPatch.hideAutoPlayButton()) { jumpTo(afterAutoplayButton) } }

        // endregion

        // region patch for hide captions button

        if (is_18_31_or_greater) {
            LithoSubtitleButtonConfigFingerprint.point { literal(LITHO_SUBTITLE_BUTTON_FEATURE_FLAG) }
                .insertLiteralOverride(PlayerPatch.hideCaptionsButtonFlag)
        }

        YoutubeControlsOverlaySubtitleButtonFingerprint.after { PlayerPatch.hideCaptionsButtonView(result) }

        // endregion

        // region patch for hide cast button

        MediaRouteButtonFingerprint.before {
            param(0).assign(PlayerCastButtonPatch.hideCastButtonVisibility(param(0)))
        }

        if (is_20_28_or_greater) {
            // YouTube 21.39 also inlines both flags into the cast button callers.
            mapOf(
                CastButtonPlayerFeatureFlagFingerprintMatch0 to CAST_BUTTON_PLAYER_FEATURE_FLAG,
                CastButtonActionFeatureFlagFingerprintMatch0 to CAST_BUTTON_ACTION_FEATURE_FLAG,
            ).forEach { (getterLiteral, literal) ->
                overrideFeatureFlagAndInlinedReads(listOf(getterLiteral), literal) {
                    PlayerCastButtonPatch.getCastButtonOverride(it)
                }
            }
        }

        PatchStatus.PlayerButtons.target.alwaysReturn(true)

        // endregion

        // region patch for hide collapse button

        TitleAnchorFingerprint.point { literal(titleAnchor) }
            .next { opcode(Opcode.MOVE_RESULT_OBJECT) }
            .captureAs("titleAnchor")
            .after { PlayerPatch.setTitleAnchorStartMargin(capture("titleAnchor")) }

        TitleAnchorFingerprint.point { literal(playerCollapseButton) }
            .next { opcode(Opcode.CHECK_CAST) }
            .captureAs("playerCollapseButton")
            .after { PlayerPatch.hideCollapseButton(capture("playerCollapseButton")) }

        // endregion

        // region patch for hide fullscreen button

        FullScreenButtonFingerprint.points { literal(fullScreenButton) }.all.last()
            .next { opcode(Opcode.CHECK_CAST) }
            .captureAs("fullscreenButton")
            .after {
                capture("fullscreenButton").assign(PlayerPatch.hideFullscreenButton(capture("fullscreenButton")))
                whenNull(capture("fullscreenButton")) { returnVoid() }
            }

        // endregion

        // region patch for hide previous and next button

        if (is_19_26_or_greater) {
            layoutConstructorFingerprint.point { literal(playerControlPreviousButtonTouchArea) }
                .next {
                    invokeStatic { }
                    where { methodRef?.parameterTypes?.firstOrNull() == "Landroid/view/View;" }
                }
                .captureArgumentAs("parentView", 0)
                .before {
                    PlayerCastButtonPatch.hideCastButtonView(capture("parentView"))
                    PlayerPatch.hidePreviousNextButtons(capture("parentView"))
                }
        } else {
            PlayerControlsVisibilityModelFingerprint.point { opcode(Opcode.INVOKE_DIRECT_RANGE) }
                .captureArgumentAs("hasNext", HAS_NEXT)
                .captureArgumentAs("hasPrevious", HAS_PREVIOUS)
                .before {
                    capture("hasNext").assign(PlayerPatch.hidePreviousNextButton(capture("hasNext")))
                    capture("hasPrevious").assign(PlayerPatch.hidePreviousNextButton(capture("hasPrevious")))
                }
        }

        // endregion

        // region Hide player control buttons background

        inflateControlsGroupLayoutStubFingerprint.point { literal(youTubeControlsButtonGroupLayoutStub) }
            .next { invoke { name("inflate") } }
            .redirectTo(PlayerPatch.inflateControlButtonsGroupLayout)

        // endregion

        // region patch for hide YouTube music button

        MusicAppDeeplinkButtonFingerprint.before {
            whenTrue(PlayerPatch.hideMusicButton()) { returnVoid() }
        }

        // endregion

        // region add settings

        rows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: PLAYER",
                "PREFERENCE_SCREENS: PLAYER_BUTTONS",
                "SETTINGS: HIDE_PLAYER_BUTTONS"
            )
        )
        HIDE_PLAYER_BUTTONS.markIncluded()

        // endregion

    }
}
