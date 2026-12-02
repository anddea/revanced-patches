/*
 * Portions of this file are adapted from Morphe:
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.music.utils.sponsorblock

import app.morphe.extension.music.settings.MusicSettingsStrings
import app.morphe.extension.music.settings.SbSettings
import app.morphe.extension.music.sponsorblock.bindings.SegmentPlaybackController
import app.morphe.extension.shared.settings.preference.bindings.UrlLink
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.patch.PatchList.SPONSORBLOCK
import app.morphe.patches.music.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.SettingsRows
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.music.video.information.videoIdHook
import app.morphe.patches.music.video.information.videoInformationPatch
import app.morphe.patches.music.video.information.videoTimeHook
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.onAction

val sponsorBlockBytecodePatch = patch {
    dependsOn(
        sharedResourceIdPatch,
        videoInformationPatch
    )

    execute {

        /**
         * Hook the video time methods & Initialize the player controller
         */
        videoTimeHook(SegmentPlaybackController.setVideoTime)

        /**
         * Responsible for seekbar in fullscreen
         */
        val rectangleField = rectangleFieldInvalidatorInvalidates.all.last()
            .previous { field { type(RECT) } }
            .field()

        // Initialize seekbar method
        SeekbarOnDrawFingerprint.before {
            SegmentPlaybackController.setSponsorBarRect(thisObject, string(rectangleField.name))
        }

        // Set seekbar thickness
        seekbarOnDrawRound.next { resultOf() }.captureAs("thickness").after {
            SegmentPlaybackController.setSponsorBarThickness(capture("thickness"))
        }

        // Draw segment
        seekbarOnDrawCircles.all.last()
            .captureArgumentAs("canvas", 0)
            .captureArgumentAs("centerY", 2)
            .before { SegmentPlaybackController.drawSponsorTimeBars(capture("canvas"), capture("centerY")) }

        /**
         * Responsible for seekbar in player
         */
        val rectField = musicPlaybackControlsTimeBarRectangles.all.last().field()

        // Inject after super.draw() so the markers render on every compact-player frame.
        MusicPlaybackControlsTimeBarDrawFingerprint.point { opcode(Opcode.INVOKE_SUPER) }.after {
            SegmentPlaybackController.setSeekbarRectangle(thisObject.field(rectField))
            SegmentPlaybackController.drawSegmentTimeBars(param(0))
        }

        /**
         * Set current video id
         */
        videoIdHook(SegmentPlaybackController.setVideoId)
    }
}

private val SEGMENT_CATEGORIES = listOf(
    "sponsor",
    "selfpromo",
    "interaction",
    "intro",
    "outro",
    "preview",
    "hook",
    "filler",
    "music_offtopic",
)

private val rows = SettingsRows()

@Suppress("unused")
val sponsorBlockPatch = patch(SPONSORBLOCK.title) {
    description(SPONSORBLOCK.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

    dependsOn(
        sponsorBlockBytecodePatch,
        settingsPatch,
    )

    settings(musicSettings) { rows.sections() }

    execute {
        listOf("sb_enabled", "sb_toast_on_skip", "sb_toast_on_connection_error")
            .forEach { rows.addSwitchPreference(CategoryType.SPONSOR_BLOCK, it) }
        rows.addTextPreference(CategoryType.SPONSOR_BLOCK, "sb_api_url")

        SEGMENT_CATEGORIES.forEach { category ->
            rows.add(CategoryType.SPONSOR_BLOCK, "sb_${category}_color")
        }
        rows.add(CategoryType.SPONSOR_BLOCK, "sb_about_api", MusicSettingsStrings.sectionAboutTitle)
        onAction(SbSettings.sbAboutApi) { UrlLink.open(activity, string("https://sponsor.ajay.app")) }

        SPONSORBLOCK.markIncluded()
    }
}
