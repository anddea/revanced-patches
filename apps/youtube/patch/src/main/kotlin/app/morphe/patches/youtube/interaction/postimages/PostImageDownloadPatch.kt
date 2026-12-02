/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3966
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.interaction.postimages

import app.morphe.extension.youtube.patches.bindings.PostImageDownloadPatch
import app.morphe.patches.shared.addInMorpheOrder
import app.morphe.patches.shared.morpheOrderPatch
import app.morphe.patches.youtube.general.downloads.downloadActionsPatch
import app.morphe.patches.youtube.interaction.feedactions.FeedComponentHostTouchFingerprint
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.feedcards.feedVideoCardsHookPatch
import app.morphe.patches.youtube.utils.patch.PatchList.DOWNLOAD_POST_IMAGES
import app.morphe.patches.youtube.utils.proto.elementProtoParserHookPatch
import app.morphe.patches.youtube.utils.proto.hookElement
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.alwaysReturn
import app.reseam.patch.before
import app.reseam.patch.patch

private val rows = SettingsRows()

@Suppress("unused")
val postImageDownloadPatch = patch(DOWNLOAD_POST_IMAGES.title) {
    description(DOWNLOAD_POST_IMAGES.summary)
    dependsOn(
        morpheOrderPatch,
        sharedExtensionPatch,
        settingsPatch,
        elementProtoParserHookPatch,
        // Adds the item to the menu of the post.
        downloadActionsPatch,
        // Finds the root host of each post when it is laid out.
        feedVideoCardsHookPatch,
    )

    compatibleWith(COMPATIBILITY_YOUTUBE)

    settings(youtubeSettings) { rows.sections() }

    execute {
        rows.addPreference(arrayOf("PREFERENCE_SCREEN: FEED", "SETTINGS: POST_IMAGE_DOWNLOAD"))
        DOWNLOAD_POST_IMAGES.markIncluded()

        // The element of a post includes the urls of its images and the texts it shows.
        hookElement(PostImageDownloadPatch.onElementLoaded)

        // The download button is drawn on the overlay of the root host of the post,
        // so the touches of the root host decide if it was tapped.
        addInMorpheOrder(FeedComponentHostTouchFingerprint, PostImageDownloadPatch.onComponentHostTouch) {
            FeedComponentHostTouchFingerprint.before {
                whenTrue(PostImageDownloadPatch.onComponentHostTouch(thisObject, param(0))) { returnTrue() }
            }
        }

        PostImageDownloadPatch.isPatchIncluded.target.alwaysReturn(true)
    }
}
