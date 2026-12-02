/*
 * Copyright (C) 2022-2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 * - Francesco Marastoni (https://github.com/Francesco146)
 * - Hoàng Gia Bảo (https://github.com/YT-Advanced)
 * - inotia00 (https://github.com/inotia00)
 * - lavinhoque33 (https://github.com/lavinhoque33)
 * - MondayNitro (https://github.com/MondayNitro)
 * - rufusin (https://github.com/rufusin)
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

package app.morphe.patches.youtube.player.overlaybuttons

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
import app.morphe.extension.youtube.patches.utils.bindings.AlwaysRepeatPatch
import app.morphe.extension.youtube.settings.FeedVideoActionsSettings
import app.morphe.extension.youtube.settings.preference.bindings.WhitelistedChannelsDialog
import app.morphe.patches.shared.bundledResource
import app.morphe.patches.shared.copyResourceFile
import app.morphe.patches.shared.copyResources
import app.morphe.patches.shared.declareIds
import app.morphe.patches.shared.descendants
import app.morphe.patches.youtube.YouTubePatchStrings
import app.morphe.patches.youtube.general.startpage.IntentActionFingerprint
import app.morphe.patches.youtube.general.startpage.IntentResolverFingerprint
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.dismiss.dismissPlayerHookPatch
import app.morphe.patches.youtube.utils.dismiss.hookDismissObserver
import app.morphe.patches.youtube.utils.fix.bottomui.cfBottomUIPatch
import app.morphe.patches.youtube.utils.patch.PatchList.OVERLAY_BUTTONS
import app.morphe.patches.youtube.utils.pip.pipStateHookPatch
import app.morphe.patches.youtube.utils.playercontrols.injectControl
import app.morphe.patches.youtube.utils.playercontrols.playerControlsPatch
import app.morphe.patches.youtube.utils.playlist.playlistPatch
import app.morphe.patches.youtube.utils.playservice.is_21_13_or_greater
import app.morphe.patches.youtube.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.youtube.utils.seekbarOnDrawFingerprint
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.morphe.patches.youtube.utils.sponsorblock.rectangleFieldInvalidatorFingerprint
import app.morphe.patches.youtube.video.information.hookVideoInformation
import app.morphe.patches.youtube.video.information.playerStatusMethod
import app.morphe.patches.youtube.video.information.videoEndMethod
import app.morphe.patches.youtube.video.information.videoInformationPatch
import app.morphe.patches.youtube.video.information.videoTimeHook
import app.reseam.patch.ExtMethod
import app.reseam.patch.OptionPreset
import app.reseam.patch.XmlDocument
import app.reseam.patch.XmlElement
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.resourceRef
import app.reseam.patch.settings.onAction

internal val overlayButtonsBytecodePatch = patch {
    dependsOn(
        dismissPlayerHookPatch,
        videoInformationPatch,
    )

    execute {

        // region patch for loop segment button

        hookVideoInformation(LoopSegmentButton.newVideoStarted)
        hookDismissObserver(LoopSegmentButton.onPlayerDismissed)
        videoTimeHook(LoopSegmentButton.videoTimeChanged)

        // An active segment loops before whole-video repeat.
        if (is_21_13_or_greater) {
            hookLoopPlayerStatus(LoopSegmentButton.videoEndedWithStatus)
            hookLoopPlayerStatus(AlwaysRepeatPatch.alwaysRepeatWithStatus)
        } else {
            listOf(LoopSegmentButton.videoEnded, AlwaysRepeatPatch.alwaysRepeat).forEach { hook ->
                videoEndMethod.before { whenTrue(call(hook)) { returnVoid() } }
            }
        }

        IntentActionFingerprint.before { LoopSegmentButton.handleIntent(param(0)) }
        IntentResolverFingerprint.before { LoopSegmentButton.handleIntent(param(0)) }

        // Mark the active loop segment on the seekbar.
        val rectangleField = rectangleFieldInvalidatorFingerprint
            .points { where { methodRef?.name == "invalidate" } }.all.last()
            .previous { field { type("Landroid/graphics/Rect;") } }
            .field("rectangleField")
        seekbarOnDrawFingerprint.before { LoopSegmentButton.setLoopBarRect(thisObject.field(rectangleField)) }

        seekbarOnDrawFingerprint.point { invoke { name("round") } }.next { resultOf() }.captureAs("thickness").after {
            LoopSegmentButton.setLoopBarThickness(capture("thickness"))
        }

        seekbarOnDrawFingerprint.points { invoke { name("drawCircle") } }.all.last()
            .captureArgumentAs("canvas", 0)
            .captureArgumentAs("centerY", 2)
            .before { LoopSegmentButton.drawLoopTimeBars(capture("canvas"), capture("centerY")) }

        // endregion

    }
}

/** Starts playback again instead of ending it when [hook] loops the video. */
private fun hookLoopPlayerStatus(hook: ExtMethod) =
    // Before the exit fullscreen patch call, which must not be reached if the video is looped.
    // Since 'videoInformationPatch' is used as a dependency of this patch,
    // the loop is implemented through 'VideoInformation.seekTo(0)'.
    playerStatusMethod.point { opcode(Opcode.SGET_OBJECT) }.before {
        whenTrue(call(hook, param(0))) { returnVoid() }
    }

