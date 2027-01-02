package app.morphe.patches.youtube.utils.playercontrols

import app.morphe.extension.youtube.patches.dearrow.bindings.DeArrowVoteButton
import app.morphe.extension.youtube.patches.overlaybutton.bindings.AlwaysRepeatButton
import app.morphe.extension.youtube.patches.overlaybutton.bindings.CopyVideoUrlButton
import app.morphe.extension.youtube.patches.overlaybutton.bindings.CopyVideoUrlTimestampButton
import app.morphe.extension.youtube.patches.overlaybutton.bindings.ExternalDownloadButton
import app.morphe.extension.youtube.patches.overlaybutton.bindings.GeminiButton
import app.morphe.extension.youtube.patches.overlaybutton.bindings.GoogleVoiceOverTranslationButton
import app.morphe.extension.youtube.patches.overlaybutton.bindings.LoopSegmentButton
import app.morphe.extension.youtube.patches.overlaybutton.bindings.MuteVolumeButton
import app.morphe.extension.youtube.patches.overlaybutton.bindings.PlayAllButton
import app.morphe.extension.youtube.patches.overlaybutton.bindings.PlaybackSpeedDialogButton
import app.morphe.extension.youtube.patches.overlaybutton.bindings.VoiceOverTranslationButton
import app.morphe.extension.youtube.patches.overlaybutton.bindings.WhitelistButton
import app.morphe.extension.youtube.patches.utils.bindings.PlayerControlsPatch
import app.morphe.extension.youtube.patches.utils.bindings.PlayerControlsVisibilityHookPatch
import app.morphe.extension.youtube.sponsorblock.bindings.SegmentPlaybackController
import app.morphe.extension.youtube.sponsorblock.ui.bindings.CreateSegmentButton
import app.morphe.extension.youtube.sponsorblock.ui.bindings.VotingButton
import app.morphe.extension.youtube.videoplayer.bindings.FullscreenVideoScaleButton
import app.morphe.extension.youtube.videoplayer.bindings.PictureinPictureButton
import app.morphe.extension.youtube.videoplayer.bindings.ReloadVideoButton
import app.morphe.extension.youtube.videoplayer.bindings.SaveToWatchLaterButton
import app.morphe.patches.shared.bundledResource
import app.morphe.patches.shared.declareIds
import app.morphe.patches.shared.inMorpheOrder
import app.morphe.patches.shared.overrideFeatureFlag
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.playservice.is_19_25_or_greater
import app.morphe.patches.youtube.utils.playservice.is_19_36_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_19_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_20_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_28_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_30_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_46_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.resourceid.fullScreenButton
import app.morphe.patches.youtube.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.youtube.utils.resourceid.videoExploderBottomUiContainerStub
import app.reseam.patch.ExtMethod
import app.reseam.patch.MethodTarget
import app.reseam.patch.MethodsTarget
import app.reseam.patch.PatchRuntime
import app.reseam.patch.RunList
import app.reseam.patch.XmlDocument
import app.reseam.patch.XmlElement
import app.reseam.patch.after
import app.reseam.patch.alwaysReturn
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.field
import app.reseam.patch.methodTarget
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.resourceRef

private const val PLAYER_VIDEO_HEADING = "player_video_heading"

/** Ids of the top controls added so far, each placed to the start of the one before. */
private val topControlEnds = RunList<String>()

private fun XmlElement.withId(id: UInt): XmlElement? =
    if (resourceRef(this["android:id"].orEmpty()) == id) this
    else children.firstNotNullOfOrNull { it.withId(id) }

/**
 * Add a new top to the bottom of the YouTube player.
 *
 * @param resourceDirectoryName The name of the directory containing the hosting resource.
 */
// Internal until this is modified to work with any patch (and not just SponsorBlock).
internal fun addTopControl(resourceDirectoryName: String, startElementId: String, endElementId: String) =
    topControls.add(TopControl(resourceDirectoryName, startElementId, endElementId))

private class TopControl(val resourceDirectoryName: String, val startElementId: String, val endElementId: String)

private val topControls = RunList<TopControl>()

// Morphe's order of the top controls, from the end of the row towards its start.
private val topControlOrder = listOf(
    "youtube/dearrowbutton",
    "youtube/sponsorblock/shared",
    "youtube/savetowatchlaterbutton/shared",
    "youtube/reloadbutton/shared",
    "youtube/pictureinpicturebutton",
)

private fun PatchRuntime.insertTopControls() =
    topControls.values.sortedBy { control ->
        topControlOrder.indexOf(control.resourceDirectoryName).also {
            check(it >= 0) { "${control.resourceDirectoryName} is not in the top control order" }
        }
    }.forEach { insertTopControl(it.resourceDirectoryName, it.startElementId, it.endElementId) }

