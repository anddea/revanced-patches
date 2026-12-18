/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3384
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.layout.originaltitles

import app.morphe.extension.youtube.patches.originaltitles.bindings.RestoreOriginalTitlesPatch
import app.morphe.patches.shared.litho.context.conversionContextPatch
import app.morphe.patches.shared.litho.relayout.lithoRelayoutPatch
import app.morphe.patches.shared.mapping.resourceMappingPatch
import app.morphe.patches.shared.misc.media.MediaSessionSetMetadataFingerprintMatch0
import app.morphe.patches.shared.textcomponent.hookTextComponent
import app.morphe.patches.shared.textcomponent.textComponentPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.litho.lithoFilterPatch
import app.morphe.patches.youtube.utils.patch.PatchList.RESTORE_ORIGINAL_TITLES
import app.morphe.patches.youtube.utils.proto.elementProtoParserHookPatch
import app.morphe.patches.youtube.utils.proto.hookElement
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.morphe.patches.youtube.video.videoid.hookBackgroundPlayVideoId
import app.morphe.patches.youtube.video.videoid.hookVideoId
import app.morphe.patches.youtube.video.videoid.videoIdPatch
import app.reseam.patch.PointTarget
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.returnType
import app.reseam.patch.dex.typeRef
import app.reseam.patch.field
import app.reseam.patch.fieldOfType
import app.reseam.patch.klass
import app.reseam.patch.patch

private const val TEXT_VIEW = "Landroid/widget/TextView;"
private const val STRING = "Ljava/lang/String;"

/** Restores the player title of the text view that this cast and the field store after it set. */
private fun PointTarget.restorePlayerTitleAfterStore() =
    previous { checkCast(TEXT_VIEW) }
        .captureAs("titleView")
        .next { opcode(Opcode.IPUT_OBJECT) }
        .after { RestoreOriginalTitlesPatch.restorePlayerTitle(capture("titleView")) }

private val rows = SettingsRows()