private const val MARGIN_MINIMUM = "0.1dip"
private const val MARGIN_DEFAULT = "2.5dip"
private const val MARGIN_WIDER = "5.0dip"

private const val DEFAULT_ICON = "rounded"

private const val HOST_DIRECTORY = "youtube/overlaybuttons/shared/host"
private const val BOTTOM_CONTROLS_LAYOUT = "youtube_controls_bottom_ui_container"
private const val EXPLODER_LAYOUT = "youtube_video_exploder_controls_bottom_ui_container"

private val rows = SettingsRows()


/** Whether the dimension is zero, so the element is sized by its constraints. */
private fun isZeroDimension(value: String?) =
    value?.takeWhile { it.isDigit() || it == '.' || it == '-' }?.toFloatOrNull() == 0f

@Suppress("unused")
val overlayButtonsPatch = patch(OVERLAY_BUTTONS.title) {
    description(OVERLAY_BUTTONS.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        overlayButtonsBytecodePatch,
        cfBottomUIPatch,
        dismissPlayerHookPatch,
        geminiButton,
        legacyOverlayButtonsPatch,
        pipStateHookPatch,
        playerControlsPatch,
        playlistPatch,
        sharedResourceIdPatch,
        settingsPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    val iconTypeOption = stringOption(
        key = "iconType",
        title = YouTubePatchStrings.overlayButtonsIconType,
        description = YouTubePatchStrings.overlayButtonsIconTypeDescription,
        default = DEFAULT_ICON,
        presets = listOf(
            OptionPreset(YouTubePatchStrings.overlayButtonsIconTypeBold, "bold"),
            OptionPreset(YouTubePatchStrings.overlayButtonsIconTypeRounded, DEFAULT_ICON),
            OptionPreset(YouTubePatchStrings.overlayButtonsIconTypeThin, "thin"),
        ),
        required = true,
    )

    val bottomMarginOption = stringOption(
        key = "bottomMargin",
        title = YouTubePatchStrings.overlayButtonsBottomMargin,
        description = YouTubePatchStrings.overlayButtonsBottomMarginDescription,
        default = MARGIN_DEFAULT,
        presets = listOf(
            OptionPreset(YouTubePatchStrings.overlayButtonsBottomMarginDefault, MARGIN_DEFAULT),
            OptionPreset(YouTubePatchStrings.overlayButtonsBottomMarginMinimum, MARGIN_MINIMUM),
            OptionPreset(YouTubePatchStrings.overlayButtonsBottomMarginWider, MARGIN_WIDER),
        ),
        required = true,
    )

    val widerButtonsSpaceOption = boolOption(
        key = "widerButtonsSpace",
        title = YouTubePatchStrings.overlayButtonsWiderButtonsSpace,
        description = YouTubePatchStrings.overlayButtonsWiderButtonsSpaceDescription,
        default = false,
        required = true,
    )

    val changeTopButtonsOption = boolOption(
        key = "changeTopButtons",
        title = YouTubePatchStrings.overlayButtonsChangeTopButtons,
        description = YouTubePatchStrings.overlayButtonsChangeTopButtonsDescription,
        default = true,
        required = true,
    )

    execute {

        // Check patch options first.
        val iconType = options[iconTypeOption].lowercase()

        var marginBottom = options[bottomMarginOption].lowercase()

        try {
            val marginBottomFloat = marginBottom.split("dip")[0].toFloat()
            if (marginBottomFloat <= 0f) {
                log.warn("Patch option \"Bottom margin\" must be greater than 0, fallback to minimum.")
                marginBottom = MARGIN_MINIMUM
            }
        } catch (_: Exception) {
            log.warn("Patch option \"Bottom margin\" failed validation, fallback to default.")
            marginBottom = MARGIN_DEFAULT
        }

        val useWiderButtonsSpace = options[widerButtonsSpaceOption]

        // Inject hooks for overlay buttons.
        listOf(
            AlwaysRepeatButton.let { listOf(it.initializeButton, it.setVisibility, it.setVisibilityImmediate, it.setVisibilityNegatedImmediate) },
            CopyVideoUrlButton.let { listOf(it.initializeButton, it.setVisibility, it.setVisibilityImmediate, it.setVisibilityNegatedImmediate) },
            CopyVideoUrlTimestampButton.let { listOf(it.initializeButton, it.setVisibility, it.setVisibilityImmediate, it.setVisibilityNegatedImmediate) },
            ExternalDownloadButton.let { listOf(it.initializeButton, it.setVisibility, it.setVisibilityImmediate, it.setVisibilityNegatedImmediate) },
            GeminiButton.let { listOf(it.initializeButton, it.setVisibility, it.setVisibilityImmediate, it.setVisibilityNegatedImmediate) },
            GoogleVoiceOverTranslationButton.let { listOf(it.initializeButton, it.setVisibility, it.setVisibilityImmediate, it.setVisibilityNegatedImmediate) },
            LoopSegmentButton.let { listOf(it.initializeButton, it.setVisibility, it.setVisibilityImmediate, it.setVisibilityNegatedImmediate) },
            MuteVolumeButton.let { listOf(it.initializeButton, it.setVisibility, it.setVisibilityImmediate, it.setVisibilityNegatedImmediate) },
            PlayAllButton.let { listOf(it.initializeButton, it.setVisibility, it.setVisibilityImmediate, it.setVisibilityNegatedImmediate) },
            PlaybackSpeedDialogButton.let { listOf(it.initializeButton, it.setVisibility, it.setVisibilityImmediate, it.setVisibilityNegatedImmediate) },
            VoiceOverTranslationButton.let { listOf(it.initializeButton, it.setVisibility, it.setVisibilityImmediate, it.setVisibilityNegatedImmediate) },
            WhitelistButton.let { listOf(it.initializeButton, it.setVisibility, it.setVisibilityImmediate, it.setVisibilityNegatedImmediate) },
        ).forEach { (initialize, setVisibility, setVisibilityImmediate, setVisibilityNegatedImmediate) ->
            injectControl(initialize, setVisibility, setVisibilityImmediate, setVisibilityNegatedImmediate, topControl = false)
        }

        // Apply the selected icon type to the overlay buttons.
        arrayOf(
            "xxxhdpi",
            "xxhdpi",
            "xhdpi",
            "hdpi",
            "mdpi"
        ).forEach { dpi ->
            resources.copyResources(
                "youtube/overlaybuttons/$iconType",
                "drawable-$dpi",
                "ic_vr.png",
                "quantum_ic_fullscreen_exit_grey600_24.png",
                "quantum_ic_fullscreen_exit_white_24.png",
                "quantum_ic_fullscreen_grey600_24.png",
                "quantum_ic_fullscreen_white_24.png",
                "revanced_copy_button.png",
                "revanced_copy_timestamp_button.png",
                "revanced_external_download_button.png",
                "revanced_play_all_button.png",
                "revanced_playback_speed_dialog_button.png",
                "revanced_volume_muted_button.png",
                "revanced_volume_unmuted_button.png",
                "revanced_whitelist_button.png",
                "yt_fill_arrow_repeat_white_24.png",
                "yt_outline_arrow_repeat_1_white_24.png",
                "yt_outline_arrow_shuffle_1_white_24.png",
                "yt_outline_arrow_shuffle_black_24.png",
                "yt_outline_list_play_arrow_black_24.png",
                "yt_outline_list_play_arrow_white_24.png",
                "yt_outline_screen_full_exit_white_24.png",
                "yt_outline_screen_full_vd_theme_24.png",
                "yt_outline_screen_full_white_24.png",
                "yt_outline_screen_vertical_vd_theme_24.png",
            )
            resources.copyResources(
                "youtube/overlaybuttons/$iconType",
                "drawable",
                "revanced_fullscreen_video_scale_fit.xml",
                "revanced_fullscreen_video_scale_stretch.xml",
                "revanced_fullscreen_video_scale_zoom.xml",
                "revanced_google_vot_button_icon.xml",
                "revanced_google_vot_button_activated_icon.xml",
                "revanced_loop_segment_button_icon.xml",
                "revanced_loop_segment_button_start_icon.xml",
                "revanced_loop_segment_button_active_icon.xml",
                "revanced_vot_button_icon.xml",
                "revanced_vot_button_activated_icon.xml",
                "yt_outline_screen_vertical_vd_theme_24.xml",
            )
        }

        // Copy necessary resources for the overlay buttons. These selectors reference the icons above.
        resources.copyResources(
            "youtube/overlaybuttons/shared",
            "drawable",
            "revanced_overlay_button_background.xml",
            "playlist_repeat_button.xml",
            "playlist_shuffle_button.xml",
            "revanced_gemini_copy.xml",
            "revanced_gemini_send.xml",
            "revanced_google_vot_button.xml",
            "revanced_mute_volume_button.xml",
            "revanced_loop_segment_button.xml",
            "revanced_repeat_button.xml",
            "revanced_vot_button.xml",
        )

        // Subtitle overlay layout for Gemini and Yandex transcription
        resources.copyResources(HOST_DIRECTORY, "layout", "revanced_subtitle_overlay_layout.xml")

        val bottomControlsLayouts = listOf(BOTTOM_CONTROLS_LAYOUT, EXPLODER_LAYOUT).filter { resources.exists("layout", it) }

        // Merge XML nodes from the host to their respective XML files.
        // YouTube 21.39 migrated these layouts to androidx.constraintlayout.widget.ConstraintLayout,
        // so merge into the target's root element whatever its tag is.
        val hostLayout = resources.declareIds(bundledResource(HOST_DIRECTORY, "layout/$BOTTOM_CONTROLS_LAYOUT.xml").decodeToString())
        bottomControlsLayouts.forEach { layout ->
            XmlDocument.compile(hostLayout).use { host ->
                resources.editXml("layout", layout) {
                    host.root.children.forEach { root.appendChild(adopt(it)) }
                }
            }
        }

        // Fullscreen layouts are shared by both player styles. Give the old container its
        // own copies so its button can follow patch options without changing modern controls.
        val legacyFullscreenLayouts = listOf("youtube_controls_fullscreen_button", "youtube_controls_cf_fullscreen_button")
            .filter { resources.exists("layout", it) }
            .associateWith { "revanced_legacy_$it" }
        legacyFullscreenLayouts.forEach { (source, copy) -> copyResourceFile("layout", source, copy) }

        (bottomControlsLayouts + legacyFullscreenLayouts.values).forEach { layout ->
            val isLegacyLayout = layout == BOTTOM_CONTROLS_LAYOUT || layout in legacyFullscreenLayouts.values
            val isExploderLayout = layout == EXPLODER_LAYOUT
            resources.editXml("layout", layout) {
                fun XmlElement.reference(attribute: String) =
                    this[attribute]?.let(::resourceRef)?.let { resources.reference(it) }

                root.descendants().forEach { node ->
                    if (layout == BOTTOM_CONTROLS_LAYOUT) {
                        node.reference("android:layout")?.removePrefix("@layout/")?.let(legacyFullscreenLayouts::get)
                            ?.let { node["android:layout"] = "@layout/$it" }
                    }
                    val id = node.reference("android:id").orEmpty()
                    // Only the modern fullscreen control retains YouTube's native dimensions.
                    val isNativeFullscreenButton = id == "@id/fullscreen_button" ||
                            id == "@id/youtube_controls_fullscreen_button_stub"

                    // Change the relationship between buttons. The overlay row itself stays left of
                    // the fullscreen button; pointing it at itself would leave the row and the chapter
                    // title unconstrained.
                    if (node.reference("yt:layout_constraintRight_toLeftOf") == "@id/fullscreen_button" &&
                        !isNativeFullscreenButton && id != "@id/revanced_overlay_buttons_scroll_view") {
                        node["yt:layout_constraintRight_toLeftOf"] = "@id/revanced_overlay_buttons_scroll_view"
                    }

                    // YouTube 21.x re-anchors the bottom controls (time bar reference, timestamps,
                    // fullscreen button) to the top of metapanel_container_holder at runtime.
                    // Moving the holder onto the bottom margin view, which itself sits on the time
                    // bar reference, forms a constraint cycle and the whole row floats above the seekbar.
                    val isMetapanelHolder = id == "@id/metapanel_container_holder"
                    if (node.reference("yt:layout_constraintBottom_toTopOf") == "@id/quick_actions_container" &&
                        (!isNativeFullscreenButton || isLegacyLayout) &&
                        !isMetapanelHolder) {
                        node["yt:layout_constraintBottom_toTopOf"] = "@id/revanced_overlay_buttons_bottom_margin"
                    }

                    val heightIsNotZero = !isZeroDimension(node["android:layout_height"])
                    val widthIsNotZero = !isZeroDimension(node["android:layout_width"])

                    val isButton = if (isNativeFullscreenButton) {
                        isLegacyLayout
                    } else {
                        id.endsWith("_button") && id != "@id/multiview_button"
                    }

                    // Background circles belong only to the modern player layout.
                    if (!isExploderLayout &&
                        node.reference("android:background") == "@drawable/revanced_overlay_button_background") {
                        node["android:background"] = "@null"
                    }

                    // Adjust TimeBar and Chapter bottom padding
                    val timBarItem = mapOf(
                        "@id/time_bar_chapter_title" to "16.0dip",
                        "@id/timestamps_container" to "14.0dip"
                    )

                    val layoutHeightWidth = if (useWiderButtonsSpace)
                        "56.0dip"
                    else
                        "48.0dip"

                    // The old layout uses the configured spacer and button height. Sharing
                    // the scroll container also preserves portrait/landscape button limits.
                    if (!isExploderLayout && id == "@id/revanced_overlay_buttons_scroll_view") {
                        node["android:layout_height"] = layoutHeightWidth
                        node["android:tag"] = "morphe_legacy_overlay"
                    }

                    if (isButton) {
                        node["android:paddingBottom"] = "12.0dip"
                        node["android:paddingTop"] = "12.0dip"
                        if (heightIsNotZero && widthIsNotZero) {
                            node["android:layout_height"] = layoutHeightWidth
                            node["android:layout_width"] = layoutHeightWidth
                        }
                    } else if (!isExploderLayout && id in timBarItem) {
                        if (!useWiderButtonsSpace) {
                            node["android:paddingBottom"] = timBarItem.getValue(id)
                        }
                    }

                    if (isExploderLayout && (id == "@id/revanced_overlay_buttons_scroll_view" ||
                                id == "@id/timestamps_container" ||
                                id == "@id/time_bar_chapter_title_container")) {
                        node.removeAttribute("yt:layout_constraintBottom_toTopOf")
                        node["yt:layout_constraintTop_toTopOf"] = "@id/fullscreen_button"
                        node["yt:layout_constraintBottom_toBottomOf"] = "@id/fullscreen_button"
                        node["android:layout_height"] = "0.0dip"
                        node["android:paddingTop"] = "0.0dip"
                        node["android:paddingBottom"] = "0.0dip"
                        node["android:tag"] = "morphe_modern_overlay"
                    }

                    if (isExploderLayout) {
                        when (id) {
                            "@id/time_bar_entry_point_tap_container" ->
                                node["android:paddingTop"] = "0.0dip"
                            "@id/time_bar_chapter_title", "@id/time_bar_timeline_title" -> {
                                node["android:layout_marginBottom"] = "0.0dip"
                                node["android:layout_gravity"] = "center_vertical"
                            }
                        }
                    }

                    if (useWiderButtonsSpace && id.endsWith("_placeholder")) {
                        node["android:layout_height"] = "56.0dip"
                        node["android:layout_width"] = "56.0dip"
                    }

                    if (id == "@id/revanced_overlay_buttons_bottom_margin") {
                        node["android:layout_height"] = marginBottom
                    } else if (id == "@id/time_bar_reference_view") {
                        node["yt:layout_constraintBottom_toTopOf"] = "@id/quick_actions_container"
                    }
                }

                // Keep the native fullscreen control last in bottom-controls containers.
                if (layout in bottomControlsLayouts) {
                    root.descendants().firstOrNull { it.reference("android:id") == "@id/fullscreen_button" }
                        ?.let(root::appendChild)
                }
            }
        }

        if (options[changeTopButtonsOption]) {
            // Apply the selected icon type to the top buttons.
            arrayOf(
                "xxxhdpi",
                "xxhdpi",
                "xhdpi",
                "hdpi",
                "mdpi"
            ).forEach { dpi ->
                resources.copyResources(
                    "youtube/overlaybuttons/$iconType",
                    "drawable-$dpi",
                    "yt_outline_gear_white_24.png",
                    "yt_outline_chevron_down_white_24.png",
                    "quantum_ic_closed_caption_off_grey600_24.png",
                    "quantum_ic_closed_caption_off_white_24.png",
                    "quantum_ic_closed_caption_white_24.png"
                )
            }
        }

        // region add settings

        rows.addPreference(arrayOf("SETTINGS: OVERLAY_BUTTONS"))
        onAction(FeedVideoActionsSettings.whitelistSettings) { WhitelistedChannelsDialog.show(activity) }
        OVERLAY_BUTTONS.markIncluded()

        // endregion

    }
}