private fun PatchRuntime.insertTopControl(resourceDirectoryName: String, startElementId: String, endElementId: String) {
    val hostingResource = resources.declareIds(
        bundledResource(resourceDirectoryName, "host/layout/youtube_controls_layout.xml").decodeToString()
    )

    fun id(element: String) = resources.id("id", element.substringAfter('/'))!!
    val insertElementId = id(topControlEnds.values.lastOrNull() ?: PLAYER_VIDEO_HEADING)
    val androidLayoutToStartOf = "android:layout_toStartOf"

    XmlDocument.compile(hostingResource).use { source ->
        resources.editXml("layout", "youtube_controls_layout") {
            val host = findByTag("RelativeLayout").first()
            source.findByTag("RelativeLayout").first().children.forEach { host.appendChild(adopt(it)) }

            val insertElement = root.withId(insertElementId)!!
            val endElement = root.withId(id(endElementId))!!
            val insertElementLayoutToStartOf = resourceRef(insertElement[androidLayoutToStartOf]!!)!!

            insertElement.setResourceRef(androidLayoutToStartOf, id(startElementId))
            endElement.setResourceRef(androidLayoutToStartOf, insertElementLayoutToStartOf)
        }
    }
    topControlEnds.add(endElementId.substringAfter('/'))
}

private fun MethodTarget.viewStubInflateResult(stubId: Long = -1L) =
    if (stubId != -1L && points { invoke { owner("Landroid/view/ViewStub;"); name("inflate") } }.all.size > 1) {
        point { literal(stubId) }
            .next { invoke { owner("Landroid/view/ViewStub;"); name("inflate") } }
            .next { resultOf() }
            .captureAs("view")
    } else {
        point { invoke { owner("Landroid/view/ViewStub;"); name("inflate") } }.next { resultOf() }.captureAs("view")
    }

/**
 * Up to YouTube 21.13 the "hide controls immediately" branch calls setTranslationY inline.
 * YouTube 21.39 moved that block into a no-arg helper, so the last such call is used instead.
 */
private val visibilityNegatedImmediate
    get() = motionEventFingerprint.points { where { methodRef?.name == "setTranslationY" } }.all.lastOrNull()
        ?: motionEventFingerprint.points {
            opcode(Opcode.INVOKE_VIRTUAL)
            where {
                val reference = methodRef!!
                reference.parameterTypes.isEmpty() &&
                        reference.returnType == "V" &&
                        !reference.definingClass.startsWith("Landroid/") &&
                        !reference.definingClass.startsWith("Ljava/")
            }
        }.all.last()

/**
 * Adds a player control. The controls of all patches are hooked once every patch has added its own,
 * in Morphe's order, which also orders the buttons on screen.
 *
 * @param initializeButton The method called with the inflated controls, or null when the control needs no initialization.
 * @param topControl Whether the button is positioned at the top.
 */
fun injectControl(
    initializeButton: ExtMethod?,
    setVisibility: ExtMethod,
    setVisibilityImmediate: ExtMethod,
    setVisibilityNegatedImmediate: ExtMethod,
    topControl: Boolean = true,
) = controls.add(Control(initializeButton, setVisibility, setVisibilityImmediate, setVisibilityNegatedImmediate, topControl))

private class Control(
    val initializeButton: ExtMethod?,
    val setVisibility: ExtMethod,
    val setVisibilityImmediate: ExtMethod,
    val setVisibilityNegatedImmediate: ExtMethod,
    val topControl: Boolean,
)

private val controls = RunList<Control>()

private val controlOrder = listOf(
    DeArrowVoteButton.setVisibility,
    AlwaysRepeatButton.setVisibility,
    CopyVideoUrlButton.setVisibility,
    CopyVideoUrlTimestampButton.setVisibility,
    ExternalDownloadButton.setVisibility,
    GeminiButton.setVisibility,
    GoogleVoiceOverTranslationButton.setVisibility,
    LoopSegmentButton.setVisibility,
    MuteVolumeButton.setVisibility,
    PlayAllButton.setVisibility,
    PlaybackSpeedDialogButton.setVisibility,
    VoiceOverTranslationButton.setVisibility,
    WhitelistButton.setVisibility,
    FullscreenVideoScaleButton.setVisibility,
    PictureinPictureButton.setVisibility,
    ReloadVideoButton.setVisibility,
    SaveToWatchLaterButton.setVisibility,
    CreateSegmentButton.setVisibility,
    VotingButton.setVisibility,
    SegmentPlaybackController.setVisibility,
)