@Suppress("unused")
val restoreOriginalTitlesPatch = patch(RESTORE_ORIGINAL_TITLES.title) {
    description(RESTORE_ORIGINAL_TITLES.summary)
    dependsOn(
        sharedExtensionPatch,
        settingsPatch,
        lithoFilterPatch,
        conversionContextPatch,
        resourceMappingPatch,
        elementProtoParserHookPatch,
        textComponentPatch,
        lithoRelayoutPatch,
        videoIdPatch,
    )

    compatibleWith(COMPATIBILITY_YOUTUBE)

    settings(youtubeSettings) { rows.sections() }

    execute {
        rows.addPreference(arrayOf("PREFERENCE_SCREEN: FEED", "SETTINGS: RESTORE_ORIGINAL_TITLES"))
        RESTORE_ORIGINAL_TITLES.markIncluded()

        // Elements are parsed on the main thread, where the original title cannot be fetched.
        // The element hook finds the translated title and starts fetching the original title,
        // and the text hook replaces the title text when the element is laid out. Titles not yet
        // fetched are shown as loading, and the Litho views are laid out again when fetched.
        hookElement(RestoreOriginalTitlesPatch.restoreOriginalElementTitle)
        hookTextComponent(RestoreOriginalTitlesPatch.onLithoTextLoaded)

        // The original description is fetched when the video is opened,
        // and replaced when the description panel is opened.
        hookVideoId(RestoreOriginalTitlesPatch.newVideoLoaded)
        // Keep the current video ID updated when playback advances with no video visible.
        hookBackgroundPlayVideoId(RestoreOriginalTitlesPatch.newVideoLoaded)

        // The title of the media notification.
        MediaSessionSetMetadataFingerprintMatch0
            .captureArgumentAs("session", 0)
            .captureArgumentAs("metadata", 1)
            .before {
                capture("metadata").assign(
                    RestoreOriginalTitlesPatch.restoreMediaMetadataTitle(capture("session"), capture("metadata"))
                )
            }

        // The playlist panel on the watch page does not use Litho.
        // The view holder binds itself, and stores the video id in one of its fields.
        PlaylistPanelVideoBindFingerprint.forEach {
            val titleViewField = PlaylistPanelVideoBindFingerprintMatch0(this).field()
            val videoIdStore = PlaylistPanelVideoBindFingerprintMatch3(this)
            val videoIdField = videoIdStore.field()
            videoIdStore.after {
                RestoreOriginalTitlesPatch.restoreOriginalTitle(
                    thisObject.field(titleViewField),
                    thisObject.field(videoIdField),
                )
            }
        }

        // Compact videos do not use Litho, such as the videos of the watch history.
        val rendererType = CompactVideoBindFingerprintMatch0.instruction.typeRef!!
        // Video id is the only string of the renderer.
        val videoIdField = klass(rendererType).fieldOfType(STRING)
        val titleSetter = CompactVideoBindFingerprintMatch4.instruction.methodRef!!
        val titleViewField = compactVideoTitleSetterFingerprintMatch0(
            compactVideoTitleSetterFingerprint(titleSetter.definingClass, titleSetter.name)
        ).field()

        CompactVideoBindFingerprintMatch0.captureAs("renderer")
            .next {
                invoke { returns("Landroid/text/Spanned;") }
                then(within = 3) { invoke { params("Ljava/lang/CharSequence;"); returns("V") } }
            }
            .captureArgumentAs("presenter", 0)
            .after {
                RestoreOriginalTitlesPatch.restoreOriginalTitle(
                    capture("presenter").field(titleViewField),
                    capture("renderer").field(videoIdField),
                )
            }

        // Videos of a playlist that can be edited, such as Watch later, do not use Litho.
        // The video id is found in the thumbnail urls of the renderer, which needs no fingerprint of its fields.
        val playlistVideoPresenterTypes = PlaylistVideoPresenterFingerprint.all.map { it.owner }.distinct()
        check(playlistVideoPresenterTypes.isNotEmpty()) { "No presenter of the videos of playlists that can be edited" }
        playlistVideoPresenterTypes.forEach { presenterType ->
            val bind = playlistVideoBindFingerprint(presenterType)
            playlistVideoBindFingerprintMatch1(bind).captureArgumentAs("renderer", 0)
                .next {
                    invoke { returns("Landroid/text/Spanned;") }
                    then(within = 20) { invoke { name("setText"); params("Ljava/lang/CharSequence;") } }
                }
                .captureArgumentAs("titleView", 0)
                .after { RestoreOriginalTitlesPatch.restorePlaylistVideoTitle(capture("titleView"), capture("renderer")) }
        }

        // The suggested video at the end of a video in fullscreen does not use Litho.
        val rendererGetter = SuggestedVideoEndScreenBindFingerprintMatch0.instruction.methodRef!!
        // Video id is the only string of the renderer.
        val endScreenVideoIdField = klass(rendererGetter.returnType).fieldOfType(STRING)

        SuggestedVideoEndScreenBindFingerprintMatch0.captureArgumentAs("endScreen", 0)
            .next {
                opcode(Opcode.IGET_OBJECT)
                then(within = 11) {
                    invoke { owner("Lcom/google/android/libraries/youtube/common/ui/YouTubeTextView;"); name("setText") }
                }
            }
            .captureArgumentAs("titleView", 0)
            .after {
                val renderer = capture("endScreen")
                    .callVirtual(rendererGetter.definingClass, rendererGetter.name, rendererGetter.proto)
                RestoreOriginalTitlesPatch.restoreOriginalTitle(capture("titleView"), renderer.field(endScreenVideoIdField))
            }

        // The video information shown while the video is loading shows the title of the element that opened the video,
        // which can be marked with the video id.
        LoadingVideoInformationBindFingerprintMatch4.forEach {
            captureAs("titleView").after { RestoreOriginalTitlesPatch.restoreKnownTitles(capture("titleView")) }
        }

        // The fullscreen engagement overlay shows the title of the opened video without the video id.
        FullscreenEngagementOverlayFingerprintMatch4.restorePlayerTitleAfterStore()

        // The minimal miniplayer shows the title of the opened video without the video id.
        MinimalMiniplayerTitleViewFingerprintMatch3.restorePlayerTitleAfterStore()

        // The next video of the collapsed playlist panel does not include the video id.
        NextVideoTitleViewFingerprintMatch3.forEach {
            previous { checkCast(TEXT_VIEW) }
                .captureAs("titleView")
                .next { opcode(Opcode.IPUT_OBJECT) }
                .after { RestoreOriginalTitlesPatch.restoreKnownTitles(capture("titleView")) }
        }
    }
}
