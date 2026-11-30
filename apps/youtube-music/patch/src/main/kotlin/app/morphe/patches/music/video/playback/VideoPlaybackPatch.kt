/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 * - inotia00 (https://github.com/inotia00)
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
package app.morphe.patches.music.video.playback

import app.morphe.extension.music.patches.video.bindings.CustomPlaybackSpeedPatch
import app.morphe.extension.music.patches.video.bindings.PlaybackSpeedPatch
import app.morphe.extension.music.patches.video.bindings.VideoQualityFields
import app.morphe.extension.music.patches.video.bindings.VideoQualityPatch
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.patch.PatchList.VIDEO_PLAYBACK
import app.morphe.patches.music.utils.playbackSpeedBottomSheetFingerprint
import app.morphe.patches.music.utils.playservice.is_7_13_or_greater
import app.morphe.patches.music.utils.playservice.versionCheckPatch
import app.morphe.patches.music.utils.resourceid.qualityAuto
import app.morphe.patches.music.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.SettingsRows
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.music.video.information.onCreateHook
import app.morphe.patches.music.video.information.playbackSpeedSetterCall
import app.morphe.patches.music.video.information.videoInformationPatch
import app.morphe.patches.shared.FIXED_RESOLUTION_STRING
import app.morphe.patches.shared.customspeed.customPlaybackSpeedPatch
import app.morphe.patches.shared.drc.drcAudioPatch
import app.morphe.patches.shared.fieldFromToString
import app.morphe.patches.shared.opus.baseOpusCodecsPatch
import app.morphe.patches.shared.playbackStartParametersConstructorFingerprint
import app.morphe.patches.shared.playbackStartParametersToStringFingerprint
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Method
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.regA
import app.reseam.patch.dex.registerWordCount
import app.reseam.patch.dex.typeRef
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points

val musicCustomPlaybackSpeedPatch = customPlaybackSpeedPatch(
    CustomPlaybackSpeedPatch.getLength,
    CustomPlaybackSpeedPatch.getSize,
    CustomPlaybackSpeedPatch.getArray,
    5.0f
)

val musicOpusCodecsPatch = baseOpusCodecsPatch()

val musicDrcAudioPatch = drcAudioPatch { is_7_13_or_greater }

private val rows = SettingsRows()

@Suppress("unused")
val videoPlaybackPatch = patch(VIDEO_PLAYBACK.title) {
    description(VIDEO_PLAYBACK.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

    dependsOn(
        settingsPatch,
        versionCheckPatch,
        musicCustomPlaybackSpeedPatch,
        musicOpusCodecsPatch,
        musicDrcAudioPatch,
        sharedResourceIdPatch,
        videoInformationPatch,
    )

    settings(musicSettings) { rows.sections() }

    execute {
        // region patch for default playback speed

        // YouTube Music 9.40 no longer has a method with the string in the bottom sheet fragment class itself;
        // the fragment class (`Lhwo;`) is the return type of `gxx.d(Activity)`, so use it as fallback.
        val playbackSpeedBottomSheetClass = if (playbackSpeedBottomSheetFingerprint.all.isNotEmpty()) {
            playbackSpeedBottomSheetFingerprint.single().owner
        } else {
            ModernPlaybackSpeedBottomSheetFingerprint.returnType
        }
        klass(playbackSpeedBottomSheetClass).method("onItemClick")
            .point { opcode(Opcode.IGET) }
            .captureAs("playbackSpeed")
            .after { PlaybackSpeedPatch.userSelectedPlaybackSpeed(capture("playbackSpeed")) }

        playbackSpeedSetterCall().captureArgumentAs("playbackSpeed", 1).before {
            capture("playbackSpeed").assign(PlaybackSpeedPatch.getPlaybackSpeed(capture("playbackSpeed")))
        }

        // endregion

        // region patch for default video quality

        // YouTube Music 9.40 ends the quality list callback with invoke-virtual instead of invoke-interface.
        val setVideoQualities = if (videoQualityListFingerprint.all.isNotEmpty()) {
            videoQualityListFingerprintMatch0
        } else {
            videoQualityListModernFingerprintMatch0
        }
        setVideoQualities.captureArgumentAs("qualities", 1).before {
            VideoQualityPatch.setVideoQualities(capture("qualities"))
        }

        val videoQualityClass = setVideoQualities.method.point { literal(qualityAuto) }
            .previous { opcode(Opcode.NEW_INSTANCE) }
            .instruction.typeRef!!

        val videoQualityConstructor = klass(videoQualityClass).methods("video quality constructors") {
            name("<init>")
            custom {
                parameterTypes.size > 3 &&
                        videoQualityFieldWrite(Opcode.IPUT_OBJECT, Type.String) != null &&
                        videoQualityFieldWrite(Opcode.IPUT, Type.Int) != null
            }
        }.single()
        val constructor = videoQualityConstructor.method
        val resolutionWrite = constructor.instructions[constructor.videoQualityFieldWrite(Opcode.IPUT, Type.Int)!!]
        val qualityNameWrite = constructor.instructions[constructor.videoQualityFieldWrite(Opcode.IPUT_OBJECT, Type.String)!!]
        val resolution = constructor.parameterOf(resolutionWrite.regA!!)
        val qualityName = constructor.parameterOf(qualityNameWrite.regA!!)

        videoQualityConstructor.before {
            param(resolution).assign(VideoQualityPatch.fixVideoQualityResolution(param(resolution), param(qualityName)))
        }

        val resolutionField = resolutionWrite.fieldRef!!
        VideoQualityFields.videoQualityResolution.implement {
            returnValue(param(0).cast(videoQualityClass).field(resolutionField))
        }

        val initialResolutionField = playbackStartParametersToStringFingerprint.fieldFromToString(FIXED_RESOLUTION_STRING)
        playbackStartParametersConstructorFingerprint
            .points { opcode(Opcode.IPUT_OBJECT); field { owner(initialResolutionField.owner); name(initialResolutionField.name) } }
            .all.last()
            .captureArgumentAs("initialVideoQuality", 1, "Lj$/util/Optional;")
            .before {
                capture("initialVideoQuality")
                    .assign(VideoQualityPatch.getInitialVideoQuality(capture("initialVideoQuality")))
            }

        onCreateHook(VideoQualityPatch.newVideoStarted)

        klass(userQualityChangeFingerprintMatch4.instruction.typeRef!!).method("onItemClick")
            .before { VideoQualityPatch.userSelectedVideoQuality(param(2)) }

        // endregion

        listOf(
            "revanced_disable_drc_audio",
            "revanced_enable_opus_codec",
            "revanced_remember_playback_speed_last_selected",
            "revanced_custom_playback_speeds",
            "revanced_remember_playback_speed_last_selected_toast",
            "revanced_remember_video_quality_last_selected",
            "revanced_remember_video_quality_last_selected_toast",
        ).forEach { rows.add(CategoryType.VIDEO, it) }

        VIDEO_PLAYBACK.markIncluded()

    }
}

/** The index of the first [opcode] write to a [type] field of the method's own class. */
private fun Method.videoQualityFieldWrite(opcode: Opcode, type: String) =
    indexOfFirstInstruction { this.opcode == opcode && fieldRef?.let { it.definingClass == owner && it.fieldType == type } == true }

/** The parameter that arrives in [register]. */
private fun Method.parameterOf(register: Int): Int {
    var parameterRegister = registersSize - insSize + if (isStatic) 0 else 1
    parameterTypes.forEachIndexed { index, type ->
        if (parameterRegister == register) return index
        parameterRegister += registerWordCount(type)
    }
    error("$descriptor: register v$register holds no parameter")
}