private fun injectControls() {
    val ordered = controls.values.inMorpheOrder(controlOrder) { it.setVisibility }
    if (ordered.isEmpty()) return
    ordered.filter { it.initializeButton != null }.groupBy { it.topControl }.forEach { (top, group) ->
        val inflateMethod = if (top) playerTopControlsInflateFingerprint else playerBottomControlsInflateFingerprint
        val stubId = if (top) -1L else videoExploderBottomUiContainerStub
        inflateMethod.viewStubInflateResult(stubId).after { group.forEach { call(it.initializeButton!!, capture("view")) } }
    }
    controlsOverlayVisibilityFingerprint.before { ordered.forEach { call(it.setVisibility, param(0), param(1)) } }
    PlayerControlsPatch.fullscreenButtonVisibilityCallbacksExist.target.alwaysReturn(true)
    PlayerControlsPatch.fullscreenButtonVisibilityChanged.target.before { ordered.forEach { call(it.setVisibilityImmediate, param(0)) } }
    visibilityNegatedImmediate.after { ordered.forEach { call(it.setVisibilityNegatedImmediate) } }
}

val playerControlsPatch = patch {
    dependsOn(
        sharedExtensionPatch,
        sharedResourceIdPatch,
        versionCheckPatch,
    )

    execute {
        val visibilityStateField = playerControlsVisibilityEntityModelFingerprintMatch0.field("visibilityStateField")
        val visibilityFactory = playerControlsVisibilityEntityModelFingerprintMatch0
            .next { opcode(Opcode.INVOKE_STATIC) }
            .callee("visibilityFactory")

        methodTarget("playerControlsVisibilityEntityConstructor") {
            playerControlsVisibilityEntityModelFingerprint.method.classDef.methods.find { it.name == "<init>" }
                ?: error("Constructor method not found")
        }.point { opcode(Opcode.IPUT_OBJECT) }
            .captureAs("visibilityContainer", visibilityStateField.owner)
            .after {
                PlayerControlsVisibilityHookPatch.setPlayerControlsVisibility(
                    call(visibilityFactory, capture("visibilityContainer").field(visibilityStateField)),
                )
            }

        listOf(
            motionEventFingerprint,
            playerBottomControlsInflateFingerprint,
            playerTopControlsInflateFingerprint,
            controlsOverlayVisibilityFingerprint,
        ).forEach { it.method }

        // Hook the fullscreen close button.  Used to fix visibility
        // when seeking and other situations.
        overlayViewInflateFingerprint.points { literal(fullScreenButton) }.all.last()
            .next { checkCast("Landroid/widget/ImageView;") }
            .captureAs("fullscreenButton")
            .after { PlayerControlsPatch.setFullscreenCloseButton(capture("fullscreenButton")) }

        fun overrideWithExploderLayout(getter: MethodsTarget, literal: Long, warnIfMissing: Boolean = true) =
            overrideFeatureFlag(getter, literal, warnIfMissing) { PlayerControlsPatch.usePlayerBottomControlsExploderLayout(it) }

        // A/B test for a slightly different bottom overlay controls,
        // that uses layout file youtube_video_exploder_controls_bottom_ui_container.xml
        // Use the alternate layout when bold player controls are enabled.
        if (is_19_36_or_greater) {
            overrideWithExploderLayout(
                playerBottomControlsExploderFeatureFlagFingerprint,
                PLAYER_BOTTOM_CONTROLS_EXPLODER_FEATURE_FLAG,
                warnIfMissing = !is_21_46_or_greater,
            )
        }

        // A/B test of different top overlay controls. Two different layouts can be used:
        // youtube_cf_navigation_improvement_controls_layout.xml
        // youtube_cf_minimal_impact_controls_layout.xml
        //
        // Flag was removed in 20.19+
        if (is_19_25_or_greater && !is_20_19_or_greater) {
            playerTopControlsExperimentalLayoutFeatureFlagFingerprint.point { opcode(Opcode.MOVE_RESULT_OBJECT) }
                .captureAs("layoutName")
                .after {
                    capture("layoutName").assign(
                        PlayerControlsPatch.getPlayerTopControlsLayoutResourceName(capture("layoutName")),
                    )
                }
        } else if (is_20_20_or_greater) { // Use the bold player button style when bold icons are enabled.
            // The flag is gone in YouTube 21.39. The bold button style is still applied through the flags below.
            overrideWithExploderLayout(
                playerControlsFullscreenLargeButtonsFeatureFlagFingerprint,
                PLAYER_CONTROLS_FULLSCREEN_LARGE_BUTTON_FEATURE_FLAG,
                warnIfMissing = false,
            )

            if (is_20_28_or_greater) {
                overrideWithExploderLayout(
                    playerControlsLargeOverlayButtonsFeatureFlagFingerprint,
                    PLAYER_CONTROLS_FULLSCREEN_LARGE_OVERLAY_BUTTON_FEATURE_FLAG,
                )

                if (is_20_30_or_greater) {
                    overrideWithExploderLayout(
                        playerControlsButtonStrokeFeatureFlagFingerprint,
                        PLAYER_CONTROLS_BUTTON_STROKE_FEATURE_FLAG,
                    )
                }
            }
        }
    }

    afterDependents {
        insertTopControls()
        injectControls()
    }
}
