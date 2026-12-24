/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3384
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.layout.originaltitles

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.morphe.patches.shared.paramsLike
import app.reseam.patch.MethodTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.typeRef
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points

private val compactRendererTitleMaxLines
    get() = getResourceId(ResourceType.INTEGER, "compact_renderer_title_max_lines")

private val channelNavigationContainer
    get() = getResourceId(ResourceType.ID, "channel_navigation_container")

private val title
    get() = getResourceId(ResourceType.ID, "title")

private val collapsedSubtitle
    get() = getResourceId(ResourceType.ID, "collapsed_subtitle")

private val fullscreenEngagementOverlay
    get() = getResourceId(ResourceType.LAYOUT, "fullscreen_engagement_overlay")

private val engagementTitle
    get() = getResourceId(ResourceType.ID, "engagement_title")

private val nextVideoTitle
    get() = getResourceId(ResourceType.ID, "next_video_title")

private val floatyTitle
    get() = getResourceId(ResourceType.ID, "floaty_title")

private val playlistVideoItem
    get() = getResourceId(ResourceType.LAYOUT, "playlist_video_item")

/**
 * Binds a video of the playlist panel (the queue of a playlist or mix on the watch page).
 * The panel has multiple layouts, each with its own bind method.
 */
internal val PlaylistPanelVideoBindFingerprint = methods("PlaylistPanelVideoBindFingerprint") {
    returns("V")
    paramsLike("L", "Ljava/lang/Object;")
    // Title view.
    accesses { type("Landroid/widget/TextView;") }
    strings("PLAYLIST_CURRENT_VIDEO_MONITOR")
    // Video id.
    accesses { type("Ljava/lang/String;") }
    opcodeSequence(Opcode.IGET_OBJECT, Opcode.IPUT_OBJECT)
}

internal fun PlaylistPanelVideoBindFingerprintMatch0(fingerprint: MethodTarget) = fingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    field { type("Landroid/widget/TextView;") }
}

internal fun PlaylistPanelVideoBindFingerprintMatch3(fingerprint: MethodTarget) = fingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    field { type("Landroid/widget/TextView;") }
    then(within = ANYWHERE) { string("PLAYLIST_CURRENT_VIDEO_MONITOR") }
    then(within = 11) {
        opcode(Opcode.IGET_OBJECT)
        field { type("Ljava/lang/String;") }
    }
    then {
        opcode(Opcode.IPUT_OBJECT)
        field { type("Ljava/lang/String;") }
    }
}

/**
 * Binds a compact video, such as a video of the watch history.
 */
internal val CompactVideoBindFingerprint = method("CompactVideoBindFingerprint") {
    returns("V")
    paramsLike("L", "Ljava/lang/Object;")
    // Renderer of the video.
    opcode(Opcode.CHECK_CAST)
    literals(compactRendererTitleMaxLines)
    accesses { type("[B") }
    calls { returns("Landroid/text/Spanned;") }
    // Sets the title.
    calls { params("Ljava/lang/CharSequence;"); returns("V") }
}

internal val CompactVideoBindFingerprintMatch0 = CompactVideoBindFingerprint.point { opcode(Opcode.CHECK_CAST) }

internal val CompactVideoBindFingerprintMatch4 = CompactVideoBindFingerprint.point {
    opcode(Opcode.CHECK_CAST)
    then(within = ANYWHERE) { literal(compactRendererTitleMaxLines) }
    then(within = ANYWHERE) {
        opcode(Opcode.IPUT_OBJECT)
        field { type("[B") }
    }
    then(within = ANYWHERE) { invoke { returns("Landroid/text/Spanned;") } }
    then(within = 3) { invoke { params("Ljava/lang/CharSequence;"); returns("V") } }
}

/**
 * Creates a video of a playlist that can be edited, such as Watch later, which does not use Litho.
 * Two presenters inflate the layout, one binds the renderer and the other an object that includes it.
 */
internal val PlaylistVideoPresenterFingerprint = methods("PlaylistVideoPresenterFingerprint") {
    name("<init>")
    literals(playlistVideoItem)
}

/**
 * Binds a video of a playlist that can be edited.
 */
internal fun playlistVideoBindFingerprint(classType: String) = method("playlistVideoBindFingerprint") {
    inClass(klass(classType))
    returns("V")
    paramsLike("L", "Ljava/lang/Object;")
    opcode(Opcode.CHECK_CAST)
    strings("nested_fragment_key")
    calls { name("setText") }
}

/**
 * The renderer is the only argument of the first call after the bound object is cast,
 * whether the bound object is the renderer or includes it.
 */
internal fun playlistVideoBindFingerprintMatch1(fingerprint: MethodTarget) = fingerprint.point {
    opcode(Opcode.CHECK_CAST)
    then(within = 2) { invoke(Opcode.INVOKE_STATIC) { paramCount(1) } }
}

/**
 * Sets the title of a compact video.
 */
internal fun compactVideoTitleSetterFingerprint(definingClass: String, name: String) = method("compactVideoTitleSetterFingerprint") {
    inClass(klass(definingClass))
    name(name)
    returns("V")
    params("Ljava/lang/CharSequence;")
    accesses { type("Landroid/widget/TextView;") }
    calls { name("setText") }
}

