/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 §7(b) and §7(c) terms that apply to Morphe contributions.
 */
package app.morphe.patches.youtube.utils.proto

import app.morphe.extension.youtube.patches.bindings.InAppDownloadsPatch
import app.morphe.extension.youtube.patches.bindings.PostImageDownloadPatch
import app.morphe.extension.youtube.patches.bindings.RestoreOldVideoActionBarPatch
import app.morphe.extension.youtube.patches.components.bindings.ReturnYouTubeChannelNameFilterPatch
import app.morphe.extension.youtube.patches.components.bindings.ActionButtonsFilter
import app.morphe.extension.youtube.patches.components.bindings.AdsFilter
import app.morphe.extension.youtube.patches.components.bindings.CommentsFilter
import app.morphe.extension.youtube.patches.components.bindings.FeedComponentsFilter
import app.morphe.extension.youtube.patches.components.bindings.LayoutComponentsFilter
import app.morphe.extension.youtube.patches.feed.bindings.FeedCardBackgroundPatch
import app.morphe.extension.youtube.patches.originaltitles.bindings.RestoreOriginalTitlesPatch
import app.morphe.extension.youtube.patches.player.bindings.PlayerPatch
import app.morphe.extension.youtube.patches.utils.bindings.FeedVideoCards
import app.morphe.patches.shared.inMorpheOrder
import app.morphe.patches.shared.misc.fix.proto.fixProtoLibraryPatch
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.reseam.patch.ExtMethod
import app.reseam.patch.RunList
import app.reseam.patch.after
import app.reseam.patch.patch

private val elementHooks = RunList<ExtMethod>()

private val morpheOrder = listOf(
    ReturnYouTubeChannelNameFilterPatch.onElementLoaded,
    RestoreOldVideoActionBarPatch.setVideoActionBarLayout,
    ActionButtonsFilter.hideActionButtons,
    RestoreOldVideoActionBarPatch.removeSubtitleChannelCommand,
    RestoreOriginalTitlesPatch.restoreOriginalElementTitle,
    InAppDownloadsPatch.addPlaylistDownloadButton,
    FeedCardBackgroundPatch.normalizeCardBackground,
    FeedVideoCards.onElementLoaded,
    PostImageDownloadPatch.onElementLoaded,
    AdsFilter.hidePremiumPromotionCard,
    CommentsFilter.onCommentsLoaded,
    FeedComponentsFilter.hidePageHeaderButtons,
    LayoutComponentsFilter.setPostButtons,
    PlayerPatch.hideNativeBottomSheetHeader,
)

val elementProtoParserHookPatch = patch {
    dependsOn(
        sharedExtensionPatch,
        fixProtoLibraryPatch,
    )

    afterDependents {
        newElementProtoParserFingerprint.after {
            returnValue(elementHooks.values.inMorpheOrder(morpheOrder).fold(result) { element, hook -> call(hook, element) })
        }
    }
}

/** Passes every parsed element through [hook], which returns the element to use. */
fun hookElement(hook: ExtMethod) = elementHooks.add(hook)
