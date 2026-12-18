/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3758
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.utils.feedcards

import app.morphe.extension.youtube.patches.utils.bindings.FeedVideoCards
import app.morphe.patches.shared.addInMorpheOrder
import app.morphe.patches.shared.morpheOrderPatch
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.playertype.playerTypeHookPatch
import app.morphe.patches.youtube.utils.proto.elementProtoParserHookPatch
import app.morphe.patches.youtube.utils.proto.hookElement
import app.morphe.patches.youtube.video.information.videoInformationPatch
import app.morphe.patches.youtube.video.videoid.hookVideoId
import app.morphe.patches.youtube.video.videoid.videoIdPatch
import app.reseam.patch.after
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch

/**
 * Litho is not obfuscated, and the method overrides the framework,
 * so this matches by name on every supported app version.
 */
internal val FeedCardComponentHostLayoutFingerprint = method("FeedCardComponentHostLayoutFingerprint") {
    inClass(klass("Lcom/facebook/litho/ComponentHost;"))
    name("onLayout")
    returns("V")
    params("Z", "I", "I", "I", "I")
}

/**
 * Finds the full width video cards of the feeds and the video of each card,
 * for the patches that draw on the thumbnails of feed videos.
 */
internal val feedVideoCardsHookPatch = patch {
    dependsOn(
        morpheOrderPatch,
        sharedExtensionPatch,
        elementProtoParserHookPatch,
        // What is drawn on a thumbnail is hidden while its video plays in the feed.
        playerTypeHookPatch,
        videoInformationPatch,
        videoIdPatch,
    )

    execute {
        // The elements of the videos include the thumbnail url with the video id,
        // and the texts of the video, which are matched to the texts of the laid out cards.
        hookElement(FeedVideoCards.onElementLoaded)

        // The next video that plays in the feed redraws the cards.
        hookVideoId(FeedVideoCards.onVideoLoaded)

        // Feed videos are Litho components and have no views of their own,
        // so the root host of each video is found when it is laid out.
        addInMorpheOrder(FeedCardComponentHostLayoutFingerprint, FeedVideoCards.onComponentHostLayout) {
            FeedCardComponentHostLayoutFingerprint.after { FeedVideoCards.onComponentHostLayout(thisObject) }
        }
    }
}