internal fun compactVideoTitleSetterFingerprintMatch0(fingerprint: MethodTarget) = fingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    field { type("Landroid/widget/TextView;") }
    then(within = 3) { invoke { name("setText") } }
}.previous {
    opcode(Opcode.IGET_OBJECT)
    field { type("Landroid/widget/TextView;") }
}

/**
 * Binds the suggested video shown at the end of a video in fullscreen.
 */
internal val SuggestedVideoEndScreenBindFingerprint = methods("SuggestedVideoEndScreenBindFingerprint") {
    returns("V")
    params("Landroid/content/Context;", "Landroid/view/View;")
    // Sets the title.
    calls { owner("Lcom/google/android/libraries/youtube/common/ui/YouTubeTextView;"); name("setText") }
    // Renderer of the suggested video.
    calls { params() }
    opcode(Opcode.IGET_OBJECT)
}

// From 21.13 a second end screen binds its title the same way, but sets it far from the renderer read.
internal val SuggestedVideoEndScreenBindFingerprintMatch2 = SuggestedVideoEndScreenBindFingerprint.points {
    invoke(Opcode.INVOKE_VIRTUAL) { params() }
    then(within = 3) { opcode(Opcode.IGET_OBJECT) }
    then(within = 11) {
        invoke { owner("Lcom/google/android/libraries/youtube/common/ui/YouTubeTextView;"); name("setText") }
    }
}.single()

internal val SuggestedVideoEndScreenBindFingerprintMatch0 = SuggestedVideoEndScreenBindFingerprintMatch2
    .previous { opcode(Opcode.IGET_OBJECT) }
    .previous { invoke(Opcode.INVOKE_VIRTUAL) { params() } }

/**
 * Binds the video information shown on the watch page while the video is loading,
 * which shows the title of the element that opened the video.
 */
// Missing on 20.05, where Morphe skipped this view.
internal val LoadingVideoInformationBindFingerprint = methods("LoadingVideoInformationBindFingerprint") {
    returns("V")
    paramsLike("L", "Ljava/lang/Object;")
    literals(channelNavigationContainer, title, collapsedSubtitle)
    calls { name("findViewById") }
    custom { instructions.any { it.opcode == Opcode.CHECK_CAST && it.typeRef == "Landroid/widget/TextView;" } }
}

internal val LoadingVideoInformationBindFingerprintMatch4 = LoadingVideoInformationBindFingerprint.points {
    literal(channelNavigationContainer)
    then { invoke { name("findViewById") } }
    then(within = 9) { literal(title) }
    then { invoke { name("findViewById") } }
    then(within = 3) { checkCast("Landroid/widget/TextView;") }
}

/**
 * Creates the fullscreen engagement overlay, shown by swiping up in fullscreen.
 */
internal val FullscreenEngagementOverlayFingerprint = method("FullscreenEngagementOverlayFingerprint") {
    literals(fullscreenEngagementOverlay, engagementTitle)
    calls { name("findViewById") }
    accesses { type("Landroid/widget/TextView;") }
    custom { instructions.any { it.opcode == Opcode.CHECK_CAST && it.typeRef == "Landroid/widget/TextView;" } }
}

internal val FullscreenEngagementOverlayFingerprintMatch4 = FullscreenEngagementOverlayFingerprint.point {
    literal(fullscreenEngagementOverlay)
    then(within = ANYWHERE) { literal(engagementTitle) }
    then { invoke { name("findViewById") } }
    then(within = 3) { checkCast("Landroid/widget/TextView;") }
    then {
        opcode(Opcode.IPUT_OBJECT)
        field { type("Landroid/widget/TextView;") }
    }
}

/**
 * Creates the title view of the next video of a playlist, shown when the playlist panel is collapsed.
 */
internal val NextVideoTitleViewFingerprint = methods("NextVideoTitleViewFingerprint") {
    literals(nextVideoTitle)
    calls { name("findViewById") }
    accesses { type("Landroid/widget/TextView;") }
    custom { instructions.any { it.opcode == Opcode.CHECK_CAST && it.typeRef == "Landroid/widget/TextView;" } }
}

internal val NextVideoTitleViewFingerprintMatch3 = NextVideoTitleViewFingerprint.points {
    literal(nextVideoTitle)
    then { invoke { name("findViewById") } }
    then(within = 3) { checkCast("Landroid/widget/TextView;") }
    then {
        opcode(Opcode.IPUT_OBJECT)
        field { type("Landroid/widget/TextView;") }
    }
}

/**
 * Creates the title view of the minimal miniplayer.
 */
internal val MinimalMiniplayerTitleViewFingerprint = method("MinimalMiniplayerTitleViewFingerprint") {
    name("<init>")
    literals(floatyTitle)
    calls { name("findViewById") }
    accesses { type("Landroid/widget/TextView;") }
    custom { instructions.any { it.opcode == Opcode.CHECK_CAST && it.typeRef == "Landroid/widget/TextView;" } }
}

internal val MinimalMiniplayerTitleViewFingerprintMatch3 = MinimalMiniplayerTitleViewFingerprint.point {
    literal(floatyTitle)
    then { invoke { name("findViewById") } }
    then(within = 3) { checkCast("Landroid/widget/TextView;") }
    then {
        opcode(Opcode.IPUT_OBJECT)
        field { type("Landroid/widget/TextView;") }
    }
}
