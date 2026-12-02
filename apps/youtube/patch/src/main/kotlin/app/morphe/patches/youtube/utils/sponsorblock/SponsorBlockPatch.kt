/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 */

package app.morphe.patches.youtube.utils.sponsorblock

import app.morphe.extension.shared.settings.preference.bindings.UrlLink
import app.morphe.extension.youtube.patches.utils.bindings.PatchStatus
import app.morphe.extension.youtube.settings.SbSettings
import app.morphe.extension.youtube.sponsorblock.bindings.SeekbarFields
import app.morphe.extension.youtube.sponsorblock.bindings.SegmentPlaybackController
import app.morphe.extension.youtube.sponsorblock.bindings.ShortsSponsorBlockController
import app.morphe.extension.youtube.sponsorblock.ui.bindings.CreateSegmentButton
import app.morphe.extension.youtube.sponsorblock.ui.bindings.SponsorBlockImportExportDialog
import app.morphe.extension.youtube.sponsorblock.ui.bindings.SponsorBlockStatsDialog
import app.morphe.extension.youtube.sponsorblock.ui.bindings.SponsorBlockViewController
import app.morphe.extension.youtube.sponsorblock.ui.bindings.VotingButton
import app.morphe.patches.shared.addInMorpheOrder
import app.morphe.patches.shared.copyResources
import app.morphe.patches.shared.morpheOrderPatch
import app.morphe.patches.shared.overrideResult
import app.morphe.patches.youtube.YouTubePatchStrings
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.patch.PatchList.SPONSORBLOCK
import app.morphe.patches.youtube.utils.playercontrols.addTopControl
import app.morphe.patches.youtube.utils.playercontrols.injectControl
import app.morphe.patches.youtube.utils.playercontrols.playerControlsPatch
import app.morphe.patches.youtube.utils.resourceid.insetOverlayViewLayout
import app.morphe.patches.youtube.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.youtube.utils.seekbarFingerprint
import app.morphe.patches.youtube.utils.seekbarOnDrawFingerprint
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.morphe.patches.youtube.utils.totalTimeFingerprint
import app.morphe.patches.youtube.utils.youtubeControlsOverlayFingerprint
import app.morphe.patches.youtube.video.information.hookVideoInformation
import app.morphe.patches.youtube.video.information.onCreateHook
import app.morphe.patches.youtube.video.information.videoInformationPatch
import app.morphe.patches.youtube.video.information.videoTimeHook
import app.reseam.patch.addMethod
import app.reseam.patch.after
import app.reseam.patch.alwaysReturn
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.field
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.settings.onAction
import app.reseam.patch.OptionPreset

private const val SHORTS_SEEKBAR_INTERFACE =
    $$"Lapp/morphe/extension/youtube/sponsorblock/ShortsSponsorBlockController$Seekbar;"

val sponsorBlockBytecodePatch = patch {
    dependsOn(
        morpheOrderPatch,
        sharedResourceIdPatch,
        videoInformationPatch,
    )

    execute {
        // Hook the video time method
        videoTimeHook(SegmentPlaybackController.setVideoTime)
        // Initialize the player controller
        onCreateHook(SegmentPlaybackController.initialize)

        val seekbarClass = classTarget("seekbarClass") { seekbarFingerprint.method.classDef }

        // The inherited scrub-completion callback is resolved without depending on obfuscated names.
        seekbarClass.classDef.addInterface(SHORTS_SEEKBAR_INTERFACE)
        seekbarClass.addMethod("patch_seekTo", "(J)V") {
            thisObject.call(shortsSeekCompleteFingerprint, param(0))
            returnVoid()
        }
        seekbarClass.addMethod("patch_isScrubbing", "()Z") {
            returnValue(thisObject.call(shortsIsScrubbingFingerprint))
        }

        seekbarOnDrawFingerprint.before { ShortsSponsorBlockController.setSeekbar(thisObject) }

        // Shorts can hide the thumb. Draw at the end of the saved canvas instead of
        // depending on drawCircle, using the exact rectangle laid out for this frame.
        val shortsRectField = seekbarOnDrawFingerprint.point {
            invoke { owner("Landroid/graphics/Rect;"); name("set"); params("I", "I", "I", "I"); returns("V") }
        }.writer(0).field("shortsRectField")
        val drawShortsSponsorBars = seekbarClass.addMethod("patch_drawShortsSponsorBars", "(Landroid/graphics/Canvas;)V") {
            SegmentPlaybackController.drawShortsTimeBars(thisObject, param(0), thisObject.field(shortsRectField))
            returnVoid()
        }
        seekbarOnDrawFingerprint.point {
            invoke { owner("Landroid/graphics/Canvas;"); name("restore"); params(); returns("V") }
        }.before { thisObject.call(drawShortsSponsorBars, param(0)) }

        // Get left and right of seekbar rectangle
        seekbarOnDrawFingerprint.point { opcode(Opcode.MOVE_OBJECT_FROM16) }
            .after { SegmentPlaybackController.setSponsorBarRect(thisObject) }

        // Set seekbar thickness
        seekbarOnDrawFingerprint.point { invoke { name("round") } }
            .next { resultOf() }
            .captureAs("thickness")
            .after { SegmentPlaybackController.setSponsorBarThickness(capture("thickness")) }

        // Draw segment
        seekbarOnDrawFingerprint.points { invoke { name("drawCircle") } }.all.last()
            .captureArgumentAs("canvas", 0)
            .captureArgumentAs("posY", 2)
            .before { SegmentPlaybackController.drawSponsorTimeBars(capture("canvas"), capture("posY")) }

        // Voting & Shield button
        injectControl(
            CreateSegmentButton.initializeButton,
            CreateSegmentButton.setVisibility,
            CreateSegmentButton.setVisibilityImmediate,
            CreateSegmentButton.setVisibilityNegatedImmediate,
        )
        injectControl(
            VotingButton.initializeButton,
            VotingButton.setVisibility,
            VotingButton.setVisibilityImmediate,
            VotingButton.setVisibilityNegatedImmediate,
        )

        // Skip button
        injectControl(
            initializeButton = null,
            setVisibility = SegmentPlaybackController.setVisibility,
            setVisibilityImmediate = SegmentPlaybackController.setVisibilityImmediate,
            setVisibilityNegatedImmediate = SegmentPlaybackController.setVisibilityNegatedImmediate,
            topControl = false,
        )

        // Append timestamp
        totalTimeFingerprint.point { invoke { name("getString") } }
            .next { resultOf() }
            .overrideResult { SegmentPlaybackController.appendTimeWithoutSegments(it) }

        // Initialize the SponsorBlock view
        addInMorpheOrder(youtubeControlsOverlayFingerprint, SponsorBlockViewController.initialize, prepends = true) {
            youtubeControlsOverlayFingerprint.point { literal(insetOverlayViewLayout) }
                .next { opcode(Opcode.CHECK_CAST) }
                .captureAs("viewGroup", "Landroid/view/ViewGroup;")
                .after { SponsorBlockViewController.initialize(capture("viewGroup")) }
        }

        // The rectangle of the seekbar, which the extension reads for the sponsor bar bounds.
        val rectangleField = rectangleFieldInvalidatorFingerprint
            .points { where { methodRef?.name == "invalidate" } }.all.last()
            .previous { field { type("Landroid/graphics/Rect;") } }
            .field("rectangleField")
        SeekbarFields.sponsorBarRect.implement {
            returnValue(param(0).cast(seekbarClass.descriptor).field(rectangleField))
        }

        // Set current video id
        hookVideoInformation(SegmentPlaybackController.newVideoStarted)

        PatchStatus.SponsorBlock.target.alwaysReturn(true)
    }
}

private const val RIGHT = "right"

private val rows = SettingsRows()

@Suppress("unused")
val sponsorBlockPatch = patch(SPONSORBLOCK.title) {
    description(SPONSORBLOCK.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        playerControlsPatch,
        sponsorBlockBytecodePatch,
        settingsPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    val newSegmentAlignment = stringOption(
        key = "NewSegmentAlignment",
        title = YouTubePatchStrings.sponsorblockNewSegmentAlignment,
        description = YouTubePatchStrings.sponsorblockNewSegmentAlignmentDescription,
        default = RIGHT,
        presets = listOf(
            OptionPreset(YouTubePatchStrings.sponsorblockNewSegmentAlignmentRight, RIGHT),
            OptionPreset(YouTubePatchStrings.sponsorblockNewSegmentAlignmentLeft, "left"),
        ),
        allowCustom = false,
        required = true,
    )

    execute {
        /**
         * merge SponsorBlock drawables to main drawables, before the layouts that use them
         */
        resources.copyResources(
            "youtube/sponsorblock/shared",
            "drawable",
            "revanced_sb_drag_handle.xml",
            "revanced_sb_new_segment_background.xml",
            "revanced_sb_skip_sponsor_button_background.xml",
            "revanced_sb_skip_next.xml"
        )
        resources.copyResources(
            "youtube/sponsorblock/outline",
            "drawable",
            "revanced_sb_adjust.xml",
            "revanced_sb_backward.xml",
            "revanced_sb_compare.xml",
            "revanced_sb_edit.xml",
            "revanced_sb_forward.xml",
            "revanced_sb_logo.xml",
            "revanced_sb_logo_bold.xml",
            "revanced_sb_publish.xml",
            "revanced_sb_voting.xml",
            "revanced_sb_voting_bold.xml",
        )
        resources.copyResources(
            "youtube/sponsorblock/shared",
            "layout",
            "revanced_sb_inline_sponsor_overlay.xml",
            "revanced_sb_skip_sponsor_button.xml"
        )
        resources.copyResources("youtube/sponsorblock/outline", "layout", "revanced_sb_new_segment.xml")

        if (options[newSegmentAlignment] == "left") {
            resources.editXml("layout", "revanced_sb_inline_sponsor_overlay") {
                findByTag("app.morphe.extension.youtube.sponsorblock.ui.NewSegmentLayout").forEach {
                    it["android:layout_alignParentRight"] = "false"
                    it["android:layout_alignParentLeft"] = "true"
                }
            }
        }

        /**
         * merge XML nodes from the host to their real XML files
         */
        addTopControl(
            "youtube/sponsorblock/shared",
            "@+id/revanced_sb_voting_button",
            "@+id/revanced_sb_create_segment_button"
        )

        /**
         * Add settings
         */
        rows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: SPONSOR_BLOCK"
            )
        )
        onAction(SbSettings.sbGuidelines) {
            UrlLink.open(activity, string("https://wiki.sponsor.ajay.app/w/Guidelines"))
        }
        onAction(SbSettings.sbImportExport) { SponsorBlockImportExportDialog.show(activity) }
        onAction(SbSettings.sbStats) { SponsorBlockStatsDialog.show(activity) }
        onAction(SbSettings.sbAboutApi) { UrlLink.open(activity, string("https://sponsor.ajay.app")) }
        SPONSORBLOCK.markIncluded()
    }
}
